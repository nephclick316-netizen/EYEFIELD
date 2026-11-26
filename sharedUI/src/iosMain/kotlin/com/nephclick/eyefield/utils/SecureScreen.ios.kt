package com.nephclick.eyefield.utils

import androidx.compose.runtime.Composable

// iOS has no public screenshot-blocking API; screenshot detection can be added via
// UIApplicationUserDidTakeScreenshotNotification in a later iteration.
@Composable
actual fun SecureScreen(enabled: Boolean) {}
