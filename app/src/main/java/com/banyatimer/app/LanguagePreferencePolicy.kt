package com.banyatimer.app

import java.util.Locale

/** Resolves the app's supported language while preserving an explicit user choice. */
internal object LanguagePreferencePolicy {
    fun resolve(savedLanguage: String?, systemLocale: Locale): String {
        when (savedLanguage?.trim()?.lowercase(Locale.ROOT)) {
            "ru" -> return "ru"
            "en" -> return "en"
        }
        return if (systemLocale.language.equals("ru", ignoreCase = true)) "ru" else "en"
    }

    fun isRussian(savedLanguage: String?, systemLocale: Locale): Boolean =
        resolve(savedLanguage, systemLocale) == "ru"
}
