package com.banyatimer.app

import android.annotation.SuppressLint
import androidx.annotation.RequiresApi
import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import java.util.Locale

/** Native Quick Settings control backed by the same encrypted deadline state as the app. */
@RequiresApi(Build.VERSION_CODES.N)
class BanyaTimerTileService : TileService() {
    override fun onStartListening() {
        super.onStartListening()
        BanyaTimerWidgetProvider.updateAll(this)
        refreshTile()
    }

    override fun onClick() {
        super.onClick()
        val now = System.currentTimeMillis()
        val prefs = getSharedPreferences("banyatimer_settings", MODE_PRIVATE)
        val state = try {
            TimerStatePersistence.load(this) ?: SessionClock.create(
                prefs.getInt("heat_minutes", 10).coerceIn(1, 60),
                prefs.getInt("rest_minutes", 5).coerceIn(1, 60),
                prefs.getInt("rounds", 3).coerceIn(1, 12)
            )
        } catch (_: Exception) {
            refreshTile(error = true)
            return
        }

        if (state.isRunning) {
            val reconciled = SessionClock.reconcile(state, now)
            if (reconciled.isRunning) {
                TimerStatePersistence.save(this, SessionClock.pause(reconciled, now))
                TimerAlarmScheduler.cancel(this)
            } else {
                TimerStatePersistence.save(this, reconciled)
                getSharedPreferences("banyatimer_session", MODE_PRIVATE).edit()
                    .putBoolean("completion_pending", true).commit()
                TimerAlarmScheduler.cancel(this)
                collapseToMainActivity()
            }
        } else if (state.startedAtEpochMs > 0L && state.remainingMs == 0L) {
            collapseToMainActivity()
        } else {
            val started = SessionClock.start(state, now)
            TimerStatePersistence.save(this, started)
            TimerAlarmScheduler.schedule(this, started.deadlineEpochMs)
        }
        BanyaTimerWidgetProvider.updateAll(this)
        refreshTile()
    }


    /**
     * Android 14 deprecated the Intent overload in favour of PendingIntent.
     * Keep the legacy overload only on API 24–33 for backward compatibility.
     */
    private fun collapseToMainActivity() {
        val intent = Intent(this, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val pendingIntent = PendingIntent.getActivity(
                this,
                0,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            startActivityAndCollapse(pendingIntent)
        } else {
            // The Intent overload is required for API 24–33; API 34+ uses PendingIntent above.
            @SuppressLint("StartActivityAndCollapseDeprecated")
            @Suppress("DEPRECATION")
            startActivityAndCollapse(intent)
        }
    }

    private fun refreshTile(error: Boolean = false) {
        val tile = qsTile ?: return
        val state = try { TimerStatePersistence.load(this) } catch (_: Exception) { null }
        tile.label = getString(R.string.quick_settings_tile_label)
        tile.state = if (state?.isRunning == true) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        val subtitle = when {
            error -> getString(R.string.quick_settings_tile_error)
            state == null -> getString(R.string.quick_settings_tile_ready)
            state.isRunning -> {
                val remaining = SessionClock.remainingMs(state, System.currentTimeMillis())
                val phase = if (state.isHeat) getString(R.string.heat_phase_short) else getString(R.string.rest_phase_short)
                val counter = if (state.customPhases.isNotEmpty()) {
                    getString(R.string.quick_settings_tile_phase, state.currentRound, state.rounds)
                } else {
                    getString(R.string.quick_settings_tile_round, state.currentRound, state.rounds)
                }
                "$phase · $counter · " + String.format(Locale.getDefault(), "%02d:%02d", remaining / 60_000L, (remaining / 1000L) % 60L)
            }
            state.startedAtEpochMs > 0L && state.remainingMs == 0L -> getString(R.string.quick_settings_tile_complete)
            else -> getString(R.string.quick_settings_tile_paused)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) tile.subtitle = subtitle
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) tile.contentDescription = subtitle
        tile.updateTile()
    }
}
