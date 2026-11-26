package com.nephclick.eyefield.utils

/**
 * Hybrid on-device media manager (WhatsApp style):
 * - Large attachments (videos, documents, images) download on-device before opening.
 * - Privacy Mode permanently deletes local downloaded files when messages expire.
 */
expect object LocalMediaManager {
    fun getLocalFilePath(mediaUrl: String, extension: String): String?
    fun isDownloaded(mediaUrl: String, extension: String): Boolean
    suspend fun downloadToDevice(mediaUrl: String, extension: String, onProgress: (Float) -> Unit = {}): String?
    fun openLocalFile(context: Any?, filePath: String, extension: String)
    fun deleteLocalFile(mediaUrl: String, extension: String): Boolean
}
