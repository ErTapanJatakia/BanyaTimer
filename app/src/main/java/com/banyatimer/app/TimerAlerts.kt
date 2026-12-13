package com.banyatimer.app

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.content.pm.PackageManager
import java.util.Locale

object TimerAlerts {
    private const val ID = 5201

    private fun language(context: Context): String {
        val saved = context.getSharedPreferences("banyatimer_settings", Context.MODE_PRIVATE)
            .getString("language", null)
        return LanguagePreferencePolicy.resolve(saved, Locale.getDefault())
    }

    fun showPhase(context: Context, isHeat: Boolean, round: Int, total: Int, onAudioComplete: () -> Unit = {}) {
        val p = context.getSharedPreferences("banyatimer_alerts", Context.MODE_PRIVATE)
        val ru = language(context) == "ru"
        val legacyReminders = p.getBoolean("reminders_enabled", true)
        val coolingEnabled = ReminderPreferencesPolicy.isEnabled(
            if (p.contains("cooling_reminders_enabled")) p.getBoolean("cooling_reminders_enabled", true) else null,
            legacyReminders
        )
        val hydrationEnabled = ReminderPreferencesPolicy.isEnabled(
            if (p.contains("hydration_reminders_enabled")) p.getBoolean("hydration_reminders_enabled", true) else null,
            legacyReminders
        )
        val title = if (isHeat) {
            if (ru) "Пора в парную" else "Heat round"
        } else {
            if (coolingEnabled) {
                if (ru) "Время охладиться" else "Cooling break"
            } else {
                if (ru) "Время отдыха" else "Rest phase"
            }
        }
        val body = if (isHeat) {
            if (ru) "Заход $round из $total. Прислушивайтесь к самочувствию."
            else "Round $round of $total. Listen to how you feel."
        } else {
            ReminderPreferencesPolicy.restPrompt(coolingEnabled, hydrationEnabled, ru)
                .ifBlank { if (ru) "Заход $round из $total" else "Round $round of $total" }
        }
        announceIfEnabled(context, p, title, body, ru)
        if (!p.getBoolean("notifications_enabled", true)) return
        post(context, title, body, p.getBoolean("audio_enabled", true),
            p.getBoolean("vibration_enabled", true), selectedSound(p), p.getInt("volume_percent", AlertVolumePolicy.DEFAULT_PERCENT), onAudioComplete)
    }

    fun showCompleted(context: Context, rounds: Int, onAudioComplete: () -> Unit = {}) {
        val p = context.getSharedPreferences("banyatimer_alerts", Context.MODE_PRIVATE)
        val ru = language(context) == "ru"
        val title = if (ru) "Сеанс завершён" else "Session complete"
        val body = if (ru) "Завершено заходов: $rounds" else "$rounds rounds completed"
        announceIfEnabled(context, p, title, body, ru)
        if (!p.getBoolean("notifications_enabled", true)) return
        post(context, title, body, p.getBoolean("audio_enabled", true),
            p.getBoolean("vibration_enabled", true), selectedSound(p), p.getInt("volume_percent", AlertVolumePolicy.DEFAULT_PERCENT), onAudioComplete)
    }

    private fun announceIfEnabled(
        context: Context,
        preferences: android.content.SharedPreferences,
        title: String,
        body: String,
        russian: Boolean
    ) {
        if (preferences.getBoolean("voice_enabled", false)) {
            VoiceAnnouncements.speak(
                context, "$title. $body",
                if (russian) Locale.forLanguageTag("ru") else Locale.forLanguageTag("en"),
                AlertVolumePolicy.gain(preferences.getInt("volume_percent", AlertVolumePolicy.DEFAULT_PERCENT))
            )
        }
    }

    private fun selectedSound(preferences: android.content.SharedPreferences): Uri? =
        preferences.getString("custom_sound_uri", null)?.let {
            runCatching { Uri.parse(it) }.getOrNull()
        }

    private fun post(
        context: Context,
        title: String,
        body: String,
        audio: Boolean,
        vibration: Boolean,
        customSound: Uri?,
        volumePercent: Int,
        onAudioComplete: () -> Unit
    ) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val runtimePermissionGranted = Build.VERSION.SDK_INT < 33 ||
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        val appNotificationsEnabled = Build.VERSION.SDK_INT < 24 || manager.areNotificationsEnabled()
        if (!NotificationDeliveryPolicy.shouldPost(
                Build.VERSION.SDK_INT, runtimePermissionGranted, appNotificationsEnabled
            )) {
            if (audio) TimerAlertAudio.play(context, customSound, volumePercent, onAudioComplete) else onAudioComplete()
            return
        }
        // Playback is app-owned so its gain can be controlled independently. Keep the
        // notification itself silent to avoid duplicate sound and immutable channel volume.
        val channel = TimerAlertChannelPolicy.channelId(null, false, vibration)
        if (Build.VERSION.SDK_INT >= 26 && manager.getNotificationChannel(channel) == null) {
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            val ch = NotificationChannel(channel, "BanyaTimer timer alerts", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Phase changes, cooling breaks and session completion"
                enableVibration(vibration)
                setSound(null, attrs)
            }
            manager.createNotificationChannel(ch)
        }
        val open = PendingIntent.getActivity(
            context, ID,
            Intent(context, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val builder = if (Build.VERSION.SDK_INT >= 26) {
            Notification.Builder(context, channel)
        } else {
            Notification.Builder(context).apply {
                setSound(null)
                setVibrate(if (vibration) longArrayOf(0L, 250L, 150L, 250L) else longArrayOf(0L))
            }
        }
        val notification = builder
            .setSmallIcon(R.drawable.ic_banyatimer_mark)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(Notification.BigTextStyle().bigText(body))
            .setContentIntent(open)
            .setAutoCancel(true)
            // Keep timer alerts eligible for Android's normal companion/wearable notification routing.
            .setLocalOnly(!NotificationDeliveryPolicy.shouldForwardToCompanionDevices(localOnly = false))
            .setCategory(Notification.CATEGORY_ALARM)
            .setPriority(Notification.PRIORITY_HIGH)
            .build()
        try {
            manager.notify(ID, notification)
        } catch (_: SecurityException) {
            // Notification permission can be denied; timer state remains local.
        }
        if (audio) TimerAlertAudio.play(context, customSound, volumePercent, onAudioComplete)
        else onAudioComplete()
    }
}
