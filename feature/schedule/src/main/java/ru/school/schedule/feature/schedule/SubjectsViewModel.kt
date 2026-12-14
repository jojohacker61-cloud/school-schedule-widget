package ru.school.schedule.feature.schedule

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import ru.school.schedule.domain.model.Subject
import ru.school.schedule.domain.repository.CatalogRepository
import javax.inject.Inject

@HiltViewModel
class SubjectsViewModel @Inject constructor(
    private val catalogRepository: CatalogRepository,
) : ViewModel() {

    val subjects: StateFlow<List<Subject>> = catalogRepository.observeSubjects()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList(),
        )

    fun save(subject: Subject) {
        viewModelScope.launch { catalogRepository.saveSubject(subject) }
    }

    fun delete(id: Long) {
        viewModelScope.launch { catalogRepository.deleteSubject(id) }
    }
}
