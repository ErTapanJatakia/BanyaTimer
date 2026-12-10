package com.banyatimer.app

import android.app.Activity
import android.app.ActivityManager
import android.app.AlarmManager
import android.app.NotificationManager
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorManager
import android.os.Build
import android.os.PowerManager
import android.os.Vibrator
import android.os.VibratorManager

/** Local, read-only capability report. No identifiers or diagnostics leave the device. */
object DeviceDiagnostics {
    fun buildReport(activity: Activity): String {
        val packageManager = activity.packageManager
        val sensorManager = activity.getSystemService(Activity.SENSOR_SERVICE) as SensorManager
        val ambient = sensorManager.getDefaultSensor(Sensor.TYPE_AMBIENT_TEMPERATURE) != null
        val notifications = if (Build.VERSION.SDK_INT >= 33) {
            activity.checkSelfPermission("android.permission.POST_NOTIFICATIONS") == PackageManager.PERMISSION_GRANTED
        } else true
        val notificationManager = activity.getSystemService(Activity.NOTIFICATION_SERVICE) as NotificationManager
        val notificationEnabled = if (Build.VERSION.SDK_INT >= 24) notificationManager.areNotificationsEnabled() else true
        val channels = if (Build.VERSION.SDK_INT >= 26) {
            notificationManager.notificationChannels.filter { it.id.startsWith("banyatimer_alert_") }
        } else emptyList()
        val blockedChannels = if (Build.VERSION.SDK_INT >= 26) {
            channels.count { it.importance == NotificationManager.IMPORTANCE_NONE }
        } else 0
        val vibratorAvailable = try {
            if (Build.VERSION.SDK_INT >= 31) {
                (activity.getSystemService(Activity.VIBRATOR_MANAGER_SERVICE) as VibratorManager)
                    .defaultVibrator.hasVibrator()
            } else {
                (activity.getSystemService(Activity.VIBRATOR_SERVICE) as Vibrator).hasVibrator()
            }
        } catch (_: Exception) { false }
        val power = activity.getSystemService(Activity.POWER_SERVICE) as PowerManager
        val batteryExempt = power.isIgnoringBatteryOptimizations(activity.packageName)
        val batterySaver = power.isPowerSaveMode
        val deviceIdle = if (Build.VERSION.SDK_INT >= 23) power.isDeviceIdleMode else false
        val backgroundRestricted = if (Build.VERSION.SDK_INT >= 28) {
            (activity.getSystemService(Activity.ACTIVITY_SERVICE) as ActivityManager).isBackgroundRestricted
        } else null
        val alarmManager = activity.getSystemService(Activity.ALARM_SERVICE) as AlarmManager
        val exactAlarmAccess = if (Build.VERSION.SDK_INT >= 31) alarmManager.canScheduleExactAlarms() else true
        val model = listOf(Build.MANUFACTURER, Build.MODEL).filter { it.isNotBlank() }.distinct().joinToString(" ")
        val metrics = activity.resources.displayMetrics
        val widthDp = activity.resources.configuration.screenWidthDp
        val heightDp = activity.resources.configuration.screenHeightDp
        val appVersion = try {
            val info = packageManager.getPackageInfo(activity.packageName, 0)
            if (Build.VERSION.SDK_INT >= 28) info.longVersionCode.toString() else legacyVersionCode(info.versionCode)
        } catch (_: Exception) { "Unknown" }
        return buildString {
            appendLine("Device compatibility")
            appendLine("Device: ${model.ifBlank { "Unknown" }}")
            appendLine("Android: ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
            appendLine("BanyaTimer version code: $appVersion")
            appendLine("Display: ${metrics.widthPixels}×${metrics.heightPixels} px · ${widthDp}×${heightDp} dp · ${metrics.densityDpi} dpi")
            appendLine("Minimum supported Android: 6.0 (API 23)")
            appendLine("Ambient temperature sensor: ${if (ambient) "Available" else "Not available — manual entry remains supported"}")
            appendLine("Notifications permission: ${if (notifications) "Granted or not required" else "Not granted"}")
            appendLine("App notifications enabled: ${if (notificationEnabled) "Yes" else "No"}")
            if (Build.VERSION.SDK_INT >= 26) {
                appendLine("BanyaTimer alert channels: ${DeviceDiagnosticsPolicy.alertChannelSummary(channels.size, blockedChannels)}")
            }
            appendLine("Vibration hardware: ${if (vibratorAvailable) "Available" else "Not detected"}")
            appendLine("Power restrictions: ${DeviceDiagnosticsPolicy.powerSummary(batterySaver, deviceIdle)}")
            appendLine("Background execution: ${DeviceDiagnosticsPolicy.backgroundRestrictionSummary(backgroundRestricted)}")
            appendLine("Battery optimisation exemption: ${if (batteryExempt) "Granted" else "Not granted; Android may restrict background delivery"}")
            appendLine("Exact alarm access: ${if (exactAlarmAccess) "Available or not required" else "Not granted; BanyaTimer uses inexact-compatible alarms"}")
            val alarmPrefs = activity.getSharedPreferences("banyatimer_session", Activity.MODE_PRIVATE)
            appendLine("Alarm scheduling: ${DeviceDiagnosticsPolicy.alarmSchedulingSummary(alarmPrefs.getBoolean("alarm_schedule_failed", false))}")
            appendLine()
            appendLine("This report is informational. Power and notification states can change after the report is generated.")
            appendLine("Device manufacturers may apply additional background restrictions.")
            append("A purpose-built thermometer is preferred for sustained banya temperature monitoring; do not leave this device in a hot steam room.")
        }
    }

    @Suppress("DEPRECATION")
    private fun legacyVersionCode(versionCode: Int): String = versionCode.toString()
}
