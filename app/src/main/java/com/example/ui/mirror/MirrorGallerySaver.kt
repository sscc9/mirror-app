package com.example.ui.mirror

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.os.Environment
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

suspend fun saveBitmapToGallery(
    context: Context,
    bitmap: Bitmap
): Pair<Boolean, String> = withContext(Dispatchers.IO) {
    val resolver = context.contentResolver
    val contentValues = ContentValues().apply {
        put(MediaStore.MediaColumns.DISPLAY_NAME, "Mirror_${System.currentTimeMillis()}.jpg")
        put(MediaStore.MediaColumns.MIME_TYPE, "image/jpeg")
        put(MediaStore.MediaColumns.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Mirror")
        put(MediaStore.MediaColumns.IS_PENDING, 1)
    }

    val imageUri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)
        ?: return@withContext false to "无法向媒体库插入新记录"

    try {
        val written = resolver.openOutputStream(imageUri)?.use { outStream ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 95, outStream)
        } ?: false

        if (!written) {
            resolver.delete(imageUri, null, null)
            return@withContext false to "无法写入图像流"
        }

        val publishValues = ContentValues().apply {
            put(MediaStore.MediaColumns.IS_PENDING, 0)
        }
        resolver.update(imageUri, publishValues, null, null)
        true to "照片已成功保存至手机相册!"
    } catch (e: Exception) {
        runCatching { resolver.delete(imageUri, null, null) }
        false to "保存失败: ${e.localizedMessage}"
    }
}
