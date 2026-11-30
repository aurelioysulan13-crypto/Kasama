package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.KasamaAccent
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

data class AppPreferences(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val accent: KasamaAccent = KasamaAccent.Blue
)

private val Context.kasamaDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "kasama_preferences"
)

class AppPreferencesRepository(private val context: Context) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ACCENT = stringPreferencesKey("accent")
    }

    val preferences: Flow<AppPreferences> = context.kasamaDataStore.data.map { prefs ->
        val mode = prefs[Keys.THEME_MODE]?.let { raw ->
            runCatching { ThemeMode.valueOf(raw) }.getOrNull()
        } ?: ThemeMode.SYSTEM

        val accent = prefs[Keys.ACCENT]?.let { raw ->
            runCatching { KasamaAccent.valueOf(raw) }.getOrNull()
        } ?: KasamaAccent.Blue

        AppPreferences(themeMode = mode, accent = accent)
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.kasamaDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.name
        }
    }

    suspend fun setAccent(accent: KasamaAccent) {
        context.kasamaDataStore.edit { prefs ->
            prefs[Keys.ACCENT] = accent.name
        }
    }
}
