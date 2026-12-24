package ru.school.schedule.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ru.school.schedule.designsystem.component.Dimens
import ru.school.schedule.designsystem.component.LabelPill
import ru.school.schedule.domain.model.AppSettings
import ru.school.schedule.domain.model.ThemeMode
import ru.school.schedule.domain.model.ThemeSpec

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsHomeScreen(
    settings: AppSettings,
    widgetCount: Int,
    bellCount: Int,
    appVersion: String,
    onOpenAppearance: () -> Unit,
    onOpenWidgets: () -> Unit,
    onOpenGeneral: () -> Unit,
    onOpenHyperOs: () -> Unit,
    onOpenBackup: () -> Unit,
    onOpenAbout: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text("Настройки") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад")
                    }
                },
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(
                start = Dimens.screenPadding,
                end = Dimens.screenPadding,
                top = 8.dp,
                bottom = 32.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                SettingsEntry(
                    icon = "🎨",
                    title = "Оформление",
                    subtitle = themeSummary(settings.theme),
                    onClick = onOpenAppearance,
                )
            }
            item {
                SettingsEntry(
                    icon = "🧩",
                    title = "Виджеты",
                    subtitle = if (widgetCount > 0) {
                        "$widgetCount на рабочем столе"
                    } else {
                        "Добавить виджет и настроить оформление"
                    },
                    onClick = onOpenWidgets,
                )
            }
            item {
                SettingsEntry(
                    icon = "⚙️",
                    title = "Общие настройки",
                    subtitle = generalSummary(settings, bellCount),
                    onClick = onOpenGeneral,
                )
            }
            item {
                SettingsEntry(
                    icon = "📱",
                    title = "Автозапуск и будильники",
                    subtitle = if (settings.onboardingCompleted) {
                        "Проверено — расписание обновляется вовремя"
                    } else {
                        "Пошаговая настройка системы"
                    },
                    badge = if (settings.onboardingCompleted) "готово" else null,
                    onClick = onOpenHyperOs,
                )
            }
            item {
                SettingsEntry(
                    icon = "🗄",
                    title = "Резервная копия",
                    subtitle = "Экспорт и импорт расписания в JSON",
                    onClick = onOpenBackup,
                )
            }
            item {
                SettingsEntry(
                    icon = "ℹ️",
                    title = "О приложении",
                    subtitle = "Школьное расписание · версия $appVersion",
                    onClick = onOpenAbout,
                )
            }
        }
    }
}

@Composable
private fun SettingsEntry(
    icon: String,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    badge: String? = null,
    showChevron: Boolean = true,
) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(Dimens.cardPadding),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHighest,
            ) {
                Row(
                    modifier = Modifier.size(44.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(text = icon, style = MaterialTheme.typography.titleMedium)
                }
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (badge != null) {
                        Spacer(Modifier.width(8.dp))
                        LabelPill(
                            text = badge,
                            container = MaterialTheme.colorScheme.secondaryContainer,
                            content = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                    }
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (showChevron) {
                Spacer(Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

private fun themeSummary(spec: ThemeSpec): String {
    val mode = when (spec.mode) {
        ThemeMode.LIGHT -> "светлая"
        ThemeMode.DARK -> "тёмная"
        ThemeMode.SYSTEM -> if (spec.autoSwitchEnabled) "авто" else "системная"
    }
    val source = when (spec.source) {
        ru.school.schedule.domain.model.ThemeSource.DYNAMIC -> "динамическая"
        ru.school.schedule.domain.model.ThemeSource.PRESET -> "палитра"
        ru.school.schedule.domain.model.ThemeSource.SEED -> "свой цвет"
    }
    val amoled = if (spec.amoled) " · AMOLED" else ""
    return "$source, $mode$amoled"
}

private fun generalSummary(settings: AppSettings, bellCount: Int): String = buildString {
    append(if (settings.schoolClass.isBlank()) "класс не указан" else "класс ${settings.schoolClass}")
    append(" · ")
    append(if (settings.notificationsEnabled) "напоминания вкл." else "напоминания выкл.")
    if (bellCount > 0) {
        append(" · звонки: ")
        append(bellCount)
    }
}
