package com.banyatimer.app

import org.json.JSONObject

/** Stable JSON representation shared by the Activity, alarm receiver and boot receiver. */
internal object TimerStateCodec {
    fun encode(state: SessionState): String = JSONObject()
        .put("heat_minutes", state.heatMinutes)
        .put("rest_minutes", state.restMinutes)
        .put("rounds", state.rounds)
        .put("current_round", state.currentRound)
        .put("is_heat", state.isHeat)
        .put("is_running", state.isRunning)
        .put("started_at", state.startedAtEpochMs)
        .put("deadline", state.deadlineEpochMs)
        .put("remaining_ms", state.remainingMs)
        .toString()

    fun decode(payload: String): SessionState {
        val json = JSONObject(payload)
        val state = SessionState(
            heatMinutes = json.getInt("heat_minutes"),
            restMinutes = json.getInt("rest_minutes"),
            rounds = json.getInt("rounds"),
            currentRound = json.getInt("current_round"),
            isHeat = json.getBoolean("is_heat"),
            isRunning = json.getBoolean("is_running"),
            startedAtEpochMs = json.getLong("started_at"),
            deadlineEpochMs = json.getLong("deadline"),
            remainingMs = json.getLong("remaining_ms")
        )
        require(state.heatMinutes in 1..60 && state.restMinutes in 1..60)
        require(state.rounds in 1..12 && state.currentRound in 1..state.rounds)
        require(state.startedAtEpochMs >= 0L && state.deadlineEpochMs >= 0L && state.remainingMs >= 0L)
        require(!state.isRunning || state.deadlineEpochMs > 0L)
        return state
    }
}
