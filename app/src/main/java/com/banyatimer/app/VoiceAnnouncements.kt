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
        val current = engine
        if (current != null && ready) {
            speakNow(current, text, locale)
            return
        }
        synchronized(this) {
            val active = engine
            if (active != null && ready) {
                speakNow(active, text, locale)
                return
            }
            pending = text to locale
            if (engine == null) {
                engine = TextToSpeech(context.applicationContext) { status ->
                    val tts = engine ?: return@TextToSpeech
                    ready = status == TextToSpeech.SUCCESS
                    if (ready) {
                        val queued = pending
                        pending = null
                        if (queued != null) speakNow(tts, queued.first, queued.second)
                    }
                }
            }
        }
    }

    private fun speakNow(tts: TextToSpeech, text: String, locale: Locale) {
        val availability = tts.isLanguageAvailable(locale)
        if (availability < TextToSpeech.LANG_AVAILABLE) return
        tts.language = locale
        tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "banyatimer-${System.currentTimeMillis()}")
    }
}
