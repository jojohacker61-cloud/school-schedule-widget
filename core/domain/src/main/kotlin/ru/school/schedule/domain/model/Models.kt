package ru.school.schedule.domain.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.temporal.WeekFields

/**
 * Parity of an academic week.
 *
 * [ALL] means "every week" for a lesson and "do not filter" for a filter.
 */
@Serializable
enum class WeekParity {
    @SerialName("all") ALL,
    @SerialName("even") EVEN,
    @SerialName("odd") ODD,
}

@Serializable
enum class TimeFormat {
    @SerialName("minutes") MINUTES,
    @SerialName("mm_ss") MM_SS,
    @SerialName("h24") H24,
    @SerialName("h12") H12,
}

@Serializable
data class Subject(
    val id: Long = 0L,
    val name: String,
    val shortName: String = "",
    val colorArgb: Int = 0xFF6750A4.toInt(),
    val icon: String = "📘",
    val teacher: String = "",
) {
    val displayShortName: String get() = shortName.ifBlank { name }
}

@Serializable
data class Lesson(
    val id: Long = 0L,
    val dayOfWeek: Int,
    val lessonNumber: Int,
    val subjectId: Long,
    val room: String = "",
    /** null means the whole class; 1 or 2 selects a subgroup. */
    val subgroup: Int? = null,
    val weekParity: WeekParity = WeekParity.ALL,
    val note: String = "",
    val isCancelled: Boolean = false,
    /** Overrides the default bell schedule for this lesson only. */
    val bellScheduleId: Long? = null,
    /** Empty string means the lesson is shared by every class. */
    val schoolClass: String = "",
)

@Serializable
data class BellTime(
    val scheduleId: Long,
    val lessonNumber: Int,
    val startMinutes: Int,
    val endMinutes: Int,
) {
    init {
        require(lessonNumber in 1..12) { "lessonNumber must be in 1..12" }
        require(startMinutes in 0..(24 * 60 - 1)) { "startMinutes out of range" }
        require(endMinutes in 0..(24 * 60 - 1)) { "endMinutes out of range" }
        require(endMinutes >= startMinutes) { "endMinutes must not be before startMinutes" }
    }
}

@Serializable
data class BellSchedule(
    val id: Long = 0L,
    val name: String,
    val isDefault: Boolean = false,
    val times: List<BellTime> = emptyList(),
)

@Serializable
data class AppSettings(
    val theme: ThemeSpec = ThemeSpec(),
    val widgetTheme: ThemeSpec = ThemeSpec(
        source = ThemeSource.PRESET,
        presetId = "graphite",
        mode = ThemeMode.DARK,
        amoled = true,
    ),
    val firstDayOfWeek: Int = DayOfWeek.MONDAY.value,
    val parityAuto: Boolean = true,
    val parityManual: WeekParity = WeekParity.ALL,
    val notificationsEnabled: Boolean = true,
    val notifyMinutesBefore: Int = 5,
    val timeFormat: TimeFormat = TimeFormat.MINUTES,
    val activeBellScheduleId: Long? = null,
    val schoolClass: String = "",
    val subgroup: Int? = null,
    val autoThemeEnabled: Boolean = false,
    val onboardingCompleted: Boolean = false,
)

data class DayFilter(
    val schoolClass: String? = null,
    val subgroup: Int? = null,
    /** null uses the real ISO week parity. */
    val parityOverride: WeekParity? = null,
    val bellScheduleId: Long? = null,
) {
    companion object {
        val APP = DayFilter()
    }
}

/** A lesson together with resolved bell times and catalog data. */
data class LessonSlot(
    val lesson: Lesson,
    val subject: Subject?,
    val startMinute: Int,
    val endMinute: Int,
    val isCurrent: Boolean = false,
    val isNext: Boolean = false,
    val progress: Float = 0f,
) {
    val number: Int get() = lesson.lessonNumber
    val isCancelled: Boolean get() = lesson.isCancelled
    val title: String get() = subject?.displayShortName ?: "Предмет"
    val fullTitle: String get() = subject?.name ?: title
    val room: String get() = lesson.room
    val icon: String get() = subject?.icon ?: "📘"
    val colorArgb: Int get() = subject?.colorArgb ?: 0xFF6750A4.toInt()
    val start: LocalTime get() = LocalTime.of(startMinute / 60, startMinute % 60)
    val end: LocalTime get() = LocalTime.of(endMinute / 60, endMinute % 60)
}

enum class DayPhase {
    NO_DATA,
    WEEKEND,
    BEFORE_FIRST,
    LESSON,
    BREAK,
    FINISHED,
}

data class DayState(
    val date: LocalDate,
    val dayOfWeek: Int,
    val parity: WeekParity,
    val phase: DayPhase,
    val current: LessonSlot?,
    val next: LessonSlot?,
    val lessons: List<LessonSlot>,
    val secondsLeft: Long,
    val phaseDurationSeconds: Long,
    val firstStartMinute: Int?,
    val lastEndMinute: Int?,
    val hasAnySchedule: Boolean,
) {
    val isSchoolDay: Boolean
        get() = phase != DayPhase.WEEKEND && phase != DayPhase.NO_DATA

    val progress: Float
        get() = current?.progress ?: 0f
}

