package ru.school.schedule.feature.today

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ru.school.schedule.designsystem.component.Dimens
import ru.school.schedule.designsystem.component.EmptyState
import ru.school.schedule.designsystem.component.LabelPill
import ru.school.schedule.designsystem.component.ProgressRing
import ru.school.schedule.designsystem.component.SectionHeader
import ru.school.schedule.designsystem.component.SubjectAvatar
import ru.school.schedule.domain.model.DayPhase
import ru.school.schedule.domain.model.DayState
import ru.school.schedule.domain.model.LessonSlot
import ru.school.schedule.domain.model.TimeFormat
import ru.school.schedule.domain.model.TimeText
import ru.school.schedule.domain.model.WeekParity
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun TodayRoute(
    onOpenSchedule: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: TodayViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    TodayScreen(
        state = state,
        onOpenSchedule = onOpenSchedule,
        modifier = modifier,
    )
}

@Composable
fun TodayScreen(
    state: TodayUiState,
    onOpenSchedule: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val day = state.day
    if (day == null) {
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Загрузка расписания…", style = MaterialTheme.typography.bodyMedium)
        }
        return
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(
            start = Dimens.screenPadding,
            end = Dimens.screenPadding,
            top = 12.dp,
            bottom = 24.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item { DayHeader(day) }
        item {
            HeroCard(
                day = day,
                timeFormat = state.settings.timeFormat,
                onOpenSchedule = onOpenSchedule,
            )
        }
        if (day.phase == DayPhase.NO_DATA) {
            item {
                EmptyState(
                    icon = "📅",
                    title = "Расписание пока пустое",
                    text = "Добавьте предметы и уроки — виджет сразу подхватит изменения.",
                    actionLabel = "Открыть редактор",
                    onAction = onOpenSchedule,
                )
            }
        }
        if (day.lessons.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "Все уроки · ${day.lessons.size}",
                    actionLabel = "Изменить",
                    onAction = onOpenSchedule,
                )
            }
            item {
                LessonsList(slots = day.lessons)
            }
        }
        if (day.phase == DayPhase.WEEKEND) {
            item {
                EmptyState(
                    icon = "🌤",
                    title = "Сегодня уроков нет",
                    text = "Отдыхайте — расписание вернётся в следующий учебный день.",
                )
            }
        }
    }
}

@Composable
private fun DayHeader(day: DayState) {
    val formatter = rememberFormatter()
    val dateText = formatter.format(day.date).replaceFirstChar { it.titlecase(Locale.forLanguageTag("ru")) }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = dateText,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = phaseSubtitle(day),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        when (day.parity) {
            WeekParity.EVEN -> LabelPill(
                text = "Чётная неделя",
                container = MaterialTheme.colorScheme.secondaryContainer,
                content = MaterialTheme.colorScheme.onSecondaryContainer,
            )
            WeekParity.ODD -> LabelPill(
                text = "Нечётная неделя",
                container = MaterialTheme.colorScheme.tertiaryContainer,
                content = MaterialTheme.colorScheme.onTertiaryContainer,
            )
            WeekParity.ALL -> Unit
        }
    }
}

