package com.nestcat.app.ui.editor

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint

/** 手账稿纸:代码直接渲染,不用图片资源 */
enum class PaperType(
    val id: String,
    val label: String,
    val bg: Long,
    val line: Long
) {
    LINED("lined", "横线纸", 0xFFFFFDF6, 0xFFE6D9BE),
    DOTTED("dotted", "点阵纸", 0xFFFDF2F4, 0xFFE5BFC8),
    GRID("grid", "方格纸", 0xFFF1F7F1, 0xFFCFE3D2),
    BLANK("blank", "空白纸", 0xFFFFF8EC, 0xFFEFE4CE);

    companion object {
        fun from(id: String?): PaperType = entries.firstOrNull { it.id == id } ?: LINED
    }
}

fun renderPaper(context: Context, type: PaperType, width: Int, height: Int): Bitmap {
    val density = context.resources.displayMetrics.density
    fun dp(v: Float): Int = (v * density).toInt().coerceAtLeast(1)

    val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    canvas.drawColor(type.bg.toInt())

    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = type.line.toInt()
        strokeWidth = dp(1.1f).toFloat()
        style = Paint.Style.STROKE
    }

    when (type) {
        PaperType.LINED -> {
            val gap = dp(44f)
            var y = gap
            while (y < height - dp(10f)) {
                canvas.drawLine(
                    dp(22f).toFloat(), y.toFloat(),
                    (width - dp(22f)).toFloat(), y.toFloat(), paint
                )
                y += gap
            }
            // 左侧经典竖线
            val margin = Paint(paint).apply {
                color = 0xFFF0C3AE.toInt()
                strokeWidth = dp(1.6f).toFloat()
            }
            canvas.drawLine(dp(66f).toFloat(), 0f, dp(66f).toFloat(), height.toFloat(), margin)
        }

        PaperType.DOTTED -> {
            val dot = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = type.line.toInt()
                style = Paint.Style.FILL
            }
            val gap = dp(26f)
            var y = gap
            while (y < height - dp(10f)) {
                var x = gap
                while (x < width - dp(10f)) {
                    canvas.drawCircle(x.toFloat(), y.toFloat(), dp(1.6f).toFloat(), dot)
                    x += gap
                }
                y += gap
            }
        }

        PaperType.GRID -> {
            val gap = dp(24f)
            var y = gap
            while (y < height - dp(4f)) {
                canvas.drawLine(0f, y.toFloat(), width.toFloat(), y.toFloat(), paint)
                y += gap
            }
            var x = gap
            while (x < width - dp(4f)) {
                canvas.drawLine(x.toFloat(), 0f, x.toFloat(), height.toFloat(), paint)
                x += gap
            }
        }

        PaperType.BLANK -> {
            // 素净的奶油底,什么都不画
        }
    }
    return bmp
}