@Serializable
enum class ThemeSource {
    @SerialName("dynamic") DYNAMIC,
    @SerialName("preset") PRESET,
    @SerialName("seed") SEED,
}

@Serializable
enum class SchemeVariant {
    @SerialName("tonal_spot") TONAL_SPOT,
    @SerialName("vibrant") VIBRANT,
    @SerialName("expressive") EXPRESSIVE,
    @SerialName("content") CONTENT,
    @SerialName("fidelity") FIDELITY,
    @SerialName("monochrome") MONOCHROME,
    @SerialName("neutral") NEUTRAL,
    @SerialName("rainbow") RAINBOW,
}

@Serializable
enum class ThemeMode {
    @SerialName("light") LIGHT,
    @SerialName("dark") DARK,
    @SerialName("system") SYSTEM,
}

@Serializable
enum class ContrastLevel {
    @SerialName("standard") STANDARD,
    @SerialName("medium") MEDIUM,
    @SerialName("high") HIGH;

    val m3Level: Double
        get() = when (this) {
            STANDARD -> 0.0
            MEDIUM -> 0.5
            HIGH -> 1.0
        }
}

@Serializable
data class PalettePreset(
    val id: String,
    val displayName: String,
    val seedArgb: Int,
)

@Serializable
data class ThemeSpec(
    val source: ThemeSource = ThemeSource.PRESET,
    val seedArgb: Int = PALETTE_RASPBERRY,
    val presetId: String = "raspberry",
    val schemeVariant: SchemeVariant = SchemeVariant.TONAL_SPOT,
    val mode: ThemeMode = ThemeMode.SYSTEM,
    val contrast: ContrastLevel = ContrastLevel.STANDARD,
    val amoled: Boolean = false,
    val fontScale: Float = 1f,
    val cornerRadiusDp: Float = 28f,
    val autoSwitchEnabled: Boolean = false,
    val lightStartMinute: Int = 7 * 60,
    val darkStartMinute: Int = 19 * 60,
) {
    /** Resolves the actual dark state including AMOLED and the auto schedule. */
    fun isDark(systemDark: Boolean, nowMinute: Int = nowMinute()): Boolean {
        if (amoled) return true
        return when (mode) {
            ThemeMode.LIGHT -> false
            ThemeMode.DARK -> true
            ThemeMode.SYSTEM -> if (autoSwitchEnabled) {
                !isMinuteInRange(nowMinute, lightStartMinute, darkStartMinute)
            } else {
                systemDark
            }
        }
    }

    fun resolvedSeed(explicitSeed: Int? = null): Int {
        if (explicitSeed != null) return explicitSeed
        return when (source) {
            ThemeSource.DYNAMIC -> seedArgb
            ThemeSource.PRESET -> PalettePresets.byId(presetId)?.seedArgb ?: seedArgb
            ThemeSource.SEED -> seedArgb
        }
    }

    companion object {
        const val PALETTE_RASPBERRY = 0xFFF5264B.toInt()

        fun isMinuteInRange(minute: Int, start: Int, end: Int): Boolean =
            if (start <= end) minute in start until end else minute >= start || minute < end

        private fun nowMinute(): Int {
            val now = ZonedDateTime.now(ZoneId.systemDefault())
            return now.hour * 60 + now.minute
        }
    }
}

object PalettePresets {
    val ALL: List<PalettePreset> = listOf(
        PalettePreset("raspberry", "Малина", 0xFFF5264B.toInt()),
        PalettePreset("ocean", "Океан", 0xFF0077B6.toInt()),
        PalettePreset("forest", "Лес", 0xFF2E7D32.toInt()),
        PalettePreset("lavender", "Лаванда", 0xFF7C4DFF.toInt()),
        PalettePreset("amber", "Янтарь", 0xFFFFA000.toInt()),
        PalettePreset("graphite", "Графит", 0xFF4A4A4A.toInt()),
        PalettePreset("sakura", "Сакура", 0xFFF06292.toInt()),
        PalettePreset("mint", "Мята", 0xFF00BFA5.toInt()),
        PalettePreset("indigo", "Индиго", 0xFF3F51B5.toInt()),
        PalettePreset("terracotta", "Терракота", 0xFFBF5B3D.toInt()),
        PalettePreset("cyber", "Кибер", 0xFF00E5FF.toInt()),
        PalettePreset("monochrome", "Монохром", 0xFF607D8B.toInt()),
    )

    fun byId(id: String): PalettePreset? = ALL.firstOrNull { it.id == id }
}

fun isoWeekParity(date: LocalDate): WeekParity {
    val week = date.get(WeekFields.ISO.weekOfWeekBasedYear())
    return if (week % 2 == 0) WeekParity.EVEN else WeekParity.ODD
}
