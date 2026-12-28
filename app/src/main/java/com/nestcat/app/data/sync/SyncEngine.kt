package com.nestcat.app.data.sync

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.nestcat.app.data.AppDatabase
import com.nestcat.app.data.AppSettings
import com.nestcat.app.data.CustomPaperEntity
import com.nestcat.app.data.CustomStickerEntity
import com.nestcat.app.data.EntryEntity
import com.nestcat.app.data.SyncTombstoneEntity
import com.nestcat.app.ui.editor.EntryLayers
import com.nestcat.app.ui.editor.LayerCodec
import com.nestcat.app.ui.editor.PaperRegistry
import com.nestcat.app.ui.editor.PreviewRenderer
import com.nestcat.app.ui.editor.StickerKind
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import java.security.MessageDigest
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

// ---------- 远端数据结构(都存成 JSON) ----------

@Serializable
data class RemoteEntry(
    val syncId: String,
    val dateKey: String,
    val title: String? = null,
    val createdAt: Long,
    val updatedAt: Long,
    /** 图层里的文件引用是 "@sha:<hash>.<ext>" 形式 */
    val layers: EntryLayers
)

@Serializable
data class RemoteSticker(
    val id: String,
    val name: String = "",
    val fileRef: String,
    val createdAt: Long,
    val updatedAt: Long
)

@Serializable
data class RemoteStickerPack(
    val stickers: List<RemoteSticker> = emptyList(),
    val updatedAt: Long = 0
)

@Serializable
data class RemotePaper(
    val id: String,
    val label: String,
    val kind: String,
    val imageRef: String? = null,
    val baseType: String? = null,
    val bgColor: Long = 0xFFFFF8EC,
    val lineColor: Long = 0xFFE7DBC2,
    val gapDp: Int = 44,
    val createdAt: Long,
    val updatedAt: Long
)

@Serializable
data class RemotePaperPack(
    val papers: List<RemotePaper> = emptyList(),
    val updatedAt: Long = 0
)

@Serializable
data class TombstoneItem(
    val syncId: String,
    val kind: String,
    val deletedAt: Long
)

@Serializable
data class RemoteTombstones(val items: List<TombstoneItem> = emptyList())

@Serializable
data class RemoteSettings(
    val nickname: String = "",
    val defaultPaper: String = "blank",
    val avatarRef: String? = null,
    val updatedAt: Long = 0
)

/** 同步状态(设置页展示用) */
data class SyncUiState(
    val syncing: Boolean = false,
    val lastSyncAt: Long = 0L,
    val error: String? = null,
    /** 自动同步被跳过的原因(如等待 Wi-Fi),不算错误 */
    val note: String? = null
)

/**
 * 双向同步引擎:
 * - 每篇手账/表情/稿纸都有稳定 syncId,按 updatedAt 新者胜
 * - 图片等二进制按内容 sha256 上传,远端 files/ 去重
 * - 删除记墓碑,防止删了又被另一台设备同步回来;本地改得比删除晚则复活
 * - 远端目录:Nestcat/entries Nestcat/files + stickers.json papers.json settings.json tombstones.json
 */
