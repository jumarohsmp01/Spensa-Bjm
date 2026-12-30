package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

enum class ThemeMode(val label: String) {
    SYSTEM("Ikuti Sistem"),
    LIGHT("Terang"),
    DARK("Gelap"),
}

data class UserPreferences(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val desktopMode: Boolean = false,
    val webTextZoom: Int = 100,
)

private val Context.spensaDataStore: DataStore<Preferences> by preferencesDataStore(name = "spensa_prefs")

class UserPreferencesRepository(private val context: Context) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DESKTOP_MODE = booleanPreferencesKey("desktop_mode")
        val WEB_TEXT_ZOOM = intPreferencesKey("web_text_zoom")
    }

    val preferences: Flow<UserPreferences> = context.spensaDataStore.data.map { prefs ->
        val themeName = prefs[Keys.THEME_MODE] ?: ThemeMode.SYSTEM.name
        val theme = ThemeMode.entries.firstOrNull { it.name == themeName } ?: ThemeMode.SYSTEM
        val desktop = prefs[Keys.DESKTOP_MODE] ?: false
        val zoom = (prefs[Keys.WEB_TEXT_ZOOM] ?: 100).coerceIn(85, 130)
        UserPreferences(
            themeMode = theme,
            desktopMode = desktop,
            webTextZoom = zoom,
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.spensaDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setDesktopMode(enabled: Boolean) {
        context.spensaDataStore.edit { it[Keys.DESKTOP_MODE] = enabled }
    }

    suspend fun setWebTextZoom(zoom: Int) {
        context.spensaDataStore.edit { it[Keys.WEB_TEXT_ZOOM] = zoom.coerceIn(85, 130) }
    }
}
