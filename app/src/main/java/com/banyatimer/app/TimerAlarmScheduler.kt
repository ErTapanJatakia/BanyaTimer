package com.banyatimer.app

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Best-effort Doze-compatible phase wake-up. The persisted deadline remains the source
 * of truth; alarms only prompt reconciliation and are never used as the countdown clock.
 */
object TimerAlarmScheduler {
    private const val ACTION_PHASE_DEADLINE = "com.banyatimer.app.PHASE_DEADLINE"
    private const val REQUEST_CODE = 4107

    fun schedule(context: Context, deadlineEpochMs: Long) {
        if (deadlineEpochMs <= 0L) return
        val manager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        manager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            deadlineEpochMs,
            pendingIntent(context)
        )
    }

    fun cancel(context: Context) {
        val manager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        manager.cancel(pendingIntent(context))
    }

    private fun pendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, TimerAlarmReceiver::class.java).setAction(ACTION_PHASE_DEADLINE)
        return PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

}

class TimerAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val prefs = context.getSharedPreferences("banyatimer_session", Context.MODE_PRIVATE)
        val isRunning = prefs.getBoolean("is_running", false)
        val deadline = prefs.getLong("deadline", 0L)
        if (!isRunning || deadline <= 0L) {
            TimerAlarmScheduler.cancel(context)
            return
        }

        val heatMinutes = prefs.getInt("heat_minutes", 10)
        val restMinutes = prefs.getInt("rest_minutes", 5)
        val rounds = prefs.getInt("rounds", 3)
        val currentRound = prefs.getInt("current_round", 1)
        if (heatMinutes !in 1..60 || restMinutes !in 1..60 || rounds !in 1..12 || currentRound !in 1..rounds) {
            prefs.edit()
                .putBoolean("is_running", false)
                .putLong("deadline", 0L)
                .putLong("remaining_ms", (heatMinutes.coerceIn(1, 60) * 60_000L))
                .putBoolean("recovery_warning_pending", true)
                .apply()
            TimerAlarmScheduler.cancel(context)
            return
        }
        val state = SessionState(
            heatMinutes = heatMinutes,
            restMinutes = restMinutes,
            rounds = rounds,
            currentRound = currentRound,
            isHeat = prefs.getBoolean("is_heat", true),
            isRunning = true,
            startedAtEpochMs = prefs.getLong("started_at", 0L),
            deadlineEpochMs = deadline,
            remainingMs = prefs.getLong("remaining_ms", 0L)
        )
        val now = System.currentTimeMillis()
        val store = SessionStore(context)
        try { store.recordElapsedEvents(state, now) } finally { store.close() }
        val recovered = SessionClock.reconcile(state, now)
        prefs.edit()
            .putInt("heat_minutes", recovered.heatMinutes)
            .putInt("rest_minutes", recovered.restMinutes)
            .putInt("rounds", recovered.rounds)
            .putInt("current_round", recovered.currentRound)
            .putBoolean("is_heat", recovered.isHeat)
            .putBoolean("is_running", recovered.isRunning)
            .putLong("started_at", recovered.startedAtEpochMs)
            .putLong("deadline", recovered.deadlineEpochMs)
            .putLong("remaining_ms", recovered.remainingMs)
            .apply()

        if (recovered.isRunning) {
            TimerAlarmScheduler.schedule(context, recovered.deadlineEpochMs)
            if (recovered.isHeat != state.isHeat || recovered.currentRound != state.currentRound) {
                TimerAlerts.showPhase(context, recovered.isHeat, recovered.currentRound, recovered.rounds)
            }
        } else if (recovered.remainingMs == 0L && recovered.startedAtEpochMs > 0L) {
            // MainActivity commits the completed session to SQLite when next opened.
            prefs.edit().putBoolean("completion_pending", true).commit()
            TimerAlerts.showCompleted(context, recovered.rounds)
            TimerAlarmScheduler.cancel(context)
        } else {
            if (recovered.startedAtEpochMs > 0L && recovered.remainingMs > 0L) {
                prefs.edit().putBoolean("recovery_warning_pending", true).apply()
            }
            TimerAlarmScheduler.cancel(context)
        }
    }
}
