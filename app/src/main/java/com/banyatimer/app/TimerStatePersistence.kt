package com.banyatimer.app

import android.content.Context

/** Shared encrypted timer-state access for alarm and boot components outside MainActivity. */
internal object TimerStatePersistence {
    private const val PREFS = "banyatimer_session"
    private const val KEY = "state_v1"
    private const val KEY_ALIAS = "banyatimer.session.state.v1"
    private val LEGACY_KEYS = arrayOf(
        "heat_minutes", "rest_minutes", "rounds", "current_round", "is_heat",
        "is_running", "started_at", "deadline", "remaining_ms"
    )

    fun load(context: Context): SessionState? {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val secure = SecureLocalStorage(prefs, KEY_ALIAS)
        secure.readString(KEY)?.let { return TimerStateCodec.decode(it) }

        // One-time compatibility path for installs upgraded before MainActivity has opened.
        if (!LEGACY_KEYS.any(prefs::contains)) return null
        val heat = prefs.getInt("heat_minutes", 10)
        val rest = prefs.getInt("rest_minutes", 5)
        val rounds = prefs.getInt("rounds", 3)
        val state = try {
            SessionState(
                heatMinutes = heat,
                restMinutes = rest,
                rounds = rounds,
                currentRound = prefs.getInt("current_round", 1),
                isHeat = prefs.getBoolean("is_heat", true),
                isRunning = prefs.getBoolean("is_running", false),
                startedAtEpochMs = prefs.getLong("started_at", 0L),
                deadlineEpochMs = prefs.getLong("deadline", 0L),
                remainingMs = prefs.getLong("remaining_ms", heat.coerceIn(1, 60) * 60_000L)
            ).also { TimerStateCodec.decode(TimerStateCodec.encode(it)) }
        } catch (error: Exception) {
            throw IllegalStateException("Legacy timer state is invalid and was preserved.", error)
        }
        secure.writeString(KEY, TimerStateCodec.encode(state))
        check(prefs.edit().remove("heat_minutes").remove("rest_minutes").remove("rounds")
            .remove("current_round").remove("is_heat").remove("is_running")
            .remove("started_at").remove("deadline").remove("remaining_ms").commit()) {
            "Timer state was encrypted, but its legacy plaintext copy could not be cleared."
        }
        return state
    }

    fun save(context: Context, state: SessionState) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        SecureLocalStorage(prefs, KEY_ALIAS).writeString(KEY, TimerStateCodec.encode(state))
    }
}
