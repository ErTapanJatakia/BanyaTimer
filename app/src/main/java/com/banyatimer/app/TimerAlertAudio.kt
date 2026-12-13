package com.banyatimer.app

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.Handler
import android.os.Looper
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Plays app-owned alert audio with an app-level gain control.
 * Android's notification channel is kept silent so the same alert is not played twice.
 */
internal object TimerAlertAudio {
    fun play(
        context: Context,
        selectedUri: Uri?,
        volumePercent: Int,
        onComplete: () -> Unit = {}
    ) {
        val gain = AlertVolumePolicy.gain(volumePercent)
        if (gain <= 0f) {
            onComplete()
            return
        }
        val player = MediaPlayer()
        val completed = AtomicBoolean(false)
        fun finish() {
            if (completed.compareAndSet(false, true)) {
                runCatching { player.setOnCompletionListener(null) }
                runCatching { player.setOnErrorListener(null) }
                runCatching { player.release() }
                runCatching { onComplete() }
            }
        }
        try {
            player.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            player.setVolume(gain, gain)
            val uri = selectedUri ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            if (uri == null) {
                finish()
                return
            }
            player.setDataSource(context.applicationContext, uri)
            player.setOnCompletionListener { finish() }
            player.setOnErrorListener { _, _, _ -> finish(); true }
            player.setOnPreparedListener { prepared ->
                if (!completed.get()) runCatching { prepared.start() }.onFailure { finish() }
            }
            player.prepareAsync()
            // A bounded receiver lifetime protects Android's broadcast execution budget.
            Handler(Looper.getMainLooper()).postDelayed({ finish() }, MAX_PLAYBACK_MS)
        } catch (_: Exception) {
            finish()
        }
    }

    private const val MAX_PLAYBACK_MS = 10_000L
}
