package com.nestcat.app.ui.editor

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform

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

    /** 一条笔迹转 Path */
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
