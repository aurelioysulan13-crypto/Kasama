package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

data class ReminderPreferences(
    val classRemindersEnabled: Boolean = true,
    val leadMinutes: Int = 15, // 5, 10, 15, 30
    val dailySummaryEnabled: Boolean = false,
    val dailySummaryMinutes: Int = 6 * 60 + 30, // 6:30 AM
    val quietWeekdays: Set<Int> = emptySet(), // 1 = Mon .. 7 = Sun
    val skipHolidays: Boolean = true,
    val hasShownPermissionPrompt: Boolean = false,
    val examThreeDaysBeforeEnabled: Boolean = true,
    val examOneDayBeforeEnabled: Boolean = true,
    val examMorningOfEnabled: Boolean = true
)

private val Context.kasamaRemindersDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "kasama_reminders"
)

class ReminderPreferencesRepository(private val context: Context) {
    private object Keys {
        val CLASS_REMINDERS_ENABLED = booleanPreferencesKey("class_reminders_enabled")
        val LEAD_MINUTES = intPreferencesKey("lead_minutes")
        val DAILY_SUMMARY_ENABLED = booleanPreferencesKey("daily_summary_enabled")
        val DAILY_SUMMARY_MINUTES = intPreferencesKey("daily_summary_minutes")
        val QUIET_WEEKDAYS = stringPreferencesKey("quiet_weekdays")
        val SKIP_HOLIDAYS = booleanPreferencesKey("skip_holidays")
        val HAS_SHOWN_PERMISSION_PROMPT = booleanPreferencesKey("has_shown_permission_prompt")
        val EXAM_THREE_DAYS_ENABLED = booleanPreferencesKey("exam_three_days_enabled")
        val EXAM_ONE_DAY_ENABLED = booleanPreferencesKey("exam_one_day_enabled")
        val EXAM_MORNING_OF_ENABLED = booleanPreferencesKey("exam_morning_of_enabled")
    }

    val preferences: Flow<ReminderPreferences> = context.kasamaRemindersDataStore.data.map { prefs ->
        val quietSet = prefs[Keys.QUIET_WEEKDAYS]
            ?.split(",")
            ?.mapNotNull { it.trim().toIntOrNull() }
            ?.filter { it in 1..7 }
            ?.toSet()
            ?: emptySet()

        val lead = prefs[Keys.LEAD_MINUTES]?.takeIf { it in listOf(5, 10, 15, 30) } ?: 15

        ReminderPreferences(
            classRemindersEnabled = prefs[Keys.CLASS_REMINDERS_ENABLED] ?: true,
            leadMinutes = lead,
            dailySummaryEnabled = prefs[Keys.DAILY_SUMMARY_ENABLED] ?: false,
            dailySummaryMinutes = prefs[Keys.DAILY_SUMMARY_MINUTES] ?: (6 * 60 + 30),
            quietWeekdays = quietSet,
            skipHolidays = prefs[Keys.SKIP_HOLIDAYS] ?: true,
            hasShownPermissionPrompt = prefs[Keys.HAS_SHOWN_PERMISSION_PROMPT] ?: false,
            examThreeDaysBeforeEnabled = prefs[Keys.EXAM_THREE_DAYS_ENABLED] ?: true,
            examOneDayBeforeEnabled = prefs[Keys.EXAM_ONE_DAY_ENABLED] ?: true,
            examMorningOfEnabled = prefs[Keys.EXAM_MORNING_OF_ENABLED] ?: true
        )
    }

    suspend fun getPreferencesSync(): ReminderPreferences = preferences.first()

    suspend fun setClassRemindersEnabled(enabled: Boolean) {
        context.kasamaRemindersDataStore.edit { it[Keys.CLASS_REMINDERS_ENABLED] = enabled }
    }

    suspend fun setLeadMinutes(minutes: Int) {
        context.kasamaRemindersDataStore.edit { it[Keys.LEAD_MINUTES] = minutes }
    }

    suspend fun setDailySummaryEnabled(enabled: Boolean) {
        context.kasamaRemindersDataStore.edit { it[Keys.DAILY_SUMMARY_ENABLED] = enabled }
    }

    suspend fun setDailySummaryMinutes(minutes: Int) {
        context.kasamaRemindersDataStore.edit { it[Keys.DAILY_SUMMARY_MINUTES] = minutes }
    }

    suspend fun toggleQuietWeekday(weekday: Int) {
        context.kasamaRemindersDataStore.edit { prefs ->
            val current = prefs[Keys.QUIET_WEEKDAYS]
                ?.split(",")
                ?.mapNotNull { it.trim().toIntOrNull() }
                ?.filter { it in 1..7 }
                ?.toMutableSet()
                ?: mutableSetOf()
            if (weekday in current) current.remove(weekday) else current.add(weekday)
            prefs[Keys.QUIET_WEEKDAYS] = current.sorted().joinToString(",")
        }
    }

    suspend fun setSkipHolidays(skip: Boolean) {
        context.kasamaRemindersDataStore.edit { it[Keys.SKIP_HOLIDAYS] = skip }
    }

    suspend fun markPermissionPromptShown() {
        context.kasamaRemindersDataStore.edit { it[Keys.HAS_SHOWN_PERMISSION_PROMPT] = true }
    }

    suspend fun setExamThreeDaysBeforeEnabled(enabled: Boolean) {
        context.kasamaRemindersDataStore.edit { it[Keys.EXAM_THREE_DAYS_ENABLED] = enabled }
    }

    suspend fun setExamOneDayBeforeEnabled(enabled: Boolean) {
        context.kasamaRemindersDataStore.edit { it[Keys.EXAM_ONE_DAY_ENABLED] = enabled }
    }

    suspend fun setExamMorningOfEnabled(enabled: Boolean) {
        context.kasamaRemindersDataStore.edit { it[Keys.EXAM_MORNING_OF_ENABLED] = enabled }
    }
}
