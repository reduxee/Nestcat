package com.nestcat.app.ui.editor

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.nestcat.app.data.CustomPaperEntity
import kotlin.math.ceil
import kotlin.math.roundToInt

/**
 * 自定义稿纸在 Compose 画布上的绘制(逻辑坐标系,调用方先做相机变换)。
 * 图片稿纸整页/平铺,配色稿纸与内置花色同一套画法。
 */
object CustomPaperPainter {

    fun draw(
        scope: DrawScope,
        paper: CustomPaperEntity,
        paperWidth: Float,
        paperHeight: Float,
        visible: Rect,
        densityPxPerDp: Float
    ) = with(scope) {
        fun dp(v: Float): Float = v * densityPxPerDp

        when (paper.kind) {
            CustomPaperEntity.KIND_IMAGE, CustomPaperEntity.KIND_TILED -> {
                val image = PaperRegistry.imageBitmapFor(paper)
                if (image == null) {
                    drawRect(
                        color = androidx.compose.ui.graphics.Color(0xFFF6F1E6),
                        topLeft = Offset.Zero,
                        size = Size(paperWidth, paperHeight)
                    )
                    return@with
                }
                if (paper.kind == CustomPaperEntity.KIND_IMAGE) {
                    drawImage(
                        image = image,
                        srcOffset = IntOffset.Zero,
                        srcSize = IntSize(image.width, image.height),
                        dstOffset = IntOffset.Zero,
                        dstSize = IntSize(paperWidth.roundToInt(), paperHeight.roundToInt())
                    )
                } else {
                    val tileW = image.width
                    val tileH = image.height
                    val left = (visible.left.coerceAtLeast(0f)).toInt()
                    val top = (visible.top.coerceAtLeast(0f)).toInt()
                    val startX = (left / tileW) * tileW
                    val startY = (top / tileH) * tileH
                    val endX = visible.right.coerceAtMost(paperWidth).roundToInt()
                    val endY = visible.bottom.coerceAtMost(paperHeight).roundToInt()
                    var y = startY
                    while (y < endY) {
                        var x = startX
                        while (x < endX) {
                            drawImage(
                                image = image,
                                srcOffset = IntOffset.Zero,
                                srcSize = IntSize(tileW, tileH),
                                dstOffset = IntOffset(x, y),
                                dstSize = IntSize(tileW, tileH)
                            )
                            x += tileW
                        }
                        y += tileH
                    }
                }
            }

            else -> {
                // 自定义配色稿纸:底色 + 花色
                drawRect(
                    color = androidx.compose.ui.graphics.Color(paper.bgColor.toInt()),
                    topLeft = Offset.Zero,
                    size = Size(paperWidth, paperHeight)
                )
                val lineColor = androidx.compose.ui.graphics.Color(paper.lineColor.toInt())
                val lineStroke = dp(1.1f)
                val gap = dp(paper.gapDp.toFloat()).coerceAtLeast(dp(8f))
                val topLimit = visible.top.coerceAtLeast(0f)
                val bottomLimit = visible.bottom.coerceAtMost(paperHeight)
                val leftLimit = visible.left.coerceAtLeast(0f)
                val rightLimit = visible.right.coerceAtMost(paperWidth)

                when (PaperType.from(paper.baseType)) {
                    PaperType.LINED -> {
                        var y = gap
                        while (y < paperHeight - dp(10f)) {
                            if (y in topLimit..bottomLimit) {
                                drawLine(
                                    color = lineColor,
                                    start = Offset(dp(22f), y),
                                    end = Offset(paperWidth - dp(22f), y),
                                    strokeWidth = lineStroke
                                )
                            }
                            y += gap
                        }
                        drawLine(
                            color = lineColor,
                            start = Offset(dp(66f), 0f),
                            end = Offset(dp(66f), paperHeight),
                            strokeWidth = dp(1.6f)
                        )
                    }

                    PaperType.DOTTED -> {
                        val radius = dp(1.6f)
                        var y = gap
                        while (y < paperHeight - dp(10f)) {
                            if (y in topLimit..bottomLimit) {
                                var x = gap
                                while (x < paperWidth - dp(10f)) {
                                    if (x in leftLimit..rightLimit) {
                                        drawCircle(color = lineColor, radius = radius, center = Offset(x, y))
                                    }
                                    x += gap
                                }
                            }
                            y += gap
                        }
                    }

                    PaperType.GRID -> {
                        var y = gap
                        while (y < paperHeight - dp(4f)) {
                            if (y in topLimit..bottomLimit) {
                                drawLine(
                                    color = lineColor,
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
                                    color = lineColor,
                                    start = Offset(x, 0f),
                                    end = Offset(x, paperHeight),
                                    strokeWidth = lineStroke
                                )
                            }
                            x += gap
                        }
                    }

                    else -> Unit
                }
            }
        }
    }
}
