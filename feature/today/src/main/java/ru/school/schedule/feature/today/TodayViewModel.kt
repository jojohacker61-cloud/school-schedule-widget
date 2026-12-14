package ru.school.schedule.feature.today

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import ru.school.schedule.domain.model.AppSettings
import ru.school.schedule.domain.model.DayState
import ru.school.schedule.domain.repository.ScheduleRepository
import ru.school.schedule.domain.repository.SettingsRepository
import javax.inject.Inject

data class TodayUiState(
    val day: DayState? = null,
    val settings: AppSettings = AppSettings(),
)

@HiltViewModel
class TodayViewModel @Inject constructor(
    scheduleRepository: ScheduleRepository,
    settingsRepository: SettingsRepository,
) : ViewModel() {

    val uiState: StateFlow<TodayUiState> = combine(
        scheduleRepository.observeToday(),
        settingsRepository.observeSettings(),
    ) { day, settings ->
        TodayUiState(day = day, settings = settings)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TodayUiState(),
    )
}
