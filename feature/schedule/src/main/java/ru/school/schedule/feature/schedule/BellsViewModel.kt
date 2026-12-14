package ru.school.schedule.feature.schedule

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import ru.school.schedule.domain.model.BellSchedule
import ru.school.schedule.domain.repository.CatalogRepository
import ru.school.schedule.domain.repository.SettingsRepository
import javax.inject.Inject

data class BellsUiState(
    val schedules: List<BellSchedule> = emptyList(),
    val activeScheduleId: Long? = null,
)

@HiltViewModel
class BellsViewModel @Inject constructor(
    private val catalogRepository: CatalogRepository,
    private val settingsRepository: SettingsRepository,
) : ViewModel() {

    val state: StateFlow<BellsUiState> = combine(
        catalogRepository.observeBellSchedules(),
        settingsRepository.observeSettings(),
    ) { schedules, settings ->
        BellsUiState(
            schedules = schedules,
            activeScheduleId = settings.activeBellScheduleId
                ?: schedules.firstOrNull { it.isDefault }?.id
                ?: schedules.firstOrNull()?.id,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = BellsUiState(),
    )

    fun save(schedule: BellSchedule) {
        viewModelScope.launch { catalogRepository.saveBellSchedule(schedule) }
    }

    fun delete(id: Long) {
        viewModelScope.launch { catalogRepository.deleteBellSchedule(id) }
    }

    fun setDefault(id: Long) {
        viewModelScope.launch {
            catalogRepository.observeBellSchedules().first().forEach { schedule ->
                val shouldBeDefault = schedule.id == id
                if (schedule.isDefault != shouldBeDefault) {
                    catalogRepository.saveBellSchedule(schedule.copy(isDefault = shouldBeDefault))
                }
            }
            settingsRepository.update { it.copy(activeBellScheduleId = id) }
        }
    }

    fun setActive(id: Long) {
        viewModelScope.launch {
            settingsRepository.update { it.copy(activeBellScheduleId = id) }
        }
    }
}
