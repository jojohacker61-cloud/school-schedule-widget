package ru.school.schedule.domain.time

import ru.school.schedule.domain.model.BellTime
import ru.school.schedule.domain.model.DayFilter
import ru.school.schedule.domain.model.DayPhase
import ru.school.schedule.domain.model.DayState
import ru.school.schedule.domain.model.Lesson
import ru.school.schedule.domain.model.LessonSlot
import ru.school.schedule.domain.model.Subject
import ru.school.schedule.domain.model.WeekParity
import ru.school.schedule.domain.model.isoWeekParity
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

/**
 * Bell times grouped by schedule. The default map is used when a lesson has no
 * explicit override.
 */
data class BellCatalog(
    val defaultTimes: Map<Int, BellTime> = emptyMap(),
    val bySchedule: Map<Long, Map<Int, BellTime>> = emptyMap(),
) {
    fun forLesson(lesson: Lesson): BellTime? {
        val override = lesson.bellScheduleId?.let(bySchedule::get)
        return override?.get(lesson.lessonNumber) ?: defaultTimes[lesson.lessonNumber]
    }

    companion object {
        fun of(times: List<BellTime>, scheduleId: Long? = null): BellCatalog {
            val map = times.associateBy { it.lessonNumber }
            return if (scheduleId == null) {
                BellCatalog(defaultTimes = map)
            } else {
                BellCatalog(defaultTimes = map, bySchedule = mapOf(scheduleId to map))
            }
        }
    }
}

/**
 * Pure domain resolver: no Android dependencies, deterministic for a given clock.
 *
 * Boundaries use half-open intervals [start, end): exactly at the bell the lesson
 * is already over, exactly at the start it has already begun.
 */
class TimeResolver(private val zoneId: ZoneId = ZoneId.systemDefault()) {

