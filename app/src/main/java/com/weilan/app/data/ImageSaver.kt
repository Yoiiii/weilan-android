package com.weilan.app.data

import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

object ImageSaver {
    private val client = OkHttpClient()

    suspend fun saveToGallery(context: Context, imageUrl: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val req = Request.Builder()
                .url(imageUrl)
                .header("Referer", "https://m.weibo.cn/")
                .header("User-Agent", "Mozilla/5.0 (Linux; Android 15) AppleWebKit/537.36 Chrome/131.0 Mobile Safari/537.36")
                .build()

            val bytes = client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) error("下载失败 (${resp.code})")
                resp.body?.bytes() ?: error("图片内容为空")
            }

            val ext = if (imageUrl.endsWith(".gif", true)) "gif" else "jpg"
            val mime = if (ext == "gif") "image/gif" else "image/jpeg"
            val fileName = "Weilan_${System.currentTimeMillis()}.$ext"

            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, mime)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Weilan")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
            }

            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: error("无法创建相册文件")

            resolver.openOutputStream(uri)?.use { it.write(bytes) } ?: error("写入图片失败")

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            }
            fileName
        }
    }
}
