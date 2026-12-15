package com.banyatimer.app

/** Aggregate for a half-open, user-local calendar period. */
internal data class SessionPeriodSummary(
    val sessions: Long,
    val completedRounds: Long,
    val plannedMinutes: Long
) {
    init {
        require(sessions >= 0L && completedRounds >= 0L && plannedMinutes >= 0L)
    }
}
