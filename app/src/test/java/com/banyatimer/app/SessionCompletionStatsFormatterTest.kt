package com.banyatimer.app

import org.junit.Assert.assertEquals
import org.junit.Test

class SessionCompletionStatsFormatterTest {
    @Test fun emptyRecapAddsNoNoise() {
        assertEquals("", SessionCompletionStatsFormatter.format(SessionCompletionStats(0, 0, 0, 0), false))
    }

    @Test fun formatsJournalAndPhaseEventsInEnglish() {
        assertEquals(
            "Journal entries: 3 · Phase events: 6 (5 completed, 1 skipped)",
            SessionCompletionStatsFormatter.format(SessionCompletionStats(3, 6, 5, 1), false)
        )
    }

    @Test fun formatsJournalAndPhaseEventsInRussian() {
        assertEquals(
            "Записей журнала: 2 · Событий этапов: 4 (4 завершено)",
            SessionCompletionStatsFormatter.format(SessionCompletionStats(2, 4, 4, 0), true)
        )
    }

    @Test fun reportsSkippedPhasesWithoutJournalEntries() {
        assertEquals(
            "Phase events: 2 (1 completed, 1 skipped)",
            SessionCompletionStatsFormatter.format(SessionCompletionStats(0, 2, 1, 1), false)
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsImpossiblePhaseCounts() {
        SessionCompletionStats(0, 1, 1, 1)
    }
}
