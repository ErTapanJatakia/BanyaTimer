package com.banyatimer.app

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** Persisted encrypted deadlines are authoritative; alarms only prompt reconciliation. */
object TimerAlarmScheduler {
    private const val ACTION_PHASE_DEADLINE = "com.banyatimer.app.PHASE_DEADLINE"
    private const val REQUEST_CODE = 4107
    private const val SESSION_PREFS = "banyatimer_session"

    /** Returns false and records a local diagnostic instead of crashing timer callers. */
    fun schedule(context: Context, deadlineEpochMs: Long): Boolean {
        if (deadlineEpochMs <= 0L) {
            recordFailure(context)
            return false
        }
        return try {
            val manager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, deadlineEpochMs, pendingIntent(context))
            context.getSharedPreferences(SESSION_PREFS, Context.MODE_PRIVATE).edit()
                .putBoolean("alarm_schedule_failed", false)
                .remove("alarm_schedule_failure_at")
                .apply()
            true
        } catch (_: Exception) {
            recordFailure(context)
            false
        }
    }

    fun cancel(context: Context) {
        try {
            (context.getSystemService(Context.ALARM_SERVICE) as AlarmManager).cancel(pendingIntent(context))
        } catch (_: Exception) {
            context.getSharedPreferences(SESSION_PREFS, Context.MODE_PRIVATE).edit()
                .putBoolean("alarm_cancel_failed", true)
                .apply()
        }
    }

    private fun recordFailure(context: Context) {
        context.getSharedPreferences(SESSION_PREFS, Context.MODE_PRIVATE).edit()
            .putBoolean("alarm_schedule_failed", true)
            .putLong("alarm_schedule_failure_at", System.currentTimeMillis())
            .apply()
    }

    private fun pendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, TimerAlarmReceiver::class.java).setAction(ACTION_PHASE_DEADLINE)
        return PendingIntent.getBroadcast(context, REQUEST_CODE, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }
}

class TimerAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val state = try {
            TimerStatePersistence.load(context)
        } catch (_: Exception) {
            markRecoveryWarning(context)
            TimerAlarmScheduler.cancel(context)
            return
        }
        if (state == null || !state.isRunning || state.deadlineEpochMs <= 0L) {
            TimerAlarmScheduler.cancel(context)
            return
        }

        try {
            val now = System.currentTimeMillis()
            val store = SessionStore(context)
            try {
                store.recordElapsedEvents(state, now)
            } finally {
                store.close()
            }
            val recovered = SessionClock.reconcile(state, now)
            TimerStatePersistence.save(context, recovered)
            BanyaTimerWidgetProvider.updateAll(context)
            if (recovered.isRunning) {
                TimerAlarmScheduler.schedule(context, recovered.deadlineEpochMs)
                if (recovered.isHeat != state.isHeat || recovered.currentRound != state.currentRound) {
                    val pending = goAsync()
                    TimerAlerts.showPhase(context, recovered.isHeat, recovered.currentRound, recovered.rounds) { pending.finish() }
                }
            } else if (recovered.remainingMs == 0L && recovered.startedAtEpochMs > 0L) {
                context.getSharedPreferences("banyatimer_session", Context.MODE_PRIVATE).edit()
                    .putBoolean("completion_pending", true).commit()
                val pending = goAsync()
                TimerAlerts.showCompleted(context, recovered.rounds) { pending.finish() }
                TimerAlarmScheduler.cancel(context)
            } else {
                if (recovered.startedAtEpochMs > 0L && recovered.remainingMs > 0L) {
                    markRecoveryWarning(context)
                }
                TimerAlarmScheduler.cancel(context)
            }
        } catch (_: Exception) {
            // Preserve the persisted deadline and retry reconciliation once; never crash the receiver.
            context.getSharedPreferences("banyatimer_session", Context.MODE_PRIVATE).edit()
                .putBoolean("alarm_recovery_warning_pending", true)
                .apply()
            TimerAlarmScheduler.schedule(context, System.currentTimeMillis() + 60_000L)
        }
    }

    private fun markRecoveryWarning(context: Context) {
        context.getSharedPreferences("banyatimer_session", Context.MODE_PRIVATE).edit()
            .putBoolean("recovery_warning_pending", true)
            .apply()
    }
}
