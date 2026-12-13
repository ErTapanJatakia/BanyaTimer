package com.banyatimer.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SessionCalendarSummaryFormatterTest {
    @Test fun formatsMonthlySessionAndPlannedTimeTotals() {
        val summary = SessionCalendarSummaryFormatter.format(
            listOf(SessionCalendarMonth("2026-12", 4L, 132L)),
            russian = false
        )
        assertTrue(summary.contains("2026-12 · 4 sessions · 132 planned min"))
    }

    @Test fun formatsRussianMonthlySummary() {
        val summary = SessionCalendarSummaryFormatter.format(
            listOf(SessionCalendarMonth("2026-11", 2L, 48L)),
            russian = true
        )
        assertTrue(summary.contains("2026-11 · 2 сеансов · 48 мин"))
    }

    @Test fun explainsEmptyCalendarInBothLocales() {
        assertEquals(
            "Monthly session summary\nNo saved sessions yet.",
            SessionCalendarSummaryFormatter.format(emptyList(), russian = false)
        )
        assertTrue(SessionCalendarSummaryFormatter.format(emptyList(), russian = true).contains("Завершённых сеансов пока нет."))
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsMalformedMonthKey() {
        SessionCalendarMonth("December 2026", 1L, 20L)
    }
}
