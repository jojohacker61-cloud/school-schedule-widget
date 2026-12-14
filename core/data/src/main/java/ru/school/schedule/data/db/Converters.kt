package ru.school.schedule.data.db

import androidx.room.TypeConverter
import ru.school.schedule.domain.model.WeekParity

class Converters {
    @TypeConverter
    fun parityToString(parity: WeekParity): String = parity.name

    @TypeConverter
    fun stringToParity(raw: String): WeekParity =
        runCatching { WeekParity.valueOf(raw) }.getOrDefault(WeekParity.ALL)
}
