package com.nephclick.eyefield.utils

import android.content.Context
import android.speech.tts.TextToSpeech
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import java.util.Locale

@Composable
actual fun rememberSpeechNarrator(): SpeechNarrator {
    val context = LocalContext.current
    val narrator = remember(context) { SpeechNarrator(context.applicationContext) }
    DisposableEffect(narrator) {
        onDispose { narrator.shutdown() }
    }
    return narrator
}

actual class SpeechNarrator(context: Context) {
    private var tts: TextToSpeech? = null
    private var isReady: Boolean = false
    private var pendingText: String? = null
    private var pendingLang: String = "en"

    init {
        try {
            tts = TextToSpeech(context) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    isReady = true
                    pendingText?.let { text ->
                        speak(text, pendingLang)
                        pendingText = null
                    }
                }
            }
        } catch (_: Throwable) {}
    }

    actual fun speak(text: String, languageCode: String) {
        if (!isReady) {
            pendingText = text
            pendingLang = languageCode
            return
        }
        try {
            val locale = if (languageCode.lowercase().startsWith("fr")) Locale.FRENCH else Locale.US
            tts?.language = locale
            tts?.setSpeechRate(0.98f)
            tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "eyefield_privacy_guide")
        } catch (_: Throwable) {}
    }

    actual fun stop() {
        pendingText = null
        try {
            tts?.stop()
        } catch (_: Throwable) {}
    }

    fun shutdown() {
        stop()
        try {
            tts?.shutdown()
        } catch (_: Throwable) {}
    }
}
