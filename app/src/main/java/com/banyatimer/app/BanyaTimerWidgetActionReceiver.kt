package com.banyatimer.app

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Handles only the explicit, app-owned widget PendingIntent.
 * This receiver is non-exported in the manifest so other applications cannot
 * forge a widget toggle broadcast to start, pause or alter a timer.
 */
class BanyaTimerWidgetActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != BanyaTimerWidgetProvider.ACTION_TOGGLE) return
        val now = System.currentTimeMillis()
        try {
            val preferences = context.getSharedPreferences("banyatimer_settings", Context.MODE_PRIVATE)
            val state = TimerStatePersistence.load(context) ?: SessionClock.create(
                preferences.getInt("heat_minutes", 10).coerceIn(1, 60),
                preferences.getInt("rest_minutes", 5).coerceIn(1, 60),
                preferences.getInt("rounds", 3).coerceIn(1, 12)
            )
            if (state.isRunning) {
                val current = SessionClock.reconcile(state, now)
                if (current.isRunning) {
                    TimerStatePersistence.save(context, SessionClock.pause(current, now))
                    TimerAlarmScheduler.cancel(context)
                } else {
                    TimerStatePersistence.save(context, current)
                    context.getSharedPreferences("banyatimer_session", Context.MODE_PRIVATE)
                        .edit().putBoolean("completion_pending", true).commit()
                    TimerAlarmScheduler.cancel(context)
                }
            } else if (state.startedAtEpochMs > 0L && state.remainingMs == 0L) {
                context.startActivity(
                    Intent(context, MainActivity::class.java)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                )
            } else {
                val started = SessionClock.start(state, now)
                TimerStatePersistence.save(context, started)
                TimerAlarmScheduler.schedule(context, started.deadlineEpochMs)
            }
        } catch (_: Exception) {
            // Keep the widget interaction fail-safe; never expose exception details.
        }
        BanyaTimerWidgetProvider.updateAll(context)
    }
}
