package ru.school.schedule.domain.repository

import kotlinx.coroutines.flow.Flow
import ru.school.schedule.domain.model.AppSettings
import ru.school.schedule.domain.model.BellSchedule
import ru.school.schedule.domain.model.DayFilter
import ru.school.schedule.domain.model.DayState
import ru.school.schedule.domain.model.Lesson
import ru.school.schedule.domain.model.Subject
import ru.school.schedule.domain.model.ThemeSpec
import ru.school.schedule.domain.model.WeekParity
import ru.school.schedule.domain.widget.WidgetProfile
import java.time.LocalDate
import java.time.ZonedDateTime

interface ScheduleRepository {
    fun observeToday(): Flow<DayState>
    fun observeLessons(): Flow<List<Lesson>>
    fun observeClasses(): Flow<List<String>>

    suspend fun dayState(
        date: LocalDate = LocalDate.now(),
        filter: DayFilter = DayFilter.APP,
        now: ZonedDateTime = ZonedDateTime.now(),
    ): DayState

    suspend fun saveLesson(lesson: Lesson): Long
    suspend fun deleteLesson(id: Long)
    suspend fun moveLesson(id: Long, dayOfWeek: Int, lessonNumber: Int)
    suspend fun copyDay(fromDay: Int, toDay: Int)
    suspend fun copyWeek(from: WeekParity, to: WeekParity)
    suspend fun replaceDay(dayOfWeek: Int, lessons: List<Lesson>)
    suspend fun hasAnySchedule(): Boolean
    suspend fun lessonBoundaries(
        date: LocalDate,
        filter: DayFilter,
        now: ZonedDateTime = ZonedDateTime.now(),
    ): List<ZonedDateTime>
}

interface CatalogRepository {
    fun observeSubjects(): Flow<List<Subject>>
    fun observeBellSchedules(): Flow<List<BellSchedule>>
    suspend fun saveSubject(subject: Subject): Long
    suspend fun deleteSubject(id: Long)
    suspend fun saveBellSchedule(schedule: BellSchedule): Long
    suspend fun deleteBellSchedule(id: Long)
    suspend fun seedIfEmpty()
}

interface SettingsRepository {
    fun observeSettings(): Flow<AppSettings>
    suspend fun update(transform: (AppSettings) -> AppSettings)
    suspend fun set(settings: AppSettings)
}

interface WidgetProfileRepository {
    fun observeAll(): Flow<List<WidgetProfile>>
    suspend fun get(appWidgetId: Int): WidgetProfile?
    suspend fun save(profile: WidgetProfile)
    suspend fun delete(appWidgetId: Int)
    suspend fun applyToAll(profile: WidgetProfile)
    suspend fun applyThemeToAll(theme: ThemeSpec)
    suspend fun ensure(appWidgetId: Int, defaultTheme: ThemeSpec)
    suspend fun prune(existingIds: Set<Int>)
}

interface BackupRepository {
    suspend fun exportJson(): String
    suspend fun importJson(raw: String)
    suspend fun resetAll()
}
