package com.banyatimer.app

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** Re-arms the encrypted persisted phase deadline after Android finishes booting. */
class TimerBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != Intent.ACTION_BOOT_COMPLETED) return
        val state = try {
            TimerStatePersistence.load(context)
        } catch (_: Exception) {
            context.getSharedPreferences("banyatimer_session", Context.MODE_PRIVATE).edit()
                .putBoolean("recovery_warning_pending", true)
                .apply()
            null
        }
        if (state?.isRunning == true && !TimerAlarmScheduler.schedule(context, state.deadlineEpochMs)) {
            context.getSharedPreferences("banyatimer_session", Context.MODE_PRIVATE).edit()
                .putBoolean("recovery_warning_pending", true)
                .apply()
        }
    }
}
