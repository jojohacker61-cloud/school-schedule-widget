package ru.school.schedule.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.util.Log
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class ScheduleWidgetReceiver : GlanceAppWidgetReceiver() {

    override val glanceAppWidget: GlanceAppWidget = ScheduleWidget()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        scope.launch {
            runCatching { WidgetRefresh.reschedule(context.applicationContext) }
                .onFailure { Log.e(TAG, "onEnabled failed", it) }
        }
    }

    override fun onDisabled(context: Context) {
        super.onDisabled(context)
        scope.launch {
            runCatching { WidgetRefresh.reschedule(context.applicationContext) }
                .onFailure { Log.e(TAG, "onDisabled failed", it) }
        }
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        super.onDeleted(context, appWidgetIds)
        scope.launch {
            runCatching {
                val appContext = context.applicationContext
                val remaining = AppWidgetManager.getInstance(appContext)
                    .getAppWidgetIds(
                        ComponentName(appContext, ScheduleWidgetReceiver::class.java),
                    )
                    .toSet()
                WidgetGraph.from(appContext).widgets.prune(remaining)
                WidgetRefresh.reschedule(appContext)
            }.onFailure { Log.e(TAG, "onDeleted failed", it) }
        }
    }

    private companion object {
        const val TAG = "ScheduleWidgetReceiver"
    }
}
