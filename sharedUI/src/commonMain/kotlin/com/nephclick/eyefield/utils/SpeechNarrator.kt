package com.nephclick.eyefield.utils

import androidx.compose.runtime.Composable

@Composable
expect fun rememberSpeechNarrator(): SpeechNarrator

expect class SpeechNarrator {
    fun speak(text: String, languageCode: String = "en")
    fun stop()
}
