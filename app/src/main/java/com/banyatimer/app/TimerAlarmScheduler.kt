package com.banyatimer.app

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build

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

    internal fun isPhaseDeadline(action: String?) = action == ACTION_PHASE_DEADLINE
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

        val state = SessionState(
            heatMinutes = prefs.getInt("heat_minutes", 10),
            restMinutes = prefs.getInt("rest_minutes", 5),
            rounds = prefs.getInt("rounds", 3),
            currentRound = prefs.getInt("current_round", 1),
            isHeat = prefs.getBoolean("is_heat", true),
            isRunning = true,
            startedAtEpochMs = prefs.getLong("started_at", 0L),
            deadlineEpochMs = deadline,
            remainingMs = prefs.getLong("remaining_ms", 0L)
        )
        val recovered = SessionClock.reconcile(state, System.currentTimeMillis())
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
        } else if (recovered.remainingMs == 0L && recovered.startedAtEpochMs > 0L) {
            // MainActivity commits the completed session to SQLite when next opened.
            prefs.edit().putBoolean("completion_pending", true).apply()
            TimerAlarmScheduler.cancel(context)
        } else {
            TimerAlarmScheduler.cancel(context)
        }
    }
}
