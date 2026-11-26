package com.nephclick.eyefield.utils

import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.os.LocaleList
import java.util.Locale

actual class LanguageSettings actual constructor(context: Any?) {
    private val ctx: Context? = (context as? Context) ?: try {
        java.lang.Class.forName("android.app.ActivityThread")
            .getMethod("currentApplication")
            .invoke(null) as? Context
    } catch (_: Exception) { null }

    private val prefs = ctx?.getSharedPreferences("lang_prefs", Context.MODE_PRIVATE)

    actual fun saveLanguage(lang: String) {
        val normalized = if (lang.lowercase().startsWith("fr")) "fr" else "en"
        prefs?.edit()?.putString("app_lang", normalized)?.apply()
        applyLocale(normalized)
        GlobalState.currentLanguage.value = normalized
    }

    actual fun getLanguage(): String {
        val saved = prefs?.getString("app_lang", null)
        val resolved = if (!saved.isNullOrEmpty()) {
            if (saved.lowercase().startsWith("fr")) "fr" else "en"
        } else {
            val sysLang = Locale.getDefault().language
            if (sysLang.lowercase().startsWith("fr")) "fr" else "en"
        }
        applyLocale(resolved)
        if (GlobalState.currentLanguage.value != resolved) {
            GlobalState.currentLanguage.value = resolved
        }
        return resolved
    }

    private fun applyLocale(lang: String) {
        val locale = Locale.forLanguageTag(if (lang == "fr") "fr" else "en")
        Locale.setDefault(locale)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            LocaleList.setDefault(LocaleList(locale))
        }
        @Suppress("DEPRECATION")
        fun updateContextResources(target: Context?) {
            if (target == null) return
            val res = target.resources ?: return
            val config: Configuration = res.configuration
            config.setLocale(locale)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                config.setLocales(LocaleList(locale))
            }
            res.updateConfiguration(config, res.displayMetrics)
        }
        updateContextResources(ctx)
        updateContextResources(ctx?.applicationContext)
    }
}
