package com.banyatimer.app

import org.junit.Assert.assertEquals
import org.junit.Test

class SessionPeriodSummaryTest {
    @Test fun retainsSessionRoundAndPlannedTimeAggregates() {
        val summary = SessionPeriodSummary(sessions = 4L, completedRounds = 11L, plannedMinutes = 198L)
        assertEquals(4L, summary.sessions)
        assertEquals(11L, summary.completedRounds)
        assertEquals(198L, summary.plannedMinutes)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsNegativeSessionCount() {
        SessionPeriodSummary(sessions = -1L, completedRounds = 0L, plannedMinutes = 0L)
    }
}
