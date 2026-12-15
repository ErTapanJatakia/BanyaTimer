package com.banyatimer.app

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Locale

class SessionStatisticsFormatterTest {
    @Test fun preservesFractionalEnglishAverage() {
        assertEquals("2.5", SessionStatisticsFormatter.average(5L, 2L, Locale.ENGLISH))
    }

    @Test fun formatsFractionalRussianAverageWithComma() {
        assertEquals("2,5", SessionStatisticsFormatter.average(5L, 2L, Locale.forLanguageTag("ru")))
    }

    @Test fun emptyHistoryReturnsZeroAverage() {
        assertEquals("0.0", SessionStatisticsFormatter.average(0L, 0L, Locale.ENGLISH))
    }

    @Test fun rejectsNegativeTotalsAndCounts() {
        try {
            SessionStatisticsFormatter.average(-1L, 1L, Locale.ENGLISH)
            throw AssertionError("Expected negative total to be rejected")
        } catch (_: IllegalArgumentException) { }
        try {
            SessionStatisticsFormatter.average(1L, -1L, Locale.ENGLISH)
            throw AssertionError("Expected negative count to be rejected")
        } catch (_: IllegalArgumentException) { }
    }
}
