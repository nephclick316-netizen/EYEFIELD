package com.nephclick.eyefield.utils

import androidx.compose.runtime.Composable

/**
 * While [enabled] and this composable is on screen, the window is marked secure:
 * screenshots and screen recordings show black, and the app preview in Recents is hidden.
 */
@Composable
expect fun SecureScreen(enabled: Boolean)
