package ru.school.schedule.widget.alarm

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import ru.school.schedule.domain.model.LessonSlot
import ru.school.schedule.domain.model.TimeText
import ru.school.schedule.widget.R

object LessonNotifier {

    private const val CHANNEL_ID = "lesson_reminders"
    private const val NOTIFICATION_ID = 7301

    fun show(context: Context, lesson: LessonSlot?, minutesBefore: Int) {
        val manager = context.getSystemService(NotificationManager::class.java)
        ensureChannel(context, manager)

        val launchIntent = context.packageManager.getLaunchIntentForPackage(context.packageName)
        val contentIntent = launchIntent?.let {
            PendingIntent.getActivity(
                context,
                0,
                it,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }

        val title = if (lesson != null) {
            "Скоро урок: ${lesson.title}"
        } else {
            "Скоро урок"
        }
        val text = buildString {
            if (lesson != null) {
                append("Начало в ")
                append(TimeText.clockShort(lesson.startMinute))
                if (lesson.room.isNotBlank()) {
                    append(", каб. ")
                    append(lesson.room)
                }
            } else {
                append("Проверьте расписание")
            }
            if (minutesBefore > 0) {
                append(" · за ")
                append(minutesBefore)
                append(" мин")
            }
        }

        val notification = Notification.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(contentIntent)
            .setAutoCancel(true)
            .build()

        manager.notify(NOTIFICATION_ID, notification)
    }

    fun cancel(context: Context) {
        context.getSystemService(NotificationManager::class.java).cancel(NOTIFICATION_ID)
    }

    private fun ensureChannel(context: Context, manager: NotificationManager) {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Напоминания об уроках",
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = "Уведомление перед началом урока"
        }
        manager.createNotificationChannel(channel)
    }
}
