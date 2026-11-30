package com.example.ui.screens

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.ExamEntity
import com.example.data.local.ExamStatus
import com.example.data.local.ExamType
import com.example.data.local.ExamCoverageCodec
import com.example.data.local.ExamWithSubject
import com.example.data.local.KasamaDatabase
import com.example.data.local.NoteWithSubject
import com.example.data.local.SubjectEntity
import com.example.data.local.Task
import com.example.data.local.TaskChecklistCodec
import com.example.data.local.TaskChecklistItem
import com.example.data.local.TaskFocusSummary
import com.example.data.local.TaskReminderTiming
import com.example.data.local.TaskStatus
import com.example.data.local.TaskType
import com.example.data.local.TaskWithSubject
import com.example.data.repository.ExamRepository
import com.example.data.repository.NoteRepository
import com.example.data.repository.ScheduleRepository
import com.example.data.repository.StudyTimerRepository
import com.example.data.repository.TaskRepository
import com.example.notifications.ReminderScheduler
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.ZoneId
import java.time.ZonedDateTime

enum class TasksTabSegment(val label: String) {
    TO_DO("To do"),
    DOING("Doing"),
    DONE("Done"),
    EXAMS("Exams")
}

data class TaskDisplayItem(
    val item: TaskWithSubject,
    val dueLabel: String,
    val isOverdue: Boolean,
    val group: TaskDateGroup
)

data class TaskSection(
    val group: TaskDateGroup,
    val items: List<TaskDisplayItem>
)

data class ExamDisplayItem(
    val item: ExamWithSubject,
    val daysUntil: Long,
    val countdownLabel: String,
    val countdownTimeLabel: String?,
    val ringProgress: Float,
    val isWarmTinted: Boolean,
    val dateTimeLine: String,
    val weightLabel: String?,
    val isPast: Boolean,
    val percentageChip: String?,
    val scoreDetail: String?,
    val linkedNotesCount: Int = 0
)

data class TasksUiState(
    val isLoading: Boolean = true,
    val selectedSegment: TasksTabSegment = TasksTabSegment.TO_DO,
    val selectedQuickFilter: TaskQuickFilter = TaskQuickFilter.ALL,
    val selectedSubjectId: Long? = null,
    val subjects: List<SubjectEntity> = emptyList(),
    val sections: List<TaskSection> = emptyList(),
    val upcomingExams: List<ExamDisplayItem> = emptyList(),
    val pastExams: List<ExamDisplayItem> = emptyList(),
    val availableNotes: List<NoteWithSubject> = emptyList(),
    val focusSummaries: Map<Long, TaskFocusSummary> = emptyMap(),
    val todoCount: Int = 0,
    val doingCount: Int = 0,
    val doneCount: Int = 0,
    val examsCount: Int = 0,
    val overdueAndTodayCount: Int = 0,
    val completingTaskIds: Set<Long> = emptySet(),
    val exitingTaskIds: Set<Long> = emptySet()
)

