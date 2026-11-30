package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

data class PomodoroPreferences(
    val focusMinutes: Int = 25,
    val shortBreakMinutes: Int = 5,
    val longBreakMinutes: Int = 15,
    val roundsBeforeLongBreak: Int = 4,
    val autoStartBreak: Boolean = false,
    val autoStartNextFocus: Boolean = false,
    val notifyOnComplete: Boolean = true
)

private val Context.kasamaPomodoroDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "kasama_pomodoro"
)

class PomodoroPreferencesRepository(private val context: Context) {
    private object Keys {
        val FOCUS_MINUTES = intPreferencesKey("focus_minutes")
        val SHORT_BREAK_MINUTES = intPreferencesKey("short_break_minutes")
        val LONG_BREAK_MINUTES = intPreferencesKey("long_break_minutes")
        val ROUNDS_BEFORE_LONG_BREAK = intPreferencesKey("rounds_before_long_break")
        val AUTO_START_BREAK = booleanPreferencesKey("auto_start_break")
        val AUTO_START_NEXT_FOCUS = booleanPreferencesKey("auto_start_next_focus")
        val NOTIFY_ON_COMPLETE = booleanPreferencesKey("notify_on_complete")
    }

    val preferences: Flow<PomodoroPreferences> = context.kasamaPomodoroDataStore.data.map { prefs ->
        PomodoroPreferences(
            focusMinutes = (prefs[Keys.FOCUS_MINUTES] ?: 25).coerceIn(5, 90),
            shortBreakMinutes = (prefs[Keys.SHORT_BREAK_MINUTES] ?: 5).coerceIn(1, 30),
            longBreakMinutes = (prefs[Keys.LONG_BREAK_MINUTES] ?: 15).coerceIn(5, 60),
            roundsBeforeLongBreak = (prefs[Keys.ROUNDS_BEFORE_LONG_BREAK] ?: 4).coerceIn(2, 6),
            autoStartBreak = prefs[Keys.AUTO_START_BREAK] ?: false,
            autoStartNextFocus = prefs[Keys.AUTO_START_NEXT_FOCUS] ?: false,
            notifyOnComplete = prefs[Keys.NOTIFY_ON_COMPLETE] ?: true
        )
    }

    suspend fun setFocusMinutes(minutes: Int) {
        context.kasamaPomodoroDataStore.edit {
            it[Keys.FOCUS_MINUTES] = minutes.coerceIn(5, 90)
        }
    }

    suspend fun setShortBreakMinutes(minutes: Int) {
        context.kasamaPomodoroDataStore.edit {
            it[Keys.SHORT_BREAK_MINUTES] = minutes.coerceIn(1, 30)
        }
    }

    suspend fun setLongBreakMinutes(minutes: Int) {
        context.kasamaPomodoroDataStore.edit {
            it[Keys.LONG_BREAK_MINUTES] = minutes.coerceIn(5, 60)
        }
    }

    suspend fun setRoundsBeforeLongBreak(rounds: Int) {
        context.kasamaPomodoroDataStore.edit {
            it[Keys.ROUNDS_BEFORE_LONG_BREAK] = rounds.coerceIn(2, 6)
        }
    }

    suspend fun setAutoStartBreak(enabled: Boolean) {
        context.kasamaPomodoroDataStore.edit {
            it[Keys.AUTO_START_BREAK] = enabled
        }
    }

    suspend fun setAutoStartNextFocus(enabled: Boolean) {
        context.kasamaPomodoroDataStore.edit {
            it[Keys.AUTO_START_NEXT_FOCUS] = enabled
        }
    }

    suspend fun setNotifyOnComplete(enabled: Boolean) {
        context.kasamaPomodoroDataStore.edit {
            it[Keys.NOTIFY_ON_COMPLETE] = enabled
        }
    }
}
