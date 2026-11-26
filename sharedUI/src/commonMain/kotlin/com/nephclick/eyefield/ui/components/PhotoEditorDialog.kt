package com.nephclick.eyefield.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.nephclick.eyefield.utils.applyImageAdjustments
import com.nephclick.eyefield.utils.byteArrayToImageBitmap
import eyefield.sharedui.generated.resources.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.stringResource

private data class PhotoPreset(
    val name: String,
    val brightness: Float,
    val contrast: Float,
    val saturation: Float
)

private val photoPresets = listOf(
    PhotoPreset("Original", 0f, 1f, 1f),
    PhotoPreset("Auto", 0.05f, 1.15f, 1.2f),
    PhotoPreset("Vivid", 0.04f, 1.18f, 1.45f),
    PhotoPreset("Warm", 0.06f, 1.08f, 1.25f),
    PhotoPreset("Cool", -0.02f, 1.12f, 0.85f),
    PhotoPreset("B&W", 0.02f, 1.25f, 0f),
    PhotoPreset("Fade", 0.08f, 0.85f, 0.75f),
    PhotoPreset("Studio", 0.03f, 1.22f, 1.1f)
)

private data class CropOption(val label: String, val aspect: Float?)

private val cropOptions = listOf(
    CropOption("Free", null),
    CropOption("1:1", 1f),
    CropOption("4:5", 0.8f),
    CropOption("16:9", 16f / 9f)
)

@Composable
fun PhotoEditorDialog(
    imageBytes: ByteArray,
    onDismiss: () -> Unit,
    onConfirm: (ByteArray) -> Unit
) {
    val scope = rememberCoroutineScope()
    val bitmap = remember(imageBytes) { byteArrayToImageBitmap(imageBytes) }

    var selectedTab by remember { mutableStateOf(0) } // 0: Presets, 1: Enhance, 2: Crop
    var selectedPreset by remember { mutableStateOf(photoPresets[0]) }
    var brightness by remember { mutableStateOf(0f) }   // -0.35..0.35
    var contrast by remember { mutableStateOf(1f) }     // 0.6..1.6
    var saturation by remember { mutableStateOf(1f) }   // 0..2.0
    var selectedCrop by remember { mutableStateOf(cropOptions[0]) }
    var isSaving by remember { mutableStateOf(false) }

    val previewColorFilter = remember(brightness, contrast, saturation) {
        val satMatrix = ColorMatrix().apply { setToSaturation(saturation) }
        val translate = (-.5f * contrast + .5f) * 255f + (brightness * 255f)
        val bcMatrix = ColorMatrix(
            floatArrayOf(
                contrast, 0f, 0f, 0f, translate,
                0f, contrast, 0f, 0f, translate,
                0f, 0f, contrast, 0f, translate,
                0f, 0f, 0f, 1f, 0f
            )
        )
        satMatrix.timesAssign(bcMatrix)
        ColorFilter.colorMatrix(satMatrix)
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
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) {
                        Text(stringResource(Res.string.cancel), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(
                        text = stringResource(Res.string.edit_photo),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Button(
                        onClick = {
                            if (isSaving) return@Button
                            isSaving = true
                            scope.launch {
                                val edited = withContext(Dispatchers.Default) {
                                    applyImageAdjustments(
                                        bytes = imageBytes,
                                        brightness = brightness,
                                        contrast = contrast,
                                        saturation = saturation,
                                        cropAspect = selectedCrop.aspect
                                    )
                                }
                                isSaving = false
                                onConfirm(edited)
                            }
                        },
                        shape = RoundedCornerShape(20.dp),
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp)
                    ) {
                        if (isSaving) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text(stringResource(Res.string.apply_edit), fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // Live Preview
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(Color.Black),
                    contentAlignment = Alignment.Center
                ) {
                    if (bitmap != null) {
                        val aspectMod = if (selectedCrop.aspect != null) {
                            Modifier.fillMaxWidth().aspectRatio(selectedCrop.aspect!!, matchHeightConstraintsFirst = false)
                        } else {
                            Modifier.fillMaxSize()
                        }
                        Image(
                            bitmap = bitmap,
                            contentDescription = "Photo preview",
                            modifier = aspectMod.clip(RoundedCornerShape(12.dp)),
                            contentScale = if (selectedCrop.aspect != null) ContentScale.Crop else ContentScale.Fit,
                            colorFilter = previewColorFilter
                        )
                    }
                }

                // Controls Card
                Surface(
                    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Tool Tabs (Presets / Enhance / Crop)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val tabs = listOf(
                                stringResource(Res.string.photo_presets),
                                stringResource(Res.string.photo_enhance),
                                stringResource(Res.string.photo_crop)
                            )
                            tabs.forEachIndexed { idx, label ->
                                val active = selectedTab == idx
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { selectedTab = idx }
                                ) {
                                    Text(
                                        text = label,
                                        modifier = Modifier.padding(vertical = 10.dp),
                                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        when (selectedTab) {
                            0 -> {
                                // Presets
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    photoPresets.forEach { preset ->
                                        val isSel = selectedPreset.name == preset.name
                                        Surface(
                                            shape = RoundedCornerShape(16.dp),
                                            color = if (isSel) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant,
                                            border = BorderStroke(
                                                if (isSel) 1.5.dp else 0.5.dp,
                                                if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                            ),
                                            modifier = Modifier.clickable {
                                                selectedPreset = preset
                                                brightness = preset.brightness
                                                contrast = preset.contrast
                                                saturation = preset.saturation
                                            }
                                        ) {
                                            Text(
                                                text = preset.name,
                                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                                color = if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            }
                            1 -> {
                                // Enhance Sliders
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(stringResource(Res.string.photo_brightness), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text("${(brightness * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface)
                                    }
                                    Slider(value = brightness, onValueChange = { brightness = it }, valueRange = -0.35f..0.35f)

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(stringResource(Res.string.photo_contrast), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text("${(contrast * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface)
                                    }
                                    Slider(value = contrast, onValueChange = { contrast = it }, valueRange = 0.6f..1.6f)

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(stringResource(Res.string.photo_saturation), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text("${(saturation * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface)
                                    }
                                    Slider(value = saturation, onValueChange = { saturation = it }, valueRange = 0f..2f)
                                }
                            }
                            2 -> {
                                // Crop Aspect Ratios
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    cropOptions.forEach { opt ->
                                        val isSel = selectedCrop.label == opt.label
                                        Surface(
                                            shape = RoundedCornerShape(16.dp),
                                            color = if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                            modifier = Modifier
                                                .weight(1f)
                                                .clickable { selectedCrop = opt }
                                        ) {
                                            Text(
                                                text = opt.label,
                                                modifier = Modifier.padding(vertical = 12.dp),
                                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.sp,
                                                color = if (isSel) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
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
}
