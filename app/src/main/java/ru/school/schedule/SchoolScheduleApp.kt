package ru.school.schedule

import android.app.Application
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import ru.school.schedule.domain.repository.CatalogRepository
import ru.school.schedule.domain.repository.ScheduleRepository
import ru.school.schedule.domain.repository.SettingsRepository
import ru.school.schedule.widget.WidgetRefresh
import javax.inject.Inject

@HiltAndroidApp
class SchoolScheduleApp : Application() {

    @Inject
    lateinit var catalogRepository: CatalogRepository

    @Inject
    lateinit var scheduleRepository: ScheduleRepository

    @Inject
    lateinit var settingsRepository: SettingsRepository

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        seedAndRefresh()
        observeChanges()
    }

    private fun seedAndRefresh() {
        scope.launch {
            catalogRepository.seedIfEmpty()
            WidgetRefresh.refreshAll(this@SchoolScheduleApp)
        }
    }

    /**
     * Any edit of the schedule, subjects, bells or settings must show up in every widget
     * instance immediately. Widget profiles are refreshed by their own screens.
     */
    private fun observeChanges() {
        scope.launch {
            combine(
                scheduleRepository.observeLessons(),
                catalogRepository.observeSubjects(),
                catalogRepository.observeBellSchedules(),
                settingsRepository.observeSettings(),
            ) { _, _, _, _ -> Unit }
                .drop(1)
                .conflate()
                .collect { WidgetRefresh.refreshAll(this@SchoolScheduleApp) }
        }
    }
}
