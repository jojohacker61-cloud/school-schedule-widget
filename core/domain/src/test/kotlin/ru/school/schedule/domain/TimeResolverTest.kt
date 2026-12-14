package ru.school.schedule.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.school.schedule.domain.model.BellTime
import ru.school.schedule.domain.model.DayFilter
import ru.school.schedule.domain.model.DayPhase
import ru.school.schedule.domain.model.Lesson
import ru.school.schedule.domain.model.Subject
import ru.school.schedule.domain.model.WeekParity
import ru.school.schedule.domain.model.isoWeekParity
import ru.school.schedule.domain.time.BellCatalog
import ru.school.schedule.domain.time.TimeResolver
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

class TimeResolverTest {

    private val zone = ZoneId.of("UTC")
    private val resolver = TimeResolver(zone)
    private val date = LocalDate.of(2026, 1, 5) // Monday

    private val subjects = mapOf(
        1L to Subject(1, "Русский язык", "Рус.яз", icon = "📖"),
        2L to Subject(2, "Математика", "Матем.", icon = "➗"),
        3L to Subject(3, "Литература", "Лит-ра", icon = "📚"),
    )

    private val bells = BellCatalog.of(
        listOf(
            BellTime(1, 1, 8 * 60, 8 * 60 + 45),
            BellTime(1, 2, 8 * 60 + 55, 9 * 60 + 40),
            BellTime(1, 3, 9 * 60 + 50, 10 * 60 + 35),
            BellTime(1, 4, 10 * 60 + 45, 11 * 60 + 30),
        ),
    )

    private val lessons = listOf(
        Lesson(id = 1, dayOfWeek = 1, lessonNumber = 1, subjectId = 1, room = "4"),
        Lesson(id = 2, dayOfWeek = 1, lessonNumber = 2, subjectId = 2, room = "25"),
        Lesson(id = 3, dayOfWeek = 1, lessonNumber = 3, subjectId = 3, room = "8"),
    )

    private fun at(hour: Int, minute: Int, second: Int = 0, day: LocalDate = date): ZonedDateTime =
        day.atTime(hour, minute, second).atZone(zone)

    private fun resolve(
        time: ZonedDateTime,
        lessonList: List<Lesson> = lessons,
        dayFilter: DayFilter = DayFilter.APP,
        hasAny: Boolean = true,
    ) = resolver.resolve(
        now = time,
        lessons = lessonList,
        subjects = subjects,
        bells = bells,
        filter = dayFilter,
        hasAnySchedule = hasAny,
    )

    @Test
    fun `before first lesson counts minutes to the bell`() {
        val state = resolve(at(7, 30))
        assertEquals(DayPhase.BEFORE_FIRST, state.phase)
        assertEquals(30L * 60, state.secondsLeft)
        assertEquals(1, state.next?.number)
        assertNull(state.current)
        assertEquals(8, state.firstStartMinute?.div(60))
    }

    @Test
    fun `exact first bell starts the lesson`() {
        val state = resolve(at(8, 0))
        assertEquals(DayPhase.LESSON, state.phase)
        assertEquals(1, state.current?.number)
        assertEquals(45 * 60L, state.secondsLeft)
        assertEquals(0f, state.progress)
    }

    @Test
    fun `exact end bell is a break and points to the next lesson`() {
        val state = resolve(at(8, 45))
        assertEquals(DayPhase.BREAK, state.phase)
        assertNull(state.current)
        assertEquals(2, state.next?.number)
        assertEquals(10L * 60, state.secondsLeft)
    }

    @Test
    fun `lesson progress is elapsed fraction`() {
        val state = resolve(at(8, 30))
        assertEquals(DayPhase.LESSON, state.phase)
        assertEquals(2f / 3f, state.progress, 0.015f)
    }

    @Test
    fun `last bell finishes the day`() {
        val state = resolve(at(10, 35))
        assertEquals(DayPhase.FINISHED, state.phase)
        assertEquals(0L, state.secondsLeft)
        assertNull(state.next)
        assertEquals(10 * 60 + 35, state.lastEndMinute)
        assertEquals(3, state.lessons.size)
    }

    @Test
    fun `midnight before lessons is not a weekend`() {
        val state = resolve(at(0, 0))
        assertEquals(DayPhase.BEFORE_FIRST, state.phase)
        assertEquals(8 * 60 * 60L, state.secondsLeft)
    }

