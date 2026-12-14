package ru.school.schedule.data

import ru.school.schedule.data.db.BellScheduleEntity
import ru.school.schedule.data.db.BellTimeEntity
import ru.school.schedule.data.db.LessonEntity
import ru.school.schedule.data.db.SubjectEntity
import ru.school.schedule.domain.model.BellSchedule
import ru.school.schedule.domain.model.BellTime
import ru.school.schedule.domain.model.Lesson
import ru.school.schedule.domain.model.Subject

fun SubjectEntity.toDomain(): Subject = Subject(
    id = id,
    name = name,
    shortName = shortName,
    colorArgb = colorArgb,
    icon = icon,
    teacher = teacher,
)

fun Subject.toEntity(): SubjectEntity = SubjectEntity(
    id = id,
    name = name,
    shortName = shortName,
    colorArgb = colorArgb,
    icon = icon,
    teacher = teacher,
)

fun LessonEntity.toDomain(): Lesson = Lesson(
    id = id,
    dayOfWeek = dayOfWeek,
    lessonNumber = lessonNumber,
    subjectId = subjectId,
    room = room,
    subgroup = subgroup,
    weekParity = weekParity,
    note = note,
    isCancelled = isCancelled,
    bellScheduleId = bellScheduleId,
    schoolClass = schoolClass,
)

fun Lesson.toEntity(): LessonEntity = LessonEntity(
    id = id,
    dayOfWeek = dayOfWeek,
    lessonNumber = lessonNumber,
    subjectId = subjectId,
    room = room,
    subgroup = subgroup,
    weekParity = weekParity,
    note = note,
    isCancelled = isCancelled,
    bellScheduleId = bellScheduleId,
    schoolClass = schoolClass,
)

fun BellTimeEntity.toDomain(): BellTime = BellTime(
    scheduleId = scheduleId,
    lessonNumber = lessonNumber,
    startMinutes = startMinutes,
    endMinutes = endMinutes,
)

fun BellTime.toEntity(): BellTimeEntity = BellTimeEntity(
    scheduleId = scheduleId,
    lessonNumber = lessonNumber,
    startMinutes = startMinutes,
    endMinutes = endMinutes,
)

fun BellSchedule.toEntity(): BellScheduleEntity = BellScheduleEntity(
    id = id,
    name = name,
    isDefault = isDefault,
)

fun List<BellScheduleEntity>.withTimes(times: List<BellTimeEntity>): List<BellSchedule> {
    val grouped = times.groupBy { it.scheduleId }
    return map { entity ->
        BellSchedule(
            id = entity.id,
            name = entity.name,
            isDefault = entity.isDefault,
            times = grouped[entity.id].orEmpty()
                .sortedBy { it.lessonNumber }
                .map { it.toDomain() },
        )
    }
}
