package com.example.ui.screens

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.KasamaDatabase
import com.example.data.local.PomodoroPhase
import com.example.data.local.PomodoroPreferences
import com.example.data.local.PomodoroPreferencesRepository
import com.example.data.local.StudySessionEntity
import com.example.data.local.SubjectEntity
import com.example.data.local.Task
import com.example.data.local.TaskChecklistCodec
import com.example.data.local.TaskChecklistItem
import com.example.data.local.TaskFocusSummary
import com.example.data.local.TaskReminderTiming
import com.example.data.local.TaskStatus
import com.example.data.local.TaskType
import com.example.data.repository.ScheduleRepository
import com.example.data.repository.StudyTimerRepository
import com.example.data.repository.TaskRepository
import com.example.notifications.NotificationChannels
import com.example.notifications.ReminderScheduler
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

private data class InternalTimerState(
    val phase: PomodoroPhase = PomodoroPhase.FOCUS,
    val isRunning: Boolean = false,
    val hasStarted: Boolean = false,
    val remainingMillis: Long = 25 * 60_000L,
    val totalDurationMillis: Long = 25 * 60_000L,
    val targetEndMillis: Long = 0L,
    val completedRoundsInCycle: Int = 0,
    val selectedTaskId: Long? = null,
    val completionBanner: String? = null
)

data class StudyTimerUiState(
    val phase: PomodoroPhase = PomodoroPhase.FOCUS,
    val isRunning: Boolean = false,
    val hasStarted: Boolean = false,
    val remainingMillis: Long = 25 * 60_000L,
    val totalDurationMillis: Long = 25 * 60_000L,
    val progress: Float = 0f,
    val completedRoundsInCycle: Int = 0,
    val preferences: PomodoroPreferences = PomodoroPreferences(),
    val selectedTask: Task? = null,
    val activeTasks: List<Task> = emptyList(),
    val subjects: List<SubjectEntity> = emptyList(),
    val taskFocusSummaries: Map<Long, TaskFocusSummary> = emptyMap(),
    val todaySessions: List<StudySessionEntity> = emptyList(),
    val todayFocusMinutes: Int = 0,
    val todayCompletedRounds: Int = 0,
    val completionBanner: String? = null
)

