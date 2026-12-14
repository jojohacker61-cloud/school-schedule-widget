package ru.school.schedule.domain.alarm

import ru.school.schedule.domain.model.LessonSlot
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit

/**
 * Narrow platform abstraction. Implemented with AlarmManager on Android and with
 * a recording fake in unit tests.
 */
interface AlarmSink {
    fun scheduleExact(requestCode: Int, triggerAtMillis: Long)
    fun scheduleInexact(requestCode: Int, triggerAtMillis: Long)
    fun cancel(requestCode: Int)
    fun canScheduleExact(): Boolean
}

/**
 * All widget wake-up logic lives here: the next bell boundary, a gentle minute
 * tick inside 07:00–20:00, a midnight refresh, and a graceful fallback when
 * exact alarms are not permitted.
 */
class ScheduleAlarmScheduler(
    private val sink: AlarmSink,
    private val zoneId: ZoneId = ZoneId.systemDefault(),
) {
    fun reschedule(
        now: ZonedDateTime,
        lessonBoundaries: List<ZonedDateTime>,
        hasWidgets: Boolean,
    ) {
        sink.cancel(REQUEST_BOUNDARY)
        sink.cancel(REQUEST_MINUTE_TICK)
        if (!hasWidgets) return

        val nextBoundary = lessonBoundaries
            .filter { it.isAfter(now) }
            .minOrNull()

        val midnight = now.toLocalDate()
            .plusDays(1)
            .atStartOfDay(zoneId)

        val nextWake = listOfNotNull(nextBoundary, midnight).minOrNull() ?: return
        schedule(REQUEST_BOUNDARY, nextWake)

        val tick = nextMinuteTick(now) ?: return
        schedule(REQUEST_MINUTE_TICK, tick)
    }

    fun cancelAll() {
        sink.cancel(REQUEST_BOUNDARY)
        sink.cancel(REQUEST_MINUTE_TICK)
    }

    /** Returns the next tick inside the daytime window or null outside it. */
    fun nextMinuteTick(now: ZonedDateTime): ZonedDateTime? {
        val local = now.toLocalTime()
        val start = local.toSecondOfDay() >= WINDOW_START_MINUTE * 60
        val end = local.toSecondOfDay() < WINDOW_END_MINUTE * 60
        return when {
            start && end -> now.truncatedTo(ChronoUnit.MINUTES).plusMinutes(1)
            local.toSecondOfDay() < WINDOW_START_MINUTE * 60 ->
                now.toLocalDate().atTime(7, 0).atZone(zoneId)
            else ->
                now.toLocalDate().plusDays(1).atTime(7, 0).atZone(zoneId)
        }
    }

    private fun schedule(requestCode: Int, at: ZonedDateTime) {
        val millis = at.toInstant().toEpochMilli()
        if (sink.canScheduleExact()) {
            sink.scheduleExact(requestCode, millis)
        } else {
            sink.scheduleInexact(requestCode, millis)
        }
    }

    companion object {
        const val REQUEST_BOUNDARY = 4101
        const val REQUEST_MINUTE_TICK = 4102
        const val WINDOW_START_MINUTE = 7 * 60
        const val WINDOW_END_MINUTE = 20 * 60
    }
}

/**
 * Schedules a notification before the next lesson. Kept separate from the widget
 * scheduler so that disabling notifications never touches widget alarms.
 */
class LessonNotificationScheduler(
    private val sink: AlarmSink,
    private val zoneId: ZoneId = ZoneId.systemDefault(),
) {
    fun reschedule(
        now: ZonedDateTime,
        today: List<LessonSlot>,
        enabled: Boolean,
        minutesBefore: Int,
    ) {
        sink.cancel(REQUEST_NOTIFICATION)
        if (!enabled) return

        val timestamp = today
            .asSequence()
            .filterNot { it.isCancelled }
            .map { lesson ->
                lesson.lesson.id to lesson.startMinute
            }
            .map { (_, startMinute) ->
                val start = now.toLocalDate()
                    .atTime(startMinute / 60, startMinute % 60)
                    .atZone(zoneId)
                    .minusMinutes(minutesBefore.coerceIn(0, 120).toLong())
                start
            }
            .filter { it.isAfter(now) }
            .minOrNull() ?: return

        val millis = timestamp.toInstant().toEpochMilli()
        if (sink.canScheduleExact()) {
            sink.scheduleExact(REQUEST_NOTIFICATION, millis)
        } else {
            sink.scheduleInexact(REQUEST_NOTIFICATION, millis)
        }
    }

    fun cancel() {
        sink.cancel(REQUEST_NOTIFICATION)
    }

    companion object {
        const val REQUEST_NOTIFICATION = 4201
    }
}
