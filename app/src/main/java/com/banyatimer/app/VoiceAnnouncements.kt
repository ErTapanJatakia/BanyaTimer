package com.banyatimer.app

import android.content.Context
import android.media.AudioAttributes
import android.speech.tts.TextToSpeech
import java.util.Locale

/** Optional system Text-to-Speech announcements; no app-owned audio/network service. */
object VoiceAnnouncements {
    @Volatile private var engine: TextToSpeech? = null
    @Volatile private var ready = false
    @Volatile private var pending: Triple<String, Locale, Float>? = null

    fun speak(context: Context, text: String, locale: Locale, volume: Float = 1f) {
        if (text.isBlank()) return
        synchronized(this) {
            val active = engine
            if (active != null && ready) {
                speakNow(active, text, locale, volume)
                return
            }
            pending = Triple(text, locale, volume.coerceIn(0f, 1f))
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
                        queued?.let { speakNow(tts, it.first, it.second, it.third) }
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

    private fun speakNow(tts: TextToSpeech, text: String, locale: Locale, volume: Float) {
        // Declare speech/navigation audio semantics and let Android's audio policy route it
        // through the user's active output (including paired Bluetooth audio devices).
        // No Bluetooth discovery, connection, or device-selection permission is needed.
        runCatching {
            tts.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
        }
        val selected = VoiceAnnouncementPolicy.localeCandidates(locale).firstNotNullOfOrNull { candidate ->
            val availability = runCatching { tts.isLanguageAvailable(candidate) }
                .getOrDefault(TextToSpeech.LANG_NOT_SUPPORTED)
            if (availability >= TextToSpeech.LANG_AVAILABLE) candidate else null
        } ?: return
        val languageResult = runCatching { tts.setLanguage(selected) }
            .getOrDefault(TextToSpeech.LANG_NOT_SUPPORTED)
        if (languageResult < TextToSpeech.LANG_AVAILABLE) return
        runCatching {
            tts.speak(text, TextToSpeech.QUEUE_FLUSH, android.os.Bundle().apply { putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, volume.coerceIn(0f, 1f)) }, "banyatimer-${System.nanoTime()}")
        }
    }
}
