package com.lifeos.safebox

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.widget.RemoteViews
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private const val WIDGET_REFRESH_ACTION = "com.lifeos.safebox.ACTION_WIDGET_REFRESH"
private const val TASK_SEPARATOR_WIDGET = '\u001F'

class NextTaskWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { updateWidget(context, manager, it) }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == WIDGET_REFRESH_ACTION ||
            intent.action == Intent.ACTION_DATE_CHANGED ||
            intent.action == Intent.ACTION_TIME_CHANGED ||
            intent.action == Intent.ACTION_TIMEZONE_CHANGED) {
            refreshAll(context)
        }
    }

    companion object {
        fun refreshAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, NextTaskWidgetProvider::class.java))
            ids.forEach { updateWidget(context, manager, it) }
        }

        private data class ScheduledTask(val title: String, val at: LocalDateTime)

        private fun nextTask(context: Context): ScheduledTask? {
            val prefs = context.getSharedPreferences("lifeos_data", Context.MODE_PRIVATE)
            val tasks = prefs.getStringSet("tasks", emptySet())?.toList().orEmpty()
            val now = LocalDateTime.now()
            val today = now.toLocalDate()
            val parsed = tasks.mapNotNull { raw ->
                val done = raw.startsWith("✓ ")
                if (done) return@mapNotNull null
                val clean = raw.removePrefix("✓ ")
                val separator = clean.indexOf(TASK_SEPARATOR_WIDGET)
                if (separator < 0) return@mapNotNull null
                val title = clean.substring(0, separator).trim()
                val timeText = clean.substring(separator + 1).trim()
                val isEndOfDay = timeText == "24:00"
                val time = try {
                    if (isEndOfDay) LocalTime.MIDNIGHT
                    else LocalTime.parse(timeText, DateTimeFormatter.ofPattern("HH:mm", Locale.US))
                } catch (_: Exception) { null }
                if (title.isBlank() || time == null) null else title to (time to if (isEndOfDay) 1L else 0L)
            }
            val todayTask = parsed.mapNotNull { (title, timeInfo) ->
                val (time, dayOffset) = timeInfo
                val at = today.plusDays(dayOffset).atTime(time)
                if (at.isAfter(now)) ScheduledTask(title, at) else null
            }.minByOrNull { it.at }
            if (todayTask != null) return todayTask
            return parsed.map { (title, timeInfo) ->
                val (time, dayOffset) = timeInfo
                ScheduledTask(title, today.plusDays(1L + dayOffset).atTime(time))
            }.minByOrNull { it.at }
        }

        private fun updateWidget(context: Context, manager: AppWidgetManager, widgetId: Int) {
            val views = RemoteViews(context.packageName, R.layout.widget_next_task)
            val intent = Intent(context, MainActivity::class.java)
            val openApp = PendingIntent.getActivity(
                context, 0, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, openApp)

            val next = nextTask(context)
            if (next == null) {
                views.setTextViewText(R.id.widget_task_title, "Пока нет задач со временем")
                views.setTextViewText(R.id.widget_task_time, "Добавь задачу и укажи время в LifeOS")
                views.setViewVisibility(R.id.widget_countdown, android.view.View.GONE)
                views.setTextViewText(R.id.widget_countdown_label, "СЛЕДУЮЩАЯ ЗАПИСЬ")
                cancelRefresh(context)
            } else {
                val now = LocalDateTime.now()
                val millis = Duration.between(now, next.at).toMillis().coerceAtLeast(1000L)
                val dateLabel = if (next.at.toLocalDate() == now.toLocalDate()) "СЕГОДНЯ" else "ЗАВТРА"
                views.setTextViewText(R.id.widget_task_title, next.title)
                views.setTextViewText(
                    R.id.widget_task_time,
                    "$dateLabel · ${next.at.format(DateTimeFormatter.ofPattern("HH:mm"))}"
                )
                views.setTextViewText(R.id.widget_countdown_label, "ДО НАЧАЛА")
                views.setViewVisibility(R.id.widget_countdown, android.view.View.VISIBLE)
                views.setChronometer(
                    R.id.widget_countdown,
                    SystemClock.elapsedRealtime() + millis,
                    "%s",
                    true
                )
                views.setChronometerCountDown(R.id.widget_countdown, true)
                scheduleRefresh(context, next.at)
            }
            manager.updateAppWidget(widgetId, views)
        }

        private fun refreshPendingIntent(context: Context): PendingIntent {
            val intent = Intent(context, NextTaskWidgetProvider::class.java).setAction(WIDGET_REFRESH_ACTION)
            return PendingIntent.getBroadcast(
                context, 7142, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        private fun scheduleRefresh(context: Context, at: LocalDateTime) {
            val alarm = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            alarm.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                at.atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli(),
                refreshPendingIntent(context)
            )
        }

        private fun cancelRefresh(context: Context) {
            val alarm = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            alarm.cancel(refreshPendingIntent(context))
        }
    }
}

fun updateLifeOsWidgets(context: Context) {
    NextTaskWidgetProvider.refreshAll(context)
}