    @Test
    fun `empty day with schedule is a weekend`() {
        val saturday = LocalDate.of(2026, 1, 10)
        val state = resolve(at(12, 0, day = saturday))
        assertEquals(DayPhase.WEEKEND, state.phase)
        assertTrue(state.lessons.isEmpty())
    }

    @Test
    fun `no schedule at all is no data`() {
        val saturday = LocalDate.of(2026, 1, 10)
        val state = resolve(at(12, 0, day = saturday), lessonList = emptyList(), hasAny = false)
        assertEquals(DayPhase.NO_DATA, state.phase)
    }

    @Test
    fun `shortened day only uses existing bells`() {
        val shortened = lessons.filter { it.lessonNumber == 1 || it.lessonNumber == 3 }
        val state = resolve(at(9, 0), lessonList = shortened)
        assertEquals(DayPhase.BREAK, state.phase)
        assertEquals(3, state.next?.number)
        assertEquals(50L * 60, state.secondsLeft)
    }

    @Test
    fun `cancelled lesson is skipped for current but stays in the list`() {
        val withCancelled = lessons.map { if (it.id == 2L) it.copy(isCancelled = true) else it }
        val state = resolve(at(9, 0), lessonList = withCancelled)
        assertEquals(DayPhase.BREAK, state.phase)
        assertEquals(3, state.next?.number)
        assertTrue(state.lessons.any { it.number == 2 && it.isCancelled })
    }

    @Test
    fun `parity filters lessons`() {
        val parity = isoWeekParity(date)
        val other = if (parity == WeekParity.EVEN) WeekParity.ODD else WeekParity.EVEN
        val mixed = listOf(
            lessons[0].copy(weekParity = WeekParity.ALL),
            lessons[1].copy(weekParity = other),
            lessons[2].copy(weekParity = parity),
        )
        val state = resolve(at(8, 0), lessonList = mixed)
        assertEquals(listOf(1, 3), state.lessons.map { it.number })
    }

    @Test
    fun `subgroup filter keeps shared and matching lessons`() {
        val grouped = listOf(
            lessons[0],
            lessons[1].copy(subgroup = 1, room = "25а"),
            lessons[2].copy(subgroup = 2, room = "8б"),
        )
        val first = resolve(at(8, 0), lessonList = grouped, dayFilter = DayFilter(subgroup = 1))
        assertEquals(listOf(1, 2), first.lessons.map { it.number })
        val second = resolve(at(8, 0), lessonList = grouped, dayFilter = DayFilter(subgroup = 2))
        assertEquals(listOf(1, 3), second.lessons.map { it.number })
    }

    @Test
    fun `lesson without room does not crash`() {
        val noRoom = listOf(lessons[0].copy(room = ""))
        val state = resolve(at(8, 10), lessonList = noRoom)
        assertEquals(DayPhase.LESSON, state.phase)
        assertEquals("", state.current?.room)
    }

    @Test
    fun `dst spring forward keeps wall clock bells`() {
        val berlin = TimeResolver(ZoneId.of("Europe/Berlin"))
        val dst = LocalDate.of(2026, 3, 29)
        val state = berlin.resolve(
            now = dst.atTime(8, 30).atZone(ZoneId.of("Europe/Berlin")),
            lessons = listOf(Lesson(1, 7, 1, 1, "4")),
            subjects = subjects,
            bells = bells,
            filter = DayFilter.APP,
            hasAnySchedule = true,
        )
        assertEquals(DayPhase.LESSON, state.phase)
        assertEquals(15L * 60, state.secondsLeft)
    }

    @Test
    fun `lesson at midnight boundary is closed interval end`() {
        val night = listOf(
            Lesson(id = 9, dayOfWeek = 1, lessonNumber = 10, subjectId = 1, room = "1"),
        )
        val nightBells = BellCatalog.of(
            listOf(BellTime(1, 10, 23 * 60 + 30, 23 * 60 + 59)),
        )
        val state = resolver.resolve(
            now = at(23, 59),
            lessons = night,
            subjects = subjects,
            bells = nightBells,
            filter = DayFilter.APP,
            hasAnySchedule = true,
        )
        assertEquals(DayPhase.FINISHED, state.phase)
    }
}
