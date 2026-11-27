package ru.dailytext.widget
import android.app.*
import android.appwidget.*
import android.content.*
import android.widget.RemoteViews
import java.util.Calendar
import java.util.concurrent.Executors

class DailyWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        scheduleMidnightAlarm(context); updateAllWidgets(context, manager, ids)
    }
    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val a = intent.action ?: return
        if (a in listOf(Intent.ACTION_DATE_CHANGED, Intent.ACTION_TIME_SET, Intent.ACTION_TIMEZONE_CHANGED, Intent.ACTION_BOOT_COMPLETED, ACTION_MIDNIGHT_UPDATE)) {
            scheduleMidnightAlarm(context)
            val m = AppWidgetManager.getInstance(context)
            val ids = m.getAppWidgetIds(ComponentName(context, DailyWidgetProvider::class.java))
            if (ids.isNotEmpty()) updateAllWidgets(context, m, ids)
        }
    }
    companion object {
        const val ACTION_MIDNIGHT_UPDATE = "ru.dailytext.widget.ACTION_MIDNIGHT_UPDATE"
        private val executor = Executors.newSingleThreadExecutor()
        fun updateAllWidgets(context: Context, manager: AppWidgetManager, ids: IntArray) {
            executor.execute {
                val entry = PdfTextRepository.getEntryForCalendar(context, Calendar.getInstance())
                for (id in ids) {
                    val views = RemoteViews(context.packageName, R.layout.widget_daily)
                    views.setTextViewText(R.id.widgetDate, entry.dateTitle)
                    views.setTextViewText(R.id.widgetVerse, entry.verse)
                    val pi = PendingIntent.getActivity(context, 0, Intent(context, MainActivity::class.java).apply { flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP }, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                    views.setOnClickPendingIntent(R.id.widgetRoot, pi)
                    manager.updateAppWidget(id, views)
                }
            }
        }
        fun scheduleMidnightAlarm(context: Context) {
            val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
            val pi = PendingIntent.getBroadcast(context, 1001, Intent(context, DailyWidgetProvider::class.java).apply { action = ACTION_MIDNIGHT_UPDATE }, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            val next = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, 1); set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 5); set(Calendar.MILLISECOND, 0) }
            try { am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next.timeInMillis, pi) } catch (_: Exception) { am.set(AlarmManager.RTC_WAKEUP, next.timeInMillis, pi) }
        }
    }
}
