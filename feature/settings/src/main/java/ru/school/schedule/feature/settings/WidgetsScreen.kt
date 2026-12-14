package ru.school.schedule.feature.settings

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ru.school.schedule.designsystem.component.Dimens
import ru.school.schedule.designsystem.component.EmptyState
import ru.school.schedule.designsystem.component.SectionHeader
import ru.school.schedule.designsystem.theme.WidgetTheme
import ru.school.schedule.domain.model.AppSettings
import ru.school.schedule.domain.model.DayState
import ru.school.schedule.domain.widget.WidgetModelFactory
import ru.school.schedule.domain.widget.WidgetProfile
import ru.school.schedule.widget.ScheduleWidgetReceiver
import ru.school.schedule.widget.config.WidgetConfigActivity
import ru.school.schedule.widget.preview.WidgetPreviewCard
import java.time.ZonedDateTime

@Composable
fun WidgetsRoute(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val state by viewModel.state.collectAsStateWithLifecycle()
    val previewDay by viewModel.previewDay.collectAsStateWithLifecycle()

    val appWidgetIds = AppWidgetManager.getInstance(context)
        .getAppWidgetIds(ComponentName(context, ScheduleWidgetReceiver::class.java))
        .toList()

    LaunchedEffect(appWidgetIds) {
        viewModel.ensureWidgets(appWidgetIds)
    }

    WidgetsScreen(
        settings = state.settings,
        widgets = state.widgets.filter { it.appWidgetId in appWidgetIds },
        previewDay = previewDay,
        widgetCount = appWidgetIds.size,
        onBack = onBack,
        onRequestPin = { viewModel.requestPinWidget(context) },
        onRefresh = { viewModel.refreshWidgets(context) },
        onApplyAll = { viewModel.applyWidgetThemeToAll(context) },
        onConfigure = { appWidgetId ->
            context.startActivity(
                Intent(context, WidgetConfigActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                },
            )
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WidgetsScreen(
    settings: AppSettings,
    widgets: List<WidgetProfile>,
    previewDay: DayState?,
    widgetCount: Int,
    onBack: () -> Unit,
    onRequestPin: () -> Unit,
    onRefresh: () -> Unit,
    onApplyAll: () -> Unit,
    onConfigure: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text("Виджеты") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад")
                    }
                },
                actions = {
                    IconButton(onClick = onRefresh) {
                        Icon(Icons.Default.Refresh, contentDescription = "Обновить")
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
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                SectionHeader(title = "На рабочем столе · $widgetCount")
            }
            if (widgets.isEmpty()) {
                item {
                    EmptyState(
                        icon = "🧩",
                        title = "Виджетов пока нет",
                        text = "Добавьте виджет расписания на главный экран — он покажет текущий урок и отсчёт до звонка.",
                    )
                }
            } else {
                items(widgets, key = { it.appWidgetId }) { profile ->
                    WidgetProfileCard(
                        profile = profile,
                        previewDay = previewDay,
                        settings = settings,
                        onConfigure = { onConfigure(profile.appWidgetId) },
                    )
                }
                item {
                    OutlinedButton(
                        onClick = onApplyAll,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Применить тему виджетов ко всем")
                    }
                }
            }
            item {
                Button(
                    onClick = onRequestPin,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(Modifier.height(0.dp))
                    Text("  Добавить виджет на экран")
                }
            }
            item {
                Text(
                    text = "Каждый виджет хранит собственные палитру, фон, форму, " +
                        "содержимое и набор отображаемых уроков.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun WidgetProfileCard(
    profile: WidgetProfile,
    previewDay: DayState?,
    settings: AppSettings,
    onConfigure: () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val now = ZonedDateTime.now()
    val model = previewDay?.let { day ->
        WidgetModelFactory.build(
            day = day,
            profile = profile,
            timeFormat = settings.timeFormat,
            className = profile.schoolClass ?: settings.schoolClass,
            nowMinute = now.hour * 60 + now.minute,
        )
    }
    val colors = WidgetTheme.colors(
        spec = profile.theme,
        systemDark = systemDark,
        nowMinute = now.hour * 60 + now.minute,
    )

    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Виджет №${profile.appWidgetId}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = profileDescription(profile),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            TextButton(onClick = onConfigure) { Text("Настроить") }
        }
        Spacer(Modifier.height(6.dp))
        if (model != null) {
            WidgetPreviewCard(
                model = model,
                profile = profile,
                colors = colors,
                height = 170.dp,
                timeFormat = settings.timeFormat,
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(170.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "Предпросмотр появится после загрузки расписания",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

private fun profileDescription(profile: WidgetProfile): String {
    val size = when (profile.sizeMode) {
        ru.school.schedule.domain.widget.WidgetSizeMode.RESPONSIVE -> "адаптивный"
        ru.school.schedule.domain.widget.WidgetSizeMode.SMALL -> "маленький"
        ru.school.schedule.domain.widget.WidgetSizeMode.MEDIUM -> "средний"
        ru.school.schedule.domain.widget.WidgetSizeMode.WIDE -> "широкий"
        ru.school.schedule.domain.widget.WidgetSizeMode.TALL -> "высокий"
        ru.school.schedule.domain.widget.WidgetSizeMode.LARGE -> "большой"
    }
    val shape = when (profile.background.shape) {
        ru.school.schedule.domain.widget.WidgetShape.ROUNDED_RECT -> "прямоугольник"
        ru.school.schedule.domain.widget.WidgetShape.SQUIRCLE -> "скруглённый"
        ru.school.schedule.domain.widget.WidgetShape.CAPSULE -> "капсула"
        ru.school.schedule.domain.widget.WidgetShape.NONE -> "без скругления"
    }
    val progress = when (profile.progress.style) {
        ru.school.schedule.domain.widget.ProgressStyle.RING -> "кольцо"
        ru.school.schedule.domain.widget.ProgressStyle.SEGMENTS -> "сегменты"
        ru.school.schedule.domain.widget.ProgressStyle.BAR -> "полоса"
        ru.school.schedule.domain.widget.ProgressStyle.NONE -> "без прогресса"
    }
    return "$size · $shape · $progress"
}
