package com.nestcat.app.ui.editor

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import com.nestcat.app.util.Fonts
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.roundToInt

/** 把图层渲染成列表用的小缩略图 */
object PreviewRenderer {

    fun render(context: Context, layers: EntryLayers, previewWidth: Int = 480): Bitmap {
        val scale = previewWidth.toFloat() / layers.paperWidth.coerceAtLeast(1f)
        val w = previewWidth.coerceAtLeast(64)
        val h = (layers.paperHeight * scale).roundToInt().coerceAtLeast(96)
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.scale(scale, scale)

        val density = context.resources.displayMetrics.density

        // 纸(内置或自定义)
        val customPaper = PaperRegistry.byId(layers.paperId)
        if (customPaper != null) {
            drawCustomPaper(canvas, customPaper, layers.paperWidth, layers.paperHeight, density)
        } else {
            drawPaper(canvas, PaperType.from(layers.paperId), layers.paperWidth, layers.paperHeight, density)
        }

        // 旧版压平背景
        layers.legacyImagePath?.let { path ->
            val src = BitmapFactory.decodeFile(path)
            if (src != null) {
                val drawH = layers.legacyImageHeight
                val drawW = if (src.height > 0) drawH * src.width / src.height else layers.paperWidth
                canvas.drawBitmap(
                    src, null,
                    Rect(0f.roundToInt(), 0, drawW.roundToInt(), drawH.roundToInt()),
                    Paint(Paint.FILTER_BITMAP_FLAG)
                )
                src.recycle()
            }
        }

        // 笔迹(含图形)
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        layers.strokes.forEach { stroke ->
            strokePaint.color = stroke.color
            strokePaint.strokeWidth = stroke.width
            when (stroke.shape) {
                "rect", "oval" -> {
                    val left = minOf(stroke.xs.min(), stroke.xs.max())
                    val top = minOf(stroke.ys.min(), stroke.ys.max())
                    val w = abs(stroke.xs.max() - stroke.xs.min()).coerceAtLeast(1f)
                    val h = abs(stroke.ys.max() - stroke.ys.min()).coerceAtLeast(1f)
                    val rect = RectF(left, top, left + w, top + h)
                    if (stroke.shape == "rect") canvas.drawRect(rect, strokePaint)
                    else canvas.drawOval(rect, strokePaint)
                }

                "arrow" -> {
                    val sx = stroke.xs.first()
                    val sy = stroke.ys.first()
                    val ex = stroke.xs.last()
                    val ey = stroke.ys.last()
                    canvas.drawLine(sx, sy, ex, ey, strokePaint)
                    val angle = atan2(ey - sy, ex - sx).toDouble()
                    val headLen = maxOf(stroke.width * 3.5f, 18f)
                    for (spread in listOf(2.55, -2.55)) {
                        val a = angle + spread
                        canvas.drawLine(
                            ex, ey,
                            (ex + headLen * cos(a)).toFloat(),
                            (ey + headLen * sin(a)).toFloat(),
                            strokePaint
                        )
                    }
                }

                else -> {
                    val path = Path()
                    if (stroke.xs.isNotEmpty()) {
                        path.moveTo(stroke.xs[0], stroke.ys[0])
                        for (i in 1 until stroke.xs.size) path.lineTo(stroke.xs[i], stroke.ys[i])
                        canvas.drawPath(path, strokePaint)
                    }
                }
            }
        }

        // 贴纸
        layers.stickers.forEach { sticker ->
            canvas.save()
            canvas.translate(sticker.x, sticker.y)
            canvas.rotate(sticker.rotation)
            canvas.scale(sticker.scale, sticker.scale)
            when (sticker.kind) {
                StickerKind.EMOJI -> {
                    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        textSize = 34f * density
                        textAlign = Paint.Align.CENTER
                        typeface = Fonts.wenKai(context)
                    }
                    canvas.drawText(sticker.data, 0f, paint.textSize / 3f, paint)
                }

                StickerKind.TEXT -> {
                    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        textSize = 16f * density
                        textAlign = Paint.Align.CENTER
                        color = 0xFF4B3B2A.toInt()
                        typeface = Fonts.wenKai(context)
                    }
                    val lines = sticker.data.split("\n")
                    var y = -(lines.size - 1) * paint.textSize / 2f + paint.textSize / 3f
                    lines.forEach { line ->
                        canvas.drawText(line, 0f, y, paint)
                        y += paint.textSize * 1.25f
                    }
                }

                StickerKind.IMAGE -> {
                    val src = if (sticker.data == "cat") {
                        BitmapFactory.decodeResource(context.resources, com.nestcat.app.R.drawable.cat_default)
                    } else {
                        BitmapFactory.decodeFile(sticker.data)
                    }
                    if (src != null) {
                        val targetW = 200f * density
                        val targetH = targetW * src.height / src.width
                        canvas.drawBitmap(
                            src, null,
                            Rect((-targetW / 2f).roundToInt(), (-targetH / 2f).roundToInt(),
                                (targetW / 2f).roundToInt(), (targetH / 2f).roundToInt()),
                            Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
                        )
                        src.recycle()
                    }
                }

                StickerKind.TAG -> {
                    val parts = sticker.data.split("|")
                    if (parts.size >= 3) {
                        val tagBitmap = renderTagBitmap(
                            context,
                            TagPreset(parts[0], parts[1], parts[2].toLongOrNull() ?: 0xFFF9E2B8)
                        )
                        canvas.drawBitmap(
                            tagBitmap,
                            -tagBitmap.width / 2f,
                            -tagBitmap.height / 2f,
                            Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
                        )
                        tagBitmap.recycle()
                    }
                }
            }
            canvas.restore()
        }
        return bitmap
    }

    /** 自定义稿纸:图片背景(整页/平铺)或自定义配色 */
    private fun drawCustomPaper(
        canvas: Canvas,
        paper: com.nestcat.app.data.CustomPaperEntity,
        paperWidth: Float,
        paperHeight: Float,
        density: Float
    ) {
        fun dp(v: Float): Float = v * density

        if (paper.kind == com.nestcat.app.data.CustomPaperEntity.KIND_IMAGE ||
            paper.kind == com.nestcat.app.data.CustomPaperEntity.KIND_TILED
        ) {
            val src = PaperRegistry.bitmapFor(paper)
            if (src == null) {
                canvas.drawColor(0xFFF6F1E6.toInt())
                return
            }
            val paint = Paint(Paint.FILTER_BITMAP_FLAG)
            if (paper.kind == com.nestcat.app.data.CustomPaperEntity.KIND_IMAGE) {
                canvas.drawBitmap(src, null, Rect(0, 0, paperWidth.roundToInt(), paperHeight.roundToInt()), paint)
            } else {
                var y = 0
                while (y < paperHeight) {
                    var x = 0
                    while (x < paperWidth) {
                        canvas.drawBitmap(src, null, Rect(x, y, x + src.width, y + src.height), paint)
                        x += src.width
                    }
                    y += src.height
                }
            }
            return
        }

        // 自定义配色稿纸
        val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = paper.bgColor.toInt(); style = Paint.Style.FILL
        }
        canvas.drawRect(0f, 0f, paperWidth, paperHeight, bg)

        val line = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = paper.lineColor.toInt()
            strokeWidth = dp(1.1f)
            style = Paint.Style.STROKE
        }
        val gap = dp(paper.gapDp.toFloat()).coerceAtLeast(dp(8f))
        when (PaperType.from(paper.baseType)) {
            PaperType.LINED -> {
                var y = gap
                while (y < paperHeight - dp(10f)) {
                    canvas.drawLine(dp(22f), y, paperWidth - dp(22f), y, line)
                    y += gap
                }
                val margin = Paint(line).apply { strokeWidth = dp(1.6f) }
                canvas.drawLine(dp(66f), 0f, dp(66f), paperHeight, margin)
            }

            PaperType.DOTTED -> {
                val dot = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = paper.lineColor.toInt(); style = Paint.Style.FILL
                }
                var y = gap
                while (y < paperHeight - dp(10f)) {
                    var x = gap
                    while (x < paperWidth - dp(10f)) {
                        canvas.drawCircle(x, y, dp(1.6f), dot)
                        x += gap
                    }
                    y += gap
                }
            }

            PaperType.GRID -> {
                var y = gap
                while (y < paperHeight - dp(4f)) {
                    canvas.drawLine(0f, y, paperWidth, y, line)
                    y += gap
                }
                var x = gap
                while (x < paperWidth - dp(4f)) {
                    canvas.drawLine(x, 0f, x, paperHeight, line)
                    x += gap
                }
            }

            else -> Unit
        }
    }

    private fun drawPaper(
        canvas: Canvas,
        type: PaperType,
        paperWidth: Float,
        paperHeight: Float,
        density: Float
    ) {
        fun dp(v: Float): Float = v * density
        val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = type.bg.toInt(); style = Paint.Style.FILL }
        canvas.drawRect(0f, 0f, paperWidth, paperHeight, bg)

        val line = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = type.line.toInt()
            strokeWidth = dp(1.1f)
            style = Paint.Style.STROKE
        }

        when (type) {
            PaperType.LINED -> {
                val gap = dp(44f)
                var y = gap
                while (y < paperHeight - dp(10f)) {
                    canvas.drawLine(dp(22f), y, paperWidth - dp(22f), y, line)
                    y += gap
                }
                val margin = Paint(line).apply { color = 0xFFF0C3AE.toInt(); strokeWidth = dp(1.6f) }
                canvas.drawLine(dp(66f), 0f, dp(66f), paperHeight, margin)
            }

            PaperType.DOTTED -> {
                val dot = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = type.line.toInt()
                    style = Paint.Style.FILL
                }
                val gap = dp(26f)
                var y = gap
                while (y < paperHeight - dp(10f)) {
                    var x = gap
                    while (x < paperWidth - dp(10f)) {
                        canvas.drawCircle(x, y, dp(1.6f), dot)
                        x += gap
                    }
                    y += gap
                }
            }

            PaperType.GRID -> {
                val gap = dp(24f)
                var y = gap
                while (y < paperHeight - dp(4f)) {
                    canvas.drawLine(0f, y, paperWidth, y, line)
                    y += gap
                }
                var x = gap
                while (x < paperWidth - dp(4f)) {
                    canvas.drawLine(x, 0f, x, paperHeight, line)
                    x += gap
                }
            }

            PaperType.BLANK -> Unit
        }
    }
}
