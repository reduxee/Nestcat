package com.nestcat.app.util

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import com.nestcat.app.data.CustomStickerEntity
import java.io.File
import java.util.UUID

/** 从相册选图保存为表情/稿纸素材 */
object AssetStore {

    /**
     * 把相册图片保存进 stickers/ 目录(保留透明度,长边不超过 512),
     * 返回可直接入库的 CustomStickerEntity。
     */
    fun saveStickerFromUri(context: Context, uri: Uri): CustomStickerEntity? {
        val mime = queryMime(context, uri)
        val bmp = ImageUtils.decodeScaledBitmap(context, uri, maxDim = 512) ?: return null
        val isPng = mime?.contains("png") == true
        val file = File(File(context.filesDir, "stickers").apply { mkdirs() }, "custom_${UUID.randomUUID().toString().take(8)}.${if (isPng) "png" else "jpg"}")
        file.outputStream().use { out ->
            bmp.compress(
                if (isPng) Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG,
                if (isPng) 100 else 88,
                out
            )
        }
        bmp.recycle()
        val now = System.currentTimeMillis()
        return CustomStickerEntity(id = UUID.randomUUID().toString().replace("-", ""), filePath = file.absolutePath, createdAt = now, updatedAt = now)
    }

    /**
     * 把相册图片保存进 papers/ 目录(长边不超过 1440),返回文件。
     * 保留透明度(平铺纹理可能是 PNG)。
     */
    fun savePaperFromUri(context: Context, uri: Uri): File? {
        val mime = queryMime(context, uri)
        val bmp = ImageUtils.decodeScaledBitmap(context, uri, maxDim = 1440) ?: return null
        val isPng = mime?.contains("png") == true
        val file = File(File(context.filesDir, "papers").apply { mkdirs() }, "paper_${UUID.randomUUID().toString().take(8)}.${if (isPng) "png" else "jpg"}")
        file.outputStream().use { out ->
            bmp.compress(
                if (isPng) Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG,
                if (isPng) 100 else 88,
                out
            )
        }
        bmp.recycle()
        return file
    }

    private fun queryMime(context: Context, uri: Uri): String? =
        context.contentResolver.getType(uri)
}
