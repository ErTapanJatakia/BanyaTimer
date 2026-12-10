package com.banyatimer.app

import org.junit.Assert.assertEquals
import org.junit.Test

class SessionCompletionStatsFormatterTest {
    @Test fun emptyRecapAddsNoNoise() {
        assertEquals("", SessionCompletionStatsFormatter.format(SessionCompletionStats(0, 0, 0, 0), false))
    }

    @Test fun formatsJournalAndPhaseEventsInEnglish() {
        assertEquals(
            "Journal entries: 3 · 6 phase events (5 completed, 1 skipped)",
            SessionCompletionStatsFormatter.format(SessionCompletionStats(3, 6, 5, 1), false)
        )
    }

    @Test fun formatsJournalAndPhaseEventsInRussian() {
        assertEquals(
            "Записей в журнале: 2 · 4 событий этапов (4 завершено)",
            SessionCompletionStatsFormatter.format(SessionCompletionStats(2, 4, 4, 0), true)
        )
    }

    @Test fun reportsSkippedPhasesWithoutJournalEntries() {
        assertEquals(
            "2 phase events (1 completed, 1 skipped)",
            SessionCompletionStatsFormatter.format(SessionCompletionStats(0, 2, 1, 1), false)
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsImpossiblePhaseCounts() {
        SessionCompletionStats(0, 1, 1, 1)
    }
}
