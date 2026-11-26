package com.nephclick.eyefield.utils

import android.annotation.SuppressLint
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.media.MediaMuxer
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.nephclick.eyefield.ui.components.AppIcons
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.ByteBuffer

private fun editorCacheDir(): File =
    File(getAppCacheDir(), "video_editor").apply { if (!exists()) mkdirs() }

actual suspend fun writeTempVideoFile(bytes: ByteArray): String? = withContext(Dispatchers.IO) {
    try {
        // Keep the cache small: drop editor temp files older than an hour
        editorCacheDir().listFiles()?.filter { System.currentTimeMillis() - it.lastModified() > 3_600_000 }?.forEach { it.delete() }
        val f = File(editorCacheDir(), "src_${System.currentTimeMillis()}.mp4")
        f.writeBytes(bytes)
        f.absolutePath
    } catch (e: Exception) {
        println("writeTempVideoFile failed: ${e.message}")
        null
    }
}

actual fun localVideoDurationSeconds(path: String): Float? {
    val r = MediaMetadataRetriever()
    return try {
        r.setDataSource(path)
        r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()?.let { it / 1000f }
    } catch (_: Exception) {
        null
    } finally {
        try { r.release() } catch (_: Exception) {}
    }
}

/**
 * Lossless trim using MediaExtractor -> MediaMuxer (no re-encode, so it's fast and keeps quality).
 * The cut starts at the nearest key frame at/before [startTimeSeconds].
 */
@SuppressLint("WrongConstant")
actual suspend fun trimVideo(
    inputBytes: ByteArray,
    startTimeSeconds: Float,
    endTimeSeconds: Float,
    removeAudio: Boolean
): ByteArray? = withContext(Dispatchers.IO) {
    val src = File(editorCacheDir(), "trim_in_${System.nanoTime()}.mp4")
    val out = File(editorCacheDir(), "trim_out_${System.nanoTime()}.mp4")
    val extractor = MediaExtractor()
    var muxer: MediaMuxer? = null
    try {
        src.writeBytes(inputBytes)
        extractor.setDataSource(src.absolutePath)
        muxer = MediaMuxer(out.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)

        val trackMap = HashMap<Int, Int>()
        var maxInputSize = 1 shl 20
        for (i in 0 until extractor.trackCount) {
            val fmt = extractor.getTrackFormat(i)
            val mime = fmt.getString(MediaFormat.KEY_MIME) ?: continue
            val isVideo = mime.startsWith("video/")
            val isAudio = mime.startsWith("audio/")
            if (!isVideo && !(isAudio && !removeAudio)) continue
            extractor.selectTrack(i)
            trackMap[i] = muxer.addTrack(fmt)
            if (fmt.containsKey(MediaFormat.KEY_MAX_INPUT_SIZE)) {
                maxInputSize = maxOf(maxInputSize, fmt.getInteger(MediaFormat.KEY_MAX_INPUT_SIZE))
            }
        }
        if (trackMap.isEmpty()) return@withContext null

        // Preserve rotation so portrait videos stay portrait
        try {
            val r = MediaMetadataRetriever()
            r.setDataSource(src.absolutePath)
            r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull()?.let { muxer.setOrientationHint(it) }
            r.release()
        } catch (_: Exception) {}

        val startUs = (startTimeSeconds * 1_000_000L).toLong()
        val endUs = (endTimeSeconds * 1_000_000L).toLong()
        extractor.seekTo(startUs, MediaExtractor.SEEK_TO_PREVIOUS_SYNC)
        val firstSampleUs = extractor.sampleTime.coerceAtLeast(0L)

        muxer.start()
        val buffer = ByteBuffer.allocate(maxInputSize)
        val info = MediaCodec.BufferInfo()
        while (true) {
            info.offset = 0
            info.size = extractor.readSampleData(buffer, 0)
            if (info.size < 0) break
            val t = extractor.sampleTime
            if (t > endUs) break
            val dst = trackMap[extractor.sampleTrackIndex]
            if (dst != null) {
                info.presentationTimeUs = (t - firstSampleUs).coerceAtLeast(0L)
                info.flags = if ((extractor.sampleFlags and MediaExtractor.SAMPLE_FLAG_SYNC) != 0) MediaCodec.BUFFER_FLAG_KEY_FRAME else 0
                muxer.writeSampleData(dst, buffer, info)
            }
            if (!extractor.advance()) break
        }
        muxer.stop()
        out.readBytes()
    } catch (e: Exception) {
        println("trimVideo failed: ${e.message}")
        null
    } finally {
        try { muxer?.release() } catch (_: Exception) {}
        try { extractor.release() } catch (_: Exception) {}
        src.delete()
        out.delete()
    }
}

@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
@Composable
actual fun VideoClipPreview(
    path: String,
    clipStartMs: Long,
    clipEndMs: Long,
    muted: Boolean,
    modifier: Modifier
) {
    val context = LocalContext.current
    var isPlaying by remember { mutableStateOf(true) }
    val player = remember(path) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(if (path.startsWith("/")) Uri.fromFile(File(path)) else Uri.parse(path)))
            repeatMode = Player.REPEAT_MODE_OFF
            prepare()
            playWhenReady = true
        }
    }
    DisposableEffect(player) { onDispose { player.release() } }
    LaunchedEffect(muted) { player.volume = if (muted) 0f else 1f }
    LaunchedEffect(isPlaying) { player.playWhenReady = isPlaying }

    // When the trim handles move, jump to the new start so the user sees the cut immediately
    LaunchedEffect(clipStartMs) { player.seekTo(clipStartMs) }

    // Loop inside the selected range
    LaunchedEffect(player, clipStartMs, clipEndMs) {
        while (isActive) {
            val pos = player.currentPosition
            if (clipEndMs > clipStartMs && (pos >= clipEndMs || pos < clipStartMs - 250)) player.seekTo(clipStartMs)
            if (player.playbackState == Player.STATE_ENDED) { player.seekTo(clipStartMs); player.play() }
            delay(100)
        }
    }

    Box(
        modifier = modifier.clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null
        ) { isPlaying = !isPlaying },
        contentAlignment = Alignment.Center
    ) {
        AndroidView(
            factory = {
                PlayerView(it).apply {
                    this.player = player
                    useController = false
                    resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                    setShutterBackgroundColor(android.graphics.Color.BLACK)
                }
            },
            modifier = Modifier.matchParentSize()
        )
        if (!isPlaying) {
            Box(
                modifier = Modifier.size(64.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.55f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(AppIcons.Play, contentDescription = "Play", tint = Color.White, modifier = Modifier.size(32.dp))
            }
        }
    }
}
