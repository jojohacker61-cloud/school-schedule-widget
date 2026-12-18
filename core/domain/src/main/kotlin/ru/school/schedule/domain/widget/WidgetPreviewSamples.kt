package ru.school.schedule.domain.widget

import ru.school.schedule.domain.model.DayPhase
import ru.school.schedule.domain.model.DayState
import ru.school.schedule.domain.model.Lesson
import ru.school.schedule.domain.model.LessonSlot
import ru.school.schedule.domain.model.Subject
import ru.school.schedule.domain.model.TimeFormat
import ru.school.schedule.domain.model.WeekParity
import java.time.LocalDate

data class WidgetPreviewSample(
    val id: String,
    val title: String,
    val model: WidgetUiModel,
)

/**
 * Example widget states for the in-app preview. They use sample lessons and a
 * fixed clock, so the preview does not depend on the current time or on the
 * user's real schedule.
 */
object WidgetPreviewSamples {

    fun build(
        profile: WidgetProfile,
        timeFormat: TimeFormat = TimeFormat.MINUTES,
    ): List<WidgetPreviewSample> {
        val className = profile.schoolClass?.trim()?.takeIf { it.isNotEmpty() } ?: "9А"
        return listOf(
            WidgetPreviewSample(
                id = "lesson",
                title = "Во время урока",
                model = WidgetModelFactory.build(
                    day = lessonDay(),
                    profile = profile,
                    timeFormat = timeFormat,
                    className = className,
                ),
            ),
            WidgetPreviewSample(
                id = "break",
                title = "На перемене",
                model = WidgetModelFactory.build(
                    day = breakDay(),
                    profile = profile,
                    timeFormat = timeFormat,
                    className = className,
                ),
            ),
            WidgetPreviewSample(
                id = "free",
                title = "Уроков нет",
                model = WidgetModelFactory.build(
                    day = freeDay(),
                    profile = profile,
                    timeFormat = timeFormat,
                    className = className,
                ),
            ),
        )
    }

    private fun lessonDay(): DayState {
        val slots = listOf(
            slot(1, "Русский язык", "Рус. яз.", "📕", "104", 8 * 60, 8 * 60 + 45),
            slot(2, "История", "Истор.", "🏛", "201", 8 * 60 + 55, 9 * 60 + 40),
            slot(
                number = 3,
                name = "Алгебра",
                shortName = "Алгебра",
                icon = "🔢",
                room = "215",
                startMinute = 9 * 60 + 50,
                endMinute = 10 * 60 + 35,
                isCurrent = true,
                progress = 0.62f,
            ),
            slot(
                number = 4,
                name = "Физика",
                shortName = "Физика",
                icon = "🧪",
                room = "308",
                startMinute = 10 * 60 + 45,
                endMinute = 11 * 60 + 30,
                isNext = true,
            ),
            slot(5, "Физическая культура", "Физ-ра", "🏃", "зал", 11 * 60 + 40, 12 * 60 + 25),
        )
        return DayState(
            date = LocalDate.of(2026, 1, 5),
            dayOfWeek = 1,
            parity = WeekParity.ODD,
            phase = DayPhase.LESSON,
            current = slots[2],
            next = slots[3],
            lessons = slots,
            secondsLeft = 17 * 60L,
            phaseDurationSeconds = 45 * 60L,
            firstStartMinute = 8 * 60,
            lastEndMinute = 12 * 60 + 25,
            hasAnySchedule = true,
        )
    }

    private fun breakDay(): DayState {
        val slots = listOf(
            slot(1, "Русский язык", "Рус. яз.", "📕", "104", 8 * 60, 8 * 60 + 45),
            slot(2, "Геометрия", "Геом.", "📐", "215", 8 * 60 + 55, 9 * 60 + 40),
            slot(
                number = 3,
                name = "Алгебра",
                shortName = "Алгебра",
                icon = "🔢",
                room = "215",
                startMinute = 9 * 60 + 50,
                endMinute = 10 * 60 + 35,
                isNext = true,
            ),
            slot(4, "История", "Истор.", "🏛", "201", 10 * 60 + 45, 11 * 60 + 30),
            slot(5, "Биология", "Биол.", "🌿", "302", 11 * 60 + 40, 12 * 60 + 25),
        )
        return DayState(
            date = LocalDate.of(2026, 1, 6),
            dayOfWeek = 2,
            parity = WeekParity.ODD,
            phase = DayPhase.BREAK,
            current = null,
            next = slots[2],
            lessons = slots,
            secondsLeft = 8 * 60L,
            phaseDurationSeconds = 10 * 60L,
            firstStartMinute = 8 * 60,
            lastEndMinute = 12 * 60 + 25,
            hasAnySchedule = true,
        )
    }

    private fun freeDay(): DayState = DayState(
        date = LocalDate.of(2026, 1, 10),
        dayOfWeek = 6,
        parity = WeekParity.ODD,
        phase = DayPhase.WEEKEND,
        current = null,
        next = null,
        lessons = emptyList(),
        secondsLeft = 0L,
        phaseDurationSeconds = 0L,
        firstStartMinute = null,
        lastEndMinute = null,
        hasAnySchedule = true,
    )

    private fun slot(
        number: Int,
        name: String,
        shortName: String,
        icon: String,
        room: String,
        startMinute: Int,
        endMinute: Int,
        isCurrent: Boolean = false,
        isNext: Boolean = false,
        progress: Float = 0f,
    ): LessonSlot {
        val subject = Subject(
            id = number.toLong(),
            name = name,
            shortName = shortName,
            icon = icon,
        )
        val lesson = Lesson(
            id = number.toLong(),
            dayOfWeek = 1,
            lessonNumber = number,
            subjectId = subject.id,
            room = room,
        )
        return LessonSlot(
            lesson = lesson,
            subject = subject,
            startMinute = startMinute,
            endMinute = endMinute,
            isCurrent = isCurrent,
            isNext = isNext,
            progress = progress,
        )
    }
}
