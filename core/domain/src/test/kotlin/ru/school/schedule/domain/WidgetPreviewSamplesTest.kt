package ru.school.schedule.domain

import org.junit.Test
import ru.school.schedule.domain.widget.WidgetContentFlags
import ru.school.schedule.domain.widget.WidgetPreviewSamples
import ru.school.schedule.domain.widget.WidgetProfile
import ru.school.schedule.domain.widget.WidgetState
import ru.school.schedule.domain.widget.WidgetTextSpec
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class WidgetPreviewSamplesTest {

    @Test
    fun `preview shows lesson break and no lessons examples`() {
        val samples = WidgetPreviewSamples.build(WidgetProfile())

        assertEquals(listOf("lesson", "break", "free"), samples.map { it.id })
        assertEquals(
            listOf("Во время урока", "На перемене", "Уроков нет"),
            samples.map { it.title },
        )

        val lesson = samples[0].model
        assertEquals(WidgetState.LESSON, lesson.state)
        assertEquals("Алгебра", lesson.subjectTitle)
        assertEquals("17", lesson.countdownValue)
        assertTrue(lesson.progress in 0f..1f)
        assertTrue(lesson.rows.isNotEmpty())
        assertEquals(3, lesson.activeRowNumber)
        assertTrue(lesson.visibleRows(2).any { it.number == 3 })
        assertEquals(listOf(2, 3), lesson.visibleRows(2).map { it.number })

        val breakSample = samples[1].model
        assertEquals(WidgetState.BREAK, breakSample.state)
        assertEquals("Перемена", breakSample.subjectTitle)
        assertEquals("Алгебра (215)", breakSample.nextTitle)
        assertEquals(3, breakSample.activeRowNumber)

        val free = samples[2].model
        assertEquals(WidgetState.WEEKEND, free.state)
        assertEquals("Уроков нет", free.subjectTitle)
        assertTrue(free.rows.isEmpty())
    }

    @Test
    fun `preview respects profile formatting and content flags`() {
        val profile = WidgetProfile(
            schoolClass = "11Б",
            content = WidgetContentFlags(
                showNext = false,
                showRooms = false,
                showSubjectIcons = false,
                showProgress = false,
                showLessonList = false,
            ),
            text = WidgetTextSpec(uppercaseLabels = true),
        )

        val lesson = WidgetPreviewSamples.build(profile).first().model

        assertEquals("УРОК 3", lesson.headerAccent)
        assertEquals("11Б", lesson.headerTop)
        assertEquals("", lesson.subjectIcon)
    }
}
