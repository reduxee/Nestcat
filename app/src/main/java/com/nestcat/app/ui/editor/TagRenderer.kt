package com.nestcat.app.ui.editor

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import com.nestcat.app.util.Fonts

/** 心情 / 天气标签预设 */
data class TagPreset(val emoji: String, val label: String, val bg: Long)

val journalTags = listOf(
    TagPreset("☀️", "晴", 0xFFF9E2B8),
    TagPreset("🌧", "雨", 0xFFC9DCE8),
    TagPreset("⛅", "多云", 0xFFDDE8DD),
    TagPreset("😊", "开心", 0xFFFBD9C4),
    TagPreset("😌", "平静", 0xFFD9EAD9),
    TagPreset("🥺", "难过", 0xFFE8D5F0),
    TagPreset("😴", "犯困", 0xFFE3E0F5),
    TagPreset("✨", "小事", 0xFFFCEFC0),
    TagPreset("🎉", "大事", 0xFFF9C9CE),
    TagPreset("🍜", "好吃的", 0xFFF6DEC9)
)

/** 把标签渲染成胶囊小贴纸 Bitmap,作为图片贴纸加进编辑器(可拖动缩放旋转) */
fun renderTagBitmap(context: Context, preset: TagPreset): Bitmap {
    val density = context.resources.displayMetrics.density
    fun px(v: Float): Float = v * density

    val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF4B3B2A.toInt()
        textSize = px(15f)
        typeface = Fonts.wenKai(context)
    }
    val emojiPaint = Paint(textPaint).apply { textSize = px(17f) }

    val labelWidth = textPaint.measureText(preset.label)
    val emojiWidth = emojiPaint.measureText(preset.emoji)
    val fm = textPaint.fontMetrics
    val textHeight = fm.descent - fm.ascent

    val padH = px(14f)
    val padV = px(8f)
    val gap = px(6f)

    val width = (padH * 2 + emojiWidth + gap + labelWidth).toInt()
    val height = (padV * 2 + textHeight).coerceAtLeast(px(32f)).toInt()

    val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)

    val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = preset.bg.toInt() }
    canvas.drawRoundRect(
        0f, 0f, width.toFloat(), height.toFloat(),
        height / 2f, height / 2f, bgPaint
    )

    val baseY = height / 2f - (fm.ascent + fm.descent) / 2f
    canvas.drawText(preset.emoji, padH, baseY, emojiPaint)
    canvas.drawText(preset.label, padH + emojiWidth + gap, baseY, textPaint)
    return bmp
}
