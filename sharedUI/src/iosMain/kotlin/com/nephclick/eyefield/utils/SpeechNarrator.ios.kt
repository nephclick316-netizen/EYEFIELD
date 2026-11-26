package com.nephclick.eyefield.utils

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import platform.AVFAudio.AVSpeechBoundary
import platform.AVFAudio.AVSpeechSynthesisVoice
import platform.AVFAudio.AVSpeechSynthesizer
import platform.AVFAudio.AVSpeechUtterance

@Composable
actual fun rememberSpeechNarrator(): SpeechNarrator {
    val narrator = remember { SpeechNarrator() }
    DisposableEffect(narrator) {
        onDispose { narrator.stop() }
    }
    return narrator
}

actual class SpeechNarrator {
    private val synthesizer = AVSpeechSynthesizer()

    actual fun speak(text: String, languageCode: String) {
        try {
            val utterance = AVSpeechUtterance.speechUtteranceWithString(text)
            val voiceLang = if (languageCode.lowercase().startsWith("fr")) "fr-FR" else "en-US"
            utterance.voice = AVSpeechSynthesisVoice.voiceWithLanguage(voiceLang)
            synthesizer.speakUtterance(utterance)
        } catch (_: Throwable) {}
    }

    actual fun stop() {
        try {
            synthesizer.stopSpeakingAtBoundary(AVSpeechBoundary.AVSpeechBoundaryImmediate)
        } catch (_: Throwable) {}
    }
}
