package com.nephclick.eyefield.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil3.compose.AsyncImage
import eyefield.sharedui.generated.resources.Res
import eyefield.sharedui.generated.resources.*
import org.jetbrains.compose.resources.stringResource
import com.nephclick.eyefield.utils.applyImageAdjustments
import com.nephclick.eyefield.utils.trimVideo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class StudioPhotoPreset(
    val id: String,
    val label: String,
    val badgeColor: Color
)

val EyeFieldPhotoPresets = listOf(
    StudioPhotoPreset("original", "Original", Color(0xFF6B7280)),
    StudioPhotoPreset("skin_smooth", "Skin Smooth", Color(0xFFF4A261)),
    StudioPhotoPreset("rose_pink", "Rosé Pink", Color(0xFFEC4899)),
    StudioPhotoPreset("golden_hour", "Golden", Color(0xFFF59E0B)),
    StudioPhotoPreset("bw_noir", "B&W Noir", Color(0xFF1F2937)),
    StudioPhotoPreset("cinematic", "Cinematic", Color(0xFF0EA5E9)),
    StudioPhotoPreset("vivid", "Vivid Pop", Color(0xFF10B981)),
    StudioPhotoPreset("vintage", "Vintage", Color(0xFF92400E)),
    StudioPhotoPreset("cool_ice", "Cool Ice", Color(0xFF3B82F6))
)

/**
 * Reusable Pro Photo Editor for Echoes, Pulse, and Cascadea Products.
 * - Full mode (basicMode = false): Snapchat/TikTok filter presets, Brightness, Contrast,
 *   Saturation, Warmth, Hue, Skin Smooth, Vignette, Crop, Auto-Enhance & Reset.
 * - Basic mode (basicMode = true): Crop + Lighting (Brightness, Contrast, Auto-Enhance) for products.
 */
