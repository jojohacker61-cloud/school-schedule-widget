package ru.school.schedule.data.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json
import ru.school.schedule.domain.model.AppSettings

/**
 * Typed access to the preferences DataStore. The whole settings object is stored
 * as one JSON value so that adding a field never breaks existing installs.
 */
class SettingsStore(private val dataStore: DataStore<Preferences>) {

    private val settingsKey = stringPreferencesKey("app_settings_json")
    private val seededKey = booleanPreferencesKey("seeded_v1")

    val settings: Flow<AppSettings> = dataStore.data.map { prefs ->
        decodeSettings(prefs[settingsKey])
    }

    val isSeeded: Flow<Boolean> = dataStore.data.map { it[seededKey] == true }

    suspend fun read(): AppSettings = decodeSettings(dataStore.data.first()[settingsKey])

    suspend fun update(transform: (AppSettings) -> AppSettings) {
        dataStore.edit { prefs ->
            val current = decodeSettings(prefs[settingsKey])
            prefs[settingsKey] = json.encodeToString(AppSettings.serializer(), transform(current))
        }
    }

    suspend fun set(settings: AppSettings) {
        dataStore.edit { prefs ->
            prefs[settingsKey] = json.encodeToString(AppSettings.serializer(), settings)
        }
    }

    suspend fun markSeeded() {
        dataStore.edit { it[seededKey] = true }
    }

    companion object {
        val json: Json = Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
            isLenient = true
        }

        fun decodeSettings(raw: String?): AppSettings {
            if (raw.isNullOrBlank()) return AppSettings()
            return runCatching {
                json.decodeFromString(AppSettings.serializer(), raw)
            }.getOrDefault(AppSettings())
        }

        fun encodeSettings(settings: AppSettings): String =
            json.encodeToString(AppSettings.serializer(), settings)
    }
}
