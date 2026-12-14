package ru.school.schedule.feature.settings

import android.os.Build
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ru.school.schedule.designsystem.component.Dimens
import ru.school.schedule.domain.model.AppSettings
import ru.school.schedule.domain.model.ContrastLevel
import ru.school.schedule.domain.model.SchemeVariant
import ru.school.schedule.domain.model.ThemeMode
import ru.school.schedule.domain.model.ThemeSource
import ru.school.schedule.domain.model.ThemeSpec

private enum class ThemeTarget {
    APP,
    WIDGET,
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppearanceScreen(
    settings: AppSettings,
    onUpdate: ((AppSettings) -> AppSettings) -> Unit,
    onApplyWidgetThemeToAll: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var target by remember { mutableStateOf(ThemeTarget.APP) }
    val spec = if (target == ThemeTarget.APP) settings.theme else settings.widgetTheme
    val updateSpec: (ThemeSpec) -> Unit = { updated ->
        onUpdate { current ->
            if (target == ThemeTarget.APP) {
                current.copy(theme = updated)
            } else {
                current.copy(widgetTheme = updated)
            }
        }
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text("Оформление") },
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
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = target == ThemeTarget.APP,
                    onClick = { target = ThemeTarget.APP },
                    label = { Text("Приложение") },
                )
                FilterChip(
                    selected = target == ThemeTarget.WIDGET,
                    onClick = { target = ThemeTarget.WIDGET },
                    label = { Text("Виджеты") },
                )
            }

            Text(
                text = if (target == ThemeTarget.APP) {
                    "Тема интерфейса приложения. Виджеты настраиваются отдельно."
                } else {
                    "Тема по умолчанию для новых и существующих виджетов."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            ThemeEditor(spec = spec, onChange = updateSpec)

            if (target == ThemeTarget.WIDGET) {
                Button(
                    onClick = onApplyWidgetThemeToAll,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Применить ко всем виджетам")
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
fun ThemeEditor(
    spec: ThemeSpec,
    onChange: (ThemeSpec) -> Unit,
    modifier: Modifier = Modifier,
) {
    val dynamicSupported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        SettingsSection(title = "Источник цвета") {
            ChoiceChips(
                options = listOf(
                    "Динамическая" to (spec.source == ThemeSource.DYNAMIC),
                    "Палитра" to (spec.source == ThemeSource.PRESET),
                    "Свой цвет" to (spec.source == ThemeSource.SEED),
                ),
                onSelect = { index ->
                    val source = when (index) {
                        0 -> ThemeSource.DYNAMIC
                        1 -> ThemeSource.PRESET
                        else -> ThemeSource.SEED
                    }
                    if (source == ThemeSource.DYNAMIC && !dynamicSupported) return@ChoiceChips
                    onChange(spec.copy(source = source))
                },
            )
            if (!dynamicSupported) {
                Text(
                    text = "Динамический цвет доступен на Android 12 и новее.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            when (spec.source) {
                ThemeSource.PRESET -> {
                    Spacer(Modifier.height(10.dp))
                    PresetChipRow(
                        selectedId = spec.presetId,
                        onSelect = { id ->
                            val preset = ru.school.schedule.domain.model.PalettePresets.byId(id)
                            onChange(
                                spec.copy(
                                    presetId = id,
                                    seedArgb = preset?.seedArgb ?: spec.seedArgb,
                                ),
                            )
                        },
                    )
                }

                ThemeSource.SEED -> {
                    Spacer(Modifier.height(10.dp))
                    SeedColorRow(
                        selectedArgb = spec.seedArgb,
                        onSelect = { argb -> onChange(spec.copy(seedArgb = argb)) },
                    )
                }

                ThemeSource.DYNAMIC -> Unit
            }
        }

        if (spec.source != ThemeSource.DYNAMIC) {
            SettingsSection(title = "Схема") {
                ChoiceChips(
                    options = SchemeVariant.entries.map { variant ->
                        (schemeVariantNames[variant] ?: variant.name) to
                            (spec.schemeVariant == variant)
                    },
                    onSelect = { index ->
                        onChange(spec.copy(schemeVariant = SchemeVariant.entries[index]))
                    },
                )
                Spacer(Modifier.height(10.dp))
                ChoiceChips(
                    label = "Контраст",
                    options = ContrastLevel.entries.map { level ->
                        (contrastNames[level] ?: level.name) to (spec.contrast == level)
                    },
                    onSelect = { index ->
                        onChange(spec.copy(contrast = ContrastLevel.entries[index]))
                    },
                )
            }
        }

        SettingsSection(title = "Режим") {
            ChoiceChips(
                options = listOf(
                    "Светлая" to (spec.mode == ThemeMode.LIGHT),
                    "Тёмная" to (spec.mode == ThemeMode.DARK),
                    "Системная" to (spec.mode == ThemeMode.SYSTEM),
                ),
                onSelect = { index ->
                    onChange(
                        spec.copy(
                            mode = ThemeMode.entries[index],
                        ),
                    )
                },
            )
            Spacer(Modifier.height(6.dp))
            SettingSwitchRow(
                title = "AMOLED",
                subtitle = "Чистый чёрный фон в тёмной теме",
                checked = spec.amoled,
                onChange = { onChange(spec.copy(amoled = it)) },
            )
            SettingSwitchRow(
                title = "Авто-переключение",
                subtitle = "Светлая тема днём, тёмная вечером",
                checked = spec.autoSwitchEnabled,
                onChange = { onChange(spec.copy(autoSwitchEnabled = it)) },
            )
            if (spec.autoSwitchEnabled) {
                TimeFieldButton(
                    label = "Светлая тема с",
                    minuteOfDay = spec.lightStartMinute,
                    onPick = { onChange(spec.copy(lightStartMinute = it)) },
                )
                TimeFieldButton(
                    label = "Тёмная тема с",
                    minuteOfDay = spec.darkStartMinute,
                    onPick = { onChange(spec.copy(darkStartMinute = it)) },
                )
            }
        }

        SettingsSection(title = "Форма и текст") {
            Text(
                text = "Масштаб шрифта: ${(spec.fontScale * 100).toInt()}%",
                style = MaterialTheme.typography.bodyLarge,
            )
            Slider(
                state = remember(spec.fontScale) {
                    SliderState(
                        spec.fontScale,
                        9,
                        0.85f..1.35f,
                    )
                },
                onValueChange = { onChange(spec.copy(fontScale = it)) },
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                text = "Скругление углов: ${spec.cornerRadiusDp.toInt()} dp",
                style = MaterialTheme.typography.bodyLarge,
            )
            Slider(
                state = remember(spec.cornerRadiusDp) {
                    SliderState(
                        spec.cornerRadiusDp,
                        23,
                        0f..48f,
                    )
                },
                onValueChange = { onChange(spec.copy(cornerRadiusDp = it)) },
                modifier = Modifier.fillMaxWidth(),
            )
        }

        ThemePreviewCard(spec = spec)
    }
}
