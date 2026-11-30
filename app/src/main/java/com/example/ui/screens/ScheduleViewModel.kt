package com.example.ui.screens

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.ClassSessionEntity
import com.example.data.local.ClassSessionWithSubject
import com.example.data.local.KasamaDatabase
import com.example.data.local.ProfilePreferencesRepository
import com.example.data.local.StudentProfile
import com.example.data.local.SubjectEntity
import com.example.data.local.SubjectWithCount
import com.example.data.repository.ScheduleRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ClassOverlapWarning(
    val weekday: Int,
    val conflictingClassName: String,
    val startMinutes: Int,
    val endMinutes: Int
)

class ScheduleViewModel(
    private val repository: ScheduleRepository,
    profileRepository: ProfilePreferencesRepository
) : ViewModel() {

    val todayWeekday: Int = todayWeekdayNumber()

    private val _selectedWeekday = MutableStateFlow(todayWeekday)
    val selectedWeekday: StateFlow<Int> = _selectedWeekday.asStateFlow()

    val allSessions: StateFlow<List<ClassSessionWithSubject>> = repository.allSessions
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val selectedDaySessions: StateFlow<List<ClassSessionWithSubject>> = combine(
        allSessions,
        selectedWeekday
    ) { sessions, weekday ->
        sessions.filter { it.session.weekday == weekday }
            .sortedWith(compareBy({ it.session.startMinutes }, { it.session.endMinutes }))
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    val subjects: StateFlow<List<SubjectEntity>> = repository.allSubjects
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val subjectsWithCount: StateFlow<List<SubjectWithCount>> = repository.subjectsWithCount
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val profile: StateFlow<StudentProfile> = profileRepository.profile
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = StudentProfile()
        )

    private val _undoDeletedSession = MutableStateFlow<ClassSessionWithSubject?>(null)
    val undoDeletedSession: StateFlow<ClassSessionWithSubject?> = _undoDeletedSession.asStateFlow()

    fun selectWeekday(weekday: Int) {
        if (weekday in 1..7) {
            _selectedWeekday.value = weekday
        }
    }

    fun findOverlaps(
        weekdays: List<Int>,
        startMinutes: Int,
        endMinutes: Int,
        excludingSessionId: Long?
    ): List<ClassOverlapWarning> {
        if (endMinutes <= startMinutes) return emptyList()
        val sessions = allSessions.value
        val warnings = mutableListOf<ClassOverlapWarning>()
        weekdays.distinct().sorted().forEach { day ->
            sessions.filter {
                it.session.weekday == day &&
                    it.session.id != excludingSessionId &&
                    it.session.startMinutes < endMinutes &&
                    it.session.endMinutes > startMinutes
            }.forEach { conflict ->
                warnings.add(
                    ClassOverlapWarning(
                        weekday = day,
                        conflictingClassName = conflict.subject.name,
                        startMinutes = conflict.session.startMinutes,
                        endMinutes = conflict.session.endMinutes
                    )
                )
            }
        }
        return warnings
    }

    fun saveClass(
        editingSessionId: Long?,
        existingWeekday: Int?,
        existingSubjectId: Long?,
        isNewSubject: Boolean,
        newSubjectName: String,
        subjectColorIndex: Int,
        teacher: String,
        room: String,
        yearLevel: String,
        section: String,
        selectedWeekdays: List<Int>,
        startMinutes: Int,
        endMinutes: Int
    ) {
        viewModelScope.launch {
            val resolvedSubjectId = if (isNewSubject || existingSubjectId == null) {
                repository.createSubject(
                    name = newSubjectName,
                    teacher = teacher,
                    room = room,
                    colorIndex = subjectColorIndex
                )
            } else {
                val existingSubject = subjects.value.firstOrNull { it.id == existingSubjectId }
                if (existingSubject != null && existingSubject.colorIndex != subjectColorIndex) {
                    repository.updateSubject(existingSubject.copy(colorIndex = subjectColorIndex))
                }
                existingSubjectId
            }

            repository.saveClassSession(
                editingSessionId = editingSessionId,
                existingWeekday = existingWeekday,
                subjectId = resolvedSubjectId,
                selectedWeekdays = selectedWeekdays,
                startMinutes = startMinutes,
                endMinutes = endMinutes,
                room = room,
                yearLevel = yearLevel,
                section = section,
                teacher = teacher
            )
        }
    }

    fun duplicateClassToDay(session: ClassSessionEntity, targetWeekday: Int) {
        viewModelScope.launch {
            repository.duplicateSessionToWeekday(session, targetWeekday)
        }
    }

    fun deleteClass(item: ClassSessionWithSubject) {
        viewModelScope.launch {
            _undoDeletedSession.value = item
            repository.deleteSession(item.session.id)
        }
    }

    fun undoDeleteClass() {
        val deleted = _undoDeletedSession.value ?: return
        _undoDeletedSession.value = null
        viewModelScope.launch {
            repository.restoreSession(deleted.session)
        }
    }

    fun dismissUndoSnackbar() {
        _undoDeletedSession.value = null
    }

    fun createSubject(
        name: String,
        teacher: String,
        room: String,
        colorIndex: Int,
        notes: String
    ) {
        viewModelScope.launch {
            repository.createSubject(
                name = name,
                teacher = teacher,
                room = room,
                colorIndex = colorIndex,
                notes = notes
            )
        }
    }

    fun updateSubject(subject: SubjectEntity) {
        viewModelScope.launch {
            repository.updateSubject(subject)
        }
    }

    fun deleteSubject(subjectId: Long) {
        viewModelScope.launch {
            repository.deleteSubject(subjectId)
            if (_undoDeletedSession.value?.session?.subjectId == subjectId) {
                _undoDeletedSession.value = null
            }
        }
    }

    companion object {
        fun factory(context: Context): ViewModelProvider.Factory {
            val appContext = context.applicationContext
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    val db = KasamaDatabase.getInstance(appContext)
                    val syncRepo = com.example.data.repository.SyncRepository.getInstance(appContext)
                    val repo = ScheduleRepository(
                        subjectDao = db.subjectDao(),
                        classSessionDao = db.classSessionDao(),
                        syncRepository = syncRepo,
                        onScheduleMutated = {
                            com.example.notifications.ReminderScheduler.rescheduleAllAsync(appContext)
                        }
                    )
                    val profileRepo = ProfilePreferencesRepository(appContext)
                    return ScheduleViewModel(repo, profileRepo) as T
                }
            }
        }
    }
}
