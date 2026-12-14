package ru.school.schedule.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ru.school.schedule.designsystem.component.Dimens
import ru.school.schedule.domain.model.AppSettings
import ru.school.schedule.domain.model.BellSchedule
import ru.school.schedule.domain.model.TimeFormat
import ru.school.schedule.domain.model.WeekParity

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GeneralSettingsScreen(
    settings: AppSettings,
    bells: List<BellSchedule>,
    onUpdate: ((AppSettings) -> AppSettings) -> Unit,
    onOpenBells: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text("Общие настройки") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад")
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Dimens.screenPadding, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            SettingsSection(title = "Класс") {
                OutlinedTextField(
                    value = settings.schoolClass,
                    onValueChange = { value ->
                        onUpdate { it.copy(schoolClass = value) }
                    },
                    label = { Text("Класс, например 9А") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                ChoiceChips(
                    label = "Подгруппа",
                    options = listOf(
                        "Вся группа" to (settings.subgroup == null),
                        "1" to (settings.subgroup == 1),
                        "2" to (settings.subgroup == 2),
                    ),
                    onSelect = { index ->
                        onUpdate {
                            it.copy(subgroup = if (index == 0) null else index)
                        }
                    },
                )
            }

            SettingsSection(title = "Учебная неделя") {
                ChoiceChips(
                    label = "Первый день недели",
                    options = listOf(
                        "Понедельник" to (settings.firstDayOfWeek == 1),
                        "Воскресенье" to (settings.firstDayOfWeek == 7),
                    ),
                    onSelect = { index ->
                        onUpdate { it.copy(firstDayOfWeek = if (index == 0) 1 else 7) }
                    },
                )
                Spacer(Modifier.height(10.dp))
                SettingSwitchRow(
                    title = "Определять чётность автоматически",
                    subtitle = "Чётные и нечётные недели по календарю",
                    checked = settings.parityAuto,
                    onChange = { enabled -> onUpdate { it.copy(parityAuto = enabled) } },
                )
                if (!settings.parityAuto) {
                    ChoiceChips(
                        label = "Текущая неделя",
                        options = listOf(
                            "Все" to (settings.parityManual == WeekParity.ALL),
                            "Чётная" to (settings.parityManual == WeekParity.EVEN),
                            "Нечётная" to (settings.parityManual == WeekParity.ODD),
                        ),
                        onSelect = { index ->
                            onUpdate {
                                it.copy(parityManual = WeekParity.entries[index])
                            }
                        },
                    )
                }
            }

            SettingsSection(title = "Время и звонки") {
                ChoiceChips(
                    label = "Формат отсчёта",
                    options = listOf(
                        "Минуты" to (settings.timeFormat == TimeFormat.MINUTES),
                        "ММ:СС" to (settings.timeFormat == TimeFormat.MM_SS),
                        "24 часа" to (settings.timeFormat == TimeFormat.H24),
                        "12 часов" to (settings.timeFormat == TimeFormat.H12),
                    ),
                    onSelect = { index ->
                        onUpdate { it.copy(timeFormat = TimeFormat.entries[index]) }
                    },
                )
                Spacer(Modifier.height(10.dp))
                SelectField(
                    label = "Расписание звонков",
                    selected = settings.activeBellScheduleId,
                    options = listOf<Long?>(null) + bells.map { it.id },
                    optionLabel = { id ->
                        id?.let { value -> bells.firstOrNull { it.id == value }?.name }
                            ?: "По умолчанию"
                    },
                    onSelect = { id ->
                        onUpdate { it.copy(activeBellScheduleId = id) }
                    },
                )
                TextButton(onClick = onOpenBells) {
                    Text("Изменить расписание звонков")
                }
            }

            SettingsSection(title = "Напоминания") {
                SettingSwitchRow(
                    title = "Уведомления об уроках",
                    subtitle = "Напомнить перед началом урока",
                    checked = settings.notificationsEnabled,
                    onChange = { enabled ->
                        onUpdate { it.copy(notificationsEnabled = enabled) }
                    },
                )
                if (settings.notificationsEnabled) {
                    ChoiceChips(
                        label = "За сколько минут",
                        options = listOf(0, 5, 10, 15, 30).map { minutes ->
                            (if (minutes == 0) "В начале" else "$minutes мин") to
                                (settings.notifyMinutesBefore == minutes)
                        },
                        onSelect = { index ->
                            val minutes = listOf(0, 5, 10, 15, 30)[index]
                            onUpdate { it.copy(notifyMinutesBefore = minutes) }
                        },
                    )
                }
                Text(
                    text = "Напоминания приходят, пока виджет добавлен на рабочий стол.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}
