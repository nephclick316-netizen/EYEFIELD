package com.nephclick.eyefield.utils

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * Trims [inputBytes] to [startTimeSeconds]..[endTimeSeconds] without re-encoding.
 * When [removeAudio] is true the audio track is dropped. Returns null if trimming is unsupported or failed.
 */
expect suspend fun trimVideo(
    inputBytes: ByteArray,
    startTimeSeconds: Float,
    endTimeSeconds: Float,
    removeAudio: Boolean = false
): ByteArray?

/** Writes video bytes to a cache file so the native player can stream it. Returns the absolute path or null. */
expect suspend fun writeTempVideoFile(bytes: ByteArray): String?

/** Duration in seconds of a local video file, or null if unknown. */
expect fun localVideoDurationSeconds(path: String): Float?

/**
 * Lightweight preview player for a local path or remote URL: loops between [clipStartMs] and [clipEndMs], honours [muted],
 * and shows a play/pause tap overlay instead of the full controller.
 */
@Composable
expect fun VideoClipPreview(
    path: String,
    clipStartMs: Long,
    clipEndMs: Long,
    muted: Boolean,
    modifier: Modifier = Modifier
)
