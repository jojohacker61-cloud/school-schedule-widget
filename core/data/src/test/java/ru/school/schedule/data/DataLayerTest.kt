package ru.school.schedule.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.school.schedule.data.datastore.SettingsStore
import ru.school.schedule.data.datastore.WidgetProfileStore
import ru.school.schedule.data.db.BellScheduleEntity
import ru.school.schedule.data.db.BellTimeEntity
import ru.school.schedule.data.db.LessonEntity
import ru.school.schedule.data.db.reorderLessons
import ru.school.schedule.data.repository.BackupPayload
import ru.school.schedule.data.repository.BackupRepositoryImpl
import ru.school.schedule.data.seed.SeedData
import ru.school.schedule.domain.model.AppSettings
import ru.school.schedule.domain.model.BellSchedule
import ru.school.schedule.domain.model.BellTime
import ru.school.schedule.domain.model.DayFilter
import ru.school.schedule.domain.model.Lesson
import ru.school.schedule.domain.model.SchemeVariant
import ru.school.schedule.domain.model.Subject
import ru.school.schedule.domain.model.ThemeMode
import ru.school.schedule.domain.model.ThemeSpec
import ru.school.schedule.domain.model.WeekParity
import ru.school.schedule.domain.widget.WidgetProfile
import java.time.DayOfWeek

class DataLayerTest {

    @Test
    fun `lesson entity round trip keeps every field`() {
        val lesson = Lesson(
            id = 7,
            dayOfWeek = 3,
            lessonNumber = 4,
            subjectId = 2,
            room = "12",
            subgroup = 1,
            weekParity = WeekParity.ODD,
            note = "контрольная",
            isCancelled = true,
            bellScheduleId = 5,
            schoolClass = "9А",
        )
        val entity = lesson.toEntity()
        assertEquals(lesson, entity.toDomain())
    }

    @Test
    fun `subject entity round trip keeps every field`() {
        val subject = Subject(3, "Физика", "Физ.", 0xFF123456.toInt(), "🧪", "Иванов")
        assertEquals(subject, subject.toEntity().toDomain())
    }

    @Test
    fun `bell schedules are grouped with their times`() {
        val schedules = listOf(
            BellScheduleEntity(1, "Основное", true),
            BellScheduleEntity(2, "Сокращённое", false),
        )
        val times = listOf(
            BellTimeEntity(1, 1, 480, 525),
            BellTimeEntity(2, 1, 510, 550),
            BellTimeEntity(1, 2, 535, 580),
        )
        val domain = schedules.withTimes(times)
        assertEquals(2, domain.size)
        assertEquals(2, domain[0].times.size)
        assertEquals(1, domain[1].times.size)
        assertEquals(510, domain[1].times.first().startMinutes)
    }

    @Test
    fun `bell catalog prefers the requested schedule`() {
        val schedules = listOf(
            BellSchedule(1, "A", true, listOf(BellTime(1, 1, 480, 525))),
            BellSchedule(2, "B", false, listOf(BellTime(2, 1, 600, 645))),
        )
        val catalog = CatalogAssembler.bellCatalog(schedules, activeId = 2)
        val lesson = Lesson(id = 1, dayOfWeek = 1, lessonNumber = 1, subjectId = 1)
        assertEquals(600, catalog.forLesson(lesson)?.startMinutes)
    }

    @Test
    fun `bell catalog falls back to the default schedule`() {
        val schedules = listOf(
            BellSchedule(1, "A", false, listOf(BellTime(1, 1, 480, 525))),
            BellSchedule(2, "B", true, listOf(BellTime(2, 1, 600, 645))),
        )
        val catalog = CatalogAssembler.bellCatalog(schedules, activeId = null)
        val lesson = Lesson(id = 1, dayOfWeek = 1, lessonNumber = 1, subjectId = 1)
        assertEquals(600, catalog.forLesson(lesson)?.startMinutes)
    }

