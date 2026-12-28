package com.nestcat.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/** 自定义表情:从相册选图收进表情库,跨设备同步 */
@Entity(tableName = "custom_stickers")
data class CustomStickerEntity(
    @PrimaryKey val id: String,
    /** 可选备注名 */
    val name: String = "",
    /** app 私有目录里的图片文件 */
    val filePath: String,
    val createdAt: Long,
    val updatedAt: Long = createdAt
)

/** 自定义稿纸:图片背景稿纸(整页/平铺)或自定义配色稿纸 */
@Entity(tableName = "custom_papers")
data class CustomPaperEntity(
    /** 稿纸 id,写进 layersJson,形如 "c:<uuid>" */
    @PrimaryKey val id: String,
    val label: String,
    /** IMAGE = 整页图;TILED = 平铺纹理;STYLE = 自定义配色的横线/点阵/方格/空白 */
    val kind: String,
    /** IMAGE/TILED:背景图文件路径 */
    val imagePath: String? = null,
    /** STYLE:基础花色 lined/dotted/grid/blank */
    val baseType: String? = null,
    /** STYLE:底色 / 线色(ARGB) */
    val bgColor: Long = 0xFFFFF8EC,
    val lineColor: Long = 0xFFE7DBC2,
    /** STYLE:线/点/格间距(dp) */
    val gapDp: Int = 44,
    val createdAt: Long,
    val updatedAt: Long = createdAt
) {
    companion object {
        const val KIND_IMAGE = "IMAGE"
        const val KIND_TILED = "TILED"
        const val KIND_STYLE = "STYLE"
    }
}

/** 同步墓碑:记录删除过的 syncId,防止删掉的内容又被另一台设备同步回来 */
@Entity(tableName = "sync_tombstones")
data class SyncTombstoneEntity(
    @PrimaryKey val syncId: String,
    /** ENTRY / STICKER / PAPER */
    val kind: String,
    val deletedAt: Long
) {
    companion object {
        const val KIND_ENTRY = "ENTRY"
        const val KIND_STICKER = "STICKER"
        const val KIND_PAPER = "PAPER"
    }
}