@Composable
private fun HeroCard(
    day: DayState,
    timeFormat: TimeFormat,
    onOpenSchedule: () -> Unit,
) {
    val slot = day.current ?: day.next ?: day.lessons.firstOrNull()
    val accent = slot?.let { Color(it.colorArgb) } ?: MaterialTheme.colorScheme.primary
    val isIdle = day.phase == DayPhase.FINISHED ||
        day.phase == DayPhase.WEEKEND ||
        day.phase == DayPhase.NO_DATA
    val showSlot = slot != null && when (day.phase) {
        DayPhase.LESSON, DayPhase.BREAK, DayPhase.BEFORE_FIRST -> true
        DayPhase.FINISHED, DayPhase.WEEKEND, DayPhase.NO_DATA -> false
    }

    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (isIdle) {
                MaterialTheme.colorScheme.surfaceContainer
            } else {
                MaterialTheme.colorScheme.primaryContainer
            },
        ),
        shape = MaterialTheme.shapes.extraLarge,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                LabelPill(
                    text = phaseTitle(day),
                    container = if (isIdle) {
                        MaterialTheme.colorScheme.secondaryContainer
                    } else {
                        MaterialTheme.colorScheme.primary
                    },
                    content = if (isIdle) {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    } else {
                        MaterialTheme.colorScheme.onPrimary
                    },
                )
                Spacer(Modifier.weight(1f))
                if (showSlot && slot != null) {
                    Text(
                        text = "${TimeText.clockShort(slot.startMinute)}–${TimeText.clockShort(slot.endMinute)}",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (isIdle) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                        },
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            if (showSlot && slot != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SubjectAvatar(icon = slot.icon, accent = accent, size = 54)
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = slot.fullTitle,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        val details = buildList {
                            if (slot.room.isNotBlank()) add("каб. ${slot.room}")
                            if (slot.subject?.teacher?.isNotBlank() == true) add(slot.subject!!.teacher)
                        }.joinToString(" · ")
                        if (details.isNotBlank()) {
                            Text(
                                text = details,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    if (day.phase == DayPhase.LESSON) {
                        ProgressRing(
                            progress = day.progress,
                            size = 58,
                            color = accent,
                            track = MaterialTheme.colorScheme.surfaceContainerHighest,
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = countdownValue(day, timeFormat),
                        style = MaterialTheme.typography.displaySmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = countdownLabel(day, timeFormat),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 6.dp),
                    )
                }
                if (day.phase == DayPhase.LESSON || day.phase == DayPhase.BREAK) {
                    Spacer(Modifier.height(10.dp))
                    LinearProgressIndicator(
                        progress = { if (day.phase == DayPhase.LESSON) day.progress else breakProgress(day) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp),
                        color = accent,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    )
                }
                if (day.next != null && day.phase != DayPhase.FINISHED) {
                    Spacer(Modifier.height(14.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Далее",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = day.next!!.fullTitle,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.weight(1f))
                        Text(
                            text = TimeText.clockShort(day.next!!.startMinute),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            } else {
                Text(
                    text = phaseMessage(day),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (day.phase == DayPhase.NO_DATA) {
                    Spacer(Modifier.height(12.dp))
                    Button(onClick = onOpenSchedule) { Text("Добавить уроки") }
                }
            }
        }
    }
}

@Composable
private fun LessonsList(slots: List<LessonSlot>) {
    Column {
        slots.forEachIndexed { index, slot ->
            LessonListRow(slot = slot)
            if (index != slots.lastIndex) {
                HorizontalDivider(
                    modifier = Modifier.padding(start = 82.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                )
            }
        }
    }
}

@Composable
private fun LessonListRow(slot: LessonSlot) {
    val isCurrent = slot.isCurrent
    val teacher = slot.subject?.teacher
    val details = buildList {
        if (slot.room.isNotBlank()) add("каб. ${slot.room}")
        if (!teacher.isNullOrBlank()) add(teacher)
    }.joinToString(" · ")

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = slot.number.toString(),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = if (isCurrent) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            modifier = Modifier.width(22.dp),
        )
        Spacer(Modifier.width(8.dp))
        SubjectAvatar(icon = slot.icon, accent = Color(slot.colorArgb), size = 40)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = slot.fullTitle,
                    style = MaterialTheme.typography.titleMedium.copy(
                        textDecoration = if (slot.isCancelled) {
                            TextDecoration.LineThrough
                        } else {
                            TextDecoration.None
                        },
                    ),
                    fontWeight = FontWeight.SemiBold,
                    color = if (isCurrent) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (slot.isCurrent) {
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "сейчас",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                } else if (slot.isNext) {
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "далее",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.tertiary,
                    )
                }
            }
            if (details.isNotBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = details,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Spacer(Modifier.width(10.dp))
        Text(
            text = "${TimeText.clockShort(slot.startMinute)}–${TimeText.clockShort(slot.endMinute)}",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun rememberFormatter(): DateTimeFormatter = androidx.compose.runtime.remember {
    DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.forLanguageTag("ru"))
}

private fun phaseTitle(day: DayState): String = when (day.phase) {
    DayPhase.LESSON -> "Сейчас идёт"
    DayPhase.BREAK -> "Перемена"
    DayPhase.BEFORE_FIRST -> "До первого урока"
    DayPhase.FINISHED -> "Уроки закончились"
    DayPhase.WEEKEND -> "Выходной"
    DayPhase.NO_DATA -> "Пусто"
}

private fun phaseSubtitle(day: DayState): String = when (day.phase) {
    DayPhase.LESSON -> day.current?.let { "Урок ${it.number} · ${it.fullTitle}" } ?: ""
    DayPhase.BREAK -> "Перемена перед следующим уроком"
    DayPhase.BEFORE_FIRST -> "Первый звонок в ${day.firstStartMinute?.let(TimeText::clockShort).orEmpty()}"
    DayPhase.FINISHED -> "Последний звонок в ${day.lastEndMinute?.let(TimeText::clockShort).orEmpty()}"
    DayPhase.WEEKEND -> "Можно отдохнуть"
    DayPhase.NO_DATA -> "Добавьте уроки в редакторе"
}

private fun phaseMessage(day: DayState): String = when (day.phase) {
    DayPhase.FINISHED -> "Все уроки на сегодня завершены. Хорошего вечера!"
    DayPhase.WEEKEND -> "Сегодня выходной — уроков нет."
    DayPhase.NO_DATA -> "В расписании пока нет уроков."
    else -> ""
}

private fun countdownValue(day: DayState, format: TimeFormat): String = when (format) {
    TimeFormat.MM_SS -> TimeText.countdown(day.secondsLeft)
    TimeFormat.H24, TimeFormat.H12 -> day.current?.let { TimeText.clockShort(it.endMinute) }
        ?: day.next?.let { TimeText.clockShort(it.startMinute) }
        ?: ""
    TimeFormat.MINUTES -> TimeText.minutesLeft(day.secondsLeft).toString()
}

private fun countdownLabel(day: DayState, format: TimeFormat): String = when (day.phase) {
    DayPhase.LESSON -> if (format == TimeFormat.MINUTES || format == TimeFormat.MM_SS) "мин до звонка" else "до звонка"
    DayPhase.BREAK -> if (format == TimeFormat.MINUTES || format == TimeFormat.MM_SS) "мин перемены" else "перемена"
    DayPhase.BEFORE_FIRST -> if (format == TimeFormat.MINUTES || format == TimeFormat.MM_SS) "мин до начала" else "до начала"
    else -> ""
}

private fun breakProgress(day: DayState): Float {
    if (day.phaseDurationSeconds <= 0L) return 0f
    return (1f - day.secondsLeft.toFloat() / day.phaseDurationSeconds.toFloat()).coerceIn(0f, 1f)
}
