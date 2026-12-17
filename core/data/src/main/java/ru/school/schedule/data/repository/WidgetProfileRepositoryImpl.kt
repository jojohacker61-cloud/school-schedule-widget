package ru.school.schedule.data.repository

import kotlinx.coroutines.flow.Flow
import ru.school.schedule.data.datastore.WidgetProfileStore
import ru.school.schedule.domain.model.ThemeSpec
import ru.school.schedule.domain.repository.WidgetProfileRepository
import ru.school.schedule.domain.widget.WidgetProfile
import java.util.concurrent.atomic.AtomicLong
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class WidgetProfileRepositoryImpl @Inject constructor(
    private val store: WidgetProfileStore,
) : WidgetProfileRepository {

    override fun observeAll(): Flow<List<WidgetProfile>> = store.profiles

    override suspend fun get(appWidgetId: Int): WidgetProfile? =
        store.read().firstOrNull { it.appWidgetId == appWidgetId }

    override suspend fun save(profile: WidgetProfile) {
        val stamped = profile.copy(updatedAtEpochMs = System.currentTimeMillis())
        store.update { current ->
            val without = current.filterNot { it.appWidgetId == stamped.appWidgetId }
            (without + stamped).sortedBy { it.appWidgetId }
        }
        version.incrementAndGet()
    }

    override suspend fun delete(appWidgetId: Int) {
        store.update { current -> current.filterNot { it.appWidgetId == appWidgetId } }
        version.incrementAndGet()
    }

    override suspend fun applyToAll(profile: WidgetProfile) {
        val stamped = profile.copy(updatedAtEpochMs = System.currentTimeMillis())
        store.update { current ->
            // The edited instance must stay in the set even before the host has
            // registered it (freshly placed widget), so its id is always included.
            val ids = (current.map { it.appWidgetId } + stamped.appWidgetId)
                .distinct()
                .sorted()
            ids.map { id -> stamped.copy(appWidgetId = id) }
        }
        version.incrementAndGet()
    }

    override suspend fun applyThemeToAll(theme: ThemeSpec) {
        val now = System.currentTimeMillis()
        store.update { current ->
            current.map { profile -> profile.copy(theme = theme, updatedAtEpochMs = now) }
        }
        version.incrementAndGet()
    }

    override suspend fun ensure(appWidgetId: Int, defaultTheme: ThemeSpec) {
        store.update { current ->
            if (current.any { it.appWidgetId == appWidgetId }) {
                current
            } else {
                current + WidgetProfile.defaultFor(appWidgetId, defaultTheme)
            }
        }
    }

    override suspend fun prune(existingIds: Set<Int>) {
        store.update { current ->
            if (existingIds.isEmpty()) current else current.filter { it.appWidgetId in existingIds }
        }
    }

    /** Bumped on every write so the widget session can reload immediately. */
    fun revision(): Long = version.get()

    private val version = AtomicLong(0L)
}
