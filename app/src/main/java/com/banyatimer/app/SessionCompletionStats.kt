package com.banyatimer.app

/** Non-sensitive aggregate counts for the post-session recap. */
internal data class SessionCompletionStats(
    val observationCount: Int,
    val phaseEventCount: Int,
    val completedPhaseCount: Int,
    val skippedPhaseCount: Int
) {
    init {
        require(observationCount >= 0)
        require(phaseEventCount >= 0)
        require(completedPhaseCount >= 0)
        require(skippedPhaseCount >= 0)
        require(completedPhaseCount + skippedPhaseCount <= phaseEventCount)
    }
}

internal object SessionCompletionStatsFormatter {
    fun format(stats: SessionCompletionStats, russian: Boolean): String {
        val parts = mutableListOf<String>()
        if (stats.observationCount > 0) {
            parts += if (russian) "Записей в журнале: ${stats.observationCount}" else "Journal entries: ${stats.observationCount}"
        }
        if (stats.phaseEventCount > 0) {
            val phaseSummary = when {
                russian && stats.skippedPhaseCount > 0 -> "${stats.phaseEventCount} событий этапов (${stats.completedPhaseCount} завершено, ${stats.skippedPhaseCount} пропущено)"
                russian -> "${stats.phaseEventCount} событий этапов (${stats.completedPhaseCount} завершено)"
                stats.skippedPhaseCount > 0 -> "${stats.phaseEventCount} phase events (${stats.completedPhaseCount} completed, ${stats.skippedPhaseCount} skipped)"
                else -> "${stats.phaseEventCount} phase events (${stats.completedPhaseCount} completed)"
            }
            parts += phaseSummary
        }
        return parts.joinToString(" · ")
    }
}
