package ru.school.schedule.data.repository

import kotlinx.coroutines.flow.Flow
import ru.school.schedule.data.datastore.SettingsStore
import ru.school.schedule.domain.model.AppSettings
import ru.school.schedule.domain.repository.SettingsRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SettingsRepositoryImpl @Inject constructor(
    private val store: SettingsStore,
) : SettingsRepository {

    override fun observeSettings(): Flow<AppSettings> = store.settings

    override suspend fun update(transform: (AppSettings) -> AppSettings) = store.update(transform)

    override suspend fun set(settings: AppSettings) = store.set(settings)
}
