package ru.school.schedule.widget.config

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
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
    var expandedSections by remember { mutableStateOf(setOf<String>()) }
    val toggleSection: (String) -> Unit = { id ->
        expandedSections = if (id in expandedSections) {
            expandedSections - id
        } else {
            expandedSections + id
        }
    }
    var showApplyAllDialog by remember { mutableStateOf(false) }
    Scaffold(
    ) { padding ->
        val systemDark = isSystemInDarkTheme()
        val previewColors = remember(profile.theme, systemDark) {
            WidgetTheme.colors(profile.theme, systemDark = systemDark)
        }
        val density = LocalDensity.current
        var headerHeightPx by remember { mutableFloatStateOf(with(density) { 64.dp.toPx() }) }
        var headerHiddenPx by remember { mutableFloatStateOf(0f) }
        val nestedScrollConnection = remember(headerHeightPx) {
            object : NestedScrollConnection {
                override fun onPreScroll(
                    available: Offset,
                    source: NestedScrollSource,
                ): Offset {
                    val dy = available.y
                    if (dy < 0f) {
                        val down = -dy
                        val remaining = (headerHeightPx - headerHiddenPx).coerceAtLeast(0f)
                        val hiddenNow = minOf(down, remaining)
                        headerHiddenPx += hiddenNow
                        return Offset(0f, -hiddenNow)
                    } else if (dy > 0f) {
                        val showNow = minOf(dy, headerHiddenPx)
                        headerHiddenPx -= showNow
                        return Offset(0f, showNow)
                    }
                    return Offset.Zero
                }
            }
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            Layout(
                modifier = Modifier
                    .fillMaxWidth()
                    .clipToBounds(),
                content = {
                    TopAppBar(
                        title = { Text(stringResource(R.string.widget_config_title)) },
                        navigationIcon = {
                            IconButton(onClick = onCancel) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_widget_close_rounded),
                                    contentDescription = stringResource(R.string.widget_config_cancel),
                                )
                            }
                        },
                        actions = {
                            Row(
                                modifier = Modifier.padding(end = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                RoundActionButton(
                                    onClick = { showApplyAllDialog = true },
                                    iconRes = R.drawable.ic_widget_layers_rounded_filled,
                                    contentDescription = stringResource(R.string.widget_config_apply_all),
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f),
                                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                RoundActionButton(
                                    onClick = onSave,
                                    iconRes = R.drawable.ic_widget_save_rounded_filled,
                                    contentDescription = stringResource(R.string.widget_config_save),
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary,
                                )
                            }
                        },
                        windowInsets = WindowInsets(0, 0, 0, 0),
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.background,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .onSizeChanged { headerHeightPx = it.height.toFloat() },
                    )
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.widget_config_preview),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                        WidgetPreviewPager(
                            profile = profile,
                            colors = previewColors,
                            height = 200.dp,
                            timeFormat = state.settings.timeFormat,
                        )
                        Spacer(Modifier.height(8.dp))
                    }
                },
            ) { measurables, constraints ->
                val width = constraints.maxWidth
                val headerPlaceable = measurables[0].measure(Constraints(maxWidth = width))
                val previewPlaceable = measurables[1].measure(Constraints(maxWidth = width))
                val headerOffset = headerHiddenPx.coerceIn(0f, headerPlaceable.height.toFloat())
                val previewTop = headerPlaceable.height - headerOffset
                val visibleHeight = (previewTop + previewPlaceable.height).roundToInt().coerceAtLeast(0)
                layout(width, visibleHeight) {
                    headerPlaceable.place(0, -headerOffset.roundToInt())
                    previewPlaceable.place(0, previewTop.roundToInt())
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .nestedScroll(nestedScrollConnection),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp)
                        .padding(top = 8.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    SettingsSection(
                        title = "Цвета",
                        expanded = "colors" in expandedSections,
                        onToggle = { toggleSection("colors") },
                    ) {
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
                    }

                    SettingsSection(
                        title = "Фон и форма",
                        expanded = "background" in expandedSections,
                        onToggle = { toggleSection("background") },
                    ) {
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
                                onUpdate {
                                    it.copy(background = it.background.copy(cornerRadiusDp = value))
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            valueRange = 0f..48f,
                            steps = 11,
                        )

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
                                onUpdate {
                                    it.copy(background = it.background.copy(paddingDp = value))
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            valueRange = 4f..28f,
                            steps = 11,
                        )
                    }

                    SettingsSection(
                        title = "Прогресс",
                        expanded = "progress" in expandedSections,
                        onToggle = { toggleSection("progress") },
                    ) {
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
                    }

                    SettingsSection(
                        title = "Текст",
                        expanded = "text" in expandedSections,
                        onToggle = { toggleSection("text") },
                    ) {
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
                    }

                    SettingsSection(
                        title = stringResource(R.string.widget_config_content),
                        expanded = "content" in expandedSections,
                        onToggle = { toggleSection("content") },
                    ) {
                        ContentToggles(
                            flags = profile.content,
                            onChange = { flags -> onUpdate { it.copy(content = flags) } },
                        )
                    }

                    SettingsSection(
                        title = "Класс и неделя",
                        expanded = "class" in expandedSections,
                        onToggle = { toggleSection("class") },
                    ) {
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
                    }

                    SettingsSection(
                        title = "Действие по нажатию",
                        expanded = "tap" in expandedSections,
                        onToggle = { toggleSection("tap") },
                    ) {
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
                    }
                }
            }
        }
    }
    if (showApplyAllDialog) {
        AlertDialog(
            onDismissRequest = { showApplyAllDialog = false },
            title = { Text(stringResource(R.string.widget_config_apply_all_title)) },
            text = { Text(stringResource(R.string.widget_config_apply_all_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showApplyAllDialog = false
                        onApplyAll()
                    },
                ) {
                    Text(stringResource(R.string.widget_config_apply_all))
                }
            },
            dismissButton = {
                TextButton(onClick = { showApplyAllDialog = false }) {
                    Text(stringResource(R.string.widget_config_cancel))
                }
            },
        )
    }
}

@Composable
private fun RoundActionButton(
    onClick: () -> Unit,
    iconRes: Int,
    contentDescription: String,
    containerColor: Color,
    contentColor: Color,
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier.size(48.dp),
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(containerColor),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = contentDescription,
                tint = contentColor,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

@Composable
private fun SettingsSection(
    title: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val arrowRotation by animateFloatAsState(
        targetValue = if (expanded) 0f else -90f,
        animationSpec = tween(durationMillis = 220),
        label = "sectionArrowRotation",
    )
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                .clickable(onClick = onToggle)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
            Icon(
                painter = painterResource(R.drawable.ic_widget_expand_more_rounded),
                contentDescription = if (expanded) "Свернуть" else "Развернуть",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.rotate(arrowRotation),
            )
        }
        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(
                animationSpec = tween(durationMillis = 260),
                expandFrom = Alignment.Top,
            ) + fadeIn(animationSpec = tween(durationMillis = 180)),
            exit = shrinkVertically(
                animationSpec = tween(durationMillis = 220),
                shrinkTowards = Alignment.Top,
            ) + fadeOut(animationSpec = tween(durationMillis = 140)),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp, start = 4.dp, end = 4.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                content = content,
            )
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
