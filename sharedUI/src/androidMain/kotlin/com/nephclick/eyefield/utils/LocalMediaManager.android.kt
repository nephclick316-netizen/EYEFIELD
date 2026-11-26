package com.nephclick.eyefield.utils

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

actual object LocalMediaManager {
    private fun fileFor(mediaUrl: String, extension: String): File {
        val dir = File(getAppCacheDir(), "chat_media").apply { if (!exists()) mkdirs() }
        val safeName = "media_${mediaUrl.hashCode().toUInt()}.${extension.lowercase().trimStart('.')}"
        return File(dir, safeName)
    }

    actual fun getLocalFilePath(mediaUrl: String, extension: String): String? {
        val f = fileFor(mediaUrl, extension)
        return if (f.exists() && f.length() > 0) f.absolutePath else null
    }

    actual fun isDownloaded(mediaUrl: String, extension: String): Boolean =
        getLocalFilePath(mediaUrl, extension) != null

    actual suspend fun downloadToDevice(
        mediaUrl: String,
        extension: String,
        onProgress: (Float) -> Unit
    ): String? = withContext(Dispatchers.IO) {
        try {
            val outFile = fileFor(mediaUrl, extension)
            if (outFile.exists() && outFile.length() > 0) {
                onProgress(1f)
                return@withContext outFile.absolutePath
            }
            val conn = (URL(mediaUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 15000
                readTimeout = 30000
                connect()
            }
            val total = conn.contentLengthLong.coerceAtLeast(1L)
            conn.inputStream.use { input ->
                outFile.outputStream().use { output ->
                    val buf = ByteArray(8192)
                    var downloaded = 0L
                    var read: Int
                    while (input.read(buf).also { read = it } != -1) {
                        output.write(buf, 0, read)
                        downloaded += read
                        onProgress((downloaded.toFloat() / total.toFloat()).coerceIn(0f, 1f))
                    }
                }
            }
            onProgress(1f)
            outFile.absolutePath
        } catch (t: Throwable) {
            android.util.Log.e("LocalMediaManager", "Download failed: ${t.message}")
            null
        }
    }

    actual fun openLocalFile(context: Any?, filePath: String, extension: String) {
        val ctx = context as? Context ?: return
        try {
            val file = File(filePath)
            if (!file.exists()) return
            val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", file)
            val mime = when (extension.lowercase()) {
                "mp4", "mov", "mkv" -> "video/*"
                "pdf" -> "application/pdf"
                "doc", "docx" -> "application/msword"
                "jpg", "jpeg", "png", "webp" -> "image/*"
                else -> "*/*"
            }
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, mime)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                if (ctx !is android.app.Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            ctx.startActivity(Intent.createChooser(intent, "Open with"))
        } catch (t: Throwable) {
            android.util.Log.e("LocalMediaManager", "Open local file failed: ${t.message}")
        }
    }

    actual fun deleteLocalFile(mediaUrl: String, extension: String): Boolean {
        return try {
            val f = fileFor(mediaUrl, extension)
            if (f.exists()) f.delete() else false
        } catch (_: Throwable) {
            false
        }
    }
}
