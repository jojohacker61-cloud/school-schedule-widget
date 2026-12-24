package ru.school.schedule.feature.schedule

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import ru.school.schedule.designsystem.component.AppFloatingActionButton
import ru.school.schedule.designsystem.component.Dimens
import ru.school.schedule.designsystem.component.EmptyState
import ru.school.schedule.designsystem.component.LessonCard
import ru.school.schedule.designsystem.component.SectionHeader
import ru.school.schedule.designsystem.component.SubjectAvatar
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
    var dragSource by remember { mutableStateOf<DragSource?>(null) }
    var dragOffset by remember { mutableFloatStateOf(0f) }
    var dragOriginIndex by remember { mutableIntStateOf(-1) }
    var dragTargetIndex by remember { mutableIntStateOf(-1) }
    var dragSettling by remember { mutableStateOf(false) }
    var settleStarted by remember { mutableStateOf(false) }
    val settleOffset = remember { Animatable(0f) }
    val reorderScope = rememberCoroutineScope()
    val spacingPx = with(LocalDensity.current) { 10.dp.toPx() }
    val visibleLessons = rememberUpdatedState(state.visibleLessons)
    val currentOnMoveLesson = rememberUpdatedState(onMoveLesson)
    val dragSpring = remember {
        spring<Float>(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow,
        )
    }

    fun clearDragState() {
        draggingKey = null
        dragSource = null
        dragOffset = 0f
        dragOriginIndex = -1
        dragTargetIndex = -1
        dragSettling = false
        settleStarted = false
    }

    fun startDrag(key: String, source: DragSource) {
        if (draggingKey != null) return
        val lessons = visibleLessons.value
        val originIndex = lessons.indexOfFirst { lessonKey(it) == key }
        if (originIndex < 0) return
        draggingKey = key
        dragSource = source
        dragOriginIndex = originIndex
        dragTargetIndex = originIndex
        dragOffset = 0f
        dragSettling = false
        settleStarted = false
    }

    fun dragBy(key: String, source: DragSource, deltaY: Float) {
        if (draggingKey != key || dragSource != source || dragSettling) return
        val lessons = visibleLessons.value
        val currentIndex = lessons.indexOfFirst { lessonKey(it) == key }
        if (currentIndex < 0) return
        val minOffset = -distanceBetween(
            lessons = lessons,
            from = 0,
            to = currentIndex,
            heights = itemHeights,
            spacing = spacingPx,
        )
        val maxOffset = distanceBetween(
            lessons = lessons,
            from = currentIndex + 1,
            to = lessons.size,
            heights = itemHeights,
            spacing = spacingPx,
        )
        val nextOffset = (dragOffset + deltaY).coerceIn(minOffset, maxOffset)
        dragOffset = nextOffset
        val nextTarget = computeDragTargetIndex(
            currentIndex = currentIndex,
            offset = nextOffset,
            lessons = lessons,
            heights = itemHeights,
            spacing = spacingPx,
        )
        if (nextTarget != dragTargetIndex) {
            dragTargetIndex = nextTarget
        }
    }

    fun endDrag(key: String, source: DragSource) {
        if (draggingKey != key || dragSource != source || dragSettling) return
        val lessons = visibleLessons.value
        val originIndex = lessons.indexOfFirst { lessonKey(it) == key }
        if (originIndex < 0) {
            clearDragState()
            return
        }
        val targetIndex = dragTargetIndex.coerceIn(0, lessons.lastIndex)
        val moving = lessons[originIndex].lesson
        val targetOffset = if (targetIndex == originIndex) {
            0f
        } else {
            targetOffsetFor(
                originIndex = originIndex,
                targetIndex = targetIndex,
                lessons = lessons,
                heights = itemHeights,
                spacing = spacingPx,
            )
        }
        val delta = if (targetIndex != originIndex) {
            lessons[targetIndex].lesson.lessonNumber - moving.lessonNumber
        } else {
            0
        }
        dragSettling = true
        reorderScope.launch {
            settleOffset.snapTo(dragOffset)
            settleStarted = true
            settleOffset.animateTo(
                targetValue = targetOffset,
                animationSpec = dragSpring,
            )
            if (draggingKey == key) {
                if (delta != 0) {
                    currentOnMoveLesson.value(moving, delta)
                } else {
                    clearDragState()
                }
            }
        }
    }

    fun cancelDrag(key: String, source: DragSource) {
        if (draggingKey == key && dragSource == source) {
            clearDragState()
        }
    }

    val dragSettled = dragSettling && draggingKey != null &&
        state.visibleLessons.indexOfFirst { lessonKey(it) == draggingKey } == dragTargetIndex
    val effectiveDraggingKey = if (dragSettled) null else draggingKey
    val effectiveDragTargetIndex = if (dragSettled) -1 else dragTargetIndex

    LaunchedEffect(dragSettled, dragSettling, draggingKey) {
        if (dragSettled) {
            clearDragState()
        } else if (dragSettling && draggingKey != null) {
            delay(1_200)
            if (dragSettling) {
                clearDragState()
            }
        }
    }

    val draggedStepPx = ((itemHeights[effectiveDraggingKey] ?: 0) + spacingPx)
        .takeIf { effectiveDraggingKey != null && dragTargetIndex != dragOriginIndex } ?: 0f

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
                        shadowElevation = 0.dp,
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
                AppFloatingActionButton(
                    onClick = {
                        editorLesson = Lesson(
                            dayOfWeek = state.selectedDay,
                            lessonNumber = state.nextLessonNumber().coerceAtMost(12),
                            subjectId = state.subjects.first().id,
                        )
                    },
                    icon = Icons.Default.Add,
                    contentDescription = "Добавить урок",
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
                    text = "Нажмите «+», чтобы добавить первый урок на ${dayFullName(state.selectedDay).lowercase()}.",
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
                        text = "Удерживайте урок или потяните за ручку справа, чтобы изменить порядок",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    state.visibleLessons.forEachIndexed { index, item ->
                        val key = lessonKey(item)
                        key(key) {
                            val isDragged = effectiveDraggingKey == key
                            val shiftTarget = when {
                                dragSettled || effectiveDraggingKey == null -> 0f
                                effectiveDragTargetIndex > dragOriginIndex &&
                                    index in (dragOriginIndex + 1)..effectiveDragTargetIndex ->
                                    -draggedStepPx
                                effectiveDragTargetIndex < dragOriginIndex &&
                                    index in effectiveDragTargetIndex until dragOriginIndex ->
                                    draggedStepPx
                                else -> 0f
                            }
                            val shiftAnimation = if (effectiveDraggingKey != null) {
                                animateFloatAsState(
                                    targetValue = shiftTarget,
                                    animationSpec = dragSpring,
                                    label = "lessonShift-$key",
                                )
                            } else {
                                null
                            }
                            Box(
                                modifier = Modifier
                                    .zIndex(if (isDragged) 1f else 0f)
                                    .graphicsLayer {
                                        translationY = when {
                                            dragSettled -> 0f
                                            isDragged -> if (dragSettling && settleStarted) {
                                                settleOffset.value
                                            } else {
                                                dragOffset
                                            }
                                            else -> shiftAnimation?.value ?: 0f
                                        }
                                    }
                                    .onGloballyPositioned { itemHeights[key] = it.size.height }
                                    .pointerInput(key) {
                                        detectDragGesturesAfterLongPress(
                                            onDragStart = {
                                                startDrag(key, DragSource.Card)
                                            },
                                            onDrag = { change, dragAmount ->
                                                change.consume()
                                                dragBy(key, DragSource.Card, dragAmount.y)
                                            },
                                            onDragEnd = {
                                                endDrag(key, DragSource.Card)
                                            },
                                            onDragCancel = {
                                                cancelDrag(key, DragSource.Card)
                                            },
                                        )
                                    },
                            ) {
                                LessonRowItem(
                                    item = item,
                                    onClick = { editorLesson = item.lesson },
                                    onHandleDragStart = {
                                        startDrag(key, DragSource.Handle)
                                    },
                                    onHandleDrag = { deltaY ->
                                        dragBy(key, DragSource.Handle, deltaY)
                                    },
                                    onHandleDragEnd = {
                                        endDrag(key, DragSource.Handle)
                                    },
                                    onHandleDragCancel = {
                                        cancelDrag(key, DragSource.Handle)
                                    },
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

private fun lessonKey(item: LessonUi): String = "${item.lesson.id}-${item.lesson.subgroup}"

private fun distanceBetween(
    lessons: List<LessonUi>,
    from: Int,
    to: Int,
    heights: Map<String, Int>,
    spacing: Float,
): Float {
    if (from >= to) return 0f
    var total = 0f
    for (index in from until to) {
        total += (heights[lessonKey(lessons[index])] ?: 0) + spacing
    }
    return total
}

private fun computeDragTargetIndex(
    currentIndex: Int,
    offset: Float,
    lessons: List<LessonUi>,
    heights: Map<String, Int>,
    spacing: Float,
): Int {
    var index = currentIndex
    var remaining = offset
    if (remaining > 0f) {
        while (index < lessons.lastIndex) {
            val step = (heights[lessonKey(lessons[index + 1])] ?: 0) + spacing
            if (step > 0f && remaining >= step / 2f) {
                remaining -= step
                index++
            } else {
                break
            }
        }
    } else if (remaining < 0f) {
        while (index > 0) {
            val step = (heights[lessonKey(lessons[index - 1])] ?: 0) + spacing
            if (step > 0f && remaining <= -step / 2f) {
                remaining += step
                index--
            } else {
                break
            }
        }
    }
    return index
}

private fun targetOffsetFor(
    originIndex: Int,
    targetIndex: Int,
    lessons: List<LessonUi>,
    heights: Map<String, Int>,
    spacing: Float,
): Float = when {
    targetIndex > originIndex -> distanceBetween(
        lessons = lessons,
        from = originIndex + 1,
        to = targetIndex + 1,
        heights = heights,
        spacing = spacing,
    )
    targetIndex < originIndex -> -distanceBetween(
        lessons = lessons,
        from = targetIndex,
        to = originIndex,
        heights = heights,
        spacing = spacing,
    )
    else -> 0f
}

private enum class DragSource { Card, Handle }

@Composable
private fun LessonRowItem(
    item: LessonUi,
    onClick: () -> Unit,
    onHandleDragStart: () -> Unit,
    onHandleDrag: (Float) -> Unit,
    onHandleDragEnd: () -> Unit,
    onHandleDragCancel: () -> Unit,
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
        leading = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                ) {
                    Text(
                        text = item.lesson.lessonNumber.toString(),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                    )
                }
                parityBadge(item.lesson.weekParity)?.let { badge ->
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = badge,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }
        },
        trailing = {
            LessonDragHandle(
                description = "Перетащить урок ${item.lesson.lessonNumber}",
                onDragStart = onHandleDragStart,
                onDrag = onHandleDrag,
                onDragEnd = onHandleDragEnd,
                onDragCancel = onHandleDragCancel,
            )
        },
    )
}

@Composable
private fun LessonDragHandle(
    description: String,
    onDragStart: () -> Unit,
    onDrag: (Float) -> Unit,
    onDragEnd: () -> Unit,
    onDragCancel: () -> Unit,
) {
    val currentOnDragStart by rememberUpdatedState(onDragStart)
    val currentOnDrag by rememberUpdatedState(onDrag)
    val currentOnDragEnd by rememberUpdatedState(onDragEnd)
    val currentOnDragCancel by rememberUpdatedState(onDragCancel)
    val barColor = MaterialTheme.colorScheme.onSurfaceVariant
    Box(
        modifier = Modifier
            .size(Dimens.minTouch)
            .clip(RoundedCornerShape(12.dp))
            .semantics { contentDescription = description }
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { currentOnDragStart() },
                    onDrag = { change, dragAmount ->
                        val deltaY = dragAmount.y
                        change.consume()
                        currentOnDrag(deltaY)
                    },
                    onDragEnd = { currentOnDragEnd() },
                    onDragCancel = { currentOnDragCancel() },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(3.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            repeat(3) {
                Box(
                    modifier = Modifier
                        .width(18.dp)
                        .height(2.dp)
                        .clip(RoundedCornerShape(1.dp))
                        .background(barColor),
                )
            }
        }
    }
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
