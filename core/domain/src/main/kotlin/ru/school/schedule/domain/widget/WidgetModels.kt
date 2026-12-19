package ru.school.schedule.domain.widget

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import ru.school.schedule.domain.model.DayPhase
import ru.school.schedule.domain.model.DayState
import ru.school.schedule.domain.model.LessonSlot
import ru.school.schedule.domain.model.PalettePresets
import ru.school.schedule.domain.model.ThemeMode
import ru.school.schedule.domain.model.ThemeSpec
import ru.school.schedule.domain.model.TimeFormat
import ru.school.schedule.domain.model.WeekParity
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.ceil

@Serializable
enum class WidgetSizeMode {
    RESPONSIVE, SMALL, MEDIUM, WIDE, TALL, LARGE
}

@Serializable
enum class BackgroundStyle {
    THEME_SURFACE, SOLID, TRANSPARENT
}

@Serializable
enum class WidgetShape {
    ROUNDED_RECT, SQUIRCLE, CAPSULE, NONE
}

@Serializable
enum class WidgetFont {
    SYSTEM, ROUNDED, MONOSPACE
}

@Serializable
enum class ProgressStyle {
    RING, SEGMENTS, BAR, NONE
}

object WidgetProgressDefaults {
    const val MIN_SIZE_DP = 24f
    const val MAX_SIZE_DP = 64f
    const val DEFAULT_SIZE_DP = 26f

    /** From this ring diameter the percentage is drawn inside the ring. */
    const val INSIDE_PERCENT_FROM_DP = 36f
}

@Serializable
enum class TapActionType {
    OPEN_APP, OPEN_TODAY, OPEN_SCHEDULE, OPEN_LESSON, REFRESH
}

@Serializable
data class TapAction(
    val type: TapActionType = TapActionType.OPEN_TODAY,
    val lessonNumber: Int? = null,
)

@Serializable
data class WidgetBackgroundSpec(
    val style: BackgroundStyle = BackgroundStyle.THEME_SURFACE,
    val colorArgb: Int? = null,
    val alphaPercent: Int = 100,
    val blurPercent: Int = 0,
    val shape: WidgetShape = WidgetShape.SQUIRCLE,
    val cornerRadiusDp: Float = 28f,
    val paddingDp: Float = 16f,
)

@Serializable
data class WidgetTextSpec(
    val scalePercent: Int = 100,
    val font: WidgetFont = WidgetFont.SYSTEM,
    val titleWeight: Int = 700,
    val uppercaseLabels: Boolean = false,
)

@Serializable
data class WidgetContentFlags(
    val showLessonList: Boolean = true,
    val showRooms: Boolean = true,
    val showSubjectIcons: Boolean = true,
    val showTeacher: Boolean = false,
    val showNext: Boolean = true,
    val showProgress: Boolean = true,
    val showLessonNumber: Boolean = true,
    val showClassName: Boolean = true,
)

@Serializable
data class WidgetProgressSpec(
    val style: ProgressStyle = ProgressStyle.RING,
    val thicknessDp: Float = 6f,
    val sizeDp: Float = WidgetProgressDefaults.DEFAULT_SIZE_DP,
)

@Serializable
data class WidgetProfile(
    val appWidgetId: Int = 0,
    val theme: ThemeSpec = ThemeSpec(
        source = ru.school.schedule.domain.model.ThemeSource.PRESET,
        presetId = "raspberry",
        mode = ThemeMode.DARK,
        amoled = true,
    ),
    val sizeMode: WidgetSizeMode = WidgetSizeMode.RESPONSIVE,
    val background: WidgetBackgroundSpec = WidgetBackgroundSpec(),
    val text: WidgetTextSpec = WidgetTextSpec(),
    val content: WidgetContentFlags = WidgetContentFlags(),
    val progress: WidgetProgressSpec = WidgetProgressSpec(),
    val accentArgb: Int? = null,
    val tapAction: TapAction = TapAction(),
    val scheduleId: Long? = null,
    val schoolClass: String? = null,
    val subgroup: Int? = null,
    val parityOverride: WeekParity? = null,
    val updatedAtEpochMs: Long = 0L,
) {
    fun withPreset(presetId: String): WidgetProfile {
        val preset = PalettePresets.byId(presetId) ?: return this
        return copy(
            theme = theme.copy(
                source = ru.school.schedule.domain.model.ThemeSource.PRESET,
                presetId = preset.id,
                seedArgb = preset.seedArgb,
            ),
            accentArgb = null,
        )
    }

    companion object {
        fun defaultFor(appWidgetId: Int, theme: ThemeSpec): WidgetProfile =
            WidgetProfile(appWidgetId = appWidgetId, theme = theme)
    }
}

