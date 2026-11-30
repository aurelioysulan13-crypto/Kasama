package com.example.ui.screens

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.HolidayDao
import com.example.data.local.HolidayEntity
import com.example.data.local.KasamaDatabase
import com.example.data.local.ReminderPreferences
import com.example.data.local.ReminderPreferencesRepository
import com.example.data.repository.SyncRepository
import com.example.data.repository.SyncRepository.Companion.toFirestoreMap
import com.example.notifications.ReminderScheduler
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter

class RemindersViewModel(
    private val appContext: Context,
    private val preferencesRepository: ReminderPreferencesRepository,
    private val holidayDao: HolidayDao,
    private val syncRepository: SyncRepository = SyncRepository.getInstance(appContext),
    private val userIdProvider: () -> String = { Firebase.auth.currentUser?.uid.orEmpty() }
) : ViewModel() {

    private val currentUserId: String get() = userIdProvider()

    val preferences: StateFlow<ReminderPreferences> = preferencesRepository.preferences
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = ReminderPreferences()
        )

    val holidays: StateFlow<List<HolidayEntity>> = holidayDao.observeAllHolidays(currentUserId)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    fun setClassRemindersEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setClassRemindersEnabled(enabled)
            ReminderScheduler.rescheduleAll(appContext)
        }
    }

    fun setLeadMinutes(minutes: Int) {
        viewModelScope.launch {
            preferencesRepository.setLeadMinutes(minutes)
            ReminderScheduler.rescheduleAll(appContext)
        }
    }

    fun sendTestNotification() {
        ReminderScheduler.showTestNotification(appContext, preferences.value.leadMinutes)
    }

    fun setDailySummaryEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setDailySummaryEnabled(enabled)
            ReminderScheduler.rescheduleAll(appContext)
        }
    }

    fun setDailySummaryMinutes(minutes: Int) {
        viewModelScope.launch {
            preferencesRepository.setDailySummaryMinutes(minutes)
            ReminderScheduler.rescheduleAll(appContext)
        }
    }

    fun toggleQuietWeekday(weekday: Int) {
        viewModelScope.launch {
            preferencesRepository.toggleQuietWeekday(weekday)
            ReminderScheduler.rescheduleAll(appContext)
        }
    }

    fun setSkipHolidays(skip: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setSkipHolidays(skip)
            ReminderScheduler.rescheduleAll(appContext)
        }
    }

    fun addHoliday(date: LocalDate, name: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        val uid = currentUserId
        val dateIso = date.format(DateTimeFormatter.ISO_LOCAL_DATE)
        viewModelScope.launch {
            val entity = HolidayEntity(
                userId = uid,
                dateIso = dateIso,
                name = trimmed
            )
            val id = holidayDao.insertHoliday(entity)
            syncRepository.syncUpsert("holidays", id.toString(), entity.copy(id = id).toFirestoreMap())
            ReminderScheduler.rescheduleAll(appContext)
        }
    }

    fun deleteHoliday(holidayId: Long) {
        val uid = currentUserId
        viewModelScope.launch {
            holidayDao.deleteHolidayById(holidayId, uid)
            syncRepository.syncDelete("holidays", holidayId.toString())
            ReminderScheduler.rescheduleAll(appContext)
        }
    }

    fun markPermissionPromptShown() {
        viewModelScope.launch {
            preferencesRepository.markPermissionPromptShown()
        }
    }

    fun setExamThreeDaysBeforeEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setExamThreeDaysBeforeEnabled(enabled)
            ReminderScheduler.rescheduleAll(appContext)
        }
    }

    fun setExamOneDayBeforeEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setExamOneDayBeforeEnabled(enabled)
            ReminderScheduler.rescheduleAll(appContext)
        }
    }

    fun setExamMorningOfEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setExamMorningOfEnabled(enabled)
            ReminderScheduler.rescheduleAll(appContext)
        }
    }

    companion object {
        fun factory(context: Context): ViewModelProvider.Factory {
            val appContext = context.applicationContext
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    val db = KasamaDatabase.getInstance(appContext)
                    return RemindersViewModel(
                        appContext = appContext,
                        preferencesRepository = ReminderPreferencesRepository(appContext),
                        holidayDao = db.holidayDao(),
                        syncRepository = SyncRepository.getInstance(appContext)
                    ) as T
                }
            }
        }
    }
}
