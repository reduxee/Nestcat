package com.nestcat.app.ui.editor

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString

/** 贴纸种类 */
@Serializable
enum class StickerKind { EMOJI, TEXT, IMAGE, TAG }

/** 一条笔迹:逻辑坐标系(纸的原始像素,不随缩放变化) */
@Serializable
data class StrokeLayer(
    val id: Long,
    val xs: List<Float>,
    val ys: List<Float>,
    val color: Int,
    val width: Float,
    /** null = 手绘笔迹;"line"/"arrow"/"rect"/"oval" = 图形(xs/ys 是起点终点) */
    val shape: String? = null
)

/** 一个贴纸/文字/照片,中心点定位于 (x, y) */
@Serializable
data class StickerLayer(
    val id: Long,
    val kind: StickerKind,
    /** EMOJI: emoji 字符;IMAGE: 文件路径;TAG: "emoji|标签|背景色long" */
    val data: String,
    val x: Float,
    val y: Float,
    val scale: Float = 1f,
    val rotation: Float = 0f
)

/** 一篇手账的全部图层 */
@Serializable
data class EntryLayers(
    val paperId: String = "lined",
    val paperWidth: Float,
    val paperHeight: Float,
    val strokes: List<StrokeLayer> = emptyList(),
    val stickers: List<StickerLayer> = emptyList(),
    /** 老版本压平图片作为背景(兼容旧数据) */
    val legacyImagePath: String? = null,
    /** 老背景图在纸上的宽度/高度 */
    val legacyImageWidth: Float = 0f,
    val legacyImageHeight: Float = 0f
)

object LayerCodec {
    fun encode(layers: EntryLayers): String = Json.encodeToString(layers)

    fun decode(json: String): EntryLayers? = runCatching {
        Json.decodeFromString<EntryLayers>(json)
    }.getOrNull()

    private val Json = kotlinx.serialization.json.Json {
        ignoreUnknownKeys = true
    }
}
