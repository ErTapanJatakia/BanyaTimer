package com.banyatimer.app

import org.junit.Assert.assertEquals
import org.junit.Test

class TemperatureReadingPolicyTest {
    private val now = 10_000_000L
    private fun reading(ageMs: Long, source: String = "manual") =
        TemperatureReading(now - ageMs, 22f, source)

    @Test fun recentReadingIsFreshAtBoundary() {
        assertEquals(TemperatureReadingFreshness.FRESH, TemperatureReadingPolicy.freshness(reading(TemperatureReadingPolicy.STALE_AFTER_MS), now))
        assertEquals(TemperatureReadingFreshness.STALE, TemperatureReadingPolicy.freshness(reading(TemperatureReadingPolicy.STALE_AFTER_MS + 1L), now))
    }

    @Test fun futureClockSkewIsToleratedButLargerOffsetIsFlagged() {
        assertEquals(TemperatureReadingFreshness.FRESH, TemperatureReadingPolicy.freshness(reading(-5L * 60L * 1000L), now))
        assertEquals(TemperatureReadingFreshness.FUTURE_DATED, TemperatureReadingPolicy.freshness(reading(-5L * 60L * 1000L - 1L), now))
    }

    @Test fun invalidAndMissingReadingsAreUnavailable() {
        assertEquals(TemperatureReadingFreshness.INVALID, TemperatureReadingPolicy.freshness(null, now))
        assertEquals(TemperatureReadingFreshness.INVALID, TemperatureReadingPolicy.freshness(TemperatureReading(0L, 22f, "manual"), now))
        assertEquals(TemperatureReadingFreshness.INVALID, TemperatureReadingPolicy.freshness(TemperatureReading(now, Float.NaN, "manual"), now))
        assertEquals(TemperatureReadingFreshness.INVALID, TemperatureReadingPolicy.freshness(TemperatureReading(now, 22f, ""), now))
    }

    @Test fun sourceLabelsAreRecognizedAndLocalized() {
        assertEquals("Manual entry", TemperatureReadingPolicy.sourceLabel("manual"))
        assertEquals("Bluetooth thermometer", TemperatureReadingPolicy.sourceLabel("Bluetooth temperature"))
        assertEquals("Встроенный датчик температуры", TemperatureReadingPolicy.sourceLabel("built-in ambient sensor", true))
    }

    @Test fun freshnessLabelsAreLocalized() {
        assertEquals("Stale reading", TemperatureReadingPolicy.freshnessLabel(TemperatureReadingFreshness.STALE))
        assertEquals("Устаревшее показание", TemperatureReadingPolicy.freshnessLabel(TemperatureReadingFreshness.STALE, true))
    }
}
