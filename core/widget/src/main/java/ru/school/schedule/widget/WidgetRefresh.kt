package ru.school.schedule.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.util.Log
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.updateAll
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import ru.school.schedule.domain.alarm.LessonNotificationScheduler
import ru.school.schedule.domain.alarm.ScheduleAlarmScheduler
import ru.school.schedule.domain.model.DayFilter
import ru.school.schedule.widget.alarm.AlarmManagerSink
import java.time.ZonedDateTime
import java.util.concurrent.atomic.AtomicLong

/**
 * Single place that rebuilds widget sessions and keeps the exact alarms in sync
 * with the current schedule.
 */
object WidgetRefresh {

    private const val TAG = "WidgetRefresh"

    /**
     * A widget id is only known to the launcher once the configure activity has
     * returned `RESULT_OK`. Updates requested from that activity are therefore
     * deferred to this process-wide scope and retried while the host registers
     * the instance.
     */
    private val refreshScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    /**
     * Serializes full refreshes. Coalescing keeps a burst of edits (for example
     * "apply to all widgets") from queueing several expensive Glance updates.
     */
    private val refreshMutex = Mutex()
    private val requestSeq = AtomicLong(0L)
    private val servedSeq = AtomicLong(0L)

    fun appWidgetIds(context: Context): IntArray {
        val manager = AppWidgetManager.getInstance(context)
        return manager.getAppWidgetIds(
            ComponentName(context, ScheduleWidgetReceiver::class.java),
        )
    }

    fun hasWidgets(context: Context): Boolean = appWidgetIds(context).isNotEmpty()

    /**
     * Schedules a refresh of one instance without blocking the caller. Safe to
     * call right before `Activity.finish()`.
     */
    fun requestWidgetRefresh(context: Context, appWidgetId: Int) {
        val appContext = context.applicationContext
        refreshScope.launch {
            repeat(ATTEMPTS) { attempt ->
                val glanceId = runCatching {
                    GlanceAppWidgetManager(appContext).getGlanceIdBy(appWidgetId)
                }.getOrNull()
                if (glanceId != null) {
                    val updated = runCatching { ScheduleWidget().update(appContext, glanceId) }
                        .onFailure { Log.w(TAG, "update of $appWidgetId failed", it) }
                        .isSuccess
                    if (updated) {
                        runCatching { reschedule(appContext) }
                            .onFailure { Log.e(TAG, "reschedule failed", it) }
                        return@launch
                    }
                }
                delay(RETRY_DELAY_MS * (attempt + 1))
            }
            // The host never reported the id in time. Refresh everything that
            // exists; the launcher's own APPWIDGET_UPDATE will render the rest.
            Log.w(TAG, "widget $appWidgetId not registered in time, refreshing all")
            runCatching { refreshAll(appContext) }
                .onFailure { Log.e(TAG, "fallback updateAll failed", it) }
        }
    }

    /**
     * Rebuilds every widget and reschedules alarms. Safe to call from any
     * dispatcher: Glance composition never runs on the caller's main thread and
     * overlapping requests are folded into the next single pass.
     */
    suspend fun refreshAll(context: Context) {
        val appContext = context.applicationContext
        val ticket = requestSeq.incrementAndGet()
        while (true) {
            refreshMutex.withLock {
                if (servedSeq.get() >= ticket) return
                val latestAtStart = requestSeq.get()
                withContext(Dispatchers.Default) {
                    ScheduleWidget().updateAll(appContext)
                }
                reschedule(appContext)
                servedSeq.updateAndGet { maxOf(it, latestAtStart) }
            }
            if (servedSeq.get() >= ticket) return
        }
    }

    suspend fun reschedule(context: Context) {
        val appContext = context.applicationContext
        withContext(Dispatchers.IO) {
            val sink = AlarmManagerSink(appContext)
            val widgetScheduler = ScheduleAlarmScheduler(sink)
            val notificationScheduler = LessonNotificationScheduler(sink)

            if (!hasWidgets(appContext)) {
                widgetScheduler.cancelAll()
                notificationScheduler.cancel()
                return@withContext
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

    private const val ATTEMPTS = 8
    private const val RETRY_DELAY_MS = 300L
}