    @Test
    fun `lesson override wins over the global schedule`() {
        val schedules = listOf(
            BellSchedule(
                1,
                "A",
                true,
                listOf(BellTime(1, 1, 480, 525)),
            ),
            BellSchedule(
                2,
                "B",
                false,
                listOf(BellTime(2, 1, 700, 745)),
            ),
        )
        val catalog = CatalogAssembler.bellCatalog(schedules, activeId = 1)
        val lesson = Lesson(id = 1, dayOfWeek = 1, lessonNumber = 1, subjectId = 1, bellScheduleId = 2)
        assertEquals(700, catalog.forLesson(lesson)?.startMinutes)
    }

    @Test
    fun `effective filter inherits app settings`() {
        val settings = AppSettings(
            schoolClass = "9А",
            subgroup = 2,
            parityAuto = false,
            parityManual = WeekParity.ODD,
            activeBellScheduleId = 4,
            firstDayOfWeek = DayOfWeek.MONDAY.value,
        )
        val filter = CatalogAssembler.effectiveFilter(DayFilter.APP, settings)
        assertEquals("9А", filter.schoolClass)
        assertEquals(2, filter.subgroup)
        assertEquals(WeekParity.ODD, filter.parityOverride)
        assertEquals(4L, filter.bellScheduleId)
    }

    @Test
    fun `effective filter keeps explicit widget overrides`() {
        val settings = AppSettings(schoolClass = "9А", subgroup = 2, activeBellScheduleId = 4)
        val filter = CatalogAssembler.effectiveFilter(
            DayFilter(schoolClass = "11Б", subgroup = 1, parityOverride = WeekParity.EVEN, bellScheduleId = 9),
            settings,
        )
        assertEquals("11Б", filter.schoolClass)
        assertEquals(1, filter.subgroup)
        assertEquals(WeekParity.EVEN, filter.parityOverride)
        assertEquals(9L, filter.bellScheduleId)
    }

    @Test
    fun `auto parity leaves the override empty`() {
        val settings = AppSettings(parityAuto = true, parityManual = WeekParity.ODD)
        val filter = CatalogAssembler.effectiveFilter(DayFilter.APP, settings)
        assertEquals(null, filter.parityOverride)
    }

    @Test
    fun `settings survive JSON round trip`() {
        val settings = AppSettings(
            theme = ThemeSpec(
                mode = ThemeMode.DARK,
                schemeVariant = SchemeVariant.RAINBOW,
                amoled = true,
            ),
            schoolClass = "8В",
            notificationsEnabled = false,
            notifyMinutesBefore = 10,
        )
        val raw = SettingsStore.encodeSettings(settings)
        assertEquals(settings, SettingsStore.decodeSettings(raw))
    }

    @Test
    fun `broken settings JSON falls back to defaults`() {
        val broken = SettingsStore.decodeSettings("{not json}")
        assertEquals(AppSettings(), broken)
        val empty = SettingsStore.decodeSettings(null)
        assertEquals(AppSettings(), empty)
    }

    @Test
    fun `unknown settings keys are ignored`() {
        val raw = """{"theme":{"mode":"light"},"futureField":42}"""
        val decoded = SettingsStore.decodeSettings(raw)
        assertEquals(ThemeMode.LIGHT, decoded.theme.mode)
    }

    @Test
    fun `widget profiles survive JSON round trip`() {
        val profiles = listOf(
            WidgetProfile(appWidgetId = 1, theme = ThemeSpec(mode = ThemeMode.LIGHT)),
            WidgetProfile(appWidgetId = 2, theme = ThemeSpec(mode = ThemeMode.DARK, amoled = true)),
        )
        val decoded = WidgetProfileStore.decode(WidgetProfileStore.encode(profiles))
        assertEquals(2, decoded.size)
        assertEquals(2, decoded[1].appWidgetId)
        assertTrue(decoded[1].theme.amoled)
    }

    @Test
    fun `backup payload serializes domain data`() {
        val payload = BackupPayload(
            subjects = listOf(Subject(1, "Математика", "Матем.")),
            lessons = listOf(Lesson(1, 1, 1, 1, "25", schoolClass = "9А")),
            bellSchedules = listOf(
                BellSchedule(1, "Обычный", true, listOf(BellTime(1, 1, 480, 525))),
            ),
        )
        val raw = BackupRepositoryImpl.json.encodeToString(BackupPayload.serializer(), payload)
        val decoded = BackupRepositoryImpl.json.decodeFromString(BackupPayload.serializer(), raw)
        assertEquals(payload, decoded)
    }

