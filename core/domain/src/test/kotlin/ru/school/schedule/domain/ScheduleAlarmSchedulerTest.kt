package ru.school.schedule.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.school.schedule.domain.alarm.AlarmSink
import ru.school.schedule.domain.alarm.LessonNotificationScheduler
import ru.school.schedule.domain.alarm.ScheduleAlarmScheduler
import ru.school.schedule.domain.model.Lesson
import ru.school.schedule.domain.model.LessonSlot
import ru.school.schedule.domain.model.Subject
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

class ScheduleAlarmSchedulerTest {

    private class FakeSink(private val exact: Boolean = true) : AlarmSink {
        val exactAlarms = mutableMapOf<Int, Long>()
        val inexactAlarms = mutableMapOf<Int, Long>()
        val cancelled = mutableSetOf<Int>()

        override fun scheduleExact(requestCode: Int, triggerAtMillis: Long) {
            exactAlarms[requestCode] = triggerAtMillis
        }

        override fun scheduleInexact(requestCode: Int, triggerAtMillis: Long) {
            inexactAlarms[requestCode] = triggerAtMillis
        }

        override fun cancel(requestCode: Int) {
            cancelled += requestCode
            exactAlarms.remove(requestCode)
            inexactAlarms.remove(requestCode)
        }

        override fun canScheduleExact(): Boolean = exact
    }

    private val zone = ZoneId.of("Europe/Moscow")
    private val now = ZonedDateTime.of(2026, 2, 10, 10, 20, 30, 0, zone)

    @Test
    fun `schedules the nearest future boundary`() {
        val sink = FakeSink()
        val scheduler = ScheduleAlarmScheduler(sink, zone)
        val boundaries = listOf(
            now.minusMinutes(5),
            now.plusMinutes(10),
            now.plusMinutes(20),
        )
        scheduler.reschedule(now, boundaries, hasWidgets = true)
        assertEquals(now.plusMinutes(10).toInstant().toEpochMilli(), sink.exactAlarms[ScheduleAlarmScheduler.REQUEST_BOUNDARY])
    }

    @Test
    fun `no widgets cancels everything`() {
        val sink = FakeSink()
        val scheduler = ScheduleAlarmScheduler(sink, zone)
        scheduler.reschedule(now, listOf(now.plusMinutes(5)), hasWidgets = false)
        assertTrue(sink.exactAlarms.isEmpty())
        assertTrue(sink.cancelled.contains(ScheduleAlarmScheduler.REQUEST_BOUNDARY))
        assertTrue(sink.cancelled.contains(ScheduleAlarmScheduler.REQUEST_MINUTE_TICK))
    }

    @Test
    fun `minute tick is inside the daytime window`() {
        val scheduler = ScheduleAlarmScheduler(FakeSink(), zone)
        val tick = scheduler.nextMinuteTick(now)
        assertEquals(now.truncatedTo(java.time.temporal.ChronoUnit.MINUTES).plusMinutes(1), tick)
    }

    @Test
    fun `night has no immediate tick and wakes at seven`() {
        val night = now.withHour(23).withMinute(15)
        val scheduler = ScheduleAlarmScheduler(FakeSink(), zone)
        val tick = scheduler.nextMinuteTick(night)
        assertEquals(LocalDate.of(2026, 2, 11).atTime(7, 0).atZone(zone), tick)
    }

    @Test
    fun `early morning tick waits until seven`() {
        val early = now.withHour(5).withMinute(40)
        val scheduler = ScheduleAlarmScheduler(FakeSink(), zone)
        assertEquals(now.toLocalDate().atTime(7, 0).atZone(zone), scheduler.nextMinuteTick(early))
    }

    @Test
    fun `falls back to inexact alarms when exact is not permitted`() {
        val sink = FakeSink(exact = false)
        val scheduler = ScheduleAlarmScheduler(sink, zone)
        scheduler.reschedule(now, listOf(now.plusMinutes(10), now.plusMinutes(30)), hasWidgets = true)
        assertTrue(sink.exactAlarms.isEmpty())
        assertEquals(now.plusMinutes(10).toInstant().toEpochMilli(), sink.inexactAlarms[ScheduleAlarmScheduler.REQUEST_BOUNDARY])
    }

    @Test
    fun `without boundaries still schedules midnight refresh`() {
        val sink = FakeSink()
        val scheduler = ScheduleAlarmScheduler(sink, zone)
        scheduler.reschedule(now, emptyList(), hasWidgets = true)
        assertEquals(
            LocalDate.of(2026, 2, 11).atStartOfDay(zone).toInstant().toEpochMilli(),
            sink.exactAlarms[ScheduleAlarmScheduler.REQUEST_BOUNDARY],
        )
    }

    @Test
    fun `notification is scheduled before the next lesson`() {
        val sink = FakeSink()
        val scheduler = LessonNotificationScheduler(sink, zone)
        val slots = listOf(
            slot(1, 10 * 60, 10 * 60 + 45),
            slot(2, 11 * 60, 11 * 60 + 45),
        )
        scheduler.reschedule(now, slots, enabled = true, minutesBefore = 5)
        assertEquals(
            now.toLocalDate().atTime(10, 55).atZone(zone).toInstant().toEpochMilli(),
            sink.exactAlarms[LessonNotificationScheduler.REQUEST_NOTIFICATION],
        )
    }

    @Test
    fun `disabled notifications clear the alarm`() {
        val sink = FakeSink()
        val scheduler = LessonNotificationScheduler(sink, zone)
        scheduler.reschedule(now, listOf(slot(3, 13 * 60, 13 * 60 + 45)), enabled = false, minutesBefore = 5)
        assertNull(sink.exactAlarms[LessonNotificationScheduler.REQUEST_NOTIFICATION])
    }

    private fun slot(number: Int, start: Int, end: Int) = LessonSlot(
        lesson = Lesson(id = number.toLong(), dayOfWeek = now.dayOfWeek.value, lessonNumber = number, subjectId = 1),
        subject = Subject(1, "Математика", "Матем."),
        startMinute = start,
        endMinute = end,
    )
}
