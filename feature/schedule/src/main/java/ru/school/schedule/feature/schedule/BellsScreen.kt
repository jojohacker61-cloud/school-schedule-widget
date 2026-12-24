package ru.school.schedule.feature.schedule

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ru.school.schedule.designsystem.component.Dimens
import ru.school.schedule.designsystem.component.EmptyState
import ru.school.schedule.designsystem.component.LabelPill
import ru.school.schedule.domain.model.BellSchedule
import ru.school.schedule.domain.model.BellTime
import ru.school.schedule.domain.model.TimeText

@Composable
fun BellsRoute(
    onBack: () -> Unit,
    viewModel: BellsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    BellsScreen(
        state = state,
        onBack = onBack,
        onSave = viewModel::save,
        onDelete = viewModel::delete,
        onSetDefault = viewModel::setDefault,
        onSetActive = viewModel::setActive,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BellsScreen(
    state: BellsUiState,
    onBack: () -> Unit,
    onSave: (BellSchedule) -> Unit,
    onDelete: (Long) -> Unit,
    onSetDefault: (Long) -> Unit,
    onSetActive: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    var editorSchedule by remember { mutableStateOf<BellSchedule?>(null) }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text("Звонки") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад")
                    }
                },
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    editorSchedule = BellSchedule(
                        name = "",
                        isDefault = state.schedules.isEmpty(),
                        times = defaultTimes(),
                    )
                },
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("Расписание") },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                elevation = FloatingActionButtonDefaults.elevation(
                    defaultElevation = 0.dp,
                    pressedElevation = 0.dp,
                    focusedElevation = 0.dp,
                    hoveredElevation = 0.dp,
                ),
            )
        },
    ) { padding ->
        if (state.schedules.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().padding(padding)) {
                EmptyState(
                    icon = "🔔",
                    title = "Нет расписания звонков",
                    text = "Добавьте время уроков — от него зависят отсчёты и виджет.",
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(
                    start = Dimens.screenPadding,
                    end = Dimens.screenPadding,
                    top = 4.dp,
                    bottom = 96.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(state.schedules, key = { it.id }) { schedule ->
                    BellCard(
                        schedule = schedule,
                        isActive = schedule.id == state.activeScheduleId,
                        onEdit = { editorSchedule = schedule },
                        onSetDefault = { onSetDefault(schedule.id) },
                        onSetActive = { onSetActive(schedule.id) },
                        onDelete = { onDelete(schedule.id) },
                    )
                }
            }
        }
    }

    editorSchedule?.let { schedule ->
        BellEditorDialog(
            initial = schedule,
            onDismiss = { editorSchedule = null },
            onSave = { updated ->
                onSave(updated)
                editorSchedule = null
            },
            onDelete = { id ->
                onDelete(id)
                editorSchedule = null
            },
        )
    }
}

