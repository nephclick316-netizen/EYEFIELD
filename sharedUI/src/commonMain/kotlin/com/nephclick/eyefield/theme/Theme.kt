package com.nephclick.eyefield.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.nephclick.eyefield.utils.GlobalState

private val DarkColorScheme = darkColorScheme(
    primary = PrimaryBlueDark,
    onPrimary = Color(0xFF111614),
    secondary = SecondaryBlueDark,
    onSecondary = Color(0xFF111614),
    background = BackgroundDark,
    onBackground = TextPrimaryDark,
    surface = CardDark,
    onSurface = TextPrimaryDark,
    surfaceVariant = SurfaceVariantDark,
    onSurfaceVariant = TextSecondaryDark,
    outline = OutlineDark,
    outlineVariant = OutlineVariantDark,
    primaryContainer = Color(0xFF2B3834),
    onPrimaryContainer = PrimaryBlueDark
)

private val LightColorScheme = lightColorScheme(
    primary = PrimaryBlueLight,
    onPrimary = Color.White,
    secondary = SecondaryBlueLight,
    onSecondary = Color.White,
    background = BackgroundLight,
    onBackground = TextPrimaryLight,
    surface = CardLight,
    onSurface = TextPrimaryLight,
    surfaceVariant = SurfaceVariantLight,
    onSurfaceVariant = TextSecondaryLight,
    outline = OutlineLight,
    outlineVariant = OutlineVariantLight,
    primaryContainer = PrimaryBlueLight,
    onPrimaryContainer = Color.White
)
data class AccentPalette(
    val id: String,
    val labelEn: String,
    val labelFr: String,
    val lightPrimary: Color,
    val lightSecondary: Color,
    val lightSenderBubble: Color,
    val darkPrimary: Color,
    val darkOnPrimary: Color,
    val darkSecondary: Color,
    val darkSenderBubble: Color,
    val previewColor: Color
)

val AppAccentPalettes = listOf(
    AccentPalette(
        id = "navy",
        labelEn = "Deep Navy",
        labelFr = "Bleu Marine",
        lightPrimary = Color(0xFF1D3557),
        lightSecondary = Color(0xFF457B9D),
        lightSenderBubble = Color(0xFF1D3557),
        darkPrimary = Color(0xFF7CA5D8),
        darkOnPrimary = Color(0xFF0C1524),
        darkSecondary = Color(0xFFA8DADC),
        darkSenderBubble = Color(0xFF1D3557),
        previewColor = Color(0xFF1D3557)
    ),
    AccentPalette(
        id = "forest",
        labelEn = "Forest Sage",
        labelFr = "Sauge Forêt",
        lightPrimary = PrimaryBlueLight,
        lightSecondary = SecondaryBlueLight,
        lightSenderBubble = SenderBubbleLight,
        darkPrimary = PrimaryBlueDark,
        darkOnPrimary = Color(0xFF111614),
        darkSecondary = SecondaryBlueDark,
        darkSenderBubble = SenderBubbleDark,
        previewColor = Color(0xFF123114)
    ),
    AccentPalette(
        id = "ocean",
        labelEn = "Ocean Blue",
        labelFr = "Bleu Océan",
        lightPrimary = Color(0xFF1D4ED8),
        lightSecondary = Color(0xFF0284C7),
        lightSenderBubble = Color(0xFF1E40AF),
        darkPrimary = Color(0xFF60A5FA),
        darkOnPrimary = Color(0xFF0B1120),
        darkSecondary = Color(0xFF38BDF8),
        darkSenderBubble = Color(0xFF1E3A5F),
        previewColor = Color(0xFF1D4ED8)
    ),
    AccentPalette(
        id = "sunset",
        labelEn = "Sunset Coral",
        labelFr = "Corail Soleil",
        lightPrimary = Color(0xFFEA580C),
        lightSecondary = Color(0xFFF97316),
        lightSenderBubble = Color(0xFFC2410C),
        darkPrimary = Color(0xFFFB923C),
        darkOnPrimary = Color(0xFF1A0F08),
        darkSecondary = Color(0xFFFCA5A5),
        darkSenderBubble = Color(0xFF4A2516),
        previewColor = Color(0xFFEA580C)
    ),
    AccentPalette(
        id = "violet",
        labelEn = "Royal Violet",
        labelFr = "Violet Royal",
        lightPrimary = Color(0xFF6D28D9),
        lightSecondary = Color(0xFF8B5CF6),
        lightSenderBubble = Color(0xFF5B21B6),
        darkPrimary = Color(0xFFC4B5FD),
        darkOnPrimary = Color(0xFF161026),
        darkSecondary = Color(0xFFF0ABFC),
        darkSenderBubble = Color(0xFF322352),
        previewColor = Color(0xFF6D28D9)
    ),
    AccentPalette(
        id = "emerald",
        labelEn = "Emerald Mint",
        labelFr = "Menthe Émeraude",
        lightPrimary = Color(0xFF047857),
        lightSecondary = Color(0xFF10B981),
        lightSenderBubble = Color(0xFF065F46),
        darkPrimary = Color(0xFF34D399),
        darkOnPrimary = Color(0xFF062018),
        darkSecondary = Color(0xFF6EE7B7),
        darkSenderBubble = Color(0xFF133A2E),
        previewColor = Color(0xFF047857)
    ),
    AccentPalette(
        id = "rose",
        labelEn = "Velvet Rose",
        labelFr = "Rose Velours",
        lightPrimary = Color(0xFFBE123C),
        lightSecondary = Color(0xFFE11D48),
        lightSenderBubble = Color(0xFF9F1239),
        darkPrimary = Color(0xFFFDA4AF),
        darkOnPrimary = Color(0xFF230A12),
        darkSecondary = Color(0xFFF9A8D4),
        darkSenderBubble = Color(0xFF471828),
        previewColor = Color(0xFFBE123C)
    )
)

fun currentAccentPalette(): AccentPalette {
    val id = GlobalState.accentPaletteId.value
    return AppAccentPalettes.find { it.id == id } ?: AppAccentPalettes.first()
}

@Composable
fun EyeFieldTheme(
    darkTheme: Boolean = GlobalState.isDarkMode.value ?: isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    SystemAppearance(darkTheme)
    val palette = currentAccentPalette()
    val colorScheme = if (darkTheme) {
        DarkColorScheme.copy(
            primary = palette.darkPrimary,
            onPrimary = palette.darkOnPrimary,
            secondary = palette.darkSecondary,
            onSecondary = palette.darkOnPrimary,
            onPrimaryContainer = palette.darkPrimary
        )
    } else {
        LightColorScheme.copy(
            primary = palette.lightPrimary,
            onPrimary = Color.White,
            secondary = palette.lightSecondary,
            onSecondary = Color.White,
            primaryContainer = palette.lightPrimary,
            onPrimaryContainer = Color.White
        )
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = getEyeFieldTypography(),
        content = {
            androidx.compose.runtime.key(GlobalState.currentLanguage.value) {
                content()
            }
        }
    )
}