class SyncEngine(
    private val context: Context,
    private val db: AppDatabase
) {
    companion object {
        const val ROOT = "Nestcat"
        const val REF_PREFIX = "@sha:"
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mutex = Mutex()

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val _state = MutableStateFlow(
        SyncUiState(
            syncing = false,
            lastSyncAt = AppSettings.lastSyncAt,
            error = AppSettings.lastSyncError
        )
    )
    val state: StateFlow<SyncUiState> = _state

    /** 单次运行里 文件路径 -> hash 缓存,避免重复哈希 */
    private val hashCache = ConcurrentHashMap<String, String>()

    fun syncNow(manual: Boolean = false) {
        if (!AppSettings.syncEnabled && !manual) return
        val server = AppSettings.syncServer
        val account = AppSettings.syncAccount
        val password = AppSettings.syncPassword
        if (server.isBlank() || account.isBlank() || password.isBlank()) {
            updateState(error = "还没填坚果云账号或应用密码")
            return
        }
        scope.launch {
            mutex.withLock {
                try {
                    if (!manual && AppSettings.syncWifiOnly && !isWifi()) {
                        updateState(note = "当前不是 Wi-Fi,自动同步已跳过")
                        return@withLock
                    }
                    updateState(syncing = true)
                    val client = WebDavClient(server, account, password)
                    runSync(client)
                    AppSettings.lastSyncAt = System.currentTimeMillis()
                    AppSettings.lastSyncError = null
                    updateState(syncing = false, lastAt = AppSettings.lastSyncAt, error = null)
                } catch (e: Exception) {
                    val msg = e.message ?: e.javaClass.simpleName
                    AppSettings.lastSyncError = msg
                    updateState(syncing = false, error = msg)
                } finally {
                    hashCache.clear()
                }
            }
        }
    }

    private fun updateState(
        syncing: Boolean = _state.value.syncing,
        lastAt: Long = _state.value.lastSyncAt,
        error: String? = _state.value.error,
        note: String? = null
    ) {
        _state.value = SyncUiState(syncing, lastAt, error, note)
    }

    private suspend fun runSync(client: WebDavClient) {
        client.ensureDirs(ROOT, "$ROOT/entries", "$ROOT/files")

        // 1. 墓碑合并 + 应用删除(复活的项目会从墓碑里移除并重写远端文件)
        val tombs = mergeTombstones(client)
        applyTombstones(client, tombs)

        // 2. 远端文件清单(用于上传去重)
        val remoteFileNames = client.list("$ROOT/files")
            .filter { !it.isDirectory }
            .map { it.name }
            .toMutableSet()

        // 3. 拉取远端手账
        val remoteEntryTimestamps = pullEntries(client, tombs)

        // 4. 推送本地手账
        pushEntries(client, tombs, remoteEntryTimestamps, remoteFileNames)

        // 5. 表情库
        syncStickers(client, tombs, remoteFileNames)

        // 6. 稿纸库
        syncPapers(client, tombs, remoteFileNames)

        // 7. 设置(昵称/默认稿纸/头像)
        syncSettings(client, remoteFileNames)
    }

    // ---------- 墓碑 ----------

    private suspend fun mergeTombstones(client: WebDavClient): MutableMap<String, TombstoneItem> {
        val merged = HashMap<String, TombstoneItem>()
        val localItems = db.syncTombstoneDao().allOnce()
            .map { TombstoneItem(it.syncId, it.kind, it.deletedAt) }
        val remoteItems = client.getText("$ROOT/tombstones.json")?.let { text ->
            runCatching { json.decodeFromString(RemoteTombstones.serializer(), text).items }.getOrNull()
        } ?: emptyList()
        (localItems + remoteItems).forEach { t ->
            val old = merged[t.syncId]
            if (old == null || t.deletedAt > old.deletedAt) merged[t.syncId] = t
        }
        db.syncTombstoneDao().upsertAll(
            merged.values.map { SyncTombstoneEntity(it.syncId, it.kind, it.deletedAt) }
        )
        return merged
    }

    /** 应用墓碑删除;返回 true 表示有复活(墓碑被移除,需要重写远端文件) */
    private suspend fun applyTombstones(client: WebDavClient, tombs: MutableMap<String, TombstoneItem>): Boolean {
        val resurrect = mutableListOf<TombstoneItem>()
        tombs.values.forEach { t ->
            when (t.kind) {
                SyncTombstoneEntity.KIND_ENTRY -> db.entryDao().bySyncId(t.syncId)?.let { local ->
                    if (local.updatedAt > t.deletedAt) {
                        resurrect.add(t) // 本地比删除动作还新 → 复活
                    } else {
                        db.entryDao().deleteBySyncId(t.syncId)
                        local.previewPath?.let { File(it).delete() }
                    }
                }

                SyncTombstoneEntity.KIND_STICKER -> {
                    val local = db.customStickerDao().allOnce().firstOrNull { it.id == t.syncId }
                    if (local == null) Unit
                    else if (local.updatedAt > t.deletedAt) resurrect.add(t)
                    else {
                        db.customStickerDao().deleteById(t.syncId)
                        File(local.filePath).delete()
                    }
                }

                SyncTombstoneEntity.KIND_PAPER -> {
                    val local = db.customPaperDao().allOnce().firstOrNull { it.id == t.syncId }
                    if (local == null) Unit
                    else if (local.updatedAt > t.deletedAt) resurrect.add(t)
                    else {
                        db.customPaperDao().deleteById(t.syncId)
                        local.imagePath?.let { File(it).delete() }
                    }
                }
            }
        }
        if (resurrect.isEmpty()) return false
        resurrect.forEach { t ->
            tombs.remove(t.syncId)
            db.syncTombstoneDao().deleteById(t.syncId)
        }
        client.putText(
            "$ROOT/tombstones.json",
            json.encodeToString(RemoteTombstones.serializer(), RemoteTombstones(tombs.values.toList()))
        )
        return true
    }

    // ---------- 手账 ----------

    private suspend fun pullEntries(
        client: WebDavClient,
        tombs: Map<String, TombstoneItem>
    ): MutableMap<String, Long> {
        val timestamps = HashMap<String, Long>()
        val remoteList = client.list("$ROOT/entries").filter { !it.isDirectory }
        for (res in remoteList) {
            if (tombs.containsKey(res.name)) continue
            val text = client.getText("$ROOT/entries/${res.name}") ?: continue
            val remote = runCatching { json.decodeFromString(RemoteEntry.serializer(), text) }
                .getOrNull() ?: continue
            timestamps[remote.syncId] = remote.updatedAt

            val local = db.entryDao().bySyncId(remote.syncId)
            if (local == null) {
                importRemoteEntry(client, remote, existing = null)
            } else if (remote.updatedAt > local.updatedAt) {
                importRemoteEntry(client, remote, existing = local)
            }
        }
        return timestamps
    }

    private suspend fun importRemoteEntry(
        client: WebDavClient,
        remote: RemoteEntry,
        existing: EntryEntity?
    ) {
        val layers = localizeLayers(client, remote.layers)
        val layersJson = LayerCodec.encode(layers)

        // 本地重新生成缩略图(不同步缩略图文件本身)
        val previewFile = File(
            File(context.filesDir, "previews").apply { mkdirs() },
            "p_${remote.syncId}.jpg"
        )
        runCatching {
            val preview = PreviewRenderer.render(context, layers, 480)
            previewFile.outputStream().use { out ->
                preview.compress(android.graphics.Bitmap.CompressFormat.JPEG, 80, out)
            }
            preview.recycle()
        }

        val entry = (existing ?: EntryEntity(
            syncId = remote.syncId,
            dateKey = remote.dateKey,
            createdAt = remote.createdAt,
            updatedAt = remote.updatedAt
        )).copy(
            dateKey = remote.dateKey,
            title = remote.title,
            imagePath = layers.legacyImagePath,
            layersJson = layersJson,
            previewPath = previewFile.absolutePath,
            updatedAt = remote.updatedAt
        )
        if (existing == null) db.entryDao().insert(entry) else db.entryDao().update(entry)
    }

    private suspend fun pushEntries(
        client: WebDavClient,
        tombs: Map<String, TombstoneItem>,
        remoteTimestamps: Map<String, Long>,
        remoteFileNames: MutableSet<String>
    ) {
        for (entry in db.entryDao().allEntriesOnce()) {
            var syncId = entry.syncId
            if (syncId.isBlank()) {
                syncId = newUuid()
                db.entryDao().update(entry.copy(syncId = syncId))
            }
            if (tombs.containsKey(syncId)) continue
            val remoteTs = remoteTimestamps[syncId]
            if (remoteTs != null && entry.updatedAt <= remoteTs) continue

            val layers = entry.layersJson?.let { LayerCodec.decode(it) }
                ?: entry.imagePath?.let {
                    EntryLayers(paperWidth = 0f, paperHeight = 0f, legacyImagePath = it)
                }
                ?: continue
            val remoteLayers = uploadAssetsAndRef(layers, client, remoteFileNames)
            client.putText(
                "$ROOT/entries/$syncId.json",
                json.encodeToString(
                    RemoteEntry.serializer(),
                    RemoteEntry(
                        syncId, entry.dateKey, entry.title,
                        entry.createdAt, entry.updatedAt, remoteLayers
                    )
                )
            )
        }
    }

    // ---------- 表情库 ----------

    private suspend fun syncStickers(
        client: WebDavClient,
        tombs: Map<String, TombstoneItem>,
        remoteFileNames: MutableSet<String>
    ) {
        val remotePack = client.getText("$ROOT/stickers.json")?.let { text ->
            runCatching { json.decodeFromString(RemoteStickerPack.serializer(), text) }.getOrNull()
        }
        val remoteItems = remotePack?.stickers ?: emptyList()
        val localItems = db.customStickerDao().allOnce()

        // 拉取:远端新的 / 本地没有的
        for (r in remoteItems) {
            if (tombs.containsKey(r.id)) continue
            val local = localItems.firstOrNull { it.id == r.id }
            if (local != null && local.updatedAt >= r.updatedAt) continue
            val file = ensureAsset(r.fileRef, "stickers", client) ?: continue
            db.customStickerDao().upsert(
                CustomStickerEntity(r.id, r.name, file.absolutePath, r.createdAt, r.updatedAt)
            )
        }

        // 汇总最终远端清单:逐条新者胜
        val finalItems = LinkedHashMap<String, RemoteSticker>()
        remoteItems.forEach { if (!tombs.containsKey(it.id)) finalItems[it.id] = it }
        for (s in localItems) {
            if (tombs.containsKey(s.id)) continue
            val remoteTs = finalItems[s.id]?.updatedAt
            if (remoteTs != null && s.updatedAt <= remoteTs) continue
            val ref = uploadAsset(s.filePath, client, remoteFileNames) ?: continue
            finalItems[s.id] = RemoteSticker(s.id, s.name, ref, s.createdAt, s.updatedAt)
        }
        client.putText(
            "$ROOT/stickers.json",
            json.encodeToString(
                RemoteStickerPack.serializer(),
                RemoteStickerPack(finalItems.values.toList(), System.currentTimeMillis())
            )
        )
    }

    // ---------- 稿纸库 ----------

    private suspend fun syncPapers(
        client: WebDavClient,
        tombs: Map<String, TombstoneItem>,
        remoteFileNames: MutableSet<String>
    ) {
        val remotePack = client.getText("$ROOT/papers.json")?.let { text ->
            runCatching { json.decodeFromString(RemotePaperPack.serializer(), text) }.getOrNull()
        }
        val remoteItems = remotePack?.papers ?: emptyList()
        val localItems = db.customPaperDao().allOnce()

        for (r in remoteItems) {
            if (tombs.containsKey(r.id)) continue
            val local = localItems.firstOrNull { it.id == r.id }
            if (local != null && local.updatedAt >= r.updatedAt) continue
            val imagePath = r.imageRef?.let { ensureAsset(it, "papers", client) }?.absolutePath
            db.customPaperDao().upsert(
                CustomPaperEntity(
                    id = r.id, label = r.label, kind = r.kind,
                    imagePath = imagePath, baseType = r.baseType,
                    bgColor = r.bgColor, lineColor = r.lineColor, gapDp = r.gapDp,
                    createdAt = r.createdAt, updatedAt = r.updatedAt
                )
            )
        }

        val finalItems = LinkedHashMap<String, RemotePaper>()
        remoteItems.forEach { if (!tombs.containsKey(it.id)) finalItems[it.id] = it }
        for (p in localItems) {
            if (tombs.containsKey(p.id)) continue
            val remoteTs = finalItems[p.id]?.updatedAt
            if (remoteTs != null && p.updatedAt <= remoteTs) continue
            val ref = p.imagePath?.let { uploadAsset(it, client, remoteFileNames) }
            finalItems[p.id] = RemotePaper(
                id = p.id, label = p.label, kind = p.kind, imageRef = ref,
                baseType = p.baseType, bgColor = p.bgColor, lineColor = p.lineColor,
                gapDp = p.gapDp, createdAt = p.createdAt, updatedAt = p.updatedAt
            )
        }
        client.putText(
            "$ROOT/papers.json",
            json.encodeToString(
                RemotePaperPack.serializer(),
                RemotePaperPack(finalItems.values.toList(), System.currentTimeMillis())
            )
        )
        PaperRegistry.refresh(db)
    }

    // ---------- 设置 ----------

    private suspend fun syncSettings(client: WebDavClient, remoteFileNames: MutableSet<String>) {
        val sp = AppSettings
        val remote = client.getText("$ROOT/settings.json")?.let { text ->
            runCatching { json.decodeFromString(RemoteSettings.serializer(), text) }.getOrNull()
        }
        val localUpdatedAt = sp.settingsUpdatedAt

        if (remote != null && remote.updatedAt > localUpdatedAt) {
            // 远端设置更新 → 应用到本地
            sp.nickname = remote.nickname.ifBlank { sp.nickname }
            sp.defaultPaper = remote.defaultPaper
            remote.avatarRef?.let { ref ->
                ensureAsset(ref, ".", client)?.let { sp.avatarPath = it.absolutePath }
            } ?: run { sp.avatarPath = null }
        } else {
            // 本地设置更新(或远端还没有)→ 推上去
            val avatarRef = sp.avatarPath?.let { uploadAsset(it, client, remoteFileNames) }
            client.putText(
                "$ROOT/settings.json",
                json.encodeToString(
                    RemoteSettings.serializer(),
                    RemoteSettings(sp.nickname, sp.defaultPaper, avatarRef, localUpdatedAt)
                )
            )
        }
    }

    // ---------- 文件 <-> 引用 ----------

    /** 图层里的本地文件路径换成 @sha: 引用,并把没传过的文件上传 */
    private suspend fun uploadAssetsAndRef(
        layers: EntryLayers,
        client: WebDavClient,
        remoteFileNames: MutableSet<String>
    ): EntryLayers = layers.copy(
        legacyImagePath = layers.legacyImagePath?.let { uploadAsset(it, client, remoteFileNames) },
        stickers = layers.stickers.map { sticker ->
            if (sticker.kind == StickerKind.IMAGE && !sticker.data.startsWith(REF_PREFIX)) {
                sticker.copy(data = uploadAsset(sticker.data, client, remoteFileNames) ?: sticker.data)
            } else sticker
        }
    )

    /** 上传一个本地文件到 files/,返回 @sha 引用;文件不存在返回 null */
    private suspend fun uploadAsset(
        path: String,
        client: WebDavClient,
        remoteFileNames: MutableSet<String>
    ): String? {
        val file = File(path)
        if (!file.exists() || file.length() == 0L) return null
        val hash = hashOf(file)
        val ext = path.substringAfterLast('.', "jpg")
        val name = "$hash.$ext"
        if (name !in remoteFileNames) {
            client.putBytes("$ROOT/files/$name", file.readBytes())
            remoteFileNames.add(name)
        }
        return REF_PREFIX + name
    }

    /** 把 @sha 引用落成本地文件(没有就下载),返回本地文件 */
    private suspend fun ensureAsset(ref: String, subdir: String, client: WebDavClient): File? {
        if (!ref.startsWith(REF_PREFIX)) {
            val f = File(ref)
            return if (f.exists()) f else null
        }
        val name = ref.removePrefix(REF_PREFIX)
        val dir = File(context.filesDir, subdir).apply { mkdirs() }
        val local = File(dir, name)
        if (!local.exists() || local.length() == 0L) {
            val bytes = client.getBytes("$ROOT/files/$name") ?: return null
            local.writeBytes(bytes)
        }
        return local
    }

    /** 图层里的 @sha 引用换成本地文件路径(异步下载) */
    private suspend fun localizeLayers(client: WebDavClient, layers: EntryLayers): EntryLayers = layers.copy(
        legacyImagePath = layers.legacyImagePath?.let { ensureAsset(it, "assets", client)?.absolutePath },
        stickers = layers.stickers.map { sticker ->
            if (sticker.kind == StickerKind.IMAGE && sticker.data.startsWith(REF_PREFIX)) {
                sticker.copy(
                    data = ensureAsset(sticker.data, "assets", client)?.absolutePath ?: sticker.data
                )
            } else sticker
        }
    )

    private fun hashOf(file: File): String {
        hashCache[file.absolutePath]?.let { return it }
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buf = ByteArray(64 * 1024)
            while (true) {
                val n = input.read(buf)
                if (n <= 0) break
                digest.update(buf, 0, n)
            }
        }
        val hex = digest.digest().joinToString("") { "%02x".format(it) }
        hashCache[file.absolutePath] = hex
        return hex
    }

    private fun isWifi(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return true
        val caps = cm.getNetworkCapabilities(cm.activeNetwork) ?: return false
        return caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
    }

    private fun newUuid(): String = UUID.randomUUID().toString().replace("-", "")

    /** 给删除入口用:记一条墓碑并触发同步 */
    fun recordTombstone(kind: String, syncId: String) {
        if (syncId.isBlank()) return
        scope.launch {
            db.syncTombstoneDao().upsert(SyncTombstoneEntity(syncId, kind, System.currentTimeMillis()))
            if (AppSettings.syncEnabled) syncNow()
        }
    }
}
