package com.nephclick.eyefield.utils

import platform.Foundation.NSUserDefaults

actual class LanguageSettings actual constructor(context: Any?) {
    private val defaults = NSUserDefaults.standardUserDefaults

    actual fun saveLanguage(lang: String) {
        val normalized = if (lang.lowercase().startsWith("fr")) "fr" else "en"
        defaults.setObject(normalized, forKey = "app_lang")
        defaults.synchronize()
        // Force system-level override — AppleLanguages must be array of strings
        defaults.setObject(listOf(normalized), forKey = "AppleLanguages")
        defaults.synchronize()
        GlobalState.currentLanguage.value = normalized
    }

    actual fun getLanguage(): String =
        defaults.stringForKey("app_lang") ?: "en"
}