object WidgetProfileCodec {
    val json: Json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        isLenient = false
    }

    fun encode(profile: WidgetProfile): String = json.encodeToString(WidgetProfile.serializer(), profile)

    fun decode(raw: String?): WidgetProfile? {
        if (raw.isNullOrBlank()) return null
        return runCatching { json.decodeFromString(WidgetProfile.serializer(), raw) }.getOrNull()
    }
}

enum class WidgetState {
    LESSON,
    BREAK,
    BEFORE_FIRST,
    FINISHED,
    WEEKEND,
    NO_DATA,
}

data class WidgetRow(
    val number: Int,
    val title: String,
    val room: String,
    val isCurrent: Boolean,
    val isCancelled: Boolean,
    val isNext: Boolean = false,
)

data class WidgetUiModel(
    val state: WidgetState,
    val headerTop: String,
    val headerAccent: String,
    val accentIsPrimary: Boolean,
    val subjectIcon: String,
    val subjectTitle: String,
    val subjectFullTitle: String,
    val teacher: String,
    val room: String,
    val lessonNumber: Int?,
    val secondsLeft: Long,
    val progress: Float,
    val nextPrefix: String,
    val nextTitle: String,
    val nextRoom: String,
    val rows: List<WidgetRow>,
    val lastBellText: String,
    val message: String,
    val className: String,
    val countdownLabel: String,
    val countdownValue: String,
) {
    val hasNext: Boolean get() = nextTitle.isNotBlank()
    val hasSubject: Boolean get() = subjectTitle.isNotBlank()

    /** Current lesson when one is in progress, otherwise the next upcoming lesson. */
    val activeRowNumber: Int?
        get() = rows.firstOrNull { it.isCurrent }?.number
            ?: rows.firstOrNull { it.isNext }?.number

    /**
     * Rows that fit into [maxRows]. When the whole list does not fit, the
     * window slides so the active lesson stays visible.
     */
    fun visibleRows(maxRows: Int): List<WidgetRow> {
        if (maxRows <= 0) return emptyList()
        if (rows.size <= maxRows) return rows
        val activeIndex = rows.indexOfFirst { it.number == activeRowNumber }
        if (activeIndex < 0) return rows.take(maxRows)
        val start = (activeIndex - maxRows / 2).coerceIn(0, rows.size - maxRows)
        return rows.subList(start, start + maxRows)
    }
}

object WidgetModelFactory {

