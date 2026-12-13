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

        val completed = AtomicBoolean(false)
        val handler = Handler(Looper.getMainLooper())
        val timeout = Runnable { finishOnce(completed, onComplete) }
        handler.postDelayed(timeout, MAX_PLAYBACK_MS)

        fun finish() {
            if (completed.compareAndSet(false, true)) {
                handler.removeCallbacks(timeout)
                runCatching { onComplete() }
            }
        }

        fun start(uri: Uri?, mayFallback: Boolean) {
            if (completed.get()) return
            val player = MediaPlayer()
            fun release() {
                runCatching { player.setOnCompletionListener(null) }
                runCatching { player.setOnErrorListener(null) }
                runCatching { player.setOnPreparedListener(null) }
                runCatching { player.release() }
            }
            fun fallbackOrFinish() {
                release()
                if (mayFallback) {
                    val fallback = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                    if (fallback != null && fallback != uri) start(fallback, false) else finish()
                } else {
                    finish()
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
                if (uri == null) {
                    fallbackOrFinish()
                    return
                }
                player.setDataSource(context.applicationContext, uri)
                player.setOnCompletionListener {
                    release()
                    finish()
                }
                player.setOnErrorListener { _, _, _ ->
                    fallbackOrFinish()
                    true
                }
                player.setOnPreparedListener { prepared ->
                    if (!completed.get()) {
                        runCatching { prepared.start() }.onFailure { fallbackOrFinish() }
                    } else {
                        release()
                    }
                }
                player.prepareAsync()
            } catch (_: Exception) {
                fallbackOrFinish()
            }
        }

        start(selectedUri ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION), selectedUri != null)
    }

    private fun finishOnce(completed: AtomicBoolean, onComplete: () -> Unit) {
        if (completed.compareAndSet(false, true)) runCatching { onComplete() }
    }

    private const val MAX_PLAYBACK_MS = 7_500L
}
