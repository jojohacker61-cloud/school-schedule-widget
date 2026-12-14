package ru.school.schedule.data.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import ru.school.schedule.domain.model.ThemeSpec
import ru.school.schedule.domain.widget.WidgetProfile

@Serializable
data class WidgetProfilesPayload(
    val profiles: List<WidgetProfile> = emptyList(),
)

/**
 * Per-instance widget profiles. Each `appWidgetId` owns an independent theme,
 * layout and content configuration.
 */
class WidgetProfileStore(private val dataStore: DataStore<Preferences>) {

    private val key = stringPreferencesKey("widget_profiles_json")

    val profiles: Flow<List<WidgetProfile>> = dataStore.data.map { prefs ->
        decode(prefs[key])
    }

    suspend fun read(): List<WidgetProfile> = decode(dataStore.data.first()[key])

    suspend fun write(profiles: List<WidgetProfile>) {
        dataStore.edit { prefs ->
            prefs[key] = json.encodeToString(
                WidgetProfilesPayload.serializer(),
                WidgetProfilesPayload(profiles),
            )
        }
    }

    suspend fun update(transform: (List<WidgetProfile>) -> List<WidgetProfile>) {
        dataStore.edit { prefs ->
            val current = decode(prefs[key])
            prefs[key] = json.encodeToString(
                WidgetProfilesPayload.serializer(),
                WidgetProfilesPayload(transform(current)),
            )
        }
    }

    companion object {
        val json: Json = Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
            isLenient = true
        }

        fun decode(raw: String?): List<WidgetProfile> {
            if (raw.isNullOrBlank()) return emptyList()
            return runCatching {
                json.decodeFromString(WidgetProfilesPayload.serializer(), raw).profiles
            }.getOrDefault(emptyList())
        }

        fun encode(profiles: List<WidgetProfile>): String =
            json.encodeToString(WidgetProfilesPayload.serializer(), WidgetProfilesPayload(profiles))

        val profileListSerializer = ListSerializer(WidgetProfile.serializer())
    }
}
