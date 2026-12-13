package com.banyatimer.app

import android.content.Context
import android.media.AudioAttributes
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
                val holder = arrayOfNulls<TextToSpeech>(1)
                val created = TextToSpeech(context.applicationContext) { status ->
                    val tts = holder[0] ?: return@TextToSpeech
                    val queued = synchronized(this) {
                        if (engine !== tts) return@TextToSpeech
                        ready = status == TextToSpeech.SUCCESS
                        if (ready) pending.also { pending = null } else {
                            pending = null
                            null
                        }
                    }
                    if (status == TextToSpeech.SUCCESS) {
                        queued?.let { speakNow(tts, it.first, it.second) }
                    } else {
                        runCatching { tts.shutdown() }
                        synchronized(this) {
                            if (engine === tts) engine = null
                            ready = false
                        }
                    }
                }
                holder[0] = created
                engine = created
            }
        }
    }

    private fun speakNow(tts: TextToSpeech, text: String, locale: Locale) {
        // Declare speech/navigation audio semantics and let Android's audio policy route it\n        // through the user's active output (including paired Bluetooth audio devices).\n        // No Bluetooth discovery, connection, or device-selection permission is needed.\n        runCatching {\n            tts.setAudioAttributes(\n                AudioAttributes.Builder()\n                    .setUsage(AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE)\n                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)\n                    .build()\n            )\n        }\n        val selected = VoiceAnnouncementPolicy.localeCandidates(locale).firstNotNullOfOrNull { candidate ->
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
