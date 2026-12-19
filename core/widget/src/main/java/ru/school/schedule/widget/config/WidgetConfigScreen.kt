package ru.school.schedule.widget.config

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ru.school.schedule.designsystem.theme.WidgetTheme
import ru.school.schedule.domain.model.ContrastLevel
import ru.school.schedule.domain.model.PalettePresets
import ru.school.schedule.domain.model.SchemeVariant
import ru.school.schedule.domain.model.ThemeMode
import ru.school.schedule.domain.model.ThemeSource
import ru.school.schedule.domain.model.WeekParity
import ru.school.schedule.domain.widget.BackgroundStyle
import ru.school.schedule.domain.widget.ProgressStyle
import ru.school.schedule.domain.widget.TapActionType
import ru.school.schedule.domain.widget.WidgetContentFlags
import ru.school.schedule.domain.widget.WidgetFont
import ru.school.schedule.domain.widget.WidgetProfile
import ru.school.schedule.domain.widget.WidgetProgressDefaults
import ru.school.schedule.domain.widget.WidgetShape
import ru.school.schedule.domain.widget.WidgetSizeMode
import ru.school.schedule.widget.R
import ru.school.schedule.widget.preview.WidgetPreviewPager

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WidgetConfigScreen(
    state: WidgetConfigUiState,
    onUpdate: ((WidgetProfile) -> WidgetProfile) -> Unit,
    onPreset: (String) -> Unit,
    onSave: () -> Unit,
    onApplyAll: () -> Unit,
    onCancel: () -> Unit,
) {
    val profile = state.profile
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.widget_config_title)) },
                navigationIcon = {
                    IconButton(onClick = onCancel) {
                        Icon(Icons.Default.Close, contentDescription = stringResource(R.string.widget_config_cancel))
                    }
                },
            )
        },
        bottomBar = {
            Surface(tonalElevation = 3.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedButton(
                        onClick = onApplyAll,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(stringResource(R.string.widget_config_apply_all))
                    }
                    Button(
                        onClick = onSave,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(stringResource(R.string.widget_config_save))
                    }
                }
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = stringResource(R.string.widget_config_preview),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            val systemDark = isSystemInDarkTheme()
            val previewColors = remember(profile.theme, systemDark) {
                WidgetTheme.colors(profile.theme, systemDark = systemDark)
            }
            WidgetPreviewPager(
                profile = profile,
                colors = previewColors,
                height = 200.dp,
                timeFormat = state.settings.timeFormat,
            )

            SectionTitle(stringResource(R.string.widget_config_palette))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PalettePresets.ALL.forEach { preset ->
                    FilterChip(
                        selected = profile.theme.presetId == preset.id &&
                            profile.theme.source == ThemeSource.PRESET,
                        onClick = { onPreset(preset.id) },
                        label = { Text(preset.displayName) },
                        leadingIcon = {
                            Box(
                                modifier = Modifier
                                    .size(14.dp)
                                    .background(Color(preset.seedArgb), CircleShape),
                            )
                        },
                    )
                }
            }

            SectionTitle(stringResource(R.string.widget_config_mode))
            ChipRow(
                options = listOf(
                    stringResource(R.string.mode_light) to ThemeMode.LIGHT,
                    stringResource(R.string.mode_dark) to ThemeMode.DARK,
                    stringResource(R.string.mode_system) to ThemeMode.SYSTEM,
                ),
                selected = profile.theme.mode,
            ) { mode ->
                onUpdate { it.copy(theme = it.theme.copy(mode = mode, amoled = false)) }
            }

            SectionTitle(stringResource(R.string.widget_config_contrast))
            ChipRow(
                options = listOf(
                    stringResource(R.string.contrast_standard) to ContrastLevel.STANDARD,
                    stringResource(R.string.contrast_medium) to ContrastLevel.MEDIUM,
                    stringResource(R.string.contrast_high) to ContrastLevel.HIGH,
                ),
                selected = profile.theme.contrast,
            ) { level ->
                onUpdate { it.copy(theme = it.theme.copy(contrast = level)) }
            }

            ToggleRow(
                title = "AMOLED",
                checked = profile.theme.amoled,
            ) { enabled ->
                onUpdate { it.copy(theme = it.theme.copy(amoled = enabled)) }
            }

            SectionTitle(stringResource(R.string.widget_config_background))
            ChipRow(
                options = listOf(
                    stringResource(R.string.background_theme) to BackgroundStyle.THEME_SURFACE,
                    stringResource(R.string.background_solid) to BackgroundStyle.SOLID,
                    stringResource(R.string.background_transparent) to BackgroundStyle.TRANSPARENT,
                ),
                selected = profile.background.style,
            ) { style ->
                onUpdate { it.copy(background = it.background.copy(style = style)) }
            }

            SectionTitle(stringResource(R.string.widget_config_shape))
            ChipRow(
                options = listOf(
                    stringResource(R.string.shape_rounded) to WidgetShape.ROUNDED_RECT,
                    stringResource(R.string.shape_squircle) to WidgetShape.SQUIRCLE,
                    stringResource(R.string.shape_capsule) to WidgetShape.CAPSULE,
                    stringResource(R.string.shape_none) to WidgetShape.NONE,
                ),
                selected = profile.background.shape,
            ) { shape ->
                onUpdate { it.copy(background = it.background.copy(shape = shape)) }
            }

            Text(
                text = "${stringResource(R.string.widget_config_corner_radius)}: " +
                    "${profile.background.cornerRadiusDp.toInt()} dp",
                style = MaterialTheme.typography.bodyMedium,
            )
            Slider(
                value = profile.background.cornerRadiusDp,
                onValueChange = { value ->
                    onUpdate { it.copy(background = it.background.copy(cornerRadiusDp = value)) }
                },
                modifier = Modifier.fillMaxWidth(),
                valueRange = 0f..48f,
                steps = 11,
            )

            SectionTitle(stringResource(R.string.widget_config_size))
            ChipRow(
                options = listOf(
                    stringResource(R.string.size_responsive) to WidgetSizeMode.RESPONSIVE,
                    stringResource(R.string.size_small) to WidgetSizeMode.SMALL,
                    stringResource(R.string.size_medium) to WidgetSizeMode.MEDIUM,
                    stringResource(R.string.size_wide) to WidgetSizeMode.WIDE,
                    stringResource(R.string.size_tall) to WidgetSizeMode.TALL,
                    stringResource(R.string.size_large) to WidgetSizeMode.LARGE,
                ),
                selected = profile.sizeMode,
            ) { mode ->
                onUpdate { it.copy(sizeMode = mode) }
            }

            SectionTitle(stringResource(R.string.widget_config_progress))
            ChipRow(
                options = listOf(
                    stringResource(R.string.progress_ring) to ProgressStyle.RING,
                    stringResource(R.string.progress_segments) to ProgressStyle.SEGMENTS,
                    stringResource(R.string.progress_bar) to ProgressStyle.BAR,
                    stringResource(R.string.progress_none) to ProgressStyle.NONE,
                ),
                selected = profile.progress.style,
            ) { style ->
                onUpdate { it.copy(progress = it.progress.copy(style = style)) }
            }

            Text(
                text = "${stringResource(R.string.progress_size_label)}: " +
                    "${profile.progress.sizeDp.toInt()} dp",
                style = MaterialTheme.typography.bodyMedium,
            )
            Slider(
                value = profile.progress.sizeDp,
                onValueChange = { value ->
                    onUpdate { it.copy(progress = it.progress.copy(sizeDp = value)) }
                },
                modifier = Modifier.fillMaxWidth(),
                valueRange = WidgetProgressDefaults.MIN_SIZE_DP..WidgetProgressDefaults.MAX_SIZE_DP,
                steps = 19,
            )

            Text(
                text = "Толщина индикатора: ${profile.progress.thicknessDp.toInt()} dp",
                style = MaterialTheme.typography.bodyMedium,
            )
            Slider(
                value = profile.progress.thicknessDp,
                onValueChange = { value ->
                    onUpdate { it.copy(progress = it.progress.copy(thicknessDp = value)) }
                },
                modifier = Modifier.fillMaxWidth(),
                valueRange = 2f..16f,
                steps = 11,
            )

            SectionTitle("Текст")
            Text(
                text = "Масштаб текста: ${profile.text.scalePercent}%",
                style = MaterialTheme.typography.bodyMedium,
            )
            Slider(
                value = profile.text.scalePercent.toFloat(),
                onValueChange = { value ->
                    onUpdate { it.copy(text = it.text.copy(scalePercent = value.toInt())) }
                },
                modifier = Modifier.fillMaxWidth(),
                valueRange = 80f..140f,
                steps = 11,
            )
            ChipRow(
                options = listOf(
                    "Системный" to WidgetFont.SYSTEM,
                    "Округлый" to WidgetFont.ROUNDED,
                    "Моноширинный" to WidgetFont.MONOSPACE,
                ),
                selected = profile.text.font,
            ) { font ->
                onUpdate { it.copy(text = it.text.copy(font = font)) }
            }
            ToggleRow("Подписи заглавными", profile.text.uppercaseLabels) { upper ->
                onUpdate { it.copy(text = it.text.copy(uppercaseLabels = upper)) }
            }

            SectionTitle("Прозрачность и отступы")
            Text(
                text = "Прозрачность фона: ${profile.background.alphaPercent}%",
                style = MaterialTheme.typography.bodyMedium,
            )
            Slider(
                value = profile.background.alphaPercent.toFloat(),
                onValueChange = { value ->
                    onUpdate {
                        it.copy(background = it.background.copy(alphaPercent = value.toInt()))
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                valueRange = 0f..100f,
                steps = 9,
            )
            Text(
                text = "Внутренние отступы: ${profile.background.paddingDp.toInt()} dp",
                style = MaterialTheme.typography.bodyMedium,
            )
            Slider(
                value = profile.background.paddingDp,
                onValueChange = { value ->
                    onUpdate { it.copy(background = it.background.copy(paddingDp = value)) }
                },
                modifier = Modifier.fillMaxWidth(),
                valueRange = 4f..28f,
                steps = 11,
            )

            SectionTitle("Акцент виджета")
            ToggleRow("Свой акцентный цвет", profile.accentArgb != null) { enabled ->
                onUpdate {
                    it.copy(accentArgb = if (enabled) 0xFFF5264B.toInt() else null)
                }
            }
            if (profile.accentArgb != null) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    PalettePresets.ALL.forEach { preset ->
                        FilterChip(
                            selected = profile.accentArgb == preset.seedArgb,
                            onClick = { onUpdate { it.copy(accentArgb = preset.seedArgb) } },
                            label = { Text(preset.displayName) },
                            leadingIcon = {
                                Box(
                                    modifier = Modifier
                                        .size(14.dp)
                                        .background(Color(preset.seedArgb), CircleShape),
                                )
                            },
                        )
                    }
                }
            }

            SectionTitle("Действие по нажатию")
            ChipRow(
                options = listOf(
                    "Приложение" to TapActionType.OPEN_APP,
                    "Сегодня" to TapActionType.OPEN_TODAY,
                    "Расписание" to TapActionType.OPEN_SCHEDULE,
                    "Обновить" to TapActionType.REFRESH,
                ),
                selected = profile.tapAction.type,
            ) { type ->
                onUpdate { it.copy(tapAction = it.tapAction.copy(type = type)) }
            }

            SectionTitle(stringResource(R.string.widget_config_class))
            OutlinedTextField(
                value = profile.schoolClass.orEmpty(),
                onValueChange = { value ->
                    onUpdate { it.copy(schoolClass = value.ifBlank { null }) }
                },
                label = { Text("Класс, например 9А") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            ChipRow(
                options = listOf<Pair<String, Int?>>(
                    "Все" to null,
                    "1 подгруппа" to 1,
                    "2 подгруппа" to 2,
                ),
                selected = profile.subgroup,
            ) { subgroup ->
                onUpdate { it.copy(subgroup = subgroup) }
            }
            ChipRow(
                options = listOf<Pair<String, WeekParity?>>(
                    "Любая неделя" to null,
                    "Чётная" to WeekParity.EVEN,
                    "Нечётная" to WeekParity.ODD,
                ),
                selected = profile.parityOverride,
            ) { parity ->
                onUpdate { it.copy(parityOverride = parity) }
            }

            SectionTitle(stringResource(R.string.widget_config_content))
            ContentToggles(
                flags = profile.content,
                onChange = { flags -> onUpdate { it.copy(content = flags) } },
            )

            SectionTitle("Схема")
            ChipRow(
                options = listOf(
                    "Tonal Spot" to SchemeVariant.TONAL_SPOT,
                    "Vibrant" to SchemeVariant.VIBRANT,
                    "Expressive" to SchemeVariant.EXPRESSIVE,
                    "Content" to SchemeVariant.CONTENT,
                    "Fidelity" to SchemeVariant.FIDELITY,
                    "Monochrome" to SchemeVariant.MONOCHROME,
                    "Neutral" to SchemeVariant.NEUTRAL,
                    "Rainbow" to SchemeVariant.RAINBOW,
                ),
                selected = profile.theme.schemeVariant,
            ) { variant ->
                onUpdate { it.copy(theme = it.theme.copy(schemeVariant = variant)) }
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurface,
    )
}

@Composable
private fun <T> ChipRow(
    options: List<Pair<String, T>>,
    selected: T,
    onSelect: (T) -> Unit,
) {
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        options.forEach { (label, value) ->
            FilterChip(
                selected = value == selected,
                onClick = { onSelect(value) },
                label = { Text(label) },
            )
        }
    }
}

@Composable
private fun ToggleRow(
    title: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = title, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun ContentToggles(
    flags: WidgetContentFlags,
    onChange: (WidgetContentFlags) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        ToggleRow(stringResource(R.string.toggle_lesson_list), flags.showLessonList) {
            onChange(flags.copy(showLessonList = it))
        }
        ToggleRow(stringResource(R.string.toggle_rooms), flags.showRooms) {
            onChange(flags.copy(showRooms = it))
        }
        ToggleRow(stringResource(R.string.toggle_teacher), flags.showTeacher) {
            onChange(flags.copy(showTeacher = it))
        }
        ToggleRow(stringResource(R.string.toggle_progress), flags.showProgress) {
            onChange(flags.copy(showProgress = it))
        }
        ToggleRow(stringResource(R.string.toggle_lesson_number), flags.showLessonNumber) {
            onChange(flags.copy(showLessonNumber = it))
        }
    }
}