@Composable
fun ProPhotoEditorDialog(
    imageBytes: ByteArray,
    basicMode: Boolean = false,
    onDismiss: () -> Unit,
    onApply: (ByteArray) -> Unit
) {
    val scope = rememberCoroutineScope()
    var activeTab by remember { mutableStateOf(if (basicMode) 1 else 0) } // 0: Filters, 1: Adjust, 2: Crop
    var selectedPreset by remember { mutableStateOf("original") }
    var brightness by remember { mutableStateOf(0f) }       // -0.4f..0.4f
    var contrast by remember { mutableStateOf(1f) }         // 0.6f..1.6f
    var saturation by remember { mutableStateOf(1f) }       // 0f..2f
    var warmth by remember { mutableStateOf(0f) }           // -1f..1f
    var hue by remember { mutableStateOf(0f) }              // -90f..90f
    var skinSmooth by remember { mutableStateOf(0f) }       // 0f..1f
    var vignette by remember { mutableStateOf(0f) }         // 0f..1f
    var cropAspect by remember { mutableStateOf<Float?>(null) }
    var isProcessing by remember { mutableStateOf(false) }

    // Live Compose ColorMatrix preview matching applyImageAdjustments
    val previewColorFilter = remember(selectedPreset, brightness, contrast, saturation, warmth) {
        val m = ColorMatrix()
        when (selectedPreset) {
            "bw_noir" -> m.setToSaturation(0f)
            "vivid" -> m.setToSaturation(1.4f)
            "rose_pink" -> m.timesAssign(ColorMatrix(floatArrayOf(
                1.12f, 0.06f, 0f, 0f, 14f,
                0f, 0.96f, 0.04f, 0f, 4f,
                0.08f, 0.02f, 1.06f, 0f, 12f,
                0f, 0f, 0f, 1f, 0f
            )))
            "skin_smooth" -> m.timesAssign(ColorMatrix(floatArrayOf(
                1.05f, 0.02f, 0f, 0f, 10f,
                0f, 1.03f, 0f, 0f, 8f,
                0f, 0f, 1.01f, 0f, 6f,
                0f, 0f, 0f, 1f, 0f
            )))
            "golden_hour" -> m.timesAssign(ColorMatrix(floatArrayOf(
                1.16f, 0.04f, 0f, 0f, 12f,
                0f, 1.04f, 0f, 0f, 4f,
                0f, 0f, 0.84f, 0f, -8f,
                0f, 0f, 0f, 1f, 0f
            )))
            "cinematic" -> m.timesAssign(ColorMatrix(floatArrayOf(
                1.08f, 0f, -0.04f, 0f, 4f,
                0f, 1.02f, 0.02f, 0f, 0f,
                -0.02f, 0.06f, 1.12f, 0f, 6f,
                0f, 0f, 0f, 1f, 0f
            )))
            "vintage" -> m.timesAssign(ColorMatrix(floatArrayOf(
                0.95f, 0.14f, 0.05f, 0f, 16f,
                0.04f, 0.92f, 0.04f, 0f, 12f,
                0.02f, 0.06f, 0.78f, 0f, 14f,
                0f, 0f, 0f, 1f, 0f
            )))
            "cool_ice" -> m.timesAssign(ColorMatrix(floatArrayOf(
                0.90f, 0f, 0.04f, 0f, -4f,
                0f, 1.02f, 0.04f, 0f, 4f,
                0.04f, 0.06f, 1.16f, 0f, 12f,
                0f, 0f, 0f, 1f, 0f
            )))
        }
        val satM = ColorMatrix().apply { setToSaturation(saturation) }
        m.timesAssign(satM)
        if (warmth != 0f) {
            m.timesAssign(ColorMatrix(floatArrayOf(
                1f + warmth * 0.18f, 0f, 0f, 0f, warmth * 14f,
                0f, 1f + warmth * 0.04f, 0f, 0f, 0f,
                0f, 0f, 1f - warmth * 0.18f, 0f, -warmth * 14f,
                0f, 0f, 0f, 1f, 0f
            )))
        }
        val t = (-.5f * contrast + .5f) * 255f + (brightness * 255f)
        m.timesAssign(ColorMatrix(floatArrayOf(
            contrast, 0f, 0f, 0f, t,
            0f, contrast, 0f, 0f, t,
            0f, 0f, contrast, 0f, t,
            0f, 0f, 0f, 1f, 0f
        )))
        ColorFilter.colorMatrix(m)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(
                        text = if (basicMode) "Edit Product Photo" else "Photo Studio",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Button(
                        onClick = {
                            if (!isProcessing) {
                                isProcessing = true
                                scope.launch {
                                    val edited = withContext(Dispatchers.Default) {
                                        applyImageAdjustments(
                                            bytes = imageBytes,
                                            brightness = brightness,
                                            contrast = contrast,
                                            saturation = saturation,
                                            cropAspect = cropAspect,
                                            warmth = warmth,
                                            hue = hue,
                                            vignette = vignette,
                                            skinSmooth = skinSmooth,
                                            presetId = selectedPreset
                                        )
                                    }
                                    isProcessing = false
                                    onApply(edited)
                                }
                            }
                        },
                        enabled = !isProcessing,
                        shape = RoundedCornerShape(20.dp),
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 6.dp)
                    ) {
                        if (isProcessing) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Color.White)
                        } else {
                            Text("Apply", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // Live Preview
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = 16.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color.Black),
                    contentAlignment = Alignment.Center
                ) {
                    val aspectMod = if (cropAspect != null) {
                        Modifier.fillMaxWidth().aspectRatio(cropAspect!!)
                    } else {
                        Modifier.fillMaxSize()
                    }
                    Box(modifier = aspectMod.clip(RoundedCornerShape(14.dp))) {
                        AsyncImage(
                            model = imageBytes,
                            contentDescription = "Preview",
                            contentScale = ContentScale.Crop,
                            colorFilter = previewColorFilter,
                            modifier = Modifier.fillMaxSize()
                        )
                        if (vignette > 0.05f) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.radialGradient(
                                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = (vignette * 0.72f).coerceIn(0f, 0.8f)))
                                        )
                                    )
                            )
                        }
                    }

                    // Quick Auto-Enhance & Reset floating pills
                    Row(
                        modifier = Modifier.align(Alignment.TopEnd).padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = Color.Black.copy(alpha = 0.6f),
                            modifier = Modifier.clickable {
                                brightness = 0.06f
                                contrast = 1.14f
                                saturation = 1.15f
                                warmth = 0.08f
                                if (!basicMode) skinSmooth = 0.25f
                            }
                        ) {
                            Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(AppIcons.Sparkles, contentDescription = null, tint = Color.White, modifier = Modifier.size(12.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Auto", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = Color.Black.copy(alpha = 0.6f),
                            modifier = Modifier.clickable {
                                selectedPreset = "original"
                                brightness = 0f; contrast = 1f; saturation = 1f
                                warmth = 0f; hue = 0f; skinSmooth = 0f; vignette = 0f; cropAspect = null
                            }
                        ) {
                            Text("Reset", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Mode Tabs
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val editorTabs = if (basicMode) listOf(1 to "Lighting", 2 to "Crop") else listOf(0 to "Filters", 1 to "Adjust", 2 to "Crop")
                    editorTabs.forEach { (tabId, label) ->
                        val isSel = activeTab == tabId
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.weight(1f).clickable { activeTab = tabId }
                        ) {
                            Text(
                                text = label,
                                color = if (isSel) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                modifier = Modifier.padding(vertical = 10.dp).wrapContentWidth(Alignment.CenterHorizontally)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Controls Area
                Box(modifier = Modifier.fillMaxWidth().height(215.dp).padding(horizontal = 16.dp)) {
                    when (activeTab) {
                        0 -> {
                            // Snapchat / TikTok Style Filter Presets
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(vertical = 12.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                EyeFieldPhotoPresets.forEach { preset ->
                                    val sel = selectedPreset == preset.id
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = if (sel) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(if (sel) 2.dp else 1.dp, if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                                        modifier = Modifier.width(86.dp).clickable { selectedPreset = preset.id }
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(8.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(56.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(preset.badgeColor.copy(alpha = 0.25f)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                AsyncImage(
                                                    model = imageBytes,
                                                    contentDescription = preset.label,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                                Box(modifier = Modifier.fillMaxSize().background(preset.badgeColor.copy(alpha = if (preset.id == "original") 0f else 0.22f)))
                                            }
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Text(
                                                text = preset.label,
                                                fontSize = 11.sp,
                                                fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                                                color = if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        1 -> {
                            Column(
                                modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                EditorSliderRow("Brightness", brightness, -0.4f..0.4f) { brightness = it }
                                EditorSliderRow("Contrast", contrast, 0.5f..1.7f) { contrast = it }
                                if (!basicMode) {
                                    EditorSliderRow("Saturation", saturation, 0f..2f) { saturation = it }
                                    EditorSliderRow("Warmth", warmth, -1f..1f) { warmth = it }
                                    EditorSliderRow("Hue", hue, -90f..90f) { hue = it }
                                    EditorSliderRow("Skin Smooth", skinSmooth, 0f..1f) { skinSmooth = it }
                                    EditorSliderRow("Vignette", vignette, 0f..1f) { vignette = it }
                                }
                            }
                        }
                        2 -> {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(top = 24.dp),
                                horizontalArrangement = Arrangement.SpaceEvenly
                            ) {
                                listOf(
                                    null to "Free",
                                    1f to "1:1",
                                    4f / 5f to "4:5",
                                    4f / 3f to "4:3",
                                    16f / 9f to "16:9"
                                ).forEach { (aspect, label) ->
                                    val sel = cropAspect == aspect
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                        modifier = Modifier.clickable { cropAspect = aspect }
                                    ) {
                                        Text(
                                            text = label,
                                            color = if (sel) Color.White else MaterialTheme.colorScheme.onSurface,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EditorSliderRow(label: String, value: Float, range: ClosedFloatingPointRange<Float>, onChange: (Float) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.width(86.dp)
        )
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = range,
            modifier = Modifier.weight(1f)
        )
    }
}

/**
 * Video Studio shown before posting a video to Echoes or Pulse.
 * - Real playback preview (loops inside the selected range, tap to pause/play)
 * - Trim with a range slider sized to the actual clip duration
 * - Mute removes the audio track from the uploaded file
 * Trim + mute are applied losslessly on-device (no re-encode) before upload.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProVideoEditorDialog(
    videoBytes: ByteArray,
    maxDurationSeconds: Float = 60f,
    onDismiss: () -> Unit,
    onApply: (ByteArray) -> Unit
) {
    val scope = rememberCoroutineScope()
    var previewPath by remember { mutableStateOf<String?>(null) }
    var previewFailed by remember { mutableStateOf(false) }
    var durationSec by remember { mutableStateOf(maxDurationSeconds) }
    var range by remember { mutableStateOf(0f..maxDurationSeconds) }
    var isMuted by remember { mutableStateOf(false) }
    var isProcessing by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }
    val editFailedStr = stringResource(Res.string.video_edit_failed)

    LaunchedEffect(videoBytes) {
        val path = com.nephclick.eyefield.utils.writeTempVideoFile(videoBytes)
        if (path == null) {
            previewFailed = true
        } else {
            val d = com.nephclick.eyefield.utils.localVideoDurationSeconds(path)
            if (d != null && d > 0.5f) {
                durationSec = d
                range = 0f..minOf(d, maxDurationSeconds)
            }
            previewPath = path
        }
    }

    fun fmt(sec: Float): String {
        val total = sec.toInt()
        val m = total / 60
        val s = total % 60
        return "$m:${if (s < 10) "0" else ""}$s"
    }

    val clipLen = range.endInclusive - range.start
    val tooLong = clipLen > maxDurationSeconds + 0.5f

    Dialog(
        onDismissRequest = { if (!isProcessing) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = Color.Black
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss, enabled = !isProcessing) {
                        Text(stringResource(Res.string.cancel), color = Color.White.copy(alpha = 0.8f))
                    }
                    Text(
                        text = stringResource(Res.string.video_studio),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                    Button(
                        onClick = {
                            if (isProcessing || tooLong) return@Button
                            isProcessing = true
                            errorText = null
                            scope.launch {
                                val needsTrim = range.start > 0.2f || range.endInclusive < durationSec - 0.2f
                                val result = if (needsTrim || isMuted) {
                                    try {
                                        trimVideo(videoBytes, range.start, range.endInclusive, removeAudio = isMuted)
                                    } catch (_: Exception) { null }
                                } else videoBytes
                                isProcessing = false
                                if (result != null) {
                                    onApply(result)
                                } else {
                                    errorText = editFailedStr
                                }
                            }
                        },
                        enabled = !isProcessing && !tooLong && (previewPath != null || previewFailed),
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        if (isProcessing) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Color.White)
                        } else {
                            Text(stringResource(Res.string.use_video), fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Preview stage — real playback
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color(0xFF111111)),
                    contentAlignment = Alignment.Center
                ) {
                    val path = previewPath
                    when {
                        path != null -> com.nephclick.eyefield.utils.VideoClipPreview(
                            path = path,
                            clipStartMs = (range.start * 1000).toLong(),
                            clipEndMs = (range.endInclusive * 1000).toLong(),
                            muted = isMuted,
                            modifier = Modifier.fillMaxSize()
                        )
                        previewFailed -> Text(
                            stringResource(Res.string.video_preview_unavailable),
                            color = Color.White.copy(alpha = 0.7f),
                            fontSize = 13.sp
                        )
                        else -> CircularProgressIndicator(color = Color.White)
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Trim
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(stringResource(Res.string.trim), fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color.White)
                    Text(
                        "${fmt(range.start)} – ${fmt(range.endInclusive)}  •  ${fmt(clipLen)}",
                        fontSize = 12.sp,
                        color = if (tooLong) Color(0xFFFF8A80) else Color.White.copy(alpha = 0.75f)
                    )
                }
                RangeSlider(
                    value = range,
                    onValueChange = { r ->
                        // keep at least 1 second selected
                        range = if (r.endInclusive - r.start < 1f) range else r
                    },
                    valueRange = 0f..durationSec.coerceAtLeast(1f),
                    enabled = previewPath != null && !isProcessing,
                    modifier = Modifier.fillMaxWidth()
                )
                if (tooLong) {
                    Text(
                        stringResource(Res.string.video_too_long, maxDurationSeconds.toInt()),
                        color = Color(0xFFFF8A80),
                        fontSize = 12.sp
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${(videoBytes.size / (1024 * 1024.0)).let { ((it * 10).toInt() / 10.0) }} MB original",
                        color = Color.White.copy(alpha = 0.6f),
                        fontSize = 11.sp
                    )
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isMuted) Color(0xFFEF4444).copy(alpha = 0.22f) else Color.White.copy(alpha = 0.12f),
                        modifier = Modifier.clickable(enabled = !isProcessing) { isMuted = !isMuted }
                    ) {
                        Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (isMuted) AppIcons.SpeakerOff else AppIcons.SpeakerOn,
                                contentDescription = null,
                                tint = if (isMuted) Color(0xFFFF8A80) else Color.White,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isMuted) stringResource(Res.string.sound_removed) else stringResource(Res.string.original_sound),
                                color = if (isMuted) Color(0xFFFF8A80) else Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                errorText?.let { msg ->
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(msg, color = Color(0xFFFF8A80), fontSize = 12.sp, modifier = Modifier.weight(1f))
                        TextButton(onClick = { onApply(videoBytes) }) { Text(stringResource(Res.string.use_original)) }
                    }
                }
            }
        }
    }
}
