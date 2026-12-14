package ru.school.schedule.feature.schedule

import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ru.school.schedule.designsystem.component.Dimens
import ru.school.schedule.designsystem.component.EmptyState
import ru.school.schedule.designsystem.component.LessonCard
import ru.school.schedule.designsystem.component.SectionHeader
import ru.school.schedule.domain.model.Lesson
import ru.school.schedule.domain.model.WeekParity

@Composable
fun ScheduleRoute(
    onBack: () -> Unit,
    onOpenSubjects: () -> Unit,
    onOpenBells: () -> Unit,
    viewModel: ScheduleViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    ScheduleScreen(
        state = state,
        onBack = onBack,
        onOpenSubjects = onOpenSubjects,
        onOpenBells = onOpenBells,
        onSelectDay = viewModel::selectDay,
        onSelectParity = viewModel::selectParity,
        onSaveLesson = viewModel::saveLesson,
        onDeleteLesson = viewModel::deleteLesson,
        onMoveLesson = viewModel::moveLesson,
        onCopyDay = viewModel::copyDay,
        onCopyWeek = viewModel::copyWeek,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScheduleScreen(
    state: ScheduleUiState,
    onBack: () -> Unit,
    onOpenSubjects: () -> Unit,
    onOpenBells: () -> Unit,
    onSelectDay: (Int) -> Unit,
    onSelectParity: (WeekParity) -> Unit,
    onSaveLesson: (Lesson) -> Unit,
    onDeleteLesson: (Long) -> Unit,
    onMoveLesson: (Lesson, Int) -> Unit,
    onCopyDay: (Int, Int, WeekParity) -> Unit,
    onCopyWeek: (WeekParity, WeekParity) -> Unit,
    modifier: Modifier = Modifier,
) {
    var editorLesson by remember { mutableStateOf<Lesson?>(null) }
    var showCopyDay by remember { mutableStateOf(false) }
    var showCopyWeek by remember { mutableStateOf(false) }
    var menuExpanded by remember { mutableStateOf(false) }

    val itemHeights = remember { mutableStateMapOf<String, Int>() }
    var draggingKey by remember { mutableStateOf<String?>(null) }
    var dragOffset by remember { mutableFloatStateOf(0f) }
    val spacingPx = with(LocalDensity.current) { 10.dp.toPx() }
    val visibleLessons = rememberUpdatedState(state.visibleLessons)

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text("Расписание") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад")
                    }
                },
                actions = {
                    IconButton(onClick = { menuExpanded = true }) {
                        Icon(Icons.Default.MoreVert, contentDescription = "Ещё")
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                    ) {
                        DropdownMenuItem(
                            text = { Text("Скопировать день") },
                            onClick = {
                                menuExpanded = false
                                showCopyDay = true
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("Скопировать неделю") },
                            onClick = {
                                menuExpanded = false
                                showCopyWeek = true
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("Предметы") },
                            onClick = {
                                menuExpanded = false
                                onOpenSubjects()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("Звонки") },
                            onClick = {
                                menuExpanded = false
                                onOpenBells()
                            },
                        )
                    }
                },
            )
        },
        floatingActionButton = {
            if (state.subjects.isNotEmpty()) {
                ExtendedFloatingActionButton(
                    onClick = {
                        editorLesson = Lesson(
                            dayOfWeek = state.selectedDay,
                            lessonNumber = state.nextLessonNumber().coerceAtMost(12),
                            subjectId = state.subjects.first().id,
                        )
                    },
                    icon = { Icon(Icons.Default.Add, contentDescription = null) },
                    text = { Text("Урок") },
                )
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            DaySelector(
                selectedDay = state.selectedDay,
                lessonsByDay = state.lessonsByDay.mapValues { it.value.size },
                onSelectDay = onSelectDay,
            )
            ParitySelector(selected = state.parity, onSelect = onSelectParity)

            if (state.subjects.isEmpty()) {
                EmptyState(
                    icon = "📚",
                    title = "Нет предметов",
                    text = "Добавьте предметы, чтобы составить расписание уроков.",
                    actionLabel = "Открыть справочник",
                    onAction = onOpenSubjects,
                )
            } else if (state.visibleLessons.isEmpty()) {
                EmptyState(
                    icon = "🗓",
                    title = "В этот день уроков нет",
                    text = "Нажмите «Урок», чтобы добавить первый урок на ${dayFullName(state.selectedDay).lowercase()}.",
                )
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(
                            start = Dimens.screenPadding,
                            end = Dimens.screenPadding,
                            top = 4.dp,
                            bottom = 110.dp,
                        ),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    SectionHeader(
                        title = "${dayFullName(state.selectedDay)} · " +
                            "${state.visibleLessons.size}",
                        actionLabel = "Предметы",
                        onAction = onOpenSubjects,
                    )
                    Text(
                        text = "Удерживайте урок, чтобы изменить порядок",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    state.visibleLessons.forEach { item ->
                        val key = "${item.lesson.id}-${item.lesson.subgroup}"
                        key(key) {
                            val dragging = draggingKey == key
                            Box(
                                modifier = Modifier
                                    .zIndex(if (dragging) 1f else 0f)
                                    .graphicsLayer {
                                        translationY = if (dragging) dragOffset else 0f
                                    }
                                    .onGloballyPositioned { itemHeights[key] = it.size.height }
                                    .pointerInput(key) {
                                        detectDragGesturesAfterLongPress(
                                            onDragStart = {
                                                draggingKey = key
                                                dragOffset = 0f
                                            },
                                            onDrag = { change, dragAmount ->
                                                change.consume()
                                                dragOffset += dragAmount.y
                                                val step = (itemHeights[key] ?: 0) + spacingPx
                                                if (step <= 0f) {
                                                    return@detectDragGesturesAfterLongPress
                                                }
                                                val currentIndex = visibleLessons.value
                                                    .indexOfFirst {
                                                        "${it.lesson.id}-${it.lesson.subgroup}" ==
                                                            key
                                                    }
                                                if (currentIndex < 0) {
                                                    return@detectDragGesturesAfterLongPress
                                                }
                                                if (dragOffset > step / 2 &&
                                                    currentIndex < visibleLessons.value.lastIndex
                                                ) {
                                                    onMoveLesson(item.lesson, 1)
                                                    dragOffset -= step
                                                } else if (
                                                    dragOffset < -step / 2 && currentIndex > 0
                                                ) {
                                                    onMoveLesson(item.lesson, -1)
                                                    dragOffset += step
                                                }
                                            },
                                            onDragEnd = {
                                                draggingKey = null
                                                dragOffset = 0f
                                            },
                                            onDragCancel = {
                                                draggingKey = null
                                                dragOffset = 0f
                                            },
                                        )
                                    },
                            ) {
                                LessonRowItem(
                                    item = item,
                                    onClick = { editorLesson = item.lesson },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    editorLesson?.let { lesson ->
        LessonEditorDialog(
            initial = lesson,
            state = state,
            onDismiss = { editorLesson = null },
            onSave = onSaveLesson,
            onDelete = onDeleteLesson,
            onMove = onMoveLesson,
        )
    }

    if (showCopyDay) {
        CopyDayDialog(
            initialDay = state.selectedDay,
            onDismiss = { showCopyDay = false },
            onConfirm = { from, to ->
                onCopyDay(from, to, WeekParity.ALL)
                showCopyDay = false
            },
        )
    }

    if (showCopyWeek) {
        CopyWeekDialog(
            onDismiss = { showCopyWeek = false },
            onConfirm = { from, to ->
                onCopyWeek(from, to)
                showCopyWeek = false
            },
        )
    }
}

@Composable
private fun DaySelector(
    selectedDay: Int,
    lessonsByDay: Map<Int, Int>,
    onSelectDay: (Int) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = Dimens.screenPadding),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        (1..7).forEach { day ->
            val count = lessonsByDay[day] ?: 0
            FilterChip(
                selected = day == selectedDay,
                onClick = { onSelectDay(day) },
                label = {
                    Text(
                        text = if (count > 0) {
                            "${dayShortName(day)} · $count"
                        } else {
                            dayShortName(day)
                        },
                    )
                },
            )
        }
    }
}

@Composable
private fun ParitySelector(
    selected: WeekParity,
    onSelect: (WeekParity) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Dimens.screenPadding, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        WeekParity.entries.forEach { parity ->
            FilterChip(
                selected = selected == parity,
                onClick = { onSelect(parity) },
                label = { Text(parityName(parity)) },
            )
        }
    }
}

@Composable
private fun LessonRowItem(
    item: LessonUi,
    onClick: () -> Unit,
) {
    val subtitle = buildString {
        if (item.hasTimes) {
            append(formatMinutes(item.startMinute))
            append("–")
            append(formatMinutes(item.endMinute))
        } else {
            append("Время не задано")
        }
        if (item.lesson.room.isNotBlank()) {
            append(" · каб. ")
            append(item.lesson.room)
        }
        item.lesson.subgroup?.let { subgroup ->
            append(" · подгруппа ")
            append(subgroup)
        }
    }
    LessonCard(
        title = item.title,
        subtitle = subtitle,
        icon = item.icon,
        accent = androidx.compose.ui.graphics.Color(item.colorArgb),
        highlighted = false,
        cancelled = item.lesson.isCancelled,
        onClick = onClick,
        trailing = {
            Column(horizontalAlignment = Alignment.End) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                ) {
                    Text(
                        text = item.lesson.lessonNumber.toString(),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                    )
                }
                parityBadge(item.lesson.weekParity)?.let { badge ->
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = badge,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
    )
}

@Composable
private fun CopyDayDialog(
    initialDay: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int, Int) -> Unit,
) {
    var from by remember { mutableStateOf(initialDay) }
    var to by remember { mutableStateOf(if (initialDay == 1) 2 else 1) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Скопировать день") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Уроки выбранного дня заменят расписание дня назначения.",
                    style = MaterialTheme.typography.bodyMedium,
                )
                SelectField(
                    label = "Откуда",
                    selected = from,
                    options = (1..7).toList(),
                    optionLabel = ::dayFullName,
                    onSelect = { from = it },
                )
                SelectField(
                    label = "Куда",
                    selected = to,
                    options = (1..7).toList(),
                    optionLabel = ::dayFullName,
                    onSelect = { to = it },
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(from, to) },
                enabled = from != to,
            ) { Text("Копировать") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Отмена") }
        },
    )
}

@Composable
private fun CopyWeekDialog(
    onDismiss: () -> Unit,
    onConfirm: (WeekParity, WeekParity) -> Unit,
) {
    var from by remember { mutableStateOf(WeekParity.ODD) }
    var to by remember { mutableStateOf(WeekParity.EVEN) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Скопировать неделю") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Уроки исходной недели добавятся к урокам целевой недели.",
                    style = MaterialTheme.typography.bodyMedium,
                )
                SelectField(
                    label = "Откуда",
                    selected = from,
                    options = WeekParity.entries,
                    optionLabel = ::parityName,
                    onSelect = { from = it },
                )
                SelectField(
                    label = "Куда",
                    selected = to,
                    options = WeekParity.entries,
                    optionLabel = ::parityName,
                    onSelect = { to = it },
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(from, to) },
                enabled = from != to,
            ) { Text("Копировать") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Отмена") }
        },
    )
}
