package com.nestcat.app.ui.editor

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.nestcat.app.data.AppDatabase
import com.nestcat.app.data.CustomPaperEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

/**
 * 自定义稿纸注册表:内存缓存全部自定义稿纸定义,
 * 画布渲染 / 缩略图 / 换稿纸面板都从这里按 paperId 取。
 * 内置稿纸 id(lined/dotted/grid/blank)不在这里,由 PaperType 处理。
 */
object PaperRegistry {

    private val _papers = MutableStateFlow<List<CustomPaperEntity>>(emptyList())
    val papers: StateFlow<List<CustomPaperEntity>> = _papers

    /** Compose 画布用的解码缓存 */
    private val imageCache = ConcurrentHashMap<String, ImageBitmap>()
    /** 缩略图渲染用的解码缓存 */
    private val bitmapCache = ConcurrentHashMap<String, Bitmap>()

    fun isCustom(paperId: String): Boolean = paperId.startsWith("c:")

    fun byId(paperId: String): CustomPaperEntity? =
        _papers.value.firstOrNull { it.id == paperId }

    /** 启动时同步装载(表很小,启动阻塞一次换渲染随时可用) */
    fun init(db: AppDatabase) {
        kotlinx.coroutines.runBlocking {
            refresh(db)
        }
    }

    suspend fun refresh(db: AppDatabase) = withContext(Dispatchers.IO) {
        _papers.value = db.customPaperDao().allOnce()
    }

    suspend fun upsert(db: AppDatabase, paper: CustomPaperEntity) {
        db.customPaperDao().upsert(paper)
        refresh(db)
        invalidateImage(paper.id)
    }

    suspend fun delete(db: AppDatabase, paper: CustomPaperEntity) {
        db.customPaperDao().deleteById(paper.id)
        paper.imagePath?.let { runCatching { java.io.File(it).delete() } }
        refresh(db)
        invalidateImage(paper.id)
    }

    /** 任意 paperId(内置或自定义)的中文名,给设置页展示用 */
    fun labelFor(paperId: String?): String {
        if (paperId == null) return PaperType.from(paperId).label
        byId(paperId)?.let { return it.label }
        return PaperType.from(paperId).label
    }

    // ---------- 位图缓存 ----------

    fun bitmapFor(paper: CustomPaperEntity): Bitmap? {
        val path = paper.imagePath ?: return null
        bitmapCache[paper.id]?.let { if (!it.isRecycled) return it }
        val bmp = com.nestcat.app.util.ImageUtils.decodeScaledBitmapFromFile(path, 1024) ?: return null
        bitmapCache[paper.id] = bmp
        return bmp
    }

    fun imageBitmapFor(paper: CustomPaperEntity): ImageBitmap? {
        imageCache[paper.id]?.let { return it }
        val bmp = bitmapFor(paper) ?: return null
        val img = bmp.asImageBitmap()
        imageCache[paper.id] = img
        return img
    }

    fun invalidateImage(paperId: String) {
        imageCache.remove(paperId)
        bitmapCache.remove(paperId)?.recycle()
    }
}

/**
 * 任意稿纸(内置或自定义)渲染成一张小缩略图,
 * 换稿纸面板 / 设置页素材页共用。
 */
fun renderPaperThumbnail(
    context: Context,
    paperId: String,
    width: Int,
    height: Int
): Bitmap {
    val custom = PaperRegistry.byId(paperId)
    if (custom != null) {
        return renderCustomPaperBitmap(context, custom, width, height)
    }
    return renderPaper(context, PaperType.from(paperId), width, height)
}

/** 把一张自定义稿纸(可能是草稿,未入库)渲染成缩略图 */
fun renderCustomPaperBitmap(
    context: Context,
    paper: CustomPaperEntity,
    width: Int,
    height: Int
): Bitmap {
    val density = context.resources.displayMetrics.density
    fun dp(v: Float): Int = (v * density).toInt().coerceAtLeast(1)

    val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(bmp)

    when (paper.kind) {
        CustomPaperEntity.KIND_IMAGE, CustomPaperEntity.KIND_TILED -> {
            val src = paper.imagePath?.let {
                PaperRegistry.bitmapFor(paper)
                    ?: com.nestcat.app.util.ImageUtils.decodeScaledBitmapFromFile(it, 1024)
            }
            if (src == null) {
                canvas.drawColor(0xFFF6F1E6.toInt())
                return bmp
            }
            if (paper.kind == CustomPaperEntity.KIND_IMAGE) {
                // 整页一张:铺满缩略图
                canvas.drawBitmap(
                    src, null,
                    android.graphics.Rect(0, 0, width, height),
                    android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG)
                )
            } else {
                // 平铺纹理
                var y = 0
                while (y < height) {
                    var x = 0
                    while (x < width) {
                        canvas.drawBitmap(
                            src, null,
                            android.graphics.Rect(x, y, x + src.width, y + src.height),
                            android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG)
                        )
                        x += src.width
                    }
                    y += src.height
                }
            }
        }

        else -> {
            // 自定义配色稿纸
            val bg = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                color = paper.bgColor.toInt()
                style = android.graphics.Paint.Style.FILL
            }
            canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bg)

            val line = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                color = paper.lineColor.toInt()
                strokeWidth = dp(1.1f).toFloat()
                style = android.graphics.Paint.Style.STROKE
            }
            val gap = dp(paper.gapDp.toFloat()).coerceAtLeast(8)
            when (PaperType.from(paper.baseType)) {
                PaperType.LINED -> {
                    var y = gap
                    while (y < height - dp(4f)) {
                        canvas.drawLine(dp(10f).toFloat(), y.toFloat(), (width - dp(10f)).toFloat(), y.toFloat(), line)
                        y += gap
                    }
                }

                PaperType.DOTTED -> {
                    val dot = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                        color = paper.lineColor.toInt()
                        style = android.graphics.Paint.Style.FILL
                    }
                    var y = gap
                    while (y < height - dp(4f)) {
                        var x = gap
                        while (x < width - dp(4f)) {
                            canvas.drawCircle(x.toFloat(), y.toFloat(), dp(1.6f).toFloat(), dot)
                            x += gap
                        }
                        y += gap
                    }
                }

                PaperType.GRID -> {
                    var y = gap
                    while (y < height - dp(2f)) {
                        canvas.drawLine(0f, y.toFloat(), width.toFloat(), y.toFloat(), line)
                        y += gap
                    }
                    var x = gap
                    while (x < width - dp(2f)) {
                        canvas.drawLine(x.toFloat(), 0f, x.toFloat(), height.toFloat(), line)
                        x += gap
                    }
                }

                else -> Unit
            }
        }
    }
    return bmp
}
