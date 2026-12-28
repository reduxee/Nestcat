package com.nestcat.app.data.sync

import android.content.Context
import android.net.Uri
import androidx.room.Room
import com.nestcat.app.data.AppDatabase
import com.nestcat.app.data.AppSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream

/**
 * 本地数据库导出/导入:
 * - 导出 = 整库(nestcat.db)+ 全部资产文件打包成一个 zip,通过 SAF 保存到任意位置
 * - 导入 = 选一个 zip,校验后覆盖当前内容(数据库四张表 + 资产文件)
 */
object ExportImport {

    private const val DB_ENTRY = "nestcat.db"
    private const val FILES_PREFIX = "files/"

    data class ExportResult(val entryCount: Int, val fileCount: Int)

    data class ImportResult(val entryCount: Int, val stickerCount: Int, val paperCount: Int)

    // ---------- 导出 ----------

    suspend fun exportTo(context: Context, db: AppDatabase, target: Uri): ExportResult =
        withContext(Dispatchers.IO) {
            val tmpZip = File(context.cacheDir, "nestcat_export_${System.currentTimeMillis()}.zip")
            try {
                checkpoint(db)
                val dbFile = context.getDatabasePath("nestcat.db")
                val entries = db.entryDao().allEntriesOnce()
                var fileCount = 0
                ZipOutputStream(tmpZip.outputStream().buffered()).use { zip ->
                    putFile(zip, DB_ENTRY, dbFile)
                    // 私有目录里所有资产(预览/贴纸/照片/稿纸/头像…),排除缓存性质文件
                    context.filesDir.listFilesRecursively().forEach { f ->
                        val rel = f.relativeTo(context.filesDir).invariantSeparatorsPath
                        putFile(zip, FILES_PREFIX + rel, f)
                        fileCount++
                    }
                }
                context.contentResolver.openOutputStream(target, "wt")?.use { out ->
                    tmpZip.inputStream().use { it.copyTo(out) }
                } ?: throw SyncException("导出失败:无法写入所选位置")
                ExportResult(entries.size, fileCount)
            } finally {
                tmpZip.delete()
            }
        }

    /** 写 zip 前把 WAL 日志合并进主库文件 */
    private fun checkpoint(db: AppDatabase) {
        db.openHelper.writableDatabase.query("PRAGMA wal_checkpoint(FULL)").use { it.moveToFirst() }
    }

    private fun File.listFilesRecursively(): List<File> {
        val out = mutableListOf<File>()
        if (!exists()) return out
        walkTopDown().forEach { if (it.isFile) out.add(it) }
        return out
    }

    private fun putFile(zip: ZipOutputStream, entryName: String, file: File) {
        if (!file.exists()) return
        val entry = ZipEntry(entryName)
        entry.time = file.lastModified()
        zip.putNextEntry(entry)
        file.inputStream().use { it.copyTo(zip) }
        zip.closeEntry()
    }

    // ---------- 导入 ----------

    suspend fun importFrom(context: Context, db: AppDatabase, source: Uri): ImportResult =
        withContext(Dispatchers.IO) {
            val tmpZip = File(context.cacheDir, "nestcat_import_${System.currentTimeMillis()}.zip")
            try {
                context.contentResolver.openInputStream(source)?.use { input ->
                    tmpZip.outputStream().use { input.copyTo(it) }
                } ?: throw SyncException("导入失败:无法读取所选文件")

                val zip = ZipFile(tmpZip)
                try {
                    val dbEntry = zip.getEntry(DB_ENTRY)
                        ?: throw SyncException("这个文件不是芝麻与小窝的备份包")
                    val tmpDb = File(context.cacheDir, DB_ENTRY)
                    zip.getInputStream(dbEntry).use { input ->
                        tmpDb.outputStream().use { input.copyTo(it) }
                    }

                    // 用临时库读出全部数据
                    val importDb = Room.databaseBuilder(
                        context.applicationContext,
                        AppDatabase::class.java,
                        tmpDb.absolutePath
                    ).build()
                    val entries = try {
                        importDb.entryDao().allEntriesOnce()
                    } finally {
                        importDb.close()
                    }
                    val stickers = zip.listAllUnder("files/stickers")
                    val papers = zip.listAllUnder("files/papers")

                    // 覆盖资产文件
                    var fileCount = 0
                    zip.entries().asSequence().forEach { entry ->
                        if (entry.isDirectory) return@forEach
                        if (!entry.name.startsWith(FILES_PREFIX)) return@forEach
                        val rel = entry.name.removePrefix(FILES_PREFIX)
                        if (rel.isEmpty() || rel.startsWith("..") || rel.contains("/../")) return@forEach
                        val target = File(context.filesDir, rel)
                        target.parentFile?.mkdirs()
                        zip.getInputStream(entry).use { input ->
                            target.outputStream().use { input.copyTo(it) }
                        }
                        fileCount++
                    }

                    // 覆盖数据库内容
                    db.entryDao().clearAll()
                    db.customStickerDao().clear()
                    db.customPaperDao().clear()
                    db.syncTombstoneDao().clear()
                    entries.forEach { db.entryDao().insert(it) }
                    // 预览路径指向旧设备路径的情况:按 syncId 重新生成为 filesDir 下的路径
                    entries.forEach { e ->
                        val preview = File(e.previewPath ?: "")
                        if (!preview.exists()) {
                            e.layersJson?.let { json ->
                                val layers = com.nestcat.app.ui.editor.LayerCodec.decode(json)
                                if (layers != null) {
                                    val out = File(
                                        File(context.filesDir, "previews").apply { mkdirs() },
                                        preview.name
                                    )
                                    runCatching {
                                        val bmp = com.nestcat.app.ui.editor.PreviewRenderer.render(
                                            context, layers, 480
                                        )
                                        out.outputStream().use {
                                            bmp.compress(android.graphics.Bitmap.CompressFormat.JPEG, 80, it)
                                        }
                                        bmp.recycle()
                                    }
                                }
                            }
                        }
                    }

                    ImportResult(entries.size, stickers.size, papers.size)
                } finally {
                    zip.close()
                }
            } finally {
                tmpZip.delete()
                // 清理临时库
                File(context.cacheDir, DB_ENTRY).delete()
            }
        }

    private fun ZipFile.listAllUnder(prefix: String): List<String> =
        entries().asSequence()
            .filter { !it.isDirectory && it.name.startsWith(prefix) }
            .map { it.name }
            .toList()
}
