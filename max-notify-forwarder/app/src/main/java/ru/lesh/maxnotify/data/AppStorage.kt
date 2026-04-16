package ru.lesh.maxnotify.data

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.dataStore by preferencesDataStore(name = "max_notify_settings")

class AppStorage(private val context: Context) {
    private val json = Json { ignoreUnknownKeys = true; prettyPrint = false }

    companion object {
        private val SETTINGS_KEY = stringPreferencesKey("settings_json")
        private val LOGS_KEY = stringPreferencesKey("logs_json")
    }

    val settingsFlow: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        decodeSettings(prefs)
    }

    val logsFlow: Flow<List<ForwardLog>> = context.dataStore.data.map { prefs ->
        decodeLogs(prefs)
    }

    suspend fun saveSettings(settings: AppSettings) {
        context.dataStore.edit { prefs ->
            prefs[SETTINGS_KEY] = json.encodeToString(settings)
        }
    }

    suspend fun appendLog(item: ForwardLog) {
        context.dataStore.edit { prefs ->
            val current = decodeLogs(prefs).toMutableList()
            current.add(0, item)
            prefs[LOGS_KEY] = json.encodeToString(current.take(100))
        }
    }

    private fun decodeSettings(prefs: Preferences): AppSettings {
        return runCatching {
            json.decodeFromString<AppSettings>(prefs[SETTINGS_KEY].orEmpty())
        }.getOrElse { AppSettings() }
    }

    private fun decodeLogs(prefs: Preferences): List<ForwardLog> {
        return runCatching {
            json.decodeFromString<List<ForwardLog>>(prefs[LOGS_KEY].orEmpty())
        }.getOrElse { emptyList() }
    }
}