@Composable
private fun BellCard(
    schedule: BellSchedule,
    isActive: Boolean,
    onEdit: () -> Unit,
    onSetDefault: () -> Unit,
    onSetActive: () -> Unit,
    onDelete: () -> Unit,
) {
    var showDeleteConfirm by remember { mutableStateOf(false) }
    Surface(
        onClick = onEdit,
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(Dimens.cardPadding)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = schedule.name.ifBlank { "Расписание звонков" },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                if (schedule.isDefault) {
                    LabelPill(
                        text = "основное",
                        container = MaterialTheme.colorScheme.primaryContainer,
                        content = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
                if (isActive) {
                    Spacer(Modifier.width(6.dp))
                    LabelPill(
                        text = "активно",
                        container = MaterialTheme.colorScheme.secondaryContainer,
                        content = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                }
            }
            if (schedule.times.isEmpty()) {
                Text(
                    text = "Время не заполнено",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                Spacer(Modifier.height(8.dp))
                schedule.times.sortedBy { it.lessonNumber }.forEach { time ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp),
                    ) {
                        Text(
                            text = "${time.lessonNumber}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.width(20.dp),
                        )
                        Text(
                            text = "${TimeText.clockShort(time.startMinutes)} – " +
                                TimeText.clockShort(time.endMinutes),
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (!schedule.isDefault) {
                    TextButton(onClick = onSetDefault) { Text("Сделать основным") }
                }
                if (!isActive) {
                    TextButton(onClick = onSetActive) {
                        Icon(
                            Icons.Default.Check,
                            contentDescription = null,
                            modifier = Modifier.width(16.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Использовать")
                    }
                }
                Spacer(Modifier.weight(1f))
                IconButton(onClick = { showDeleteConfirm = true }) {
                    Icon(Icons.Default.Delete, contentDescription = "Удалить")
                }
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Удалить расписание звонков?") },
            text = { Text("Уроки, привязанные к этому расписанию, потеряют время.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        onDelete()
                    },
                ) { Text("Удалить", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Отмена") }
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BellEditorDialog(
    initial: BellSchedule,
    onDismiss: () -> Unit,
    onSave: (BellSchedule) -> Unit,
    onDelete: (Long) -> Unit,
) {
    var draft by remember(initial) { mutableStateOf(initial) }
    var picker by remember { mutableStateOf<TimeTarget?>(null) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .fillMaxHeight(0.9f)
                .padding(vertical = 12.dp),
            shape = MaterialTheme.shapes.extraLarge,
            tonalElevation = 6.dp,
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 8.dp, top = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (draft.id == 0L) "Новое расписание" else "Расписание звонков",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Закрыть")
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedTextField(
                        value = draft.name,
                        onValueChange = { draft = draft.copy(name = it) },
                        label = { Text("Название") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    if (draft.times.isEmpty()) {
                        Text(
                            text = "Добавьте хотя бы один урок.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }

                    draft.times.sortedBy { it.lessonNumber }.forEach { time ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = "Урок ${time.lessonNumber}",
                                style = MaterialTheme.typography.labelLarge,
                                modifier = Modifier.width(64.dp),
                            )
                            OutlinedButton(
                                onClick = {
                                    picker = TimeTarget(time.lessonNumber, isStart = true)
                                },
                                modifier = Modifier.weight(1f),
                            ) { Text(TimeText.clockShort(time.startMinutes)) }
                            OutlinedButton(
                                onClick = {
                                    picker = TimeTarget(time.lessonNumber, isStart = false)
                                },
                                modifier = Modifier.weight(1f),
                            ) { Text(TimeText.clockShort(time.endMinutes)) }
                            IconButton(
                                onClick = {
                                    draft = draft.copy(
                                        times = draft.times.filterNot {
                                            it.lessonNumber == time.lessonNumber
                                        },
                                    )
                                },
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = "Удалить урок")
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = { draft = draft.copy(times = draft.times + defaultBellTime(nextNumber(draft))) },
                        enabled = nextNumber(draft) <= 12,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Добавить урок")
                    }

                    Spacer(Modifier.height(8.dp))
                }

                HorizontalDivider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (draft.id != 0L) {
                        TextButton(onClick = { showDeleteConfirm = true }) {
                            Text("Удалить", color = MaterialTheme.colorScheme.error)
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = onDismiss) { Text("Отмена") }
                    Button(
                        onClick = { onSave(draft) },
                        enabled = draft.name.isNotBlank() && draft.times.isNotEmpty(),
                    ) { Text("Сохранить") }
                }
            }
        }
    }

    picker?.let { target ->
        val current = draft.times.firstOrNull { it.lessonNumber == target.lessonNumber }
        TimePickerDialog(
            title = if (target.isStart) "Начало урока ${target.lessonNumber}" else "Конец урока ${target.lessonNumber}",
            initialMinuteOfDay = if (target.isStart) {
                current?.startMinutes ?: 8 * 60
            } else {
                current?.endMinutes ?: (8 * 60 + 45)
            },
            onDismiss = { picker = null },
            onConfirm = { minute ->
                draft = draft.copy(
                    times = draft.times.map { time ->
                        if (time.lessonNumber != target.lessonNumber) {
                            time
                        } else if (target.isStart) {
                            val end = if (time.endMinutes < minute) {
                                (minute + 45).coerceAtMost(23 * 60 + 59)
                            } else {
                                time.endMinutes
                            }
                            time.copy(startMinutes = minute, endMinutes = end)
                        } else {
                            time.copy(endMinutes = minute.coerceAtLeast(time.startMinutes))
                        }
                    },
                )
                picker = null
            },
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Удалить расписание звонков?") },
            text = { Text("Действие нельзя отменить.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        onDelete(draft.id)
                    },
                ) { Text("Удалить", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Отмена") }
            },
        )
    }
}

private data class TimeTarget(val lessonNumber: Int, val isStart: Boolean)

private fun nextNumber(schedule: BellSchedule): Int =
    ((schedule.times.maxOfOrNull { it.lessonNumber } ?: 0) + 1).coerceAtMost(12)

private fun defaultBellTime(number: Int): BellTime {
    val start = (8 * 60 + (number - 1) * 60).coerceAtMost(23 * 60)
    val end = (start + 45).coerceAtMost(23 * 60 + 59)
    return BellTime(
        scheduleId = 0L,
        lessonNumber = number.coerceIn(1, 12),
        startMinutes = start,
        endMinutes = end,
    )
}

private fun defaultTimes(): List<BellTime> = (1..8).map(::defaultBellTime)
