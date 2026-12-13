package com.banyatimer.app

import java.text.NumberFormat
import java.util.Locale

/** One locally aggregated calendar month; values are derived only from saved sessions. */
internal data class SessionCalendarMonth(
    val yearMonth: String,
    val sessionCount: Long,
    val plannedMinutes: Long
) {
    init {
        require(Regex("\\d{4}-\\d{2}").matches(yearMonth))
        require(sessionCount >= 0L && plannedMinutes >= 0L)
    }
}

internal object SessionCalendarSummaryFormatter {
    fun format(months: List<SessionCalendarMonth>, russian: Boolean): String {
        val locale = if (russian) Locale.forLanguageTag("ru-RU") else Locale.ENGLISH
        val numbers = NumberFormat.getIntegerInstance(locale)
        val heading = if (russian) "Сводка по месяцам" else "Monthly session summary"
        if (months.isEmpty()) {
            return heading + "\n" + if (russian) "Завершённых сеансов пока нет." else "No saved sessions yet."
        }
        val rows = months.take(12).map { month ->
            if (russian) {
                "${month.yearMonth} · ${numbers.format(month.sessionCount)} сеансов · ${numbers.format(month.plannedMinutes)} мин"
            } else {
                "${month.yearMonth} · ${numbers.format(month.sessionCount)} sessions · ${numbers.format(month.plannedMinutes)} planned min"
            }
        }
        return heading + "\n" + rows.joinToString("\n")
    }
}
