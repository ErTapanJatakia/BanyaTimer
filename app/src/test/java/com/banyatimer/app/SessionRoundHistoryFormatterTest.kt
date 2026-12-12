package com.banyatimer.app

import org.junit.Assert.assertEquals
import org.junit.Test

class SessionRoundHistoryFormatterTest {
    @Test fun formatsEnglishHeatCompletion() {
        assertEquals("12/12/26, 7:30 PM · Round 2 · Heat · Completed",
            SessionRoundHistoryFormatter.format("12/12/26, 7:30 PM", 2, "heat", "completed", false))
    }

    @Test fun formatsEnglishSkippedRest() {
        assertEquals("12/12/26, 7:30 PM · Round 3 · Rest · Skipped",
            SessionRoundHistoryFormatter.format("12/12/26, 7:30 PM", 3, "rest", "skipped", false))
    }

    @Test fun formatsRussianHeatCompletion() {
        assertEquals("12.12.26, 19:30 · Заход 2 · Нагрев · Завершён",
            SessionRoundHistoryFormatter.format("12.12.26, 19:30", 2, "heat", "completed", true))
    }

    @Test fun formatsRussianSkippedRest() {
        assertEquals("12.12.26, 19:30 · Заход 3 · Отдых · Пропущен",
            SessionRoundHistoryFormatter.format("12.12.26, 19:30", 3, "rest", "skipped", true))
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsInvalidRound() {
        SessionRoundHistoryFormatter.format("date", 13, "heat", "completed", false)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsUnknownPhase() {
        SessionRoundHistoryFormatter.format("date", 1, "cooldown", "completed", false)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsUnknownOutcome() {
        SessionRoundHistoryFormatter.format("date", 1, "heat", "paused", false)
    }
}
