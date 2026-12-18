package ru.school.schedule.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface SubjectDao {
    @Query("SELECT * FROM subjects ORDER BY name COLLATE NOCASE")
    fun observeAll(): Flow<List<SubjectEntity>>

    @Query("SELECT * FROM subjects ORDER BY name COLLATE NOCASE")
    suspend fun getAll(): List<SubjectEntity>

    @Query("SELECT * FROM subjects WHERE id = :id")
    suspend fun getById(id: Long): SubjectEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: SubjectEntity): Long

    @Update
    suspend fun update(entity: SubjectEntity)

    @Query("DELETE FROM subjects WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("SELECT COUNT(*) FROM subjects")
    suspend fun count(): Int

    @Query("DELETE FROM subjects")
    suspend fun clear()
}

@Dao
interface LessonDao {
    @Query("SELECT * FROM lessons ORDER BY dayOfWeek, lessonNumber, subgroup")
    fun observeAll(): Flow<List<LessonEntity>>

    @Query("SELECT * FROM lessons ORDER BY dayOfWeek, lessonNumber, subgroup")
    suspend fun getAll(): List<LessonEntity>

    @Query("SELECT * FROM lessons WHERE dayOfWeek = :day ORDER BY lessonNumber")
    suspend fun getForDay(day: Int): List<LessonEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: LessonEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<LessonEntity>)

    @Update
    suspend fun update(entity: LessonEntity)

    @Update
    suspend fun updateAll(entities: List<LessonEntity>)

    @Transaction
    suspend fun move(id: Long, day: Int, targetNumber: Int) {
        val lessons = getForDay(day)
        val updates = reorderLessons(lessons, id, targetNumber)
        if (updates.isNotEmpty()) {
            updateAll(updates)
        }
    }

    @Query("DELETE FROM lessons WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM lessons WHERE dayOfWeek = :day")
    suspend fun deleteForDay(day: Int)

    @Query("SELECT COUNT(*) FROM lessons")
    suspend fun count(): Int

    @Query("SELECT DISTINCT schoolClass FROM lessons WHERE schoolClass != '' ORDER BY schoolClass")
    fun observeClasses(): Flow<List<String>>

    @Query("DELETE FROM lessons")
    suspend fun clear()

    @Transaction
    suspend fun replaceDay(day: Int, entities: List<LessonEntity>) {
        deleteForDay(day)
        insertAll(entities)
    }
}

internal fun reorderLessons(
    lessons: List<LessonEntity>,
    movingId: Long,
    targetNumber: Int,
): List<LessonEntity> {
    val moving = lessons.firstOrNull { it.id == movingId } ?: return emptyList()
    val sourceNumber = moving.lessonNumber
    if (sourceNumber == targetNumber) return emptyList()
    return if (targetNumber > sourceNumber) {
        lessons.mapNotNull { lesson ->
            when {
                lesson.lessonNumber == sourceNumber ->
                    lesson.copy(lessonNumber = targetNumber)
                lesson.lessonNumber in (sourceNumber + 1)..targetNumber ->
                    lesson.copy(lessonNumber = lesson.lessonNumber - 1)
                else -> null
            }
        }
    } else {
        lessons.mapNotNull { lesson ->
            when {
                lesson.lessonNumber == sourceNumber ->
                    lesson.copy(lessonNumber = targetNumber)
                lesson.lessonNumber in targetNumber until sourceNumber ->
                    lesson.copy(lessonNumber = lesson.lessonNumber + 1)
                else -> null
            }
        }
    }
}

@Dao
interface BellDao {
    @Query("SELECT * FROM bell_schedules ORDER BY id")
    fun observeSchedules(): Flow<List<BellScheduleEntity>>

    @Query("SELECT * FROM bell_schedules ORDER BY id")
    suspend fun getSchedules(): List<BellScheduleEntity>

    @Query("SELECT * FROM bell_times ORDER BY scheduleId, lessonNumber")
    fun observeTimes(): Flow<List<BellTimeEntity>>

    @Query("SELECT * FROM bell_times ORDER BY scheduleId, lessonNumber")
    suspend fun getTimes(): List<BellTimeEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSchedule(entity: BellScheduleEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTimes(entities: List<BellTimeEntity>)

    @Query("DELETE FROM bell_schedules WHERE id = :id")
    suspend fun deleteSchedule(id: Long)

    @Query("DELETE FROM bell_times WHERE scheduleId = :id")
    suspend fun deleteTimes(id: Long)

    @Query("SELECT COUNT(*) FROM bell_schedules")
    suspend fun count(): Int

    @Query("DELETE FROM bell_schedules")
    suspend fun clearSchedules()

    @Query("DELETE FROM bell_times")
    suspend fun clearTimes()
}
