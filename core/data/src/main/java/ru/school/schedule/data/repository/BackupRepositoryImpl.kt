package ru.school.schedule.data.repository

import androidx.room.withTransaction
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import ru.school.schedule.data.datastore.SettingsStore
import ru.school.schedule.data.datastore.WidgetProfileStore
import ru.school.schedule.data.db.BellDao
import ru.school.schedule.data.db.BellScheduleEntity
import ru.school.schedule.data.db.BellTimeEntity
import ru.school.schedule.data.db.LessonDao
import ru.school.schedule.data.db.SchoolDatabase
import ru.school.schedule.data.db.SubjectDao
import ru.school.schedule.data.toDomain
import ru.school.schedule.data.toEntity
import ru.school.schedule.data.withTimes
import ru.school.schedule.domain.model.AppSettings
import ru.school.schedule.domain.model.BellSchedule
import ru.school.schedule.domain.model.Lesson
import ru.school.schedule.domain.model.Subject
import ru.school.schedule.domain.repository.BackupRepository
import ru.school.schedule.domain.widget.WidgetProfile
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
data class BackupPayload(
    val version: Int = 1,
    val subjects: List<Subject> = emptyList(),
    val lessons: List<Lesson> = emptyList(),
    val bellSchedules: List<BellSchedule> = emptyList(),
    val settings: AppSettings = AppSettings(),
    val widgets: List<WidgetProfile> = emptyList(),
)

@Singleton
class BackupRepositoryImpl @Inject constructor(
    private val database: SchoolDatabase,
    private val subjectDao: SubjectDao,
    private val lessonDao: LessonDao,
    private val bellDao: BellDao,
    private val settingsStore: SettingsStore,
    private val widgetStore: WidgetProfileStore,
) : BackupRepository {

    override suspend fun exportJson(): String {
        val payload = BackupPayload(
            subjects = subjectDao.getAll().map { it.toDomain() },
            lessons = lessonDao.getAll().map { it.toDomain() },
            bellSchedules = bellDao.getSchedules().withTimes(bellDao.getTimes()),
            settings = settingsStore.read(),
            widgets = widgetStore.read(),
        )
        return json.encodeToString(BackupPayload.serializer(), payload)
    }

    override suspend fun importJson(raw: String) {
        val payload = runCatching {
            json.decodeFromString(BackupPayload.serializer(), raw)
        }.getOrElse { throw IllegalArgumentException("Некорректный файл резервной копии") }

        database.withTransaction {
            subjectDao.clear()
            lessonDao.clear()
            bellDao.clearTimes()
            bellDao.clearSchedules()

            payload.subjects.forEach { subjectDao.insert(it.toEntity()) }
            payload.lessons.forEach { lessonDao.insert(it.toEntity()) }
            payload.bellSchedules.forEach { schedule ->
                val id = bellDao.insertSchedule(
                    BellScheduleEntity(name = schedule.name, isDefault = schedule.isDefault),
                )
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
        }
        settingsStore.set(payload.settings)
        widgetStore.write(payload.widgets)
    }

    override suspend fun resetAll() {
        database.withTransaction {
            subjectDao.clear()
            lessonDao.clear()
            bellDao.clearTimes()
            bellDao.clearSchedules()
        }
        settingsStore.set(AppSettings())
        widgetStore.write(emptyList())
    }

    companion object {
        val json: Json = Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
            prettyPrint = true
            isLenient = true
        }
    }
}
