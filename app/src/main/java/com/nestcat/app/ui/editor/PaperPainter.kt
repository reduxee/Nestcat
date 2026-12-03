package com.nestcat.app.ui.editor

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import kotlin.math.abs
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/** 稿纸花色的具体绘制(画布上直接画,只画可见区域,不限纸大小) */
object PaperPainter {

    fun bgColor(type: PaperType): Color = Color(type.bg.toInt())
    fun lineColor(type: PaperType): Color = Color(type.line.toInt())

    fun marginLineColor(): Color = Color(0xFFF0C3AE)

    /**
     * 在 DrawScope 里画稿纸。坐标为「逻辑像素」,由调用方先做好相机变换。
     * visible: 相机变换后的可见逻辑区域,用来限定线/点数量。
     */
    fun draw(
        scope: DrawScope,
        type: PaperType,
        paperWidth: Float,
        paperHeight: Float,
        visible: androidx.compose.ui.geometry.Rect,
        densityPxPerDp: Float
    ) = with(scope) {
        fun dp(v: Float): Float = v * densityPxPerDp

        // 底色
        drawRect(
            color = bgColor(type),
            topLeft = Offset(0f, 0f),
            size = Size(paperWidth, paperHeight)
        )

        val linePaintColor = lineColor(type)
        val lineStroke = dp(1.1f)
        val topLimit = visible.top.coerceAtLeast(0f)
        val bottomLimit = visible.bottom.coerceAtMost(paperHeight)
        val leftLimit = visible.left.coerceAtLeast(0f)
        val rightLimit = visible.right.coerceAtMost(paperWidth)

        when (type) {
            PaperType.LINED -> {
                val gap = dp(44f)
                var y = gap
                val lineLeft = dp(22f)
                val lineRight = paperWidth - dp(22f)
                while (y < paperHeight - dp(10f)) {
                    if (y in topLimit..bottomLimit) {
                        drawLine(
                            color = linePaintColor,
                            start = Offset(lineLeft, y),
                            end = Offset(lineRight, y),
                            strokeWidth = lineStroke
                        )
                    }
                    y += gap
                }
                // 左侧经典竖线
                drawLine(
                    color = marginLineColor(),
                    start = Offset(dp(66f), 0f),
                    end = Offset(dp(66f), paperHeight),
                    strokeWidth = dp(1.6f)
                )
            }

            PaperType.DOTTED -> {
                val gap = dp(26f)
                val radius = dp(1.6f)
                var y = gap
                while (y < paperHeight - dp(10f)) {
                    if (y in topLimit..bottomLimit) {
                        var x = gap
                        while (x < paperWidth - dp(10f)) {
                            if (x in leftLimit..rightLimit) {
                                drawCircle(color = linePaintColor, radius = radius, center = Offset(x, y))
                            }
                            x += gap
                        }
                    }
                    y += gap
                }
            }

            PaperType.GRID -> {
                val gap = dp(24f)
                var y = gap
                while (y < paperHeight - dp(4f)) {
                    if (y in topLimit..bottomLimit) {
                        drawLine(
                            color = linePaintColor,
                            start = Offset(0f, y),
                            end = Offset(paperWidth, y),
                            strokeWidth = lineStroke
                        )
                    }
                    y += gap
                }
                var x = gap
                while (x < paperWidth - dp(4f)) {
                    if (x in leftLimit..rightLimit) {
                        drawLine(
                            color = linePaintColor,
                            start = Offset(x, 0f),
                            end = Offset(x, paperHeight),
                            strokeWidth = lineStroke
                        )
                    }
                    x += gap
                }
            }

            PaperType.BLANK -> Unit
        }
    }

    /** 一条笔迹转 Path(手绘) */
    fun strokePath(stroke: StrokeLayer): Path {
        val path = Path()
        val xs = stroke.xs
        val ys = stroke.ys
        if (xs.isEmpty()) return path
        path.moveTo(xs[0], ys[0])
        for (i in 1 until xs.size) {
            path.lineTo(xs[i], ys[i])
        }
        return path
    }

    fun strokeStyle(width: Float): Stroke =
        Stroke(width = width, cap = androidx.compose.ui.graphics.StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round)

    /** 按图形类型绘制一条笔迹(手绘 / 直线 / 箭头 / 矩形 / 椭圆) */
    fun drawStroke(scope: DrawScope, stroke: StrokeLayer) = with(scope) {
        val color = Color(stroke.color)
        val style = strokeStyle(stroke.width)
        when (stroke.shape) {
            "rect", "oval" -> {
                val left = min(stroke.xs.min(), stroke.xs.max())
                val top = min(stroke.ys.min(), stroke.ys.max())
                val w = abs(stroke.xs.max() - stroke.xs.min())
                val h = abs(stroke.ys.max() - stroke.ys.min())
                val topLeft = Offset(left, top)
                val size = Size(w.coerceAtLeast(1f), h.coerceAtLeast(1f))
                if (stroke.shape == "rect") {
                    drawRect(color, topLeft, size, style = style)
                } else {
                    drawOval(color, topLeft, size, style = style)
                }
            }

            "arrow" -> {
                val start = Offset(stroke.xs.first(), stroke.ys.first())
                val end = Offset(stroke.xs.last(), stroke.ys.last())
                drawLine(color, start, end, strokeWidth = stroke.width, cap = androidx.compose.ui.graphics.StrokeCap.Round)
                val angle = atan2(end.y - start.y, end.x - start.x)
                val headLen = max(stroke.width * 3.5f, 18f)
                for (spread in listOf(2.55f, -2.55f)) {
                    val a = angle + spread
                    drawLine(
                        color = color,
                        start = end,
                        end = Offset(end.x + headLen * cos(a), end.y + headLen * sin(a)),
                        strokeWidth = stroke.width,
                        cap = androidx.compose.ui.graphics.StrokeCap.Round
                    )
                }
            }

            else -> drawPath(strokePath(stroke), color, style = style)
        }
    }

    /** 把平移/缩放相机应用到 DrawScope */
    fun withCamera(
        scope: DrawScope,
        scaleFactor: Float,
        tx: Float,
        ty: Float,
        block: DrawScope.() -> Unit
    ) = with(scope) {
        withTransform({
            translate(tx, ty)
            scale(scaleFactor, scaleFactor, pivot = Offset.Zero)
        }) {
            block()
        }
    }
}
