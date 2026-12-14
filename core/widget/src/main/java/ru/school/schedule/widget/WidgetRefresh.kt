package ru.school.schedule.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.updateAll
import kotlinx.coroutines.flow.first
import ru.school.schedule.domain.alarm.LessonNotificationScheduler
import ru.school.schedule.domain.alarm.ScheduleAlarmScheduler
import ru.school.schedule.domain.model.DayFilter
import ru.school.schedule.widget.alarm.AlarmManagerSink
import java.time.ZonedDateTime

/**
 * Single place that rebuilds widget sessions and keeps the exact alarms in sync
 * with the current schedule.
 */
object WidgetRefresh {

    fun appWidgetIds(context: Context): IntArray {
        val manager = AppWidgetManager.getInstance(context)
        return manager.getAppWidgetIds(
            ComponentName(context, ScheduleWidgetReceiver::class.java),
        )
    }

    fun hasWidgets(context: Context): Boolean = appWidgetIds(context).isNotEmpty()

    suspend fun refreshAll(context: Context) {
        val appContext = context.applicationContext
        ScheduleWidget().updateAll(appContext)
        reschedule(appContext)
    }

    suspend fun refreshWidget(context: Context, appWidgetId: Int) {
        val appContext = context.applicationContext
        val glanceId = GlanceAppWidgetManager(appContext).getGlanceIdBy(appWidgetId)
        ScheduleWidget().update(appContext, glanceId)
        reschedule(appContext)
    }

    suspend fun reschedule(context: Context) {
        val appContext = context.applicationContext
        val sink = AlarmManagerSink(appContext)
        val widgetScheduler = ScheduleAlarmScheduler(sink)
        val notificationScheduler = LessonNotificationScheduler(sink)

        if (!hasWidgets(appContext)) {
            widgetScheduler.cancelAll()
            notificationScheduler.cancel()
            return
        }

        val graph = WidgetGraph.from(appContext)
        val settings = graph.settings.observeSettings().first()
        val now = ZonedDateTime.now()
        val filter = DayFilter.APP
        val boundaries = graph.schedule.lessonBoundaries(now.toLocalDate(), filter, now)
        widgetScheduler.reschedule(now, boundaries, hasWidgets = true)

        val day = graph.schedule.dayState(now.toLocalDate(), filter, now)
        notificationScheduler.reschedule(
            now = now,
            today = day.lessons,
            enabled = settings.notificationsEnabled,
            minutesBefore = settings.notifyMinutesBefore,
        )
    }
}
