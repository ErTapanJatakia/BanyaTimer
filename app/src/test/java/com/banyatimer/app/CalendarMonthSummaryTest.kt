package com.banyatimer.app

import org.junit.Assert.assertTrue
import org.junit.Test

class CalendarMonthSummaryTest {
    private val summary = CalendarMonthSummary(
        sessions = 8L,
        completedRounds = 21L,
        plannedMinutes = 378L,
        activeDays = 5L,
        busiestDaySessions = 3L
    )

    @Test fun formatsEnglishMonthAggregates() {
        val text = CalendarMonthSummaryFormatter.format(summary)
        assertTrue(text.contains("Sessions: 8"))
        assertTrue(text.contains("Completed rounds: 21"))
        assertTrue(text.contains("Planned time: 378 min"))
        assertTrue(text.contains("Active days: 5"))
        assertTrue(text.contains("Busiest day: 3 sessions"))
    }

    @Test fun formatsRussianMonthAggregates() {
        val text = CalendarMonthSummaryFormatter.format(summary, russian = true)
        assertTrue(text.contains("Сеансов: 8"))
        assertTrue(text.contains("Завершённых заходов: 21"))
        assertTrue(text.contains("Плановое время: 378 мин"))
        assertTrue(text.contains("Активных дней: 5"))
        assertTrue(text.contains("Максимум за день: 3 сеансов"))
    }

    @Test fun formatsAnEmptyMonthWithoutInventingActivity() {
        val text = CalendarMonthSummaryFormatter.format(CalendarMonthSummary(0, 0, 0, 0, 0))
        assertTrue(text.contains("Sessions: 0"))
        assertTrue(text.contains("Busiest day: 0 sessions"))
    }
}