class TasksViewModel(
    private val taskRepository: TaskRepository,
    private val examRepository: ExamRepository,
    private val noteRepository: NoteRepository,
    scheduleRepository: ScheduleRepository,
    studyTimerRepository: StudyTimerRepository
) : ViewModel() {

    private val minuteTicker: Flow<ZonedDateTime> = flow {
        while (true) {
            val now = ZonedDateTime.now(ZoneId.systemDefault())
            emit(now)
            val millisIntoMinute = now.second * 1_000L + now.nano / 1_000_000L
            val delayMillis = (60_000L - millisIntoMinute).coerceIn(500L, 60_000L)
            delay(delayMillis)
        }
    }

    private val _selectedSegment = MutableStateFlow(TasksTabSegment.TO_DO)
    val selectedSegment: StateFlow<TasksTabSegment> = _selectedSegment.asStateFlow()

    private val _selectedQuickFilter = MutableStateFlow(TaskQuickFilter.ALL)
    val selectedQuickFilter: StateFlow<TaskQuickFilter> = _selectedQuickFilter.asStateFlow()

    private val _selectedSubjectId = MutableStateFlow<Long?>(null)
    val selectedSubjectId: StateFlow<Long?> = _selectedSubjectId.asStateFlow()

    private val _completingTaskIds = MutableStateFlow<Set<Long>>(emptySet())
    private val _exitingTaskIds = MutableStateFlow<Set<Long>>(emptySet())

    private val _undoDeletedTask = MutableStateFlow<Task?>(null)
    val undoDeletedTask: StateFlow<Task?> = _undoDeletedTask.asStateFlow()

    private val _undoDeletedExam = MutableStateFlow<ExamEntity?>(null)
    val undoDeletedExam: StateFlow<ExamEntity?> = _undoDeletedExam.asStateFlow()

    private data class TaskFilterBundle(
        val segment: TasksTabSegment,
        val quickFilter: TaskQuickFilter,
        val subjectId: Long?,
        val completingIds: Set<Long>,
        val exitingIds: Set<Long>
    )

    private val filterBundle = combine(
        _selectedSegment,
        _selectedQuickFilter,
        _selectedSubjectId,
        _completingTaskIds,
        _exitingTaskIds
    ) { segment, quickFilter, subjectId, completingIds, exitingIds ->
        TaskFilterBundle(
            segment = segment,
            quickFilter = quickFilter,
            subjectId = subjectId,
            completingIds = completingIds,
            exitingIds = exitingIds
        )
    }

    private val notesBundle = combine(
        noteRepository.allNotesWithSubject,
        noteRepository.examNoteCounts
    ) { notes, counts ->
        notes to counts
    }

    private val dataSources = combine(
        taskRepository.allTasksWithSubject,
        examRepository.allExamsWithSubject,
        scheduleRepository.allSubjects,
        studyTimerRepository.taskFocusSummaries,
        notesBundle
    ) { tasks, exams, subjects, summaries, notesPair ->
        DataSourceBundle(
            tasks = tasks,
            exams = exams,
            subjects = subjects,
            summaries = summaries,
            availableNotes = notesPair.first,
            examNoteCounts = notesPair.second
        )
    }

    private data class DataSourceBundle(
        val tasks: List<TaskWithSubject>,
        val exams: List<ExamWithSubject>,
        val subjects: List<SubjectEntity>,
        val summaries: Map<Long, TaskFocusSummary>,
        val availableNotes: List<NoteWithSubject>,
        val examNoteCounts: Map<Long, Int>
    )

    val uiState: StateFlow<TasksUiState> = combine(
        dataSources,
        minuteTicker,
        filterBundle
    ) { data, now, filters ->
        val activeTaskStatus = when (filters.segment) {
            TasksTabSegment.TO_DO -> TaskStatus.TO_DO
            TasksTabSegment.DOING -> TaskStatus.DOING
            TasksTabSegment.DONE -> TaskStatus.DONE
            TasksTabSegment.EXAMS -> null
        }

        val sections = if (activeTaskStatus != null) {
            val filteredTasks = data.tasks.filter { entry ->
                val task = entry.task
                val matchesStatus = task.taskStatus == activeTaskStatus
                val matchesQuick = matchesTaskQuickFilter(task, filters.quickFilter, now)
                val matchesSubject = filters.subjectId == null || task.subjectId == filters.subjectId
                matchesStatus && matchesQuick && matchesSubject
            }

            val sortedTasks = if (activeTaskStatus == TaskStatus.DONE) {
                filteredTasks.sortedByDescending { it.task.completedAt ?: it.task.createdAt }
            } else {
                sortTasksNearestFirst(filteredTasks, now)
            }

            val groupedMap = linkedMapOf<TaskDateGroup, MutableList<TaskDisplayItem>>()
            TaskDateGroup.entries.forEach { groupedMap[it] = mutableListOf() }

            sortedTasks.forEach { entry ->
                val group = classifyTaskDateGroup(entry.task, now)
                val overdue = isTaskOverdue(entry.task, now)
                val dueLabel = formatTaskDueLabel(entry.task, now)
                groupedMap[group]?.add(
                    TaskDisplayItem(
                        item = entry,
                        dueLabel = dueLabel,
                        isOverdue = overdue,
                        group = group
                    )
                )
            }

            TaskDateGroup.entries.mapNotNull { group ->
                val items = groupedMap[group].orEmpty()
                if (items.isEmpty()) null else TaskSection(group = group, items = items)
            }
        } else {
            emptyList()
        }

        val filteredExams = data.exams.filter { entry ->
            filters.subjectId == null || entry.exam.subjectId == filters.subjectId
        }
        val mappedExams = filteredExams.map { entry ->
            val exam = entry.exam
            val days = daysUntilExam(exam, now)
            val past = isExamPastSection(exam, now)
            ExamDisplayItem(
                item = entry,
                daysUntil = days,
                countdownLabel = formatExamCountdownLabel(exam, now),
                countdownTimeLabel = exam.timeMinutes?.let { formatTimeMinutes(it) },
                ringProgress = examCountdownRingProgress(days),
                isWarmTinted = !past && isExamWarmTinted(days),
                dateTimeLine = formatExamDateTimeLine(exam),
                weightLabel = formatExamWeightLabel(exam.weightPercent),
                isPast = past,
                percentageChip = formatExamPercentageChip(exam.score, exam.total),
                scoreDetail = formatExamScoreDetail(exam.score, exam.total),
                linkedNotesCount = data.examNoteCounts[exam.id] ?: 0
            )
        }

        val upcomingExams = mappedExams
            .filter { !it.isPast }
            .sortedWith(
                compareBy<ExamDisplayItem>(
                    { it.item.exam.dateIso },
                    { it.item.exam.timeMinutes ?: Int.MAX_VALUE },
                    { it.item.exam.id }
                )
            )

        val pastExams = mappedExams
            .filter { it.isPast }
            .sortedWith(
                compareByDescending<ExamDisplayItem> { it.item.exam.dateIso }
                    .thenByDescending { it.item.exam.timeMinutes ?: -1 }
            )

        val rawTasks = data.tasks.map { it.task }
        TasksUiState(
            isLoading = false,
            selectedSegment = filters.segment,
            selectedQuickFilter = filters.quickFilter,
            selectedSubjectId = filters.subjectId,
            subjects = data.subjects,
            sections = sections,
            upcomingExams = upcomingExams,
            pastExams = pastExams,
            availableNotes = data.availableNotes,
            focusSummaries = data.summaries,
            todoCount = rawTasks.count { it.taskStatus == TaskStatus.TO_DO },
            doingCount = rawTasks.count { it.taskStatus == TaskStatus.DOING },
            doneCount = rawTasks.count { it.taskStatus == TaskStatus.DONE },
            examsCount = upcomingExams.size,
            overdueAndTodayCount = countOverdueAndDueToday(rawTasks, now),
            completingTaskIds = filters.completingIds,
            exitingTaskIds = filters.exitingIds
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TasksUiState(isLoading = true)
    )

    fun selectSegment(segment: TasksTabSegment) {
        _selectedSegment.value = segment
    }

    fun selectQuickFilter(filter: TaskQuickFilter) {
        _selectedQuickFilter.value = filter
    }

    fun selectSubjectFilter(subjectId: Long?) {
        _selectedSubjectId.value = if (_selectedSubjectId.value == subjectId) null else subjectId
    }

    fun clearAllFilters() {
        _selectedQuickFilter.value = TaskQuickFilter.ALL
        _selectedSubjectId.value = null
    }

    fun saveTask(
        editingTask: Task?,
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
        val resolvedStatus = if (editingTask == null && _selectedSegment.value == TasksTabSegment.DOING) {
            TaskStatus.DOING
        } else {
            status
        }
        val isDone = resolvedStatus == TaskStatus.DONE
        val resolvedDeadline = Task.computeDeadlineMillis(dueDateIso, dueTimeMinutes)
        val encodedChecklist = TaskChecklistCodec.encode(checklist)
        val resolvedReminder = if (dueDateIso == null) TaskReminderTiming.NONE else reminderTiming

        viewModelScope.launch {
            if (editingTask == null) {
                taskRepository.insertTask(
                    Task(
                        title = cleanTitle,
                        subjectId = subjectId,
                        type = type.storageKey,
                        dueDateIso = dueDateIso,
                        dueTimeMinutes = dueTimeMinutes,
                        deadline = resolvedDeadline,
                        priority = priority,
                        status = resolvedStatus.storageKey,
                        isCompleted = isDone,
                        description = details.trim(),
                        checklistJson = encodedChecklist,
                        reminderTiming = resolvedReminder.storageKey,
                        completedAt = if (isDone) System.currentTimeMillis() else null
                    )
                )
            } else {
                taskRepository.updateTask(
                    editingTask.copy(
                        title = cleanTitle,
                        subjectId = subjectId,
                        type = type.storageKey,
                        dueDateIso = dueDateIso,
                        dueTimeMinutes = dueTimeMinutes,
                        deadline = resolvedDeadline,
                        priority = priority,
                        status = resolvedStatus.storageKey,
                        isCompleted = isDone,
                        description = details.trim(),
                        checklistJson = encodedChecklist,
                        reminderTiming = resolvedReminder.storageKey,
                        completedAt = if (isDone) {
                            editingTask.completedAt ?: System.currentTimeMillis()
                        } else {
                            null
                        }
                    )
                )
            }
        }
    }

    fun onTaskCheckClicked(task: Task) {
        if (task.taskStatus == TaskStatus.DONE || task.isCompleted) {
            viewModelScope.launch {
                taskRepository.setStatus(task.id, TaskStatus.TO_DO)
            }
            return
        }
        if (task.id in _completingTaskIds.value || task.id in _exitingTaskIds.value) return

        viewModelScope.launch {
            _completingTaskIds.update { it + task.id }
            delay(260L)
            _exitingTaskIds.update { it + task.id }
            delay(240L)
            taskRepository.setStatus(task.id, TaskStatus.DONE)
            _completingTaskIds.update { it - task.id }
            _exitingTaskIds.update { it - task.id }
        }
    }

    fun completeTaskImmediate(task: Task) {
        viewModelScope.launch {
            taskRepository.setStatus(task.id, TaskStatus.DONE)
        }
    }

    fun deleteTask(task: Task) {
        viewModelScope.launch {
            _undoDeletedExam.value = null
            _undoDeletedTask.value = task
            taskRepository.deleteTask(task.id)
        }
    }

    fun undoDeleteTask() {
        val task = _undoDeletedTask.value ?: return
        _undoDeletedTask.value = null
        viewModelScope.launch {
            taskRepository.insertTask(task)
        }
    }

    fun dismissUndoSnackbar() {
        _undoDeletedTask.value = null
    }

    fun clearCompletedTasks() {
        viewModelScope.launch {
            taskRepository.deleteCompletedTasks()
        }
    }

    suspend fun getLinkedNoteIdsForExam(examId: Long): List<Long> =
        noteRepository.getLinkedNoteIdsForExamSync(examId)

    suspend fun getLinkedNotesForExam(examId: Long): List<NoteWithSubject> =
        noteRepository.getLinkedNotesForExamSync(examId)

    fun saveExam(
        editingExam: ExamEntity?,
        title: String,
        subjectId: Long?,
        dateIso: String,
        timeMinutes: Int?,
        room: String,
        type: ExamType,
        coverage: List<String>,
        weightPercent: Double?,
        status: ExamStatus,
        score: Double?,
        total: Double?,
        linkedNoteIds: List<Long> = emptyList()
    ) {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return
        val encodedCoverage = ExamCoverageCodec.encode(coverage)
        val resolvedStatus = if (score != null && total != null && total > 0.0) {
            ExamStatus.DONE
        } else {
            status
        }
        viewModelScope.launch {
            val savedExamId = if (editingExam == null) {
                examRepository.insertExam(
                    ExamEntity(
                        title = cleanTitle,
                        subjectId = subjectId,
                        dateIso = dateIso,
                        timeMinutes = timeMinutes,
                        room = room.trim(),
                        type = type.storageKey,
                        coverageJson = encodedCoverage,
                        weightPercent = weightPercent,
                        status = resolvedStatus.storageKey,
                        score = score,
                        total = total
                    )
                )
            } else {
                examRepository.updateExam(
                    editingExam.copy(
                        title = cleanTitle,
                        subjectId = subjectId,
                        dateIso = dateIso,
                        timeMinutes = timeMinutes,
                        room = room.trim(),
                        type = type.storageKey,
                        coverageJson = encodedCoverage,
                        weightPercent = weightPercent,
                        status = resolvedStatus.storageKey,
                        score = score,
                        total = total
                    )
                )
                editingExam.id
            }
            noteRepository.replaceLinksForExam(savedExamId, linkedNoteIds)
        }
    }

    fun saveExamResult(examId: Long, score: Double, total: Double) {
        if (total <= 0.0) return
        viewModelScope.launch {
            examRepository.saveExamResult(examId = examId, score = score, total = total)
        }
    }

    fun deleteExam(exam: ExamEntity) {
        viewModelScope.launch {
            _undoDeletedTask.value = null
            _undoDeletedExam.value = exam
            examRepository.deleteExam(exam.id)
        }
    }

    fun undoDeleteExam() {
        val exam = _undoDeletedExam.value ?: return
        _undoDeletedExam.value = null
        viewModelScope.launch {
            examRepository.insertExam(exam)
        }
    }

    fun dismissUndoExamSnackbar() {
        _undoDeletedExam.value = null
    }

    companion object {
        fun factory(context: Context): ViewModelProvider.Factory {
            val appContext = context.applicationContext
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    val db = KasamaDatabase.getInstance(appContext)
                    val syncRepo = com.example.data.repository.SyncRepository.getInstance(appContext)
                    return TasksViewModel(
                        taskRepository = TaskRepository(
                            taskDao = db.taskDao(),
                            syncRepository = syncRepo,
                            onTasksMutated = { ReminderScheduler.rescheduleAllAsync(appContext) }
                        ),
                        examRepository = ExamRepository(
                            examDao = db.examDao(),
                            syncRepository = syncRepo,
                            onExamsMutated = { ReminderScheduler.rescheduleAllAsync(appContext) }
                        ),
                        noteRepository = NoteRepository(
                            noteDao = db.noteDao(),
                            syncRepository = syncRepo
                        ),
                        scheduleRepository = ScheduleRepository(
                            subjectDao = db.subjectDao(),
                            classSessionDao = db.classSessionDao(),
                            syncRepository = syncRepo
                        ),
                        studyTimerRepository = StudyTimerRepository(
                            studySessionDao = db.studySessionDao(),
                            syncRepository = syncRepo
                        )
                    ) as T
                }
            }
        }
    }
}
