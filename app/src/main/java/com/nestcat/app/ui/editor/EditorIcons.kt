package com.nestcat.app.ui.editor

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * 选中贴纸操作条的一套图标:统一的"圆头线条"手绘风
 * (2px 圆头圆角描边,和参考的可爱菜单图标同一风格)。
 * 使用时用 Icon(..., tint = ...) 上色。
 */
private inline fun lineIcon(
    name: String,
    crossinline block: PathBuilder.() -> Unit
): ImageVector = ImageVector.Builder(
    name = name,
    defaultWidth = 24.dp,
    defaultHeight = 24.dp,
    viewportWidth = 24f,
    viewportHeight = 24f
).path(
    fill = null,
    stroke = SolidColor(Color.Black),
    strokeLineWidth = 2f,
    strokeLineCap = StrokeCap.Round,
    strokeLineJoin = StrokeJoin.Round
) { block() }.build()

/** 完成:圆头对勾 */
val IconDone: ImageVector by lazy {
    lineIcon("IconDone") {
        moveTo(4.5f, 12.5f)
        lineTo(9.5f, 17.5f)
        lineTo(19.5f, 6.5f)
    }
}

/** 复制:前后两张圆角小卡片 */
val IconCopy: ImageVector by lazy {
    lineIcon("IconCopy") {
        // 后面的卡片(只露左上角)
        moveTo(4f, 16f)
        curveTo(2.9f, 16f, 2f, 15.1f, 2f, 14f)
        lineTo(2f, 4f)
        curveTo(2f, 2.9f, 2.9f, 2f, 4f, 2f)
        lineTo(14f, 2f)
        curveTo(15.1f, 2f, 16f, 2.9f, 16f, 4f)
        lineTo(16f, 6f)
        // 前面的卡片
        moveTo(9f, 8.5f)
        lineTo(16.5f, 8.5f)
        arcTo(2f, 2f, 0f, false, true, 18.5f, 10.5f)
        lineTo(18.5f, 16f)
        arcTo(2f, 2f, 0f, false, true, 16.5f, 18f)
        lineTo(9f, 18f)
        arcTo(2f, 2f, 0f, false, true, 7f, 16f)
        lineTo(7f, 10.5f)
        arcTo(2f, 2f, 0f, false, true, 9f, 8.5f)
        close()
    }
}

/** 旋转:转一圈的小箭头 */
val IconRotate: ImageVector by lazy {
    lineIcon("IconRotate") {
        // 大圆弧(绕一大圈到顶部)
        moveTo(20.5f, 12f)
        arcTo(8.5f, 8.5f, 0f, true, true, 12f, 3.5f)
        // 顺势甩出的小尾巴
        curveTo(14.4f, 3.5f, 16.8f, 4.5f, 18.5f, 6.2f)
        lineTo(20.5f, 8f)
        // 箭头
        moveTo(20.5f, 3f)
        lineTo(20.5f, 8f)
        lineTo(15.5f, 8f)
    }
}

/** 放大:放大镜 + 加号 */
val IconZoomIn: ImageVector by lazy {
    lineIcon("IconZoomIn") {
        circleLens(this)
        moveTo(16f, 16f)
        lineTo(21f, 21f)
        moveTo(11f, 8f)
        lineTo(11f, 14f)
        moveTo(8f, 11f)
        lineTo(14f, 11f)
    }
}

/** 缩小:放大镜 + 减号 */
val IconZoomOut: ImageVector by lazy {
    lineIcon("IconZoomOut") {
        circleLens(this)
        moveTo(16f, 16f)
        lineTo(21f, 21f)
        moveTo(8f, 11f)
        lineTo(14f, 11f)
    }
}

/** 删除:小垃圾桶(带两条竖纹) */
val IconTrash: ImageVector by lazy {
    lineIcon("IconTrash") {
        // 桶沿
        moveTo(3f, 6f)
        lineTo(21f, 6f)
        // 桶身
        moveTo(19f, 6f)
        lineTo(19f, 19f)
        arcTo(2f, 2f, 0f, false, true, 17f, 21f)
        lineTo(7f, 21f)
        arcTo(2f, 2f, 0f, false, true, 5f, 19f)
        lineTo(5f, 6f)
        // 桶盖提手
        moveTo(8f, 6f)
        lineTo(8f, 4f)
        arcTo(2f, 2f, 0f, false, true, 10f, 2f)
        lineTo(14f, 2f)
        arcTo(2f, 2f, 0f, false, true, 16f, 4f)
        lineTo(16f, 6f)
        // 桶身竖纹
        moveTo(10f, 10.5f)
        lineTo(10f, 16.5f)
        moveTo(14f, 10.5f)
        lineTo(14f, 16.5f)
    }
}

private fun circleLens(builder: PathBuilder) {
    // 圆心(11,11) 半径 7 的四段圆弧
    builder.moveTo(18f, 11f)
    builder.arcTo(7f, 7f, 0f, false, true, 11f, 18f)
    builder.arcTo(7f, 7f, 0f, false, true, 4f, 11f)
    builder.arcTo(7f, 7f, 0f, false, true, 11f, 4f)
    builder.arcTo(7f, 7f, 0f, false, true, 18f, 11f)
    builder.close()
}
