package com.nephclick.eyefield.utils

import java.util.prefs.Preferences

actual class LanguageSettings(context: Any?) {
    private val prefs = Preferences.userNodeForPackage(LanguageSettings::class.java)

    actual fun saveLanguage(lang: String) {
        val normalized = if (lang.lowercase().startsWith("fr")) "fr" else "en"
        prefs.put("app_lang", normalized)
        GlobalState.currentLanguage.value = normalized
    }
    actual fun getLanguage(): String = prefs.get("app_lang", "en")
}