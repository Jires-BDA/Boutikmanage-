package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.boutiqDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "boutiq_preferences"
)

enum class ThemePreference(val label: String) {
    SYSTEM("Système"),
    LIGHT("Clair"),
    DARK("Sombre");

    companion object {
        fun fromName(raw: String?): ThemePreference =
            entries.firstOrNull { it.name == raw } ?: SYSTEM
    }
}

class PreferencesStore(private val context: Context) {
    private val themeKey = stringPreferencesKey("theme_preference")
    private val lastSyncMillisKey = longPreferencesKey("last_sync_millis")

    val themePreference: Flow<ThemePreference> =
        context.boutiqDataStore.data.map { prefs ->
            ThemePreference.fromName(prefs[themeKey])
        }

    val lastSyncMillis: Flow<Long> =
        context.boutiqDataStore.data.map { prefs ->
            prefs[lastSyncMillisKey] ?: 0L
        }

    suspend fun setThemePreference(preference: ThemePreference) {
        context.boutiqDataStore.edit { prefs ->
            prefs[themeKey] = preference.name
        }
    }

    suspend fun setLastSyncMillis(millis: Long) {
        context.boutiqDataStore.edit { prefs ->
            prefs[lastSyncMillisKey] = millis
        }
    }
}
