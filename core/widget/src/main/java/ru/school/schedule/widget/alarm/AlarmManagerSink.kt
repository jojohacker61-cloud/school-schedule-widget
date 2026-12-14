package ru.school.schedule.widget.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import ru.school.schedule.domain.alarm.AlarmSink
import ru.school.schedule.domain.alarm.LessonNotificationScheduler
import ru.school.schedule.domain.alarm.ScheduleAlarmScheduler

class AlarmManagerSink(private val context: Context) : AlarmSink {

    private val manager: AlarmManager =
        context.getSystemService(AlarmManager::class.java)

    override fun scheduleExact(requestCode: Int, triggerAtMillis: Long) {
        if (!canScheduleExact()) {
            scheduleInexact(requestCode, triggerAtMillis)
            return
        }
        try {
            manager.setExactAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent(requestCode),
            )
        } catch (_: SecurityException) {
            scheduleInexact(requestCode, triggerAtMillis)
        }
    }

    override fun scheduleInexact(requestCode: Int, triggerAtMillis: Long) {
        manager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            triggerAtMillis,
            pendingIntent(requestCode),
        )
    }

    override fun cancel(requestCode: Int) {
        manager.cancel(pendingIntent(requestCode))
    }

    override fun canScheduleExact(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S || manager.canScheduleExactAlarms()

    private fun pendingIntent(requestCode: Int): PendingIntent {
        val intent = Intent(context, ScheduleAlarmReceiver::class.java).apply {
            action = actionFor(requestCode)
            data = Uri.parse("schoolschedule://alarm/$requestCode")
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    companion object {
        const val ACTION_BOUNDARY = "ru.school.schedule.action.BOUNDARY"
        const val ACTION_TICK = "ru.school.schedule.action.TICK"
        const val ACTION_NOTIFICATION = "ru.school.schedule.action.NOTIFICATION"

        fun actionFor(requestCode: Int): String = when (requestCode) {
            ScheduleAlarmScheduler.REQUEST_BOUNDARY -> ACTION_BOUNDARY
            ScheduleAlarmScheduler.REQUEST_MINUTE_TICK -> ACTION_TICK
            LessonNotificationScheduler.REQUEST_NOTIFICATION -> ACTION_NOTIFICATION
            else -> ACTION_BOUNDARY
        }
    }
}
