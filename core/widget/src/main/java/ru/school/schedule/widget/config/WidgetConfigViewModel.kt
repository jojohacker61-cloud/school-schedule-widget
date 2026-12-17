package ru.school.schedule.widget.config

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ru.school.schedule.designsystem.theme.WidgetColors
import ru.school.schedule.designsystem.theme.WidgetTheme
import ru.school.schedule.domain.model.AppSettings
import ru.school.schedule.domain.model.DayFilter
import ru.school.schedule.domain.widget.WidgetModelFactory
import ru.school.schedule.domain.widget.WidgetProfile
import ru.school.schedule.domain.widget.WidgetUiModel
import ru.school.schedule.widget.WidgetDependencies
import java.time.ZonedDateTime

data class WidgetConfigUiState(
    val profile: WidgetProfile = WidgetProfile(),
    val model: WidgetUiModel? = null,
    val colors: WidgetColors? = null,
    val settings: AppSettings = AppSettings(),
    val loading: Boolean = true,
)

class WidgetConfigViewModel(
    private val appWidgetId: Int,
    private val dependencies: WidgetDependencies,
    private val systemDark: Boolean,
) : ViewModel() {

    private val _state = MutableStateFlow(WidgetConfigUiState())
    val state: StateFlow<WidgetConfigUiState> = _state.asStateFlow()

    private var initialized = false

    init {
        viewModelScope.launch { load() }
    }

    private suspend fun load() {
        val settings = dependencies.settings.observeSettings().first()
        val existing = dependencies.widgets.get(appWidgetId)
        val profile = existing ?: WidgetProfile.defaultFor(appWidgetId, settings.widgetTheme)
        initialized = true
        _state.value = WidgetConfigUiState(
            profile = profile,
            settings = settings,
            loading = true,
        )
        refreshPreview()
    }

    fun update(transform: (WidgetProfile) -> WidgetProfile) {
        if (!initialized) return
        _state.update { current -> current.copy(profile = transform(current.profile)) }
        refreshPreview()
    }

    fun applyPreset(presetId: String) {
        update { it.withPreset(presetId) }
    }

    private fun refreshPreview() {
        viewModelScope.launch {
            val snapshot = _state.value
            val profile = snapshot.profile
            val now = ZonedDateTime.now()
            val filter = DayFilter(
                schoolClass = profile.schoolClass,
                subgroup = profile.subgroup,
                parityOverride = profile.parityOverride,
                bellScheduleId = profile.scheduleId,
            )
            val day = dependencies.schedule.dayState(now.toLocalDate(), filter, now)
            val model = WidgetModelFactory.build(
                day = day,
                profile = profile,
                timeFormat = snapshot.settings.timeFormat,
                className = profile.schoolClass ?: snapshot.settings.schoolClass,
                nowMinute = now.hour * 60 + now.minute,
            )
            val colors = WidgetTheme.colors(
                spec = profile.theme,
                systemDark = systemDark,
                nowMinute = now.hour * 60 + now.minute,
            )
            _state.update {
                it.copy(model = model, colors = colors, loading = false)
            }
        }
    }

    suspend fun saveCurrent() {
        dependencies.widgets.save(_state.value.profile)
    }

    suspend fun applyToAll() {
        if (!initialized) return
        val profile = _state.value.profile
        withContext(Dispatchers.IO) {
            dependencies.widgets.applyToAll(profile)
        }
    }

    companion object {
        fun factory(
            appWidgetId: Int,
            dependencies: WidgetDependencies,
            systemDark: Boolean,
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                WidgetConfigViewModel(appWidgetId, dependencies, systemDark)
            }
        }
    }
}
