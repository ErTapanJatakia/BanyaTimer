package com.banyatimer.app

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Locale

class VoiceAnnouncementPolicyTest {
    @Test fun russianPrefersRussianThenEnglishFallback() {
        assertEquals(listOf("ru-RU", "ru", "en"), VoiceAnnouncementPolicy.localeCandidates(Locale.forLanguageTag("ru")).map { it.toLanguageTag() })
    }

    @Test fun englishKeepsRequestedRegionalLocaleThenGenericEnglish() {
        assertEquals(listOf("en-GB", "en"), VoiceAnnouncementPolicy.localeCandidates(Locale.UK).map { it.toLanguageTag() })
    }

    @Test fun unsupportedRequestedLanguageFallsBackToEnglish() {
        assertEquals(listOf("fr-FR", "en"), VoiceAnnouncementPolicy.localeCandidates(Locale.FRANCE).map { it.toLanguageTag() })
    }

    @Test fun duplicateCandidatesAreRemoved() {
        assertEquals(1, VoiceAnnouncementPolicy.localeCandidates(Locale.ENGLISH).size)
    }
}
