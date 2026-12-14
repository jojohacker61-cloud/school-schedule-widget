package ru.school.schedule.feature.schedule

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import ru.school.schedule.domain.model.AppSettings
import ru.school.schedule.domain.model.BellSchedule
import ru.school.schedule.domain.model.Lesson
import ru.school.schedule.domain.model.Subject
import ru.school.schedule.domain.model.WeekParity
import ru.school.schedule.domain.repository.CatalogRepository
import ru.school.schedule.domain.repository.ScheduleRepository
import ru.school.schedule.domain.repository.SettingsRepository
import java.time.DayOfWeek
import java.time.LocalDate
import javax.inject.Inject

data class LessonUi(
    val lesson: Lesson,
    val subject: Subject?,
    val startMinute: Int?,
    val endMinute: Int?,
) {
    val title: String get() = subject?.name ?: "Предмет"
    val shortTitle: String get() = subject?.displayShortName ?: title
    val icon: String get() = subject?.icon ?: "📘"
    val colorArgb: Int get() = subject?.colorArgb ?: 0xFF6750A4.toInt()
    val hasTimes: Boolean get() = startMinute != null && endMinute != null
}

data class ScheduleUiState(
    val lessonsByDay: Map<Int, List<LessonUi>> = emptyMap(),
    val subjects: List<Subject> = emptyList(),
    val bells: List<BellSchedule> = emptyList(),
    val selectedDay: Int = 1,
    val parity: WeekParity = WeekParity.ALL,
    val activeBellScheduleId: Long? = null,
    val loading: Boolean = true,
) {
    val lessons: List<LessonUi> get() = lessonsByDay[selectedDay].orEmpty()

    val visibleLessons: List<LessonUi>
        get() = lessons.filter { item ->
            parity == WeekParity.ALL ||
                item.lesson.weekParity == WeekParity.ALL ||
                item.lesson.weekParity == parity
        }

    val subjectById: Map<Long, Subject> get() = subjects.associateBy { it.id }

    val defaultBell: BellSchedule?
        get() = bells.firstOrNull { it.isDefault } ?: bells.firstOrNull()

    fun nextLessonNumber(): Int = (lessons.maxOfOrNull { it.lesson.lessonNumber } ?: 0) + 1
}

@HiltViewModel
class ScheduleViewModel @Inject constructor(
    private val scheduleRepository: ScheduleRepository,
    private val catalogRepository: CatalogRepository,
    private val settingsRepository: SettingsRepository,
) : ViewModel() {

    private val selectedDay = MutableStateFlow(todayDay())
    private val parity = MutableStateFlow(WeekParity.ALL)

    val uiState: StateFlow<ScheduleUiState> = combine(
        scheduleRepository.observeLessons(),
        catalogRepository.observeSubjects(),
        catalogRepository.observeBellSchedules(),
        settingsRepository.observeSettings(),
        combine(selectedDay, parity) { day, filter -> Selection(day, filter) },
    ) { lessons, subjects, bells, settings, selection ->
        buildState(lessons, subjects, bells, settings, selection)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ScheduleUiState(selectedDay = selectedDay.value),
    )

    fun selectDay(day: Int) {
        selectedDay.value = day
    }

    fun selectParity(value: WeekParity) {
        parity.value = value
    }

    fun saveLesson(lesson: Lesson) {
        viewModelScope.launch { scheduleRepository.saveLesson(lesson) }
    }

    fun deleteLesson(id: Long) {
        viewModelScope.launch { scheduleRepository.deleteLesson(id) }
    }

    fun moveLesson(lesson: Lesson, delta: Int) {
        val target = lesson.lessonNumber + delta
        if (target !in 1..12) return
        viewModelScope.launch {
            scheduleRepository.moveLesson(lesson.id, lesson.dayOfWeek, target)
        }
    }

    fun copyDay(from: Int, to: Int, parityValue: WeekParity) {
        if (from == to) return
        val source = uiState.value.lessonsByDay[from].orEmpty()
        viewModelScope.launch {
            scheduleRepository.replaceDay(
                to,
                source.map { item ->
                    item.lesson.copy(
                        id = 0L,
                        dayOfWeek = to,
                        weekParity = if (parityValue == WeekParity.ALL) {
                            item.lesson.weekParity
                        } else {
                            parityValue
                        },
                    )
                },
            )
        }
    }

    fun copyWeek(from: WeekParity, to: WeekParity) {
        if (from == to) return
        viewModelScope.launch { scheduleRepository.copyWeek(from, to) }
    }

    private fun buildState(
        lessons: List<Lesson>,
        subjects: List<Subject>,
        bells: List<BellSchedule>,
        settings: AppSettings,
        selection: Selection,
    ): ScheduleUiState {
        val activeId = settings.activeBellScheduleId
            ?: bells.firstOrNull { it.isDefault }?.id
            ?: bells.firstOrNull()?.id
        val subjectMap = subjects.associateBy { it.id }
        val byDay = lessons
            .groupBy { it.dayOfWeek }
            .mapValues { (_, dayLessons) ->
                dayLessons.sortedBy { it.lessonNumber }.map { lesson ->
                    val schedule = bells.firstOrNull {
                        it.id == (lesson.bellScheduleId ?: activeId)
                    } ?: bells.firstOrNull { it.isDefault } ?: bells.firstOrNull()
                    val time = schedule?.times?.firstOrNull { it.lessonNumber == lesson.lessonNumber }
                    LessonUi(
                        lesson = lesson,
                        subject = subjectMap[lesson.subjectId],
                        startMinute = time?.startMinutes,
                        endMinute = time?.endMinutes,
                    )
                }
            }
        return ScheduleUiState(
            lessonsByDay = byDay,
            subjects = subjects,
            bells = bells,
            selectedDay = selection.day,
            parity = selection.parity,
            activeBellScheduleId = activeId,
            loading = false,
        )
    }

    private data class Selection(val day: Int, val parity: WeekParity)

    private companion object {
        fun todayDay(): Int {
            val value = LocalDate.now().dayOfWeek.value
            return if (value == DayOfWeek.SUNDAY.value) DayOfWeek.MONDAY.value else value
        }
    }
}
