package ru.school.schedule.widget.action

import android.content.Context
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.action.ActionCallback
import ru.school.schedule.widget.ScheduleWidget
import ru.school.schedule.widget.WidgetRefresh

/** Refreshes just this instance without waiting for the next bell boundary. */
class RefreshWidgetAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters,
    ) {
        val appContext = context.applicationContext
        ScheduleWidget().update(appContext, glanceId)
        WidgetRefresh.reschedule(appContext)
    }
}
