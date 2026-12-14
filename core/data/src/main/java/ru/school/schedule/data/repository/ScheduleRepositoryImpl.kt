package ru.school.schedule.data.repository

import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.isActive
import ru.school.schedule.data.CatalogAssembler
import ru.school.schedule.data.datastore.SettingsStore
import ru.school.schedule.data.db.BellDao
import ru.school.schedule.data.db.LessonDao
import ru.school.schedule.data.db.SubjectDao
import ru.school.schedule.data.toDomain
import ru.school.schedule.data.toEntity
import ru.school.schedule.data.withTimes
import ru.school.schedule.domain.model.AppSettings
import ru.school.schedule.domain.model.BellSchedule
import ru.school.schedule.domain.model.DayFilter
import ru.school.schedule.domain.model.DayState
import ru.school.schedule.domain.model.Lesson
import ru.school.schedule.domain.model.Subject
import ru.school.schedule.domain.model.WeekParity
import ru.school.schedule.domain.repository.ScheduleRepository
import ru.school.schedule.domain.time.TimeResolver
import java.time.LocalDate
import java.time.ZonedDateTime
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ScheduleRepositoryImpl @Inject constructor(
    private val lessonDao: LessonDao,
    private val subjectDao: SubjectDao,
    private val bellDao: BellDao,
    private val settingsStore: SettingsStore,
) : ScheduleRepository {

    private val resolver = TimeResolver()

    private data class Snapshot(
        val lessons: List<Lesson>,
        val subjects: Map<Long, Subject>,
        val schedules: List<BellSchedule>,
        val settings: AppSettings,
    )

    private fun snapshots(): Flow<Snapshot> = combine(
        lessonDao.observeAll(),
        subjectDao.observeAll(),
        bellDao.observeSchedules(),
        bellDao.observeTimes(),
        settingsStore.settings,
    ) { lessons, subjects, schedules, times, settings ->
        Snapshot(
            lessons = lessons.map { it.toDomain() },
            subjects = subjects.associate { it.id to it.toDomain() },
            schedules = schedules.withTimes(times),
            settings = settings,
        )
    }

    override fun observeToday(): Flow<DayState> =
        snapshots().combine(ticker()) { snapshot, now ->
            resolve(snapshot, now, DayFilter.APP)
        }

    override suspend fun dayState(
        date: LocalDate,
        filter: DayFilter,
        now: ZonedDateTime,
    ): DayState {
        val snapshot = snapshots().first()
        val effectiveNow = if (date == now.toLocalDate()) now else now.with(date)
        return resolve(snapshot, effectiveNow, filter)
    }

    override suspend fun saveLesson(lesson: Lesson): Long =
        lessonDao.insert(lesson.toEntity())

    override suspend fun deleteLesson(id: Long) = lessonDao.delete(id)

    override suspend fun moveLesson(id: Long, dayOfWeek: Int, lessonNumber: Int) =
        lessonDao.move(id, dayOfWeek, lessonNumber)

    override suspend fun copyDay(fromDay: Int, toDay: Int) {
        val source = lessonDao.getForDay(fromDay)
        if (source.isEmpty()) return
        lessonDao.insertAll(
            source.map { it.copy(id = 0L, dayOfWeek = toDay) },
        )
    }

    override suspend fun copyWeek(from: WeekParity, to: WeekParity) {
        val all = lessonDao.getAll()
        val source = if (from == WeekParity.ALL) all else all.filter { it.weekParity == from }
        if (source.isEmpty()) return
        lessonDao.insertAll(
            source.map { it.copy(id = 0L, weekParity = to) },
        )
    }

    override suspend fun replaceDay(dayOfWeek: Int, lessons: List<Lesson>) {
        lessonDao.replaceDay(
            dayOfWeek,
            lessons.map { it.copy(id = 0L, dayOfWeek = dayOfWeek).toEntity() },
        )
    }

    override suspend fun hasAnySchedule(): Boolean = lessonDao.count() > 0

    override suspend fun lessonBoundaries(
        date: LocalDate,
        filter: DayFilter,
        now: ZonedDateTime,
    ): List<ZonedDateTime> {
        val state = dayState(date, filter, now)
        val zone = now.zone
        return state.lessons
            .filterNot { it.isCancelled }
            .flatMap { slot ->
                listOf(
                    date.atTime(slot.start).atZone(zone),
                    date.atTime(slot.end).atZone(zone),
                )
            }
            .distinct()
            .sorted()
    }

    override fun observeLessons(): Flow<List<Lesson>> =
        lessonDao.observeAll().map { list -> list.map { it.toDomain() } }

    override fun observeClasses(): Flow<List<String>> =
        combine(
            lessonDao.observeClasses(),
            settingsStore.settings,
        ) { classes, settings ->
            (classes + settings.schoolClass)
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .distinct()
                .sortedBy { it.lowercase() }
        }

    private fun resolve(
        snapshot: Snapshot,
        now: ZonedDateTime,
        filter: DayFilter,
    ): DayState {
        val effective = CatalogAssembler.effectiveFilter(filter, snapshot.settings)
        val catalog = CatalogAssembler.bellCatalog(snapshot.schedules, effective.bellScheduleId)
        return resolver.resolve(
            now = now,
            lessons = snapshot.lessons,
            subjects = snapshot.subjects,
            bells = catalog,
            filter = effective,
            hasAnySchedule = snapshot.lessons.isNotEmpty(),
        )
    }

    private fun ticker(): Flow<ZonedDateTime> = flow {
        while (currentCoroutineContext().isActive) {
            emit(ZonedDateTime.now())
            delay(15_000L)
        }
    }
}
