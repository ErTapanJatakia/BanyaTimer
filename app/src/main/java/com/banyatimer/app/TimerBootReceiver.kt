package com.banyatimer.app

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** Re-arms the encrypted persisted phase deadline after Android finishes booting. */
class TimerBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != Intent.ACTION_BOOT_COMPLETED) return
        val state = try { TimerStatePersistence.load(context) } catch (_: Exception) { null }
        if (state?.isRunning == true) TimerAlarmScheduler.schedule(context, state.deadlineEpochMs)
    }
}
