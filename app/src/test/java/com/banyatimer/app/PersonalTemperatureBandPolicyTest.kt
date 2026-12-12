package com.banyatimer.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PersonalTemperatureBandPolicyTest {
    private val band = PersonalTemperatureBand(18f, 24f)

    @Test fun classifiesBelowWithinAndAboveUserRange() {
        assertEquals(PersonalTemperaturePosition.BELOW_USER_RANGE, PersonalTemperatureBandPolicy.classify(17.9f, band))
        assertEquals(PersonalTemperaturePosition.WITHIN_USER_RANGE, PersonalTemperatureBandPolicy.classify(18f, band))
        assertEquals(PersonalTemperaturePosition.WITHIN_USER_RANGE, PersonalTemperatureBandPolicy.classify(24f, band))
        assertEquals(PersonalTemperaturePosition.ABOVE_USER_RANGE, PersonalTemperatureBandPolicy.classify(24.1f, band))
    }

    @Test fun invalidRangesAreRejected() {
        assertFalse(PersonalTemperatureBand(24f, 18f).isValid())
        assertFalse(PersonalTemperatureBand(Float.NaN, 24f).isValid())
        assertFalse(PersonalTemperatureBand(-31f, 24f).isValid())
    }

    @Test fun missingOrInvalidInputsAreUnavailable() {
        assertEquals(PersonalTemperaturePosition.UNAVAILABLE, PersonalTemperatureBandPolicy.classify(null, band))
        assertEquals(PersonalTemperaturePosition.UNAVAILABLE, PersonalTemperatureBandPolicy.classify(Float.NaN, band))
        assertEquals(PersonalTemperaturePosition.UNAVAILABLE, PersonalTemperatureBandPolicy.classify(22f, null))
        assertEquals(PersonalTemperaturePosition.UNAVAILABLE, PersonalTemperatureBandPolicy.classify(22f, PersonalTemperatureBand(30f, 20f)))
    }

    @Test fun labelsAreLocalizedAndClearlyPersonal() {
        assertEquals("Within your range", PersonalTemperatureBandPolicy.describe(PersonalTemperaturePosition.WITHIN_USER_RANGE))
        assertEquals("В пределах вашего диапазона", PersonalTemperatureBandPolicy.describe(PersonalTemperaturePosition.WITHIN_USER_RANGE, true))
        assertTrue(PersonalTemperatureBandPolicy.describe(PersonalTemperaturePosition.ABOVE_USER_RANGE).contains("your"))
    }
}
