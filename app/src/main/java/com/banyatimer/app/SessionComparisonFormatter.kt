package com.banyatimer.app

import java.text.DateFormat
import java.util.Date
import java.util.Locale

internal data class SessionComparisonSnapshot(
    val startedAtEpochMs: Long,
    val completedRounds: Int,
    val heatMinutes: Int,
    val restMinutes: Int
) {
    init {
        require(startedAtEpochMs > 0L)
        require(completedRounds >= 0)
        require(heatMinutes in 1..60)
        require(restMinutes in 1..60)
    }

    val plannedMinutes: Int
        get() = (heatMinutes + restMinutes) * completedRounds
}

internal object SessionComparisonFormatter {
    fun format(latest: SessionComparisonSnapshot, previous: SessionComparisonSnapshot, russian: Boolean): String = formatInternal(latest, previous, russian, selected = false)\n\n    fun formatSelected(first: SessionComparisonSnapshot, second: SessionComparisonSnapshot, russian: Boolean): String = formatInternal(first, second, russian, selected = true)\n\n    private fun formatInternal(latest: SessionComparisonSnapshot, previous: SessionComparisonSnapshot, russian: Boolean, selected: Boolean): String {
        val locale = if (russian) Locale.forLanguageTag("ru") else Locale.ENGLISH
        val dateFormat = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT, locale)
        fun delta(value: Int): String = if (value > 0) "+$value" else value.toString()
        val latestDate = dateFormat.format(Date(latest.startedAtEpochMs))
        val previousDate = dateFormat.format(Date(previous.startedAtEpochMs))
        return if (russian) {
            "Сравнение двух последних сеансов\nПоследний: $latestDate\nПредыдущий: $previousDate\n" +
                "Завершённые заходы: ${latest.completedRounds} против ${previous.completedRounds} (изменение ${delta(latest.completedRounds - previous.completedRounds)})\n" +
                "Плановое время: ${latest.plannedMinutes} против ${previous.plannedMinutes} мин (изменение ${delta(latest.plannedMinutes - previous.plannedMinutes)} мин)\n" +
                "Парная / отдых: ${latest.heatMinutes}/${latest.restMinutes} против ${previous.heatMinutes}/${previous.restMinutes} мин"
        } else {
            "Latest two sessions comparison\nLatest: $latestDate\nPrevious: $previousDate\n" +
                "Completed rounds: ${latest.completedRounds} vs ${previous.completedRounds} (change ${delta(latest.completedRounds - previous.completedRounds)})\n" +
                "Planned time: ${latest.plannedMinutes} vs ${previous.plannedMinutes} min (change ${delta(latest.plannedMinutes - previous.plannedMinutes)} min)\n" +
                "Heat / rest: ${latest.heatMinutes}/${latest.restMinutes} vs ${previous.heatMinutes}/${previous.restMinutes} min"
        }
    }
}
