package ru.school.schedule.feature.schedule

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import ru.school.schedule.domain.model.Lesson
import ru.school.schedule.domain.model.TimeText
import ru.school.schedule.domain.model.WeekParity

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LessonEditorDialog(
    initial: Lesson,
    state: ScheduleUiState,
    onDismiss: () -> Unit,
    onSave: (Lesson) -> Unit,
    onDelete: (Long) -> Unit,
    onMove: (Lesson, Int) -> Unit,
) {
    var draft by remember(initial) { mutableStateOf(initial) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(state.subjects) {
        if (draft.subjectId == 0L && state.subjects.isNotEmpty()) {
            draft = draft.copy(subjectId = state.subjects.first().id)
        }
    }

    val bellSchedule = state.bells.firstOrNull {
        it.id == (draft.bellScheduleId ?: state.activeBellScheduleId)
    } ?: state.defaultBell
    val bellTime = bellSchedule?.times?.firstOrNull { it.lessonNumber == draft.lessonNumber }
    val timeText = if (bellTime != null) {
        "${TimeText.clockShort(bellTime.startMinutes)} – ${TimeText.clockShort(bellTime.endMinutes)}"
    } else {
        "Время не задано в расписании звонков"
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .fillMaxHeight(0.92f)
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
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (draft.id == 0L) "Новый урок" else "Урок ${draft.lessonNumber}",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = dayFullName(draft.dayOfWeek),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Закрыть")
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (state.subjects.isEmpty()) {
                        Text(
                            text = "Сначала добавьте предмет в справочнике предметов.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error,
                        )
                    } else {
                        val selected = state.subjectById[draft.subjectId] ?: state.subjects.first()
                        SelectField(
                            label = "Предмет",
                            selected = selected,
                            options = state.subjects,
                            optionLabel = { it.name },
                            onSelect = { draft = draft.copy(subjectId = it.id) },
                        )
                    }

                    SelectField(
                        label = "Номер урока",
                        selected = draft.lessonNumber,
                        options = (1..12).toList(),
                        optionLabel = { "Урок $it" },
                        onSelect = { draft = draft.copy(lessonNumber = it) },
                    )

                    Text(
                        text = timeText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    OutlinedTextField(
                        value = draft.room,
                        onValueChange = { draft = draft.copy(room = it) },
                        label = { Text("Кабинет") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    Text("Подгруппа", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = draft.subgroup == null,
                            onClick = { draft = draft.copy(subgroup = null) },
                            label = { Text("Вся группа") },
                        )
                        FilterChip(
                            selected = draft.subgroup == 1,
                            onClick = { draft = draft.copy(subgroup = 1) },
                            label = { Text("1") },
                        )
                        FilterChip(
                            selected = draft.subgroup == 2,
                            onClick = { draft = draft.copy(subgroup = 2) },
                            label = { Text("2") },
                        )
                    }

                    Text("Неделя", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        WeekParity.entries.forEach { parity ->
                            FilterChip(
                                selected = draft.weekParity == parity,
                                onClick = { draft = draft.copy(weekParity = parity) },
                                label = { Text(parityName(parity)) },
                            )
                        }
                    }

                    SelectField(
                        label = "Расписание звонков",
                        selected = draft.bellScheduleId,
                        options = listOf<Long?>(null) + state.bells.map { it.id },
                        optionLabel = { id ->
                            id?.let { value ->
                                state.bells.firstOrNull { it.id == value }?.name
                            } ?: "Как в настройках"
                        },
                        onSelect = { draft = draft.copy(bellScheduleId = it) },
                    )

                    OutlinedTextField(
                        value = draft.note,
                        onValueChange = { draft = draft.copy(note = it) },
                        label = { Text("Заметка") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Урок отменён", style = MaterialTheme.typography.bodyLarge)
                            Text(
                                text = "Отменённый урок остаётся в сетке, но не идёт в отсчёт.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = draft.isCancelled,
                            onCheckedChange = { draft = draft.copy(isCancelled = it) },
                        )
                    }

                    if (draft.id != 0L) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    onMove(draft, -1)
                                    draft = draft.copy(
                                        lessonNumber = (draft.lessonNumber - 1).coerceAtLeast(1),
                                    )
                                },
                                enabled = draft.lessonNumber > 1,
                                modifier = Modifier.weight(1f),
                            ) { Text("Выше") }
                            OutlinedButton(
                                onClick = {
                                    onMove(draft, 1)
                                    draft = draft.copy(
                                        lessonNumber = (draft.lessonNumber + 1).coerceAtMost(12),
                                    )
                                },
                                enabled = draft.lessonNumber < 12,
                                modifier = Modifier.weight(1f),
                            ) { Text("Ниже") }
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                }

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
                    Spacer(Modifier.width(4.dp))
                    Button(
                        onClick = {
                            onSave(draft)
                            onDismiss()
                        },
                        enabled = state.subjects.isNotEmpty() && draft.subjectId != 0L,
                    ) { Text("Сохранить") }
                }
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Удалить урок?") },
            text = { Text("Урок будет удалён из расписания без возможности отмены.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        onDelete(draft.id)
                        onDismiss()
                    },
                ) { Text("Удалить", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Отмена") }
            },
        )
    }
}