    @Test
    fun `seed catalogue is consistent`() {
        assertEquals(20, SeedData.subjects.size)
        assertTrue(SeedData.subjects.all { it.name.isNotBlank() && it.icon.isNotBlank() })
        assertEquals(1, SeedData.bellSchedules.count { it.schedule.isDefault })
        SeedData.bellSchedules.forEach { seeded ->
            assertTrue(seeded.times.isNotEmpty())
            seeded.times.forEachIndexed { index, time ->
                assertEquals(index + 1, time.lessonNumber)
                assertTrue(time.endMinutes > time.startMinutes)
            }
            val sorted = seeded.times.sortedBy { it.lessonNumber }
            assertEquals(seeded.times, sorted)
            seeded.times.zipWithNext().forEach { (first, second) ->
                assertTrue(second.startMinutes >= first.endMinutes)
            }
        }
    }

    @Test
    fun `lesson entity has no id after mapping a new lesson`() {
        val entity = LessonEntity(
            id = 0,
            dayOfWeek = 1,
            lessonNumber = 1,
            subjectId = 1,
            room = "",
            subgroup = null,
            weekParity = WeekParity.ALL,
            note = "",
            isCancelled = false,
            bellScheduleId = null,
            schoolClass = "",
        )
        assertNotNull(entity.toDomain())
    }

    @Test
    fun `moving lesson down shifts intermediate lessons up`() {
        val lessons = listOf(
            previewLesson(1, 1),
            previewLesson(2, 2),
            previewLesson(3, 3),
            previewLesson(4, 4),
        )
        val updated = applyReorder(lessons, movingId = 1, targetNumber = 4)
        assertEquals(mapOf(1L to 4, 2L to 1, 3L to 2, 4L to 3), updated)
    }

    @Test
    fun `moving lesson up shifts intermediate lessons down`() {
        val lessons = listOf(
            previewLesson(1, 1),
            previewLesson(2, 2),
            previewLesson(3, 3),
            previewLesson(4, 4),
        )
        val updated = applyReorder(lessons, movingId = 4, targetNumber = 2)
        assertEquals(mapOf(1L to 1, 2L to 3, 3L to 4, 4L to 2), updated)
    }

    @Test
    fun `moving lesson keeps subgroups of one slot together`() {
        val lessons = listOf(
            previewLesson(1, 1).copy(subgroup = 1),
            previewLesson(2, 1).copy(subgroup = 2),
            previewLesson(3, 2),
        )
        val updated = applyReorder(lessons, movingId = 1, targetNumber = 2)
        assertEquals(mapOf(1L to 2, 2L to 2, 3L to 1), updated)
    }

    @Test
    fun `moving lesson to same slot or unknown id changes nothing`() {
        val lessons = listOf(previewLesson(1, 1), previewLesson(2, 2))
        assertTrue(reorderLessons(lessons, movingId = 1, targetNumber = 1).isEmpty())
        assertTrue(reorderLessons(lessons, movingId = 99, targetNumber = 2).isEmpty())
    }

    private fun applyReorder(
        lessons: List<LessonEntity>,
        movingId: Long,
        targetNumber: Int,
    ): Map<Long, Int> {
        val updates = reorderLessons(lessons, movingId, targetNumber)
            .associateBy { it.id }
        return lessons.associate { lesson ->
            lesson.id to (updates[lesson.id]?.lessonNumber ?: lesson.lessonNumber)
        }
    }

    private fun previewLesson(id: Long, lessonNumber: Int) = LessonEntity(
        id = id,
        dayOfWeek = 1,
        lessonNumber = lessonNumber,
        subjectId = 1,
        room = "",
        subgroup = null,
        weekParity = WeekParity.ALL,
        note = "",
        isCancelled = false,
        bellScheduleId = null,
        schoolClass = "",
    )
}
