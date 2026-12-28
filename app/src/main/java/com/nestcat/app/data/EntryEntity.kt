package com.nestcat.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/** 一篇手账:一天可以写多篇 */
@Entity(tableName = "entries")
data class EntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** 跨设备同步用的稳定唯一标识(老数据启动时回填) */
    val syncId: String = "",
    /** 归属日期,格式 yyyy-MM-dd */
    val dateKey: String,
    /** 自定义标题,null = 用日期当标题 */
    val title: String? = null,
    /** 旧版压平图片路径(新数据为 null,图层存 layersJson) */
    val imagePath: String? = null,
    /** 图层 JSON(笔迹/贴纸/文字/稿纸信息) */
    val layersJson: String? = null,
    /** 列表用的小缩略图路径 */
    val previewPath: String? = null,
    val createdAt: Long,
    val updatedAt: Long
)
