package com.banyatimer.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class LanguagePreferencePolicyTest {
    @Test fun savedRussianChoiceOverridesEnglishSystemLocale() {
        assertEquals("ru", LanguagePreferencePolicy.resolve("ru", Locale.US))
    }

    @Test fun savedEnglishChoiceOverridesRussianSystemLocale() {
        assertEquals("en", LanguagePreferencePolicy.resolve("en", Locale.forLanguageTag("ru-RU")))
    }

    @Test fun unsetChoiceUsesRussianSystemLocale() {
        assertEquals("ru", LanguagePreferencePolicy.resolve(null, Locale.forLanguageTag("ru-RU")))
    }

    @Test fun unsetChoiceUsesEnglishForUnsupportedSystemLocale() {
        assertEquals("en", LanguagePreferencePolicy.resolve(null, Locale.forLanguageTag("hi-IN")))
    }

    @Test fun invalidSavedChoiceFallsBackToSupportedSystemLanguage() {
        assertEquals("ru", LanguagePreferencePolicy.resolve("fr", Locale.forLanguageTag("ru")))
        assertEquals("en", LanguagePreferencePolicy.resolve("unknown", Locale.US))
    }

    @Test fun savedChoiceIsTrimmedAndCaseInsensitive() {
        assertEquals("ru", LanguagePreferencePolicy.resolve(" RU ", Locale.US))
        assertEquals("en", LanguagePreferencePolicy.resolve(" EN ", Locale.forLanguageTag("ru")))
    }

    @Test fun russianPredicateMatchesResolvedLanguage() {
        assertTrue(LanguagePreferencePolicy.isRussian("ru", Locale.US))
        assertFalse(LanguagePreferencePolicy.isRussian("en", Locale.forLanguageTag("ru")))
    }
}
