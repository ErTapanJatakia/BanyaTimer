package com.banyatimer.app

/** Aggregated activity for one user-local calendar month. */
internal data class CalendarMonthSummary(
    val sessions: Long,
    val completedRounds: Long,
    val plannedMinutes: Long,
    val activeDays: Long,
    val busiestDaySessions: Long
) {
    init {
        require(sessions >= 0L && completedRounds >= 0L && plannedMinutes >= 0L)
        require(activeDays >= 0L && busiestDaySessions >= 0L)
        require(activeDays <= sessions || sessions == 0L)
        require(busiestDaySessions <= sessions)
    }
}

/** Bilingual, descriptive-only formatting for calendar aggregates. */
internal object CalendarMonthSummaryFormatter {
    fun format(summary: CalendarMonthSummary, russian: Boolean = false): String =
        if (russian) {
            "Сеансов: ${summary.sessions}\nЗавершённых заходов: ${summary.completedRounds}\nПлановое время: ${summary.plannedMinutes} мин\nАктивных дней: ${summary.activeDays}\nМаксимум за день: ${summary.busiestDaySessions} сеансов"
        } else {
            "Sessions: ${summary.sessions}\nCompleted rounds: ${summary.completedRounds}\nPlanned time: ${summary.plannedMinutes} min\nActive days: ${summary.activeDays}\nBusiest day: ${summary.busiestDaySessions} sessions"
        }
}
