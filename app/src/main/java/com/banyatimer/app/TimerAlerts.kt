package com.banyatimer.app
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import java.util.Locale

object TimerAlerts {
    private const val ID = 5201
    fun showPhase(context: Context, isHeat: Boolean, round: Int, total: Int) {
        val p=context.getSharedPreferences("banyatimer_alerts",Context.MODE_PRIVATE)
        if(!p.getBoolean("notifications_enabled",true)) return
        val ru=Locale.getDefault().language=="ru"
        val reminders=p.getBoolean("reminders_enabled",true)
        val title=if(isHeat) { if(ru) "Пора в парную" else "Heat round" } else { if(ru) "Время охладиться" else "Cooling break" }
        val body=if(!reminders) { if(ru) "Заход $round из $total" else "Round $round of $total" }
            else if(isHeat) { if(ru) "Заход $round из $total. Прислушивайтесь к самочувствию." else "Round $round of $total. Listen to how you feel." }
            else { if(ru) "Отдохните, охладитесь и выпейте воды." else "Rest, cool down and drink water." }
        post(context,title,body,p.getBoolean("audio_enabled",true),p.getBoolean("vibration_enabled",true))
    }
    fun showCompleted(context: Context, rounds: Int) {
        val p=context.getSharedPreferences("banyatimer_alerts",Context.MODE_PRIVATE)
        if(!p.getBoolean("notifications_enabled",true)) return
        val ru=Locale.getDefault().language=="ru"
        post(context,if(ru) "Сеанс завершён" else "Session complete",if(ru) "Завершено заходов: $rounds" else "$rounds rounds completed",p.getBoolean("audio_enabled",true),p.getBoolean("vibration_enabled",true))
    }
    private fun post(context: Context,title: String,body: String,audio: Boolean,vibration: Boolean) {
        val manager=context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel="banyatimer_alert_"+(if(audio) "sound" else "silent")+"_"+(if(vibration) "vibrate" else "still")
        if(Build.VERSION.SDK_INT>=26 && manager.getNotificationChannel(channel)==null) {
            val attrs=AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_NOTIFICATION).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()
            val ch=NotificationChannel(channel,"BanyaTimer timer alerts",NotificationManager.IMPORTANCE_HIGH).apply {
                description="Phase changes, cooling breaks and session completion"
                enableVibration(vibration)
                setSound(if(audio) RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION) else null,attrs)
            }
            manager.createNotificationChannel(ch)
        }
        val open=PendingIntent.getActivity(context,ID,Intent(context,MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val b=if(Build.VERSION.SDK_INT>=26) Notification.Builder(context,channel) else Notification.Builder(context).apply {
            setSound(if(audio) RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION) else null)
            setVibrate(if(vibration) longArrayOf(0L,250L,150L,250L) else longArrayOf(0L))
        }
        val n=b.setSmallIcon(android.R.drawable.ic_lock_idle_alarm).setContentTitle(title).setContentText(body)
            .setStyle(Notification.BigTextStyle().bigText(body)).setContentIntent(open).setAutoCancel(true)
            .setCategory(Notification.CATEGORY_ALARM).setPriority(Notification.PRIORITY_HIGH).build()
        try { manager.notify(ID,n) } catch (_:SecurityException) { /* Notification permission can be denied. */ }
    }
}
