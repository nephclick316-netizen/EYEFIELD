package com.nephclick.eyefield.utils

import android.content.Context
import android.content.Intent

actual fun shareText(context: Any?, text: String) {
    val androidContext = context as? Context ?: return
    try {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        val chooser = Intent.createChooser(intent, "Share via").apply {
            if (androidContext !is android.app.Activity) {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
        androidContext.startActivity(chooser)
    } catch (t: Throwable) {
        android.util.Log.e("ShareUtils", "Failed to share text", t)
    }
}

actual fun openAppSettings(context: Any?) {
    val androidContext = context as? Context ?: return
    try {
        val intent = Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = android.net.Uri.fromParts("package", androidContext.packageName, null)
            if (androidContext !is android.app.Activity) {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
        androidContext.startActivity(intent)
    } catch (t: Throwable) {
        android.util.Log.e("ShareUtils", "Failed to open app settings", t)
    }
}