class StudyTimerViewModel(
    private val taskRepository: TaskRepository,
    private val studyTimerRepository: StudyTimerRepository,
    private val preferencesRepository: PomodoroPreferencesRepository,
    subjectsFlow: Flow<List<SubjectEntity>> = flowOf(emptyList()),
    private val onTimerCompletedNotify: (phase: PomodoroPhase, taskTitle: String?) -> Unit = { _, _ -> },
    private val clockMillis: () -> Long = System::currentTimeMillis
) : ViewModel() {

    private val timerState = MutableStateFlow(InternalTimerState())
    private var latestPreferences = PomodoroPreferences()
    private var tickerJob: Job? = null

    init {
        viewModelScope.launch {
            preferencesRepository.preferences.collect { prefs ->
                latestPreferences = prefs
                timerState.update { current ->
                    if (!current.isRunning && !current.hasStarted) {
                        val durationMillis = durationMinutesForPhase(current.phase, prefs) * 60_000L
                        current.copy(
                            remainingMillis = durationMillis,
                            totalDurationMillis = durationMillis
                        )
                    } else {
                        current
                    }
                }
            }
        }
    }

    private data class StudyDataBundle(
        val prefs: PomodoroPreferences,
        val tasks: List<Task>,
        val subjects: List<SubjectEntity>,
        val summaries: Map<Long, TaskFocusSummary>,
        val todaySessions: List<StudySessionEntity>
    )

    private val dataFlow = combine(
        preferencesRepository.preferences,
        taskRepository.allTasks,
        subjectsFlow,
        studyTimerRepository.taskFocusSummaries,
        studyTimerRepository.observeTodaySessions()
    ) { prefs, tasks, subjects, summaries, todaySessions ->
        StudyDataBundle(
            prefs = prefs,
            tasks = tasks,
            subjects = subjects,
            summaries = summaries,
            todaySessions = todaySessions
        )
    }

    val uiState: StateFlow<StudyTimerUiState> = combine(
        timerState,
        dataFlow
    ) { timer, data ->
        val selectedTask = timer.selectedTaskId?.let { id ->
            data.tasks.firstOrNull { it.id == id }
        }
        val activeTasks = data.tasks.filter { !it.isCompleted }
        val total = timer.totalDurationMillis.coerceAtLeast(1L)
        val elapsed = (total - timer.remainingMillis).coerceIn(0L, total)
        val focusSessionsToday = data.todaySessions.filter {
            it.phase == PomodoroPhase.FOCUS.storageKey
        }
        StudyTimerUiState(
            phase = timer.phase,
            isRunning = timer.isRunning,
            hasStarted = timer.hasStarted,
            remainingMillis = timer.remainingMillis,
            totalDurationMillis = timer.totalDurationMillis,
            progress = elapsed.toFloat() / total.toFloat(),
            completedRoundsInCycle = timer.completedRoundsInCycle,
            preferences = data.prefs,
            selectedTask = selectedTask,
            activeTasks = activeTasks,
            subjects = data.subjects,
            taskFocusSummaries = data.summaries,
            todaySessions = data.todaySessions,
            todayFocusMinutes = focusSessionsToday.sumOf { it.durationMinutes },
            todayCompletedRounds = focusSessionsToday.size,
            completionBanner = timer.completionBanner
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = StudyTimerUiState()
    )

    fun startOrPause() {
        val current = timerState.value
        if (current.isRunning) {
            pauseTimer()
        } else {
            startTimer()
        }
    }

    fun startTimer() {
        val current = timerState.value
        if (current.isRunning) return
        val remaining = current.remainingMillis.coerceAtLeast(1_000L)
        val now = clockMillis()
        timerState.update {
            it.copy(
                isRunning = true,
                hasStarted = true,
                remainingMillis = remaining,
                targetEndMillis = now + remaining,
                completionBanner = null
            )
        }
        launchTicker()
    }

    fun pauseTimer() {
        tickerJob?.cancel()
        tickerJob = null
        val now = clockMillis()
        timerState.update { current ->
            if (!current.isRunning) return@update current
            val remaining = (current.targetEndMillis - now).coerceAtLeast(0L)
            current.copy(
                isRunning = false,
                remainingMillis = remaining,
                targetEndMillis = 0L
            )
        }
    }

    fun resetTimer() {
        tickerJob?.cancel()
        tickerJob = null
        val phase = timerState.value.phase
        val durationMillis = durationMinutesForPhase(phase, latestPreferences) * 60_000L
        timerState.update {
            it.copy(
                isRunning = false,
                hasStarted = false,
                remainingMillis = durationMillis,
                totalDurationMillis = durationMillis,
                targetEndMillis = 0L
            )
        }
    }

    fun selectPhase(phase: PomodoroPhase) {
        tickerJob?.cancel()
        tickerJob = null
        val durationMillis = durationMinutesForPhase(phase, latestPreferences) * 60_000L
        timerState.update {
            it.copy(
                phase = phase,
                isRunning = false,
                hasStarted = false,
                remainingMillis = durationMillis,
                totalDurationMillis = durationMillis,
                targetEndMillis = 0L,
                completionBanner = null
            )
        }
    }

    fun skipPhase() {
        tickerJob?.cancel()
        tickerJob = null
        val current = timerState.value
        val nextPhase = when (current.phase) {
            PomodoroPhase.FOCUS -> {
                if (current.completedRoundsInCycle + 1 >= latestPreferences.roundsBeforeLongBreak) {
                    PomodoroPhase.LONG_BREAK
                } else {
                    PomodoroPhase.SHORT_BREAK
                }
            }
            PomodoroPhase.SHORT_BREAK, PomodoroPhase.LONG_BREAK -> PomodoroPhase.FOCUS
        }
        val nextDurationMillis = durationMinutesForPhase(nextPhase, latestPreferences) * 60_000L
        timerState.update {
            it.copy(
                phase = nextPhase,
                isRunning = false,
                hasStarted = false,
                remainingMillis = nextDurationMillis,
                totalDurationMillis = nextDurationMillis,
                targetEndMillis = 0L
            )
        }
    }

    fun selectFocusPreset(minutes: Int) {
        viewModelScope.launch {
            preferencesRepository.setFocusMinutes(minutes)
        }
        val current = timerState.value
        if (current.phase == PomodoroPhase.FOCUS && !current.isRunning && !current.hasStarted) {
            val durationMillis = minutes.coerceIn(5, 90) * 60_000L
            timerState.update {
                it.copy(
                    remainingMillis = durationMillis,
                    totalDurationMillis = durationMillis
                )
            }
        }
    }

    fun updateSettings(
        focusMinutes: Int,
        shortBreakMinutes: Int,
        longBreakMinutes: Int,
        roundsBeforeLongBreak: Int,
        autoStartBreak: Boolean,
        autoStartNextFocus: Boolean,
        notifyOnComplete: Boolean
    ) {
        viewModelScope.launch {
            preferencesRepository.setFocusMinutes(focusMinutes)
            preferencesRepository.setShortBreakMinutes(shortBreakMinutes)
            preferencesRepository.setLongBreakMinutes(longBreakMinutes)
            preferencesRepository.setRoundsBeforeLongBreak(roundsBeforeLongBreak)
            preferencesRepository.setAutoStartBreak(autoStartBreak)
            preferencesRepository.setAutoStartNextFocus(autoStartNextFocus)
            preferencesRepository.setNotifyOnComplete(notifyOnComplete)
        }
    }

    fun selectTask(taskId: Long?) {
        timerState.update { it.copy(selectedTaskId = taskId) }
    }

    fun focusOnTask(taskId: Long) {
        val current = timerState.value
        if (current.phase != PomodoroPhase.FOCUS && !current.isRunning) {
            val focusDurationMillis = latestPreferences.focusMinutes * 60_000L
            timerState.update {
                it.copy(
                    phase = PomodoroPhase.FOCUS,
                    hasStarted = false,
                    remainingMillis = focusDurationMillis,
                    totalDurationMillis = focusDurationMillis,
                    selectedTaskId = taskId,
                    completionBanner = null
                )
            }
        } else {
            timerState.update {
                it.copy(selectedTaskId = taskId)
            }
        }
    }

    fun createAndSelectTask(
        title: String,
        subjectId: Long?,
        type: TaskType,
        dueDateIso: String?,
        dueTimeMinutes: Int?,
        priority: Int,
        status: TaskStatus,
        details: String,
        checklist: List<TaskChecklistItem>,
        reminderTiming: TaskReminderTiming
    ) {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return
        val isDone = status == TaskStatus.DONE
        val resolvedDeadline = Task.computeDeadlineMillis(dueDateIso, dueTimeMinutes)
        val resolvedReminder = if (dueDateIso == null) TaskReminderTiming.NONE else reminderTiming
        viewModelScope.launch {
            val id = taskRepository.insertTask(
                Task(
                    title = cleanTitle,
                    subjectId = subjectId,
                    type = type.storageKey,
                    dueDateIso = dueDateIso,
                    dueTimeMinutes = dueTimeMinutes,
                    deadline = resolvedDeadline,
                    priority = priority,
                    status = status.storageKey,
                    isCompleted = isDone,
                    description = details.trim(),
                    checklistJson = TaskChecklistCodec.encode(checklist),
                    reminderTiming = resolvedReminder.storageKey,
                    completedAt = if (isDone) System.currentTimeMillis() else null
                )
            )
            timerState.update { it.copy(selectedTaskId = id) }
        }
    }

    fun markSelectedTaskCompleted() {
        val task = uiState.value.selectedTask ?: return
        viewModelScope.launch {
            taskRepository.setCompleted(task.id, true)
        }
    }

    fun dismissCompletionBanner() {
        timerState.update { it.copy(completionBanner = null) }
    }

    internal fun tickNow() {
        val current = timerState.value
        if (!current.isRunning) return
        val remaining = (current.targetEndMillis - clockMillis()).coerceAtLeast(0L)
        if (remaining > 0L) {
            timerState.update { it.copy(remainingMillis = remaining) }
        } else {
            onPhaseFinished()
        }
    }

    private fun launchTicker() {
        tickerJob?.cancel()
        tickerJob = viewModelScope.launch {
            while (isActive && timerState.value.isRunning) {
                delay(250L)
                tickNow()
            }
        }
    }

    private fun onPhaseFinished() {
        tickerJob?.cancel()
        tickerJob = null

        val current = timerState.value
        val prefs = latestPreferences
        val completedPhase = current.phase
        val completedMinutes = (current.totalDurationMillis / 60_000L).toInt().coerceAtLeast(1)
        val selectedTask = uiState.value.selectedTask

        viewModelScope.launch {
            studyTimerRepository.recordCompletedSession(
                taskId = if (completedPhase == PomodoroPhase.FOCUS) selectedTask?.id else null,
                taskTitleSnapshot = if (completedPhase == PomodoroPhase.FOCUS) selectedTask?.title.orEmpty() else "",
                phase = completedPhase,
                durationMinutes = completedMinutes,
                completedAtMillis = clockMillis()
            )
        }

        if (prefs.notifyOnComplete) {
            onTimerCompletedNotify(completedPhase, selectedTask?.title)
        }

        val nextRounds = when (completedPhase) {
            PomodoroPhase.FOCUS -> current.completedRoundsInCycle + 1
            PomodoroPhase.SHORT_BREAK -> current.completedRoundsInCycle
            PomodoroPhase.LONG_BREAK -> 0
        }
        val nextPhase = when (completedPhase) {
            PomodoroPhase.FOCUS -> {
                if (nextRounds >= prefs.roundsBeforeLongBreak) {
                    PomodoroPhase.LONG_BREAK
                } else {
                    PomodoroPhase.SHORT_BREAK
                }
            }
            PomodoroPhase.SHORT_BREAK, PomodoroPhase.LONG_BREAK -> PomodoroPhase.FOCUS
        }
        val shouldAutoStart = when (completedPhase) {
            PomodoroPhase.FOCUS -> prefs.autoStartBreak
            PomodoroPhase.SHORT_BREAK, PomodoroPhase.LONG_BREAK -> prefs.autoStartNextFocus
        }
        val nextDurationMillis = durationMinutesForPhase(nextPhase, prefs) * 60_000L
        val banner = when (completedPhase) {
            PomodoroPhase.FOCUS -> {
                if (selectedTask != null) {
                    "Completed $completedMinutes min focus on ${selectedTask.title}"
                } else {
                    "Completed $completedMinutes min focus session"
                }
            }
            PomodoroPhase.SHORT_BREAK, PomodoroPhase.LONG_BREAK -> "Break finished — ready to focus"
        }

        val now = clockMillis()
        timerState.update {
            it.copy(
                phase = nextPhase,
                isRunning = shouldAutoStart,
                hasStarted = shouldAutoStart,
                remainingMillis = nextDurationMillis,
                totalDurationMillis = nextDurationMillis,
                targetEndMillis = if (shouldAutoStart) now + nextDurationMillis else 0L,
                completedRoundsInCycle = if (completedPhase == PomodoroPhase.LONG_BREAK) 0 else nextRounds,
                completionBanner = banner
            )
        }

        if (shouldAutoStart) {
            launchTicker()
        }
    }

    private fun durationMinutesForPhase(
        phase: PomodoroPhase,
        prefs: PomodoroPreferences
    ): Int = when (phase) {
        PomodoroPhase.FOCUS -> prefs.focusMinutes
        PomodoroPhase.SHORT_BREAK -> prefs.shortBreakMinutes
        PomodoroPhase.LONG_BREAK -> prefs.longBreakMinutes
    }

    override fun onCleared() {
        tickerJob?.cancel()
        super.onCleared()
    }

    companion object {
        fun factory(context: Context): ViewModelProvider.Factory {
            val appContext = context.applicationContext
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    val db = KasamaDatabase.getInstance(appContext)
                    val syncRepo = com.example.data.repository.SyncRepository.getInstance(appContext)
                    return StudyTimerViewModel(
                        taskRepository = TaskRepository(
                            taskDao = db.taskDao(),
                            syncRepository = syncRepo,
                            onTasksMutated = { ReminderScheduler.rescheduleAllAsync(appContext) }
                        ),
                        studyTimerRepository = StudyTimerRepository(
                            studySessionDao = db.studySessionDao(),
                            syncRepository = syncRepo
                        ),
                        preferencesRepository = PomodoroPreferencesRepository(appContext),
                        subjectsFlow = ScheduleRepository(
                            subjectDao = db.subjectDao(),
                            classSessionDao = db.classSessionDao(),
                            syncRepository = syncRepo
                        ).allSubjects,
                        onTimerCompletedNotify = { phase, taskTitle ->
                            val title = when (phase) {
                                PomodoroPhase.FOCUS -> "Focus session complete"
                                PomodoroPhase.SHORT_BREAK -> "Short break over"
                                PomodoroPhase.LONG_BREAK -> "Long break over"
                            }
                            val body = when (phase) {
                                PomodoroPhase.FOCUS -> if (!taskTitle.isNullOrBlank()) {
                                    "Great work on $taskTitle. Time for a break."
                                } else {
                                    "Great work! Time for a break."
                                }
                                PomodoroPhase.SHORT_BREAK, PomodoroPhase.LONG_BREAK ->
                                    "Ready to jump back into your next study round."
                            }
                            NotificationChannels.showStudyTimerNotification(
                                context = appContext,
                                title = title,
                                body = body
                            )
                        }
                    ) as T
                }
            }
        }
    }
}
