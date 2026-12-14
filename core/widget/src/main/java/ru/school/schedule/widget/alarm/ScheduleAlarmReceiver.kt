package ru.school.schedule.widget.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import ru.school.schedule.domain.model.DayFilter
import ru.school.schedule.widget.WidgetGraph
import ru.school.schedule.widget.WidgetRefresh
import java.time.ZonedDateTime

class ScheduleAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                if (intent.action == AlarmManagerSink.ACTION_NOTIFICATION) {
                    val graph = WidgetGraph.from(appContext)
                    val settings = graph.settings.observeSettings().first()
                    val now = ZonedDateTime.now()
                    val day = graph.schedule.dayState(now.toLocalDate(), DayFilter.APP, now)
                    LessonNotifier.show(appContext, day.next, settings.notifyMinutesBefore)
                    WidgetRefresh.reschedule(appContext)
                } else {
                    WidgetRefresh.refreshAll(appContext)
                }
            } catch (error: Throwable) {
                Log.e("ScheduleAlarmReceiver", "Alarm handling failed", error)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