    fun build(
        day: DayState,
        profile: WidgetProfile,
        timeFormat: TimeFormat = TimeFormat.MINUTES,
        className: String = profile.schoolClass.orEmpty(),
        nowMinute: Int? = null,
    ): WidgetUiModel {
        val flags = profile.content
        val current = day.current
        val next = day.next

        val rows = day.lessons.map { slot ->
            WidgetRow(
                number = slot.number,
                title = subjectTitle(slot),
                room = slot.room,
                isCurrent = slot.isCurrent,
                isCancelled = slot.isCancelled,
                isNext = slot.isNext,
            )
        }

        val seconds = day.secondsLeft
        val countdownValue = countdownValue(seconds, timeFormat, current, next)
        val countdownLabel = countdownLabel(day.phase, timeFormat)

        return when (day.phase) {
            DayPhase.LESSON -> {
                val slot = current ?: next ?: day.lessons.firstOrNull()
                WidgetUiModel(
                    state = WidgetState.LESSON,
                    headerTop = if (flags.showRooms && slot?.room?.isNotBlank() == true) {
                        "каб. ${slot.room}"
                    } else {
                        className.takeIf { flags.showClassName } ?: "Сегодня"
                    },
                    headerAccent = uppercaseLabel("УРОК ${slot?.number ?: ""}", profile),
                    accentIsPrimary = true,
                    subjectIcon = if (flags.showSubjectIcons) slot?.icon.orEmpty() else "",
                    subjectTitle = slot?.let(::subjectTitle).orEmpty(),
                    subjectFullTitle = slot?.fullTitle.orEmpty(),
                    teacher = if (flags.showTeacher) slot?.subject?.teacher.orEmpty() else "",
                    room = slot?.room.orEmpty(),
                    lessonNumber = slot?.number,
                    secondsLeft = seconds,
                    progress = day.progress,
                    nextPrefix = if (flags.showNext && next != null) "Далее:" else "",
                    nextTitle = next?.let(::nextTitle).orEmpty(),
                    nextRoom = next?.room.orEmpty(),
                    rows = rows,
                    lastBellText = "",
                    message = "",
                    className = className,
                    countdownLabel = countdownLabel,
                    countdownValue = countdownValue,
                )
            }

            DayPhase.BREAK -> {
                WidgetUiModel(
                    state = WidgetState.BREAK,
                    headerTop = uppercaseLabel("ПЕРЕМЕНА", profile),
                    headerAccent = if (flags.showNext && next != null) {
                        "УРОК ${next.number}"
                    } else {
                        ""
                    },
                    accentIsPrimary = true,
                    subjectIcon = "☕",
                    subjectTitle = "Перемена",
                    subjectFullTitle = "Перемена",
                    teacher = "",
                    room = "",
                    lessonNumber = null,
                    secondsLeft = seconds,
                    progress = if (day.phaseDurationSeconds > 0) {
                        (1f - seconds.toFloat() / day.phaseDurationSeconds.toFloat()).coerceIn(0f, 1f)
                    } else {
                        0f
                    },
                    nextPrefix = if (flags.showNext && next != null) "Далее:" else "",
                    nextTitle = next?.let(::nextTitle).orEmpty(),
                    nextRoom = next?.room.orEmpty(),
                    rows = rows,
                    lastBellText = "",
                    message = "",
                    className = className,
                    countdownLabel = countdownLabel,
                    countdownValue = countdownValue,
                )
            }

            DayPhase.BEFORE_FIRST -> {
                val first = next ?: day.lessons.firstOrNull()
                WidgetUiModel(
                    state = WidgetState.BEFORE_FIRST,
                    headerTop = uppercaseLabel("ДО НАЧАЛА", profile),
                    headerAccent = "УРОК ${first?.number ?: 1}",
                    accentIsPrimary = true,
                    subjectIcon = if (flags.showSubjectIcons) first?.icon.orEmpty() else "",
                    subjectTitle = first?.let(::subjectTitle).orEmpty(),
                    subjectFullTitle = first?.fullTitle.orEmpty(),
                    teacher = if (flags.showTeacher) first?.subject?.teacher.orEmpty() else "",
                    room = first?.room.orEmpty(),
                    lessonNumber = first?.number,
                    secondsLeft = seconds,
                    progress = 0f,
                    nextPrefix = if (flags.showNext && first != null) "Начало:" else "",
                    nextTitle = first?.let { formatClock(it.startMinute, timeFormat) }.orEmpty(),
                    nextRoom = first?.room.orEmpty(),
                    rows = rows,
                    lastBellText = "",
                    message = "",
                    className = className,
                    countdownLabel = countdownLabel,
                    countdownValue = countdownValue,
                )
            }

            DayPhase.FINISHED -> {
                WidgetUiModel(
                    state = WidgetState.FINISHED,
                    headerTop = "Уроки закончились",
                    headerAccent = day.lastEndMinute?.let {
                        "ЗВОНОК ${formatClock(it, timeFormat)}"
                    }.orEmpty(),
                    accentIsPrimary = false,
                    subjectIcon = "",
                    subjectTitle = "",
                    subjectFullTitle = "",
                    teacher = "",
                    room = "",
                    lessonNumber = null,
                    secondsLeft = 0L,
                    progress = 0f,
                    nextPrefix = "",
                    nextTitle = "",
                    nextRoom = "",
                    rows = rows,
                    lastBellText = day.lastEndMinute?.let { formatClock(it, timeFormat) }.orEmpty(),
                    message = "До завтра!",
                    className = className,
                    countdownLabel = "",
                    countdownValue = "",
                )
            }

            DayPhase.WEEKEND -> {
                WidgetUiModel(
                    state = WidgetState.WEEKEND,
                    headerTop = "Выходной",
                    headerAccent = "",
                    accentIsPrimary = false,
                    subjectIcon = "🌤",
                    subjectTitle = "Уроков нет",
                    subjectFullTitle = "Уроков нет",
                    teacher = "",
                    room = "",
                    lessonNumber = null,
                    secondsLeft = 0L,
                    progress = 0f,
                    nextPrefix = "",
                    nextTitle = "",
                    nextRoom = "",
                    rows = rows,
                    lastBellText = "",
                    message = "Отдыхайте — расписание начнётся в понедельник",
                    className = className,
                    countdownLabel = "",
                    countdownValue = "",
                )
            }

            DayPhase.NO_DATA -> {
                WidgetUiModel(
                    state = WidgetState.NO_DATA,
                    headerTop = "Расписание",
                    headerAccent = "ПУСТО",
                    accentIsPrimary = true,
                    subjectIcon = "➕",
                    subjectTitle = "Добавьте расписание",
                    subjectFullTitle = "Добавьте расписание",
                    teacher = "",
                    room = "",
                    lessonNumber = null,
                    secondsLeft = 0L,
                    progress = 0f,
                    nextPrefix = "",
                    nextTitle = "",
                    nextRoom = "",
                    rows = emptyList(),
                    lastBellText = "",
                    message = "Нажмите, чтобы открыть редактор",
                    className = className,
                    countdownLabel = "",
                    countdownValue = "",
                )
            }
        }
    }

