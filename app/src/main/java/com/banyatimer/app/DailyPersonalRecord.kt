package com.banyatimer.app

/** Best local-calendar day, aggregated from saved sessions. */
internal data class DailyPersonalRecord(
    val completedRounds: Long,
    val sessions: Long,
    val dayStartEpochMs: Long
) {
    init {
        require(completedRounds >= 0L && sessions > 0L && dayStartEpochMs >= 0L)
    }
}

internal object DailyPersonalRecordFormatter {
    fun format(record: DailyPersonalRecord?, dateLabel: String, russian: Boolean = false): String {
        if (record == null) return "—"
        return if (russian) {
            "${record.completedRounds} заходов · $dateLabel · ${record.sessions} сеансов"
        } else {
            "${record.completedRounds} rounds · $dateLabel · ${record.sessions} sessions"
        }
    }
}
