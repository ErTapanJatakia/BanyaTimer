package com.banyatimer.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PhaseLabelPolicyTest {
    @Test fun trimsWhitespace() {
        assertEquals("Steam", PhaseLabelPolicy.validate("  Steam  "))
    }

    @Test fun blankLabelResetsToDefault() {
        assertEquals("", PhaseLabelPolicy.validate("   "))
    }

    @Test fun acceptsExactlyThirtyTwoCodePoints() {
        assertEquals("a".repeat(32), PhaseLabelPolicy.validate("a".repeat(32)))
    }

    @Test fun rejectsMoreThanThirtyTwoCodePoints() {
        assertNull(PhaseLabelPolicy.validate("a".repeat(33)))
    }

    @Test fun countsSupplementaryCharactersAsOneCodePoint() {
        assertEquals("🔥".repeat(32), PhaseLabelPolicy.validate("🔥".repeat(32)))
        assertNull(PhaseLabelPolicy.validate("🔥".repeat(33)))
    }

    @Test fun rejectsControlCharacters() {
        assertNull(PhaseLabelPolicy.validate("Heat\nphase"))
        assertNull(PhaseLabelPolicy.validate("Rest\u0000phase"))
    }

    @Test fun normalizesCanonicallyEquivalentLabelsToNfc() {
        assertEquals("Café", PhaseLabelPolicy.validate("Cafe\u0301"))
    }

    @Test fun rejectsRightToLeftAndBidirectionalOverrideControls() {
        assertNull(PhaseLabelPolicy.validate("Heat\u202Ephase"))
        assertNull(PhaseLabelPolicy.validate("Rest\u2066phase\u2069"))
        assertNull(PhaseLabelPolicy.validate("\u200FSteam"))
        assertNull(PhaseLabelPolicy.validate("\u061CRest"))
    }

    @Test fun preservesEmojiJoinerSequences() {
        val family = "👨‍👩‍👧‍👦"
        assertEquals(family, PhaseLabelPolicy.validate(family))
    }
}
