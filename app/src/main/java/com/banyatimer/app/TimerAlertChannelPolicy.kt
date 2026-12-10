package com.banyatimer.app

import java.security.MessageDigest

/** Stable, collision-resistant Android notification channel identity. */
internal object TimerAlertChannelPolicy {
    fun channelId(soundUri: String?, audio: Boolean, vibration: Boolean): String {
        val soundKey = if (!audio) {
            "silent"
        } else {
            val identity = soundUri ?: "default"
            val digest = MessageDigest.getInstance("SHA-256")
                .digest(identity.toByteArray(Charsets.UTF_8))
            digest.take(12).joinToString("") { "%02x".format(it.toInt() and 0xff) }
        }
        return "banyatimer_alert_${soundKey}_${if (vibration) "vibrate" else "still"}"
    }
}
