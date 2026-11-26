package com.nephclick.eyefield.ui.adaptive

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Material window size classes, by width. */
enum class WidthClass { Compact, Medium, Expanded }

/**
 * Snapshot of the current window size with layout decisions derived from it, so screens
 * scale from small phones (~320dp) to tablets/foldables/desktop without hardcoded sizes.
 */
@Immutable
data class Adaptive(val width: Dp, val height: Dp) {
    val widthClass: WidthClass = when {
        width < 600.dp -> WidthClass.Compact
        width < 840.dp -> WidthClass.Medium
        else -> WidthClass.Expanded
    }

    /** Very small phones (e.g. 320–359dp wide) need tighter spacing and smaller headlines. */
    val isNarrow: Boolean get() = width < 360.dp
    val isCompact: Boolean get() = widthClass == WidthClass.Compact
    val isLandscapePhone: Boolean get() = height < 480.dp && width > height

    /** Outer horizontal padding for screen content. */
    val horizontalPadding: Dp
        get() = when {
            isNarrow -> 12.dp
            widthClass == WidthClass.Compact -> 16.dp
            widthClass == WidthClass.Medium -> 24.dp
            else -> 32.dp
        }

    /** Max width for reading-style content (forms, settings, chat) so lines don't stretch on tablets. */
    val readableMaxWidth: Dp get() = 640.dp

    /** Max width for grid/feed content. */
    val contentMaxWidth: Dp get() = 1200.dp

    /** Number of grid columns that keeps each item at least [minItemWidth] wide. */
    fun columns(minItemWidth: Dp = 160.dp, min: Int = 1, max: Int = 6): Int {
        val usable = minOf(width, contentMaxWidth) - horizontalPadding * 2
        return (usable / minItemWidth).toInt().coerceIn(min, max)
    }

    /** Scales a dimension by screen size class (e.g. avatars, hero images). */
    fun scaled(compact: Dp, medium: Dp = compact * 1.25f, expanded: Dp = compact * 1.5f): Dp = when {
        isNarrow -> compact * 0.85f
        widthClass == WidthClass.Compact -> compact
        widthClass == WidthClass.Medium -> medium
        else -> expanded
    }
}

@Composable
fun rememberAdaptive(): Adaptive {
    val size = LocalWindowInfo.current.containerSize
    val density = LocalDensity.current
    return remember(size, density) {
        with(density) { Adaptive(size.width.toDp(), size.height.toDp()) }
    }
}

/** Centers content and caps its width on large screens; full width on phones. */
@Composable
fun CenteredContent(
    modifier: Modifier = Modifier,
    maxWidth: Dp = rememberAdaptive().contentMaxWidth,
    content: @Composable BoxScope.() -> Unit
) {
    Box(modifier = modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
        Box(modifier = Modifier.widthIn(max = maxWidth).fillMaxWidth(), content = content)
    }
}

/** Width-capped modifier for use inside an existing Column/LazyColumn item. */
fun Modifier.maxContentWidth(maxWidth: Dp): Modifier = this.widthIn(max = maxWidth).fillMaxWidth()

/**
 * Hosts a navigator screen. Reading-style screens (forms, settings, legal text) are centered
 * and width-capped on tablets/foldables/desktop so they don't stretch edge to edge; screens
 * that manage their own wide layout or full-bleed backgrounds keep the full width.
 * The layout tree is identical in both cases so screen state survives fold/unfold and rotation.
 */
@Composable
fun AdaptiveScreenHost(screen: cafe.adriel.voyager.core.screen.Screen) {
    val adaptive = rememberAdaptive()
    val capped = !adaptive.isCompact && isReadableScreen(screen)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(androidx.compose.material3.MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        Box(modifier = Modifier.widthIn(max = if (capped) 720.dp else Dp.Infinity).fillMaxSize()) {
            screen.Content()
        }
    }
}

private fun isReadableScreen(screen: cafe.adriel.voyager.core.screen.Screen): Boolean = when (screen) {
    is com.nephclick.eyefield.ui.auth.LoginScreen,
    is com.nephclick.eyefield.ui.auth.SignupScreen,
    is com.nephclick.eyefield.ui.settings.SettingsScreen,
    is com.nephclick.eyefield.ui.profile.SettingsScreen,
    is com.nephclick.eyefield.ui.profile.AccountManagementScreen,
    is com.nephclick.eyefield.ui.settings.ContactSupportScreen,
    is com.nephclick.eyefield.ui.profile.FAQScreen,
    is com.nephclick.eyefield.ui.profile.PrivacyPolicyScreen,
    is com.nephclick.eyefield.ui.profile.TermsOfServiceScreen,
    is com.nephclick.eyefield.ui.settings.TermsOfServiceScreen,
    is com.nephclick.eyefield.ui.home.CreateProductScreen,
    is com.nephclick.eyefield.ui.home.AiScreen,
    is com.nephclick.eyefield.ui.home.BookScreen,
    is com.nephclick.eyefield.ui.home.KopeScreen,
    is com.nephclick.eyefield.ui.admin.AdminScreen -> true
    else -> false
}
