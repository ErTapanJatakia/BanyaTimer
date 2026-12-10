package com.banyatimer.app

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** Re-arms the persisted phase deadline after Android finishes booting. */
class TimerBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != Intent.ACTION_BOOT_COMPLETED) return
        val prefs = context.getSharedPreferences("banyatimer_session", Context.MODE_PRIVATE)
        if (prefs.getBoolean("is_running", false)) {
            TimerAlarmScheduler.schedule(context, prefs.getLong("deadline", 0L))
        }
    }
}
