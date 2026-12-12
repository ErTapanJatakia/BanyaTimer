package com.banyatimer.app

/** Localised presentation for the persisted round/phase event timeline. */
internal object SessionRoundHistoryFormatter {
    fun format(dateLabel: String, round: Int, phase: String, outcome: String, russian: Boolean): String {
        require(dateLabel.isNotBlank())
        require(round in 1..12)
        val phaseLabel = when (phase) {
            "heat" -> if (russian) "Нагрев" else "Heat"
            "rest" -> if (russian) "Отдых" else "Rest"
            else -> throw IllegalArgumentException("Unsupported phase")
        }
        val outcomeLabel = when (outcome) {
            "completed" -> if (russian) "Завершён" else "Completed"
            "skipped" -> if (russian) "Пропущен" else "Skipped"
            else -> throw IllegalArgumentException("Unsupported outcome")
        }
        val roundLabel = if (russian) "Заход" else "Round"
        return "$dateLabel · $roundLabel $round · $phaseLabel · $outcomeLabel"
    }
}
