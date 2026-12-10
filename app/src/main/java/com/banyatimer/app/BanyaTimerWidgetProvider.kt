package com.banyatimer.app
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.SystemClock
import android.widget.RemoteViews
import java.util.Locale
class BanyaTimerWidgetProvider : AppWidgetProvider() {
 override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) { ids.forEach { updateOne(context, manager, it) } }
 override fun onReceive(context: Context, intent: Intent) {
  super.onReceive(context, intent)
  if (intent.action != ACTION_TOGGLE) return
  val now = System.currentTimeMillis()
  try {
   val p = context.getSharedPreferences("banyatimer_settings", Context.MODE_PRIVATE)
   val s = TimerStatePersistence.load(context) ?: SessionClock.create(p.getInt("heat_minutes",10).coerceIn(1,60),p.getInt("rest_minutes",5).coerceIn(1,60),p.getInt("rounds",3).coerceIn(1,12))
   if (s.isRunning) {
    val current = SessionClock.reconcile(s,now)
    if (current.isRunning) { TimerStatePersistence.save(context,SessionClock.pause(current,now)); TimerAlarmScheduler.cancel(context) }
    else { TimerStatePersistence.save(context,current); context.getSharedPreferences("banyatimer_session",Context.MODE_PRIVATE).edit().putBoolean("completion_pending",true).commit(); TimerAlarmScheduler.cancel(context) }
   } else if (s.startedAtEpochMs > 0L && s.remainingMs == 0L) { context.startActivity(Intent(context,MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)) }
   else { val started=SessionClock.start(s,now); TimerStatePersistence.save(context,started); TimerAlarmScheduler.schedule(context,started.deadlineEpochMs) }
  } catch (_: Exception) { }
  updateAll(context)
 }
 companion object {
  private const val ACTION_TOGGLE="com.banyatimer.app.WIDGET_TOGGLE"
  fun updateAll(context: Context) { val mgr=AppWidgetManager.getInstance(context); mgr.getAppWidgetIds(ComponentName(context,BanyaTimerWidgetProvider::class.java)).forEach { updateOne(context,mgr,it) } }
  private fun updateOne(context: Context,mgr: AppWidgetManager,id: Int) {
   val v=RemoteViews(context.packageName,R.layout.banya_timer_widget)
   val open=Intent(context,MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
   v.setOnClickPendingIntent(R.id.widget_open,PendingIntent.getActivity(context,id*10+1,open,PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE))
   val toggle=Intent(context,BanyaTimerWidgetProvider::class.java).setAction(ACTION_TOGGLE)
   v.setOnClickPendingIntent(R.id.widget_toggle,PendingIntent.getBroadcast(context,id*10+2,toggle,PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE))
   val s=try { TimerStatePersistence.load(context) } catch (_: Exception) { null }
   if (s==null) { v.setTextViewText(R.id.widget_phase,context.getString(R.string.widget_ready)); v.setTextViewText(R.id.widget_countdown,"--:--"); v.setTextViewText(R.id.widget_toggle,context.getString(R.string.widget_start)) }
   else if (s.isRunning) {
    val ms=SessionClock.remainingMs(s,System.currentTimeMillis()); val phase=context.getString(if(s.isHeat) R.string.widget_heat else R.string.widget_rest)
    val counter=context.getString(if(s.customPhases.isNotEmpty()) R.string.widget_phase else R.string.widget_round,s.currentRound,s.rounds)
    v.setTextViewText(R.id.widget_phase,phase+" · "+counter); v.setTextViewText(R.id.widget_toggle,context.getString(R.string.widget_pause))
    if(Build.VERSION.SDK_INT>=Build.VERSION_CODES.N) { v.setChronometerCountDown(R.id.widget_countdown,true); v.setChronometer(R.id.widget_countdown,SystemClock.elapsedRealtime()+ms,null,true) } else v.setTextViewText(R.id.widget_countdown,format(ms))
   } else if(s.startedAtEpochMs>0L && s.remainingMs==0L) { v.setTextViewText(R.id.widget_phase,context.getString(R.string.widget_complete)); v.setTextViewText(R.id.widget_countdown,"00:00"); v.setTextViewText(R.id.widget_toggle,context.getString(R.string.widget_open)) }
   else { val phase=context.getString(if(s.isHeat) R.string.widget_heat else R.string.widget_rest); val counter=context.getString(if(s.customPhases.isNotEmpty()) R.string.widget_phase else R.string.widget_round,s.currentRound,s.rounds); v.setTextViewText(R.id.widget_phase,phase+" · "+counter+" · "+context.getString(R.string.widget_paused)); v.setTextViewText(R.id.widget_countdown,format(s.remainingMs)); v.setTextViewText(R.id.widget_toggle,context.getString(R.string.widget_start)) }
   mgr.updateAppWidget(id,v)
  }
  private fun format(ms:Long)=String.format(Locale.getDefault(),"%02d:%02d",ms/60000L,(ms/1000L)%60L)
 }
}