    fun subjectTitle(slot: LessonSlot): String = slot.subject?.displayShortName ?: slot.title

    fun nextTitle(slot: LessonSlot): String {
        val suffix = if (slot.room.isNotBlank()) " (${slot.room})" else ""
        return subjectTitle(slot) + suffix
    }

    fun formatClock(minuteOfDay: Int, format: TimeFormat): String {
        val safe = minuteOfDay.coerceIn(0, 24 * 60 - 1)
        val time = LocalTime.of(safe / 60, safe % 60)
        return when (format) {
            TimeFormat.H12 -> time.format(
                DateTimeFormatter.ofPattern("h:mm a", Locale.forLanguageTag("ru")),
            )
            else -> time.format(DateTimeFormatter.ofPattern("HH:mm"))
        }
    }

    fun countdownValue(
        seconds: Long,
        format: TimeFormat,
        current: LessonSlot?,
        next: LessonSlot?,
    ): String = when (format) {
        TimeFormat.MINUTES -> ceil(seconds.coerceAtLeast(0) / 60.0).toInt().toString()
        TimeFormat.MM_SS -> {
            val s = seconds.coerceAtLeast(0)
            "%02d:%02d".format(Locale.US, s / 60, s % 60)
        }
        TimeFormat.H24 -> current?.endMinute?.let { formatClock(it, TimeFormat.H24) }
            ?: next?.startMinute?.let { formatClock(it, TimeFormat.H24) }.orEmpty()
        TimeFormat.H12 -> current?.endMinute?.let { formatClock(it, TimeFormat.H12) }
            ?: next?.startMinute?.let { formatClock(it, TimeFormat.H12) }.orEmpty()
    }

    private fun countdownLabel(phase: DayPhase, format: TimeFormat): String = when (phase) {
        DayPhase.LESSON -> when (format) {
            TimeFormat.MINUTES, TimeFormat.MM_SS -> "мин"
            else -> "до звонка"
        }
        DayPhase.BREAK -> when (format) {
            TimeFormat.MINUTES, TimeFormat.MM_SS -> "мин"
            else -> "перемена"
        }
        DayPhase.BEFORE_FIRST -> "мин"
        else -> ""
    }

    private fun uppercaseLabel(value: String, profile: WidgetProfile): String =
        if (profile.text.uppercaseLabels) value.uppercase(Locale.forLanguageTag("ru")) else value
}
