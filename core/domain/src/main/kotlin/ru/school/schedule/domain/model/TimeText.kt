package ru.school.schedule.domain.model

import java.time.LocalTime
import java.util.Locale
import kotlin.math.ceil

object TimeText {

    fun clock(minuteOfDay: Int): String {
        val safe = minuteOfDay.coerceIn(0, 24 * 60 - 1)
        return LocalTime.of(safe / 60, safe % 60).toString()
    }

    fun clockShort(minuteOfDay: Int): String =
        "%02d:%02d".format(Locale.US, minuteOfDay / 60, minuteOfDay % 60)

    fun minutesLeft(seconds: Long): Long = ceil(seconds.coerceAtLeast(0) / 60.0).toLong()

    fun countdown(seconds: Long): String {
        val s = seconds.coerceAtLeast(0)
        return if (s >= 3600) {
            "%d:%02d:%02d".format(Locale.US, s / 3600, (s % 3600) / 60, s % 60)
        } else {
            "%02d:%02d".format(Locale.US, s / 60, s % 60)
        }
    }

    fun durationMinutes(minutes: Long): String {
        val h = minutes / 60
        val m = minutes % 60
        return if (h > 0) "$h ч $m мин" else "$m мин"
    }
}

fun Int.argbAlpha(percent: Int): Int {
    val alpha = (percent.coerceIn(0, 100) * 255 / 100)
    return (this and 0x00FFFFFF) or (alpha shl 24)
}
