package com.banyatimer.app

/**
 * Durable wall-clock timer state. The deadline is persisted independently of Activity
 * lifetime so a killed/recreated process can reconstruct the correct phase and remainder.
 */
data class SessionState(
    val heatMinutes: Int,
    val restMinutes: Int,
    val rounds: Int,
    val currentRound: Int = 1,
    val isHeat: Boolean = true,
    val isRunning: Boolean = false,
    val startedAtEpochMs: Long = 0L,
    val deadlineEpochMs: Long = 0L,
    val remainingMs: Long = heatMinutes * 60_000L,
    val customPhases: List<CustomSessionPhase> = emptyList()
)

object SessionClock {
    fun create(heatMinutes: Int, restMinutes: Int, rounds: Int): SessionState {
        require(heatMinutes in 1..60) { "Heat duration must be between 1 and 60 minutes" }
        require(restMinutes in 1..60) { "Rest duration must be between 1 and 60 minutes" }
        require(rounds in 1..12) { "Round count must be between 1 and 12" }
        return SessionState(heatMinutes, restMinutes, rounds)
    }

    fun createCustom(sequence: CustomSessionSequence): SessionState {
        sequence.validate()
        val first = sequence.phases.first()
        return SessionState(
            heatMinutes = sequence.phases.firstOrNull { it.type == CustomPhaseType.HEAT }?.minutes ?: first.minutes,
            restMinutes = sequence.phases.firstOrNull { it.type == CustomPhaseType.REST }?.minutes ?: first.minutes,
            rounds = sequence.phases.size,
            currentRound = 1,
            isHeat = first.type == CustomPhaseType.HEAT,
            remainingMs = first.minutes * 60_000L,
            customPhases = sequence.phases.toList()
        )
    }

    fun remainingMs(state: SessionState, nowEpochMs: Long): Long =
        if (state.isRunning) (state.deadlineEpochMs - nowEpochMs).coerceAtLeast(0L)
        else state.remainingMs.coerceAtLeast(0L)

    fun start(state: SessionState, nowEpochMs: Long): SessionState {
        if (state.isRunning) return state
        val remaining = state.remainingMs.takeIf { it > 0L } ?: phaseDuration(state)
        return state.copy(
            isRunning = true,
            startedAtEpochMs = state.startedAtEpochMs.takeIf { it > 0L } ?: nowEpochMs,
            deadlineEpochMs = nowEpochMs + remaining,
            remainingMs = remaining
        )
    }

    fun pause(state: SessionState, nowEpochMs: Long): SessionState {
        if (!state.isRunning) return state
        return state.copy(
            isRunning = false,
            deadlineEpochMs = 0L,
            remainingMs = remainingMs(state, nowEpochMs)
        )
    }

    /**
     * Advances through every phase whose deadline elapsed while the app was backgrounded
     * or its process was absent. Deadlines are advanced from the previous deadline rather
     * than from "now", preventing accumulated drift after delayed process restoration.
     */
    fun reconcile(state: SessionState, nowEpochMs: Long): SessionState {
        if (!state.isRunning) return state
        if (state.deadlineEpochMs <= 0L) {
            // A running state without a valid deadline cannot be counted down safely.
            // Recover it as paused with the current phase's full duration instead of
            // allowing a zero-duration ticker to recursively restart forever.
            return state.copy(
                isRunning = false,
                deadlineEpochMs = 0L,
                remainingMs = phaseDuration(state)
            )
        }
        var next = state
        var deadline = state.deadlineEpochMs
        while (next.isRunning && deadline <= nowEpochMs) {
            if (next.customPhases.isNotEmpty()) {
                if (next.currentRound < next.customPhases.size) {
                    val following = next.customPhases[next.currentRound]
                    val duration = following.minutes * 60_000L
                    next = next.copy(currentRound = next.currentRound + 1, isHeat = following.type == CustomPhaseType.HEAT, remainingMs = duration)
                    deadline += duration
                } else {
                    next = next.copy(isRunning = false, deadlineEpochMs = 0L, remainingMs = 0L)
                }
            } else if (next.isHeat) {
                next = next.copy(isHeat = false, remainingMs = next.restMinutes * 60_000L)
                deadline += next.restMinutes * 60_000L
            } else if (next.currentRound < next.rounds) {
                next = next.copy(currentRound = next.currentRound + 1, isHeat = true, remainingMs = next.heatMinutes * 60_000L)
                deadline += next.heatMinutes * 60_000L
            } else {
                next = next.copy(isRunning = false, deadlineEpochMs = 0L, remainingMs = 0L)
            }
        }
        return if (next.isRunning) {
            next.copy(deadlineEpochMs = deadline, remainingMs = (deadline - nowEpochMs).coerceAtLeast(0L))
        } else next
    }

    fun skipPhase(state: SessionState, nowEpochMs: Long): SessionState {
        val current = if (state.isRunning) reconcile(state, nowEpochMs) else state
        if (!current.isRunning && current.remainingMs == 0L) return current
        val next = when {
            current.customPhases.isNotEmpty() && current.currentRound < current.customPhases.size -> {
                val following = current.customPhases[current.currentRound]
                current.copy(currentRound = current.currentRound + 1, isHeat = following.type == CustomPhaseType.HEAT, remainingMs = following.minutes * 60_000L)
            }
            current.customPhases.isNotEmpty() -> current.copy(isRunning = false, deadlineEpochMs = 0L, remainingMs = 0L)
            current.isHeat -> current.copy(isHeat = false, remainingMs = current.restMinutes * 60_000L)
            current.currentRound < current.rounds -> current.copy(
                currentRound = current.currentRound + 1,
                isHeat = true,
                remainingMs = current.heatMinutes * 60_000L
            )
            else -> current.copy(isRunning = false, deadlineEpochMs = 0L, remainingMs = 0L)
        }
        return if (current.isRunning && next.isRunning) {
            next.copy(deadlineEpochMs = nowEpochMs + next.remainingMs)
        } else next
    }

    fun addRound(state: SessionState): SessionState {
        require(state.customPhases.isEmpty()) { "Custom sequences have a fixed number of phases" }
        require(state.rounds < 12) { "Maximum of 12 rounds reached" }
        return state.copy(rounds = state.rounds + 1)
    }

    private fun phaseDuration(state: SessionState): Long =
        state.customPhases.getOrNull(state.currentRound - 1)?.minutes?.times(60_000L)
            ?: (if (state.isHeat) state.heatMinutes else state.restMinutes) * 60_000L
}
