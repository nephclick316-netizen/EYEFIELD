package com.nephclick.eyefield.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import eyefield.sharedui.generated.resources.*
import org.jetbrains.compose.resources.stringResource

data class AvatarPreset(
    val id: String,
    val bgStart: Color,
    val bgEnd: Color,
    val accent: Color,
    val skin: Color,
    val hair: Color,
    val glasses: Boolean = false
)

val BuiltInAvatarPresets = listOf(
    AvatarPreset("preset://avatar_1", Color(0xFFD8F3DC), Color(0xFF95D5B2), Color(0xFF1B4332), Color(0xFFE0AC69), Color(0xFF2B2118), glasses = false),
    AvatarPreset("preset://avatar_2", Color(0xFFDBEAFE), Color(0xFF93C5FD), Color(0xFF1E3A8A), Color(0xFF8D5524), Color(0xFF1A1412), glasses = true),
    AvatarPreset("preset://avatar_3", Color(0xFFFCE7F3), Color(0xFFF9A8D4), Color(0xFF831843), Color(0xFFF1C27D), Color(0xFF4A2511), glasses = false),
    AvatarPreset("preset://avatar_4", Color(0xFFFEF3C7), Color(0xFFFCD34D), Color(0xFF78350F), Color(0xFFC68642), Color(0xFF1F1A17), glasses = false),
    AvatarPreset("preset://avatar_5", Color(0xFFEDE9FE), Color(0xFFC4B5FD), Color(0xFF4C1D95), Color(0xFFFFDBAC), Color(0xFF3B2417), glasses = true),
    AvatarPreset("preset://avatar_6", Color(0xFFCFFAFE), Color(0xFF67E8F9), Color(0xFF164E63), Color(0xFF6B3E26), Color(0xFF111111), glasses = false),
    AvatarPreset("preset://avatar_7", Color(0xFFFFEDD5), Color(0xFFFDBA74), Color(0xFF7C2D12), Color(0xFFE0AC69), Color(0xFF5C2E0E), glasses = true),
    AvatarPreset("preset://avatar_8", Color(0xFFE0E7FF), Color(0xFFA5B4FC), Color(0xFF312E81), Color(0xFF8D5524), Color(0xFF231814), glasses = false),
    AvatarPreset("preset://avatar_9", Color(0xFFDCFCE7), Color(0xFF86EFAC), Color(0xFF14532D), Color(0xFFF1C27D), Color(0xFF2E1E12), glasses = false),
    AvatarPreset("preset://avatar_10", Color(0xFFFEE2E2), Color(0xFFFCA5A5), Color(0xFF7F1D1D), Color(0xFFC68642), Color(0xFF181412), glasses = true),
    AvatarPreset("preset://avatar_11", Color(0xFFF3E8FF), Color(0xFFD8B4FE), Color(0xFF581C87), Color(0xFF6B3E26), Color(0xFF1F1B18), glasses = false),
    AvatarPreset("preset://avatar_12", Color(0xFFE2E8F0), Color(0xFF94A3B8), Color(0xFF0F172A), Color(0xFFFFDBAC), Color(0xFF2D231C), glasses = false)
)

fun resolveAvatarPreset(avatarUrl: String?, fallbackSeed: String?): AvatarPreset? {
    if (!avatarUrl.isNullOrBlank()) {
        if (avatarUrl.startsWith("preset://")) {
            return BuiltInAvatarPresets.find { it.id == avatarUrl } ?: BuiltInAvatarPresets.first()
        }
        return null // Real remote photo URL
    }
    // Deterministic built-in illustrated avatar for users with no profile picture
    val hash = (fallbackSeed?.hashCode() ?: 0).let { if (it < 0) -it else it }
    return BuiltInAvatarPresets[hash % BuiltInAvatarPresets.size]
}

@Composable
fun PresetAvatarGraphic(preset: AvatarPreset, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.background(Brush.linearGradient(listOf(preset.bgStart, preset.bgEnd))),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            // Shoulders / torso
            drawOval(
                color = preset.accent,
                topLeft = Offset(w * 0.16f, h * 0.64f),
                size = Size(w * 0.68f, h * 0.52f)
            )
            // Hair back cap
            drawCircle(
                color = preset.hair,
                radius = w * 0.255f,
                center = Offset(w * 0.5f, h * 0.37f)
            )
            // Face / head
            drawCircle(
                color = preset.skin,
                radius = w * 0.21f,
                center = Offset(w * 0.5f, h * 0.42f)
            )
            // Hair top bangs
            drawArc(
                color = preset.hair,
                startAngle = 195f,
                sweepAngle = 150f,
                useCenter = true,
                topLeft = Offset(w * 0.27f, h * 0.18f),
                size = Size(w * 0.46f, h * 0.32f)
            )
            // Eyes
            drawCircle(color = Color(0xFF1A1A1A), radius = w * 0.025f, center = Offset(w * 0.425f, h * 0.42f))
            drawCircle(color = Color(0xFF1A1A1A), radius = w * 0.025f, center = Offset(w * 0.575f, h * 0.42f))
            // Optional glasses
            if (preset.glasses) {
                drawRoundRect(
                    color = preset.accent,
                    topLeft = Offset(w * 0.355f, h * 0.385f),
                    size = Size(w * 0.135f, h * 0.08f),
                    cornerRadius = CornerRadius(4f, 4f),
                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = w * 0.022f)
                )
                drawRoundRect(
                    color = preset.accent,
                    topLeft = Offset(w * 0.51f, h * 0.385f),
                    size = Size(w * 0.135f, h * 0.08f),
                    cornerRadius = CornerRadius(4f, 4f),
                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = w * 0.022f)
                )
            }
            // Smile
            drawArc(
                color = Color(0xFF3E2723),
                startAngle = 20f,
                sweepAngle = 140f,
                useCenter = false,
                topLeft = Offset(w * 0.43f, h * 0.455f),
                size = Size(w * 0.14f, h * 0.08f),
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = w * 0.024f)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AvatarPickerBottomSheet(
    selectedPresetId: String?,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = { BottomSheetDefaults.DragHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            Text(
                text = stringResource(Res.string.choose_avatar),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(16.dp))
            LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxWidth().heightIn(max = 300.dp)
            ) {
                items(BuiltInAvatarPresets) { preset ->
                    val isSel = selectedPresetId == preset.id
                    Surface(
                        shape = CircleShape,
                        border = BorderStroke(
                            if (isSel) 3.dp else 1.dp,
                            if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .aspectRatio(1f)
                            .clip(CircleShape)
                            .clickable {
                                onSelect(preset.id)
                                onDismiss()
                            }
                    ) {
                        PresetAvatarGraphic(preset = preset, modifier = Modifier.fillMaxSize())
                    }
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
