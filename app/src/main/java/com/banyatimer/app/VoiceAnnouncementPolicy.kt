package com.banyatimer.app

import java.util.Locale

/** Ordered, deterministic language fallbacks for optional offline TTS. */
internal object VoiceAnnouncementPolicy {
    fun localeCandidates(requested: Locale): List<Locale> {
        val language = requested.language.lowercase(Locale.ROOT)
        val primary = when (language) {
            "ru" -> listOf(Locale.forLanguageTag("ru-RU"), Locale.forLanguageTag("ru"), Locale.ENGLISH)
            "en" -> listOf(requested, Locale.ENGLISH)
            else -> listOf(requested, Locale.ENGLISH)
        }
        return primary.distinctBy { it.toLanguageTag().lowercase(Locale.ROOT) }
    }
}
