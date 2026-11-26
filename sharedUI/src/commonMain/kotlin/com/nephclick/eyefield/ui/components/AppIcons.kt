package com.nephclick.eyefield.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Clean geometric vector icon set (Lucide / Iconify style) replacing all emoji icons across EyeField.
 */
object AppIcons {

    /**
     * Apple SF Symbols-style "lock.shield.fill": a solid rounded shield with the lock knocked out
     * (even-odd fill), so it reads clearly at 12–16dp in privacy badges and call screens.
     */
    val ShieldLock: ImageVector by lazy {
        ImageVector.Builder("ShieldLock", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Black),
                pathFillType = PathFillType.EvenOdd
            ) {
                // Shield
                moveTo(12f, 2.1f)
                curveTo(14.6f, 3.4f, 17.2f, 4.2f, 19.6f, 4.5f)
                curveTo(20.1f, 4.56f, 20.4f, 4.95f, 20.4f, 5.45f)
                verticalLineTo(11.2f)
                curveTo(20.4f, 16.1f, 16.9f, 19.9f, 12.4f, 21.7f)
                curveTo(12.15f, 21.8f, 11.85f, 21.8f, 11.6f, 21.7f)
                curveTo(7.1f, 19.9f, 3.6f, 16.1f, 3.6f, 11.2f)
                verticalLineTo(5.45f)
                curveTo(3.6f, 4.95f, 3.9f, 4.56f, 4.4f, 4.5f)
                curveTo(6.8f, 4.2f, 9.4f, 3.4f, 12f, 2.1f)
                close()
                // Lock body (cut out)
                moveTo(9.5f, 10.6f)
                horizontalLineTo(14.5f)
                quadTo(15.4f, 10.6f, 15.4f, 11.5f)
                verticalLineTo(14.9f)
                quadTo(15.4f, 15.8f, 14.5f, 15.8f)
                horizontalLineTo(9.5f)
                quadTo(8.6f, 15.8f, 8.6f, 14.9f)
                verticalLineTo(11.5f)
                quadTo(8.6f, 10.6f, 9.5f, 10.6f)
                close()
                // Shackle (cut out)
                moveTo(9.6f, 10.6f)
                verticalLineTo(9f)
                curveTo(9.6f, 7.67f, 10.67f, 6.6f, 12f, 6.6f)
                curveTo(13.33f, 6.6f, 14.4f, 7.67f, 14.4f, 9f)
                verticalLineTo(10.6f)
                horizontalLineTo(13.2f)
                verticalLineTo(9f)
                curveTo(13.2f, 8.34f, 12.66f, 7.8f, 12f, 7.8f)
                curveTo(11.34f, 7.8f, 10.8f, 8.34f, 10.8f, 9f)
                verticalLineTo(10.6f)
                close()
            }
        }.build()
    }

    val SingleCheck: ImageVector by lazy {
        ImageVector.Builder("SingleCheck", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(5f, 13f)
                lineTo(9.5f, 17.5f)
                lineTo(19f, 7.5f)
            }
        }.build()
    }

    val DoubleCheck: ImageVector by lazy {
        ImageVector.Builder("DoubleCheck", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(2f, 13f)
                lineTo(6.5f, 17.5f)
                lineTo(15.5f, 7.5f)
            }
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(8.5f, 13.5f)
                lineTo(12f, 17.5f)
                lineTo(22f, 7.5f)
            }
        }.build()
    }

    val Lock: ImageVector by lazy {
        ImageVector.Builder("Lock", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(5f, 11f)
                horizontalLineTo(19f)
                verticalLineTo(20f)
                horizontalLineTo(5f)
                close()
                moveTo(8f, 11f)
                verticalLineTo(7f)
                curveTo(8f, 4.8f, 9.8f, 3f, 12f, 3f)
                curveTo(14.2f, 3f, 16f, 4.8f, 16f, 7f)
                verticalLineTo(11f)
            }
        }.build()
    }

    val Camera: ImageVector by lazy {
        ImageVector.Builder("Camera", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4f, 7f)
                horizontalLineTo(7f)
                lineTo(9f, 4f)
                horizontalLineTo(15f)
                lineTo(17f, 7f)
                horizontalLineTo(20f)
                verticalLineTo(19f)
                horizontalLineTo(4f)
                close()
            }
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 9.5f)
                arcTo(3.5f, 3.5f, 0f, true, true, 11.99f, 9.5f)
                close()
            }
        }.build()
    }

    val Search: ImageVector by lazy {
        ImageVector.Builder("Search", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(11f, 4f)
                arcTo(7f, 7f, 0f, true, true, 10.99f, 4f)
                close()
                moveTo(20f, 20f)
                lineTo(16.2f, 16.2f)
            }
        }.build()
    }

    val Timer: ImageVector by lazy {
        ImageVector.Builder("Timer", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(10f, 2f)
                horizontalLineTo(14f)
                moveTo(12f, 14f)
                lineTo(15f, 11f)
                moveTo(12f, 6f)
                arcTo(8f, 8f, 0f, true, true, 11.99f, 6f)
                close()
            }
        }.build()
    }

    val Document: ImageVector by lazy {
        ImageVector.Builder("Document", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(6f, 2f)
                horizontalLineTo(14f)
                lineTo(19f, 7f)
                verticalLineTo(22f)
                horizontalLineTo(6f)
                close()
                moveTo(14f, 2f)
                verticalLineTo(7f)
                horizontalLineTo(19f)
                moveTo(9f, 13f)
                horizontalLineTo(16f)
                moveTo(9f, 17f)
                horizontalLineTo(16f)
            }
        }.build()
    }

    val BookOpen: ImageVector by lazy {
        ImageVector.Builder("BookOpen", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(2f, 4f)
                horizontalLineTo(8f)
                curveTo(10.2f, 4f, 12f, 5.8f, 12f, 8f)
                verticalLineTo(20f)
                curveTo(12f, 18.3f, 10.7f, 17f, 9f, 17f)
                horizontalLineTo(2f)
                close()
                moveTo(22f, 4f)
                horizontalLineTo(16f)
                curveTo(13.8f, 4f, 12f, 5.8f, 12f, 8f)
                verticalLineTo(20f)
                curveTo(12f, 18.3f, 13.3f, 17f, 15f, 17f)
                horizontalLineTo(22f)
                close()
            }
        }.build()
    }

    val Play: ImageVector by lazy {
        ImageVector.Builder("Play", 24.dp, 24.dp, 24f, 24f).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(7f, 5f)
                lineTo(19f, 12f)
                lineTo(7f, 19f)
                close()
            }
        }.build()
    }

    val Pause: ImageVector by lazy {
        ImageVector.Builder("Pause", 24.dp, 24.dp, 24f, 24f).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(6f, 5f)
                horizontalLineTo(10f)
                verticalLineTo(19f)
                horizontalLineTo(6f)
                close()
                moveTo(14f, 5f)
                horizontalLineTo(18f)
                verticalLineTo(19f)
                horizontalLineTo(14f)
                close()
            }
        }.build()
    }

    val Trash: ImageVector by lazy {
        ImageVector.Builder("Trash", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4f, 7f)
                horizontalLineTo(20f)
                moveTo(10f, 11f)
                verticalLineTo(17f)
                moveTo(14f, 11f)
                verticalLineTo(17f)
                moveTo(6f, 7f)
                lineTo(7f, 20f)
                horizontalLineTo(17f)
                lineTo(18f, 7f)
                moveTo(9f, 7f)
                verticalLineTo(4f)
                horizontalLineTo(15f)
                verticalLineTo(7f)
            }
        }.build()
    }

    val Sparkles: ImageVector by lazy {
        ImageVector.Builder("Sparkles", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 3f)
                lineTo(14.2f, 9.8f)
                lineTo(21f, 12f)
                lineTo(14.2f, 14.2f)
                lineTo(12f, 21f)
                lineTo(9.8f, 14.2f)
                lineTo(3f, 12f)
                lineTo(9.8f, 9.8f)
                close()
            }
        }.build()
    }

    val MoreVertical: ImageVector by lazy {
        ImageVector.Builder("MoreVertical", 24.dp, 24.dp, 24f, 24f).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(12f, 5f); arcTo(1.6f, 1.6f, 0f, true, true, 11.99f, 5f); close()
                moveTo(12f, 11f); arcTo(1.6f, 1.6f, 0f, true, true, 11.99f, 11f); close()
                moveTo(12f, 17f); arcTo(1.6f, 1.6f, 0f, true, true, 11.99f, 17f); close()
            }
        }.build()
    }

    val Close: ImageVector by lazy {
        ImageVector.Builder("Close", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.2f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(6f, 6f); lineTo(18f, 18f)
                moveTo(18f, 6f); lineTo(6f, 18f)
            }
        }.build()
    }

    val ChevronDown: ImageVector by lazy {
        ImageVector.Builder("ChevronDown", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(6f, 9f); lineTo(12f, 15f); lineTo(18f, 9f)
            }
        }.build()
    }

    val CheckCircle: ImageVector by lazy {
        ImageVector.Builder("CheckCircle", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 2f)
                arcTo(10f, 10f, 0f, true, true, 11.99f, 2f)
                close()
                moveTo(8.5f, 12.5f)
                lineTo(11f, 15f)
                lineTo(16f, 9.5f)
            }
        }.build()
    }

    val MusicNote: ImageVector by lazy {
        ImageVector.Builder("MusicNote", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(9f, 18f)
                verticalLineTo(5f)
                lineTo(21f, 3f)
                verticalLineTo(16f)
                moveTo(9f, 18f)
                arcTo(3f, 3f, 0f, true, true, 6f, 15f)
                arcTo(3f, 3f, 0f, false, true, 9f, 18f)
                moveTo(21f, 16f)
                arcTo(3f, 3f, 0f, true, true, 18f, 13f)
                arcTo(3f, 3f, 0f, false, true, 21f, 16f)
            }
        }.build()
    }

    val MapPin: ImageVector by lazy {
        ImageVector.Builder("MapPin", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 21f)
                curveTo(12f, 21f, 19f, 14.5f, 19f, 9.5f)
                arcTo(7f, 7f, 0f, true, false, 5f, 9.5f)
                curveTo(5f, 14.5f, 12f, 21f, 12f, 21f)
                close()
                moveTo(12f, 12f)
                arcTo(2.5f, 2.5f, 0f, true, true, 12f, 7f)
                arcTo(2.5f, 2.5f, 0f, false, true, 12f, 12f)
            }
        }.build()
    }

    val ContactUser: ImageVector by lazy {
        ImageVector.Builder("ContactUser", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 11f)
                arcTo(4f, 4f, 0f, true, true, 12f, 3f)
                arcTo(4f, 4f, 0f, false, true, 12f, 11f)
                moveTo(4f, 20f)
                curveTo(4f, 16.5f, 7.6f, 14f, 12f, 14f)
                curveTo(16.4f, 14f, 20f, 16.5f, 20f, 20f)
            }
        }.build()
    }

    val Download: ImageVector by lazy {
        ImageVector.Builder("Download", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 3f)
                verticalLineTo(15f)
                moveTo(7f, 10f)
                lineTo(12f, 15f)
                lineTo(17f, 10f)
                moveTo(4f, 19f)
                horizontalLineTo(20f)
            }
        }.build()
    }

    val Money: ImageVector by lazy {
        ImageVector.Builder("Money", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(2f, 6f)
                horizontalLineTo(22f)
                verticalLineTo(18f)
                horizontalLineTo(2f)
                close()
                moveTo(12f, 15f)
                arcTo(3f, 3f, 0f, true, true, 12f, 9f)
                arcTo(3f, 3f, 0f, false, true, 12f, 15f)
                moveTo(6f, 12f)
                horizontalLineTo(6.01f)
                moveTo(18f, 12f)
                horizontalLineTo(18.01f)
            }
        }.build()
    }

    // ---- Icons replacing the remaining UI emojis / text glyphs ----

    private fun stroked(name: String, block: androidx.compose.ui.graphics.vector.PathBuilder.() -> Unit): ImageVector =
        ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
                pathBuilder = block
            )
        }.build()

    val StarFilled: ImageVector by lazy {
        ImageVector.Builder("StarFilled", 24.dp, 24.dp, 24f, 24f).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(12f, 2.5f)
                lineTo(14.9f, 8.6f)
                lineTo(21.5f, 9.3f)
                lineTo(16.6f, 13.8f)
                lineTo(17.9f, 20.4f)
                lineTo(12f, 17.1f)
                lineTo(6.1f, 20.4f)
                lineTo(7.4f, 13.8f)
                lineTo(2.5f, 9.3f)
                lineTo(9.1f, 8.6f)
                close()
            }
        }.build()
    }

    val ArrowUpRight: ImageVector by lazy {
        stroked("ArrowUpRight") {
            moveTo(7f, 17f); lineTo(17f, 7f)
            moveTo(8f, 7f); horizontalLineTo(17f); verticalLineTo(16f)
        }
    }

    val ArrowDownLeft: ImageVector by lazy {
        stroked("ArrowDownLeft") {
            moveTo(17f, 7f); lineTo(7f, 17f)
            moveTo(16f, 17f); horizontalLineTo(7f); verticalLineTo(8f)
        }
    }

    val Expand: ImageVector by lazy {
        stroked("Expand") {
            moveTo(4f, 9f); verticalLineTo(4f); horizontalLineTo(9f)
            moveTo(15f, 4f); horizontalLineTo(20f); verticalLineTo(9f)
            moveTo(20f, 15f); verticalLineTo(20f); horizontalLineTo(15f)
            moveTo(9f, 20f); horizontalLineTo(4f); verticalLineTo(15f)
        }
    }

    val VideoCam: ImageVector by lazy {
        stroked("VideoCam") {
            moveTo(4.5f, 6.5f); horizontalLineTo(13.5f)
            quadTo(15f, 6.5f, 15f, 8f); verticalLineTo(16f)
            quadTo(15f, 17.5f, 13.5f, 17.5f); horizontalLineTo(4.5f)
            quadTo(3f, 17.5f, 3f, 16f); verticalLineTo(8f)
            quadTo(3f, 6.5f, 4.5f, 6.5f); close()
            moveTo(15f, 10.5f); lineTo(21f, 7f); verticalLineTo(17f); lineTo(15f, 13.5f)
        }
    }

    val Mic: ImageVector by lazy {
        stroked("Mic") {
            moveTo(12f, 3f)
            curveTo(10.3f, 3f, 9f, 4.3f, 9f, 6f); verticalLineTo(11f)
            curveTo(9f, 12.7f, 10.3f, 14f, 12f, 14f)
            curveTo(13.7f, 14f, 15f, 12.7f, 15f, 11f); verticalLineTo(6f)
            curveTo(15f, 4.3f, 13.7f, 3f, 12f, 3f); close()
            moveTo(5.5f, 10.5f)
            curveTo(5.5f, 14.1f, 8.4f, 17f, 12f, 17f)
            curveTo(15.6f, 17f, 18.5f, 14.1f, 18.5f, 10.5f)
            moveTo(12f, 17f); verticalLineTo(21f)
        }
    }

    val Phone: ImageVector by lazy {
        stroked("Phone") {
            moveTo(5f, 4f); horizontalLineTo(9f); lineTo(11f, 9f); lineTo(8.5f, 10.5f)
            curveTo(9.6f, 12.7f, 11.3f, 14.4f, 13.5f, 15.5f)
            lineTo(15f, 13f); lineTo(20f, 15f); verticalLineTo(19f)
            curveTo(20f, 20.1f, 19.1f, 21f, 18f, 21f)
            curveTo(10.3f, 20.5f, 3.5f, 13.7f, 3f, 6f)
            curveTo(3f, 4.9f, 3.9f, 4f, 5f, 4f); close()
        }
    }

    val SpeakerOn: ImageVector by lazy {
        stroked("SpeakerOn") {
            moveTo(11f, 5f); lineTo(6f, 9f); horizontalLineTo(3f); verticalLineTo(15f); horizontalLineTo(6f); lineTo(11f, 19f); close()
            moveTo(15.5f, 8.5f); curveTo(17.5f, 10.5f, 17.5f, 13.5f, 15.5f, 15.5f)
            moveTo(18.5f, 5.5f); curveTo(22.2f, 9.2f, 22.2f, 14.8f, 18.5f, 18.5f)
        }
    }

    val SpeakerOff: ImageVector by lazy {
        stroked("SpeakerOff") {
            moveTo(11f, 5f); lineTo(6f, 9f); horizontalLineTo(3f); verticalLineTo(15f); horizontalLineTo(6f); lineTo(11f, 19f); close()
            moveTo(16f, 9f); lineTo(22f, 15f)
            moveTo(22f, 9f); lineTo(16f, 15f)
        }
    }

    val Globe: ImageVector by lazy {
        stroked("Globe") {
            moveTo(12f, 3f)
            curveTo(16.97f, 3f, 21f, 7.03f, 21f, 12f)
            curveTo(21f, 16.97f, 16.97f, 21f, 12f, 21f)
            curveTo(7.03f, 21f, 3f, 16.97f, 3f, 12f)
            curveTo(3f, 7.03f, 7.03f, 3f, 12f, 3f); close()
            moveTo(3f, 12f); horizontalLineTo(21f)
            moveTo(12f, 3f)
            curveTo(14.5f, 5.5f, 15.5f, 8.7f, 15.5f, 12f)
            curveTo(15.5f, 15.3f, 14.5f, 18.5f, 12f, 21f)
            curveTo(9.5f, 18.5f, 8.5f, 15.3f, 8.5f, 12f)
            curveTo(8.5f, 8.7f, 9.5f, 5.5f, 12f, 3f); close()
        }
    }

    val ArrowBack: ImageVector by lazy {
        stroked("ArrowBack") {
            moveTo(15f, 5f); lineTo(8f, 12f); lineTo(15f, 19f)
        }
    }

    val ArrowForward: ImageVector by lazy {
        stroked("ArrowForward") {
            moveTo(5f, 12f); horizontalLineTo(19f)
            moveTo(13f, 6f); lineTo(19f, 12f); lineTo(13f, 18f)
        }
    }

    val ChevronRight: ImageVector by lazy {
        stroked("ChevronRight") {
            moveTo(9f, 5f); lineTo(16f, 12f); lineTo(9f, 19f)
        }
    }
}
