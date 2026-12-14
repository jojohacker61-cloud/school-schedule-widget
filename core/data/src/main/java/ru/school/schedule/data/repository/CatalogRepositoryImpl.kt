package ru.school.schedule.data.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import ru.school.schedule.data.datastore.SettingsStore
import ru.school.schedule.data.db.BellDao
import ru.school.schedule.data.db.BellScheduleEntity
import ru.school.schedule.data.db.BellTimeEntity
import ru.school.schedule.data.db.SubjectDao
import ru.school.schedule.data.seed.SeedData
import ru.school.schedule.data.toDomain
import ru.school.schedule.data.toEntity
import ru.school.schedule.data.withTimes
import ru.school.schedule.domain.model.BellSchedule
import ru.school.schedule.domain.model.Subject
import ru.school.schedule.domain.repository.CatalogRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CatalogRepositoryImpl @Inject constructor(
    private val subjectDao: SubjectDao,
    private val bellDao: BellDao,
    private val settingsStore: SettingsStore,
) : CatalogRepository {

    override fun observeSubjects(): Flow<List<Subject>> =
        subjectDao.observeAll().map { entities -> entities.map { it.toDomain() } }

    override fun observeBellSchedules(): Flow<List<BellSchedule>> = combine(
        bellDao.observeSchedules(),
        bellDao.observeTimes(),
    ) { schedules, times -> schedules.withTimes(times) }

    override suspend fun saveSubject(subject: Subject): Long =
        subjectDao.insert(subject.toEntity())

    override suspend fun deleteSubject(id: Long) = subjectDao.delete(id)

    override suspend fun saveBellSchedule(schedule: BellSchedule): Long {
        val id = bellDao.insertSchedule(schedule.toEntity())
        bellDao.deleteTimes(id)
        if (schedule.times.isNotEmpty()) {
            bellDao.insertTimes(
                schedule.times.map { time ->
                    BellTimeEntity(
                        scheduleId = id,
                        lessonNumber = time.lessonNumber,
                        startMinutes = time.startMinutes,
                        endMinutes = time.endMinutes,
                    )
                },
            )
        }
        return id
    }

    override suspend fun deleteBellSchedule(id: Long) {
        bellDao.deleteTimes(id)
        bellDao.deleteSchedule(id)
    }

    override suspend fun seedIfEmpty() {
        if (settingsStore.isSeeded.first()) return
        if (subjectDao.count() == 0) {
            SeedData.subjects.forEach { subjectDao.insert(it) }
        }
        if (bellDao.count() == 0) {
            SeedData.bellSchedules.forEach { seeded ->
                val id = bellDao.insertSchedule(
                    BellScheduleEntity(name = seeded.schedule.name, isDefault = seeded.schedule.isDefault),
                )
                bellDao.insertTimes(
                    seeded.times.map { time ->
                        BellTimeEntity(
                            scheduleId = id,
                            lessonNumber = time.lessonNumber,
                            startMinutes = time.startMinutes,
                            endMinutes = time.endMinutes,
                        )
                    },
                )
            }
        }
        settingsStore.markSeeded()
    }
}
