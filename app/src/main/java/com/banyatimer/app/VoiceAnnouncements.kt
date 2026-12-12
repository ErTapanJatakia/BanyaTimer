package com.banyatimer.app

import android.content.Context
import android.speech.tts.TextToSpeech
import java.util.Locale

/** Optional system Text-to-Speech announcements; no app-owned audio/network service. */
object VoiceAnnouncements {
    @Volatile private var engine: TextToSpeech? = null
    @Volatile private var ready = false
    @Volatile private var pending: Pair<String, Locale>? = null

    fun speak(context: Context, text: String, locale: Locale) {
        if (text.isBlank()) return
        synchronized(this) {
            val active = engine
            if (active != null && ready) {
                speakNow(active, text, locale)
                return
            }
            pending = text to locale
            if (active == null) {
                val created = TextToSpeech(context.applicationContext) { status ->
                    val tts = synchronized(this) {
                        val current = engine
                        if (current !== engine) return@synchronized null
                        ready = status == TextToSpeech.SUCCESS
                        val queued = if (ready) pending.also { pending = null } else null
                        current to queued
                    }
                    val ttsEngine = createdEngine()
                    if (status == TextToSpeech.SUCCESS && created != null && created.second != null) {
                        speakNow(created.first, created.second!!.first, created.second!!.second)
                    } else if (status != TextToSpeech.SUCCESS) {
                        synchronized(this) { pending = null }
                        runCatching { ttsEngine?.shutdown() }
                        synchronized(this) { if (engine === ttsEngine) engine = null; ready = false }
                    }
                }
                engine = created
            }
        }
    }

    // The platform callback is asynchronous; the engine reference is captured by the
    // listener path above and this accessor avoids retaining an Activity context.
    private fun createdEngine(): TextToSpeech? = engine

    private fun speakNow(tts: TextToSpeech, text: String, locale: Locale) {
        val candidates = VoiceAnnouncementPolicy.localeCandidates(locale)
        val selected = candidates.firstNotNullOfOrNull { candidate ->
            val availability = runCatching { tts.isLanguageAvailable(candidate) }.getOrDefault(TextToSpeech.LANG_NOT_SUPPORTED)
            if (availability >= TextToSpeech.LANG_AVAILABLE) candidate else null
        } ?: return
        val languageResult = runCatching { tts.setLanguage(selected) }.getOrDefault(TextToSpeech.LANG_NOT_SUPPORTED)
        if (languageResult < TextToSpeech.LANG_AVAILABLE) return
        runCatching {
            tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "banyatimer-${System.nanoTime()}")
        }
    }
}
