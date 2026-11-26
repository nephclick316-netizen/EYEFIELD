package com.nephclick.eyefield.utils

import androidx.compose.runtime.mutableStateOf

object GlobalState {
    var currentUser = mutableStateOf<com.nephclick.eyefield.models.Profile?>(null)
    var isDarkMode = mutableStateOf<Boolean?>(null)
    var currentLanguage = mutableStateOf("en")
    var accentPaletteId = mutableStateOf(
        PersistentCache.getString("app_accent_palette") ?: "forest"
    )
    var selectedCurrency = mutableStateOf(
        PersistentCache.getString("selected_currency") ?: "USD"
    )
    var liveUgxRates = mutableStateOf<Map<String, Double>>(emptyMap())
    var hiddenProductIds = mutableStateOf<Set<String>>(emptySet())
    var hiddenPostIds = mutableStateOf<Set<String>>(emptySet())
}