    fun resolve(
        now: ZonedDateTime,
        lessons: List<Lesson>,
        subjects: Map<Long, Subject>,
        bells: BellCatalog,
        filter: DayFilter = DayFilter.APP,
        hasAnySchedule: Boolean = lessons.isNotEmpty(),
    ): DayState {
        val date = now.toLocalDate()
        val dayOfWeek = date.dayOfWeek.value
        val actualParity = filter.parityOverride ?: isoWeekParity(date)

        val filtered = lessons
            .asSequence()
            .filter { it.dayOfWeek == dayOfWeek }
            .filter { matchesClass(it, filter) }
            .filter { matchesParity(it, actualParity) }
            .filter { matchesSubgroup(it, filter.subgroup) }
            .sortedWith(compareBy({ it.lessonNumber }, { it.subgroup ?: 0 }))
            .toList()

        if (filtered.isEmpty()) {
            return DayState(
                date = date,
                dayOfWeek = dayOfWeek,
                parity = actualParity,
                phase = if (hasAnySchedule) DayPhase.WEEKEND else DayPhase.NO_DATA,
                current = null,
                next = null,
                lessons = emptyList(),
                secondsLeft = 0L,
                phaseDurationSeconds = 0L,
                firstStartMinute = null,
                lastEndMinute = null,
                hasAnySchedule = hasAnySchedule,
            )
        }

        val slots = filtered.map { lesson ->
            val bell = bells.forLesson(lesson) ?: syntheticBell(lesson.lessonNumber)
            LessonSlot(
                lesson = lesson,
                subject = subjects[lesson.subjectId],
                startMinute = bell.startMinutes,
                endMinute = bell.endMinutes,
            )
        }

        val active = slots.filterNot { it.isCancelled }
        val firstStartMinute = active.minOfOrNull { it.startMinute }
        val lastEndMinute = active.maxOfOrNull { it.endMinute }

        if (active.isEmpty()) {
            return DayState(
                date = date,
                dayOfWeek = dayOfWeek,
                parity = actualParity,
                phase = DayPhase.FINISHED,
                current = null,
                next = null,
                lessons = slots,
                secondsLeft = 0L,
                phaseDurationSeconds = 0L,
                firstStartMinute = null,
                lastEndMinute = slots.maxOfOrNull { it.endMinute },
                hasAnySchedule = true,
            )
        }

        val firstStart = instantAt(date, active.minOf { it.startMinute })
        val lastEnd = instantAt(date, active.maxOf { it.endMinute })

        val currentSlot = active.lastOrNull { slot ->
            val start = instantAt(date, slot.startMinute)
            val end = instantAt(date, slot.endMinute)
            !now.isBefore(start) && now.isBefore(end)
        }

        val nextSlot = when {
            currentSlot != null -> active
                .filter { it.startMinute >= currentSlot.endMinute }
                .minByOrNull { it.startMinute }

            now.isBefore(firstStart) -> active.minByOrNull { it.startMinute }
            now.isBefore(lastEnd) -> active
                .filter { instantAt(date, it.startMinute).isAfter(now) }
                .minByOrNull { it.startMinute }

            else -> null
        }

        val phase: DayPhase
        val secondsLeft: Long
        val phaseDuration: Long

        when {
            now.isBefore(firstStart) -> {
                phase = DayPhase.BEFORE_FIRST
                secondsLeft = secondsBetween(now, firstStart)
                phaseDuration = (firstStartMinute ?: 0) * 60L
            }

            currentSlot != null -> {
                val start = instantAt(date, currentSlot.startMinute)
                val end = instantAt(date, currentSlot.endMinute)
                phase = DayPhase.LESSON
                secondsLeft = secondsBetween(now, end)
                phaseDuration = secondsBetween(start, end)
            }

            now.isBefore(lastEnd) && nextSlot != null -> {
                val nextStart = instantAt(date, nextSlot.startMinute)
                val previousEnd = active
                    .filter { instantAt(date, it.endMinute) <= nextStart }
                    .maxOfOrNull { it.endMinute }
                phase = DayPhase.BREAK
                secondsLeft = secondsBetween(now, nextStart)
                phaseDuration = if (previousEnd != null) {
                    secondsBetween(instantAt(date, previousEnd), nextStart)
                } else {
                    secondsLeft
                }
            }

            else -> {
                phase = DayPhase.FINISHED
                secondsLeft = 0L
                phaseDuration = 0L
            }
        }

        val currentProgress = if (currentSlot != null && phaseDuration > 0) {
            ((phaseDuration - secondsLeft).toFloat() / phaseDuration.toFloat()).coerceIn(0f, 1f)
        } else {
            0f
        }

        val currentIndex = if (currentSlot == null) -1 else slots.indexOfFirst { it === currentSlot }
        val nextIndex = if (nextSlot == null) -1 else slots.indexOfFirst { it === nextSlot }

        val finalSlots = slots.mapIndexed { index, slot ->
            slot.copy(
                isCurrent = index == currentIndex,
                isNext = index == nextIndex,
                progress = if (index == currentIndex) currentProgress else 0f,
            )
        }

        val finalCurrent = finalSlots.getOrNull(currentIndex)
        val finalNext = finalSlots.getOrNull(nextIndex)

        return DayState(
            date = date,
            dayOfWeek = dayOfWeek,
            parity = actualParity,
            phase = phase,
            current = finalCurrent,
            next = finalNext,
            lessons = finalSlots,
            secondsLeft = secondsLeft.coerceAtLeast(0L),
            phaseDurationSeconds = phaseDuration,
            firstStartMinute = firstStartMinute,
            lastEndMinute = lastEndMinute,
            hasAnySchedule = true,
        )
    }

    private fun matchesClass(lesson: Lesson, filter: DayFilter): Boolean {
        val wanted = filter.schoolClass?.trim().orEmpty()
        if (wanted.isEmpty()) return true
        return lesson.schoolClass.isBlank() || lesson.schoolClass.equals(wanted, ignoreCase = true)
    }

    private fun matchesSubgroup(lesson: Lesson, subgroup: Int?): Boolean {
        if (subgroup == null) return true
        return lesson.subgroup == null || lesson.subgroup == subgroup
    }

    private fun matchesParity(lesson: Lesson, override: WeekParity?): Boolean {
        if (override == WeekParity.ALL) return true
        return lesson.weekParity == WeekParity.ALL || lesson.weekParity == override
    }

    private fun instantAt(date: LocalDate, minuteOfDay: Int): ZonedDateTime {
        val safeMinute = minuteOfDay.coerceIn(0, 24 * 60 - 1)
        return date.atTime(LocalTime.of(safeMinute / 60, safeMinute % 60)).atZone(zoneId)
    }

    private fun secondsBetween(from: ZonedDateTime, to: ZonedDateTime): Long =
        Duration.between(from, to).seconds.coerceAtLeast(0L)

    private fun syntheticBell(number: Int): BellTime {
        val start = 8 * 60 + (number.coerceAtLeast(1) - 1) * 50
        return BellTime(
            scheduleId = 0L,
            lessonNumber = number.coerceIn(1, 12),
            startMinutes = start.coerceAtMost(23 * 60),
            endMinutes = (start + 45).coerceAtMost(24 * 60 - 1),
        )
    }
}
