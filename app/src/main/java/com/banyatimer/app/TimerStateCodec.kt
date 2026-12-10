package com.banyatimer.app

/** Stable JSON representation shared by the Activity, alarm receiver and boot receiver. */
internal object TimerStateCodec {
    fun encode(state: SessionState): String = """{"heat_minutes":${state.heatMinutes},"rest_minutes":${state.restMinutes},"rounds":${state.rounds},"current_round":${state.currentRound},"is_heat":${state.isHeat},"is_running":${state.isRunning},"started_at":${state.startedAtEpochMs},"deadline":${state.deadlineEpochMs},"remaining_ms":${state.remainingMs}}"""

    fun decode(payload: String): SessionState {
        fun number(key: String): Long = Regex("\\\"$key\\\"\\s*:\\s*(-?\\d+)").find(payload)
            ?.groupValues?.get(1)?.toLongOrNull() ?: throw IllegalArgumentException("Missing or invalid timer field: $key")
        fun int(key: String): Int = number(key).also { require(it in Int.MIN_VALUE.toLong()..Int.MAX_VALUE.toLong()) }.toInt()
        fun boolean(key: String): Boolean = Regex("\\\"$key\\\"\\s*:\\s*(true|false)", RegexOption.IGNORE_CASE)
            .find(payload)?.groupValues?.get(1)?.toBooleanStrictOrNull()
            ?: throw IllegalArgumentException("Missing or invalid timer field: $key")
        val state = SessionState(
            heatMinutes = int("heat_minutes"), restMinutes = int("rest_minutes"),
            rounds = int("rounds"), currentRound = int("current_round"),
            isHeat = boolean("is_heat"), isRunning = boolean("is_running"),
            startedAtEpochMs = number("started_at"), deadlineEpochMs = number("deadline"),
            remainingMs = number("remaining_ms")
        )
        require(state.heatMinutes in 1..60 && state.restMinutes in 1..60)
        require(state.rounds in 1..12 && state.currentRound in 1..state.rounds)
        require(state.startedAtEpochMs >= 0L && state.deadlineEpochMs >= 0L && state.remainingMs >= 0L)
        require(!state.isRunning || state.deadlineEpochMs > 0L)
        return state
    }
}
