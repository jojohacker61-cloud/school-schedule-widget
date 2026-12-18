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
import ru.school.schedule.domain.model.AppSettings
import ru.school.schedule.domain.widget.WidgetProfile
import ru.school.schedule.widget.WidgetDependencies

data class WidgetConfigUiState(
    val profile: WidgetProfile = WidgetProfile(),
    val settings: AppSettings = AppSettings(),
    val loading: Boolean = true,
)

class WidgetConfigViewModel(
    private val appWidgetId: Int,
    private val dependencies: WidgetDependencies,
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
            loading = false,
        )
    }

    fun update(transform: (WidgetProfile) -> WidgetProfile) {
        if (!initialized) return
        _state.update { current -> current.copy(profile = transform(current.profile)) }
    }

    fun applyPreset(presetId: String) {
        update { it.withPreset(presetId) }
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
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                WidgetConfigViewModel(appWidgetId, dependencies)
            }
        }
    }
}
