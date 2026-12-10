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
    fun schedule(context: Context, deadlineEpochMs: Long) {
        if (deadlineEpochMs <= 0L) return
        val manager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, deadlineEpochMs, pendingIntent(context))
    }
    fun cancel(context: Context) {
        (context.getSystemService(Context.ALARM_SERVICE) as AlarmManager).cancel(pendingIntent(context))
    }
    private fun pendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, TimerAlarmReceiver::class.java).setAction(ACTION_PHASE_DEADLINE)
        return PendingIntent.getBroadcast(context, REQUEST_CODE, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }
}

class TimerAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val state = try { TimerStatePersistence.load(context) } catch (_: Exception) {
            context.getSharedPreferences("banyatimer_session", Context.MODE_PRIVATE).edit()
                .putBoolean("recovery_warning_pending", true).apply()
            TimerAlarmScheduler.cancel(context)
            return
        }
        if (state == null || !state.isRunning || state.deadlineEpochMs <= 0L) {
            TimerAlarmScheduler.cancel(context)
            return
        }
        val now = System.currentTimeMillis()
        val store = SessionStore(context)
        try { store.recordElapsedEvents(state, now) } finally { store.close() }
        val recovered = SessionClock.reconcile(state, now)
        TimerStatePersistence.save(context, recovered)
        BanyaTimerWidgetProvider.updateAll(context)
        if (recovered.isRunning) {
            TimerAlarmScheduler.schedule(context, recovered.deadlineEpochMs)
            if (recovered.isHeat != state.isHeat || recovered.currentRound != state.currentRound) {
                TimerAlerts.showPhase(context, recovered.isHeat, recovered.currentRound, recovered.rounds)
            }
        } else if (recovered.remainingMs == 0L && recovered.startedAtEpochMs > 0L) {
            context.getSharedPreferences("banyatimer_session", Context.MODE_PRIVATE).edit()
                .putBoolean("completion_pending", true).commit()
            TimerAlerts.showCompleted(context, recovered.rounds)
            TimerAlarmScheduler.cancel(context)
        } else {
            if (recovered.startedAtEpochMs > 0L && recovered.remainingMs > 0L) {
                context.getSharedPreferences("banyatimer_session", Context.MODE_PRIVATE).edit()
                    .putBoolean("recovery_warning_pending", true).apply()
            }
            TimerAlarmScheduler.cancel(context)
        }
    }
}
