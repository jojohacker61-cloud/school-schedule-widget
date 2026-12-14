package ru.school.schedule.widget

import android.content.Context
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import ru.school.schedule.domain.repository.ScheduleRepository
import ru.school.schedule.domain.repository.SettingsRepository
import ru.school.schedule.domain.repository.WidgetProfileRepository

@EntryPoint
@InstallIn(SingletonComponent::class)
interface WidgetEntryPoint {
    fun scheduleRepository(): ScheduleRepository
    fun settingsRepository(): SettingsRepository
    fun widgetProfileRepository(): WidgetProfileRepository
}

data class WidgetDependencies(
    val schedule: ScheduleRepository,
    val settings: SettingsRepository,
    val widgets: WidgetProfileRepository,
)

/**
 * Glance instantiates widgets outside of Hilt, so dependencies are pulled from
 * the application component through an entry point.
 */
object WidgetGraph {
    fun from(context: Context): WidgetDependencies {
        val appContext = context.applicationContext
        val entryPoint = EntryPointAccessors.fromApplication(
            appContext,
            WidgetEntryPoint::class.java,
        )
        return WidgetDependencies(
            schedule = entryPoint.scheduleRepository(),
            settings = entryPoint.settingsRepository(),
            widgets = entryPoint.widgetProfileRepository(),
        )
    }
}
