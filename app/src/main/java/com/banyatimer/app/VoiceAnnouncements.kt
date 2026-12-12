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
                lateinit var created: TextToSpeech
                created = TextToSpeech(context.applicationContext) { status ->
                    val queued = synchronized(this) {
                        if (engine !== created) return@TextToSpeech
                        ready = status == TextToSpeech.SUCCESS
                        if (ready) pending.also { pending = null } else {
                            pending = null
                            null
                        }
                    }
                    if (status == TextToSpeech.SUCCESS) {
                        queued?.let { speakNow(created, it.first, it.second) }
                    } else {
                        runCatching { created.shutdown() }
                        synchronized(this) {
                            if (engine === created) engine = null
                            ready = false
                        }
                    }
                }
                engine = created
            }
        }
    }

    private fun speakNow(tts: TextToSpeech, text: String, locale: Locale) {
        val selected = VoiceAnnouncementPolicy.localeCandidates(locale).firstNotNullOfOrNull { candidate ->
            val availability = runCatching { tts.isLanguageAvailable(candidate) }
                .getOrDefault(TextToSpeech.LANG_NOT_SUPPORTED)
            if (availability >= TextToSpeech.LANG_AVAILABLE) candidate else null
        } ?: return
        val languageResult = runCatching { tts.setLanguage(selected) }
            .getOrDefault(TextToSpeech.LANG_NOT_SUPPORTED)
        if (languageResult < TextToSpeech.LANG_AVAILABLE) return
        runCatching {
            tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "banyatimer-${System.nanoTime()}")
        }
    }
}
