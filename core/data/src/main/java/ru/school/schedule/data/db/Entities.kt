package ru.school.schedule.data.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import ru.school.schedule.domain.model.WeekParity

@Entity(tableName = "subjects")
data class SubjectEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val shortName: String,
    val colorArgb: Int,
    val icon: String,
    val teacher: String,
)

@Entity(
    tableName = "lessons",
    indices = [
        Index("dayOfWeek"),
        Index("lessonNumber"),
        Index("schoolClass"),
    ],
)
data class LessonEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val dayOfWeek: Int,
    val lessonNumber: Int,
    val subjectId: Long,
    val room: String,
    val subgroup: Int?,
    val weekParity: WeekParity,
    val note: String,
    val isCancelled: Boolean,
    val bellScheduleId: Long?,
    val schoolClass: String,
)

@Entity(tableName = "bell_schedules")
data class BellScheduleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val isDefault: Boolean,
)

@Entity(
    tableName = "bell_times",
    primaryKeys = ["scheduleId", "lessonNumber"],
    indices = [Index("scheduleId")],
)
data class BellTimeEntity(
    val scheduleId: Long,
    val lessonNumber: Int,
    val startMinutes: Int,
    val endMinutes: Int,
)
