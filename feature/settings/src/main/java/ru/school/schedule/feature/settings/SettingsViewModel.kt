package ru.school.schedule.feature.settings

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ru.school.schedule.domain.model.AppSettings
import ru.school.schedule.domain.model.BellSchedule
import ru.school.schedule.domain.model.DayState
import ru.school.schedule.domain.repository.BackupRepository
import ru.school.schedule.domain.repository.CatalogRepository
import ru.school.schedule.domain.repository.ScheduleRepository
import ru.school.schedule.domain.repository.SettingsRepository
import ru.school.schedule.domain.repository.WidgetProfileRepository
import ru.school.schedule.domain.widget.WidgetProfile
import ru.school.schedule.widget.ScheduleWidgetReceiver
import ru.school.schedule.widget.WidgetRefresh
import javax.inject.Inject

data class SettingsUiState(
    val settings: AppSettings = AppSettings(),
    val widgets: List<WidgetProfile> = emptyList(),
    val bells: List<BellSchedule> = emptyList(),
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val catalogRepository: CatalogRepository,
    private val widgetProfileRepository: WidgetProfileRepository,
    private val scheduleRepository: ScheduleRepository,
    private val backupRepository: BackupRepository,
) : ViewModel() {

    val state: StateFlow<SettingsUiState> = combine(
        settingsRepository.observeSettings(),
        widgetProfileRepository.observeAll(),
        catalogRepository.observeBellSchedules(),
    ) { settings, widgets, bells ->
        SettingsUiState(settings = settings, widgets = widgets, bells = bells)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SettingsUiState(),
    )

    private val _previewDay = MutableStateFlow<DayState?>(null)
    val previewDay: StateFlow<DayState?> = _previewDay.asStateFlow()

    init {
        viewModelScope.launch {
            _previewDay.value = scheduleRepository.dayState()
        }
    }

    fun update(transform: (AppSettings) -> AppSettings) {
        viewModelScope.launch { settingsRepository.update(transform) }
    }

    fun ensureWidgets(ids: List<Int>) {
        if (ids.isEmpty()) return
        viewModelScope.launch {
            val settings = settingsRepository.observeSettings().first()
            ids.forEach { id ->
                widgetProfileRepository.ensure(id, settings.widgetTheme)
            }
        }
    }

    fun applyWidgetThemeToAll(context: Context) {
        viewModelScope.launch {
            val settings = settingsRepository.observeSettings().first()
            withContext(Dispatchers.IO) {
                widgetProfileRepository.applyThemeToAll(settings.widgetTheme)
            }
            WidgetRefresh.refreshAll(context.applicationContext)
        }
    }

    fun refreshWidgets(context: Context) {
        viewModelScope.launch {
            WidgetRefresh.refreshAll(context.applicationContext)
        }
    }

    fun requestPinWidget(context: Context) {
        val manager = AppWidgetManager.getInstance(context)
        if (!manager.isRequestPinAppWidgetSupported) return
        manager.requestPinAppWidget(
            ComponentName(context, ScheduleWidgetReceiver::class.java),
            null,
            null,
        )
    }

    fun exportJson(onReady: (String) -> Unit) {
        viewModelScope.launch {
            onReady(backupRepository.exportJson())
        }
    }

    fun importJson(raw: String, onDone: (Boolean) -> Unit) {
        viewModelScope.launch {
            val result = runCatching { backupRepository.importJson(raw) }
            onDone(result.isSuccess)
        }
    }

    fun resetAll(onDone: (() -> Unit)? = null) {
        viewModelScope.launch {
            backupRepository.resetAll()
            catalogRepository.seedIfEmpty()
            onDone?.invoke()
        }
    }

    fun completeOnboarding() {
        update { it.copy(onboardingCompleted = true) }
    }
}
