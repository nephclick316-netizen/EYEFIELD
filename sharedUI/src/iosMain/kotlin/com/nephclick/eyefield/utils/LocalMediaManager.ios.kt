package com.nephclick.eyefield.utils

actual object LocalMediaManager {
    actual fun getLocalFilePath(mediaUrl: String, extension: String): String? = null
    actual fun isDownloaded(mediaUrl: String, extension: String): Boolean = false
    actual suspend fun downloadToDevice(mediaUrl: String, extension: String, onProgress: (Float) -> Unit): String? = null
    actual fun openLocalFile(context: Any?, filePath: String, extension: String) {}
    actual fun deleteLocalFile(mediaUrl: String, extension: String): Boolean = false
}
