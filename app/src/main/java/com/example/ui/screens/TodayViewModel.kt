package com.example.ui.screens

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.ClassSessionWithSubject
import com.example.data.local.ExamStatus
import com.example.data.local.ExamWithSubject
import com.example.data.local.KasamaDatabase
import com.example.data.local.ProfilePreferencesRepository
import com.example.data.local.StudentProfile
import com.example.data.local.SubjectEntity
import com.example.data.local.Task
import com.example.data.local.TaskChecklistCodec
import com.example.data.local.TaskChecklistItem
import com.example.data.local.TaskPriority
import com.example.data.local.TaskReminderTiming
import com.example.data.local.TaskStatus
import com.example.data.local.TaskType
import com.example.data.local.TaskWithSubject
import com.example.data.repository.ExamRepository
import com.example.data.repository.ReviewRepository
import com.example.data.repository.ScheduleRepository
import com.example.data.repository.TaskRepository
import com.example.notifications.ReminderScheduler
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

data class TermProgress(
    val label: String,
    val fraction: Float
)

sealed interface HeroClassState {
    data class HappeningNow(
        val item: ClassSessionWithSubject,
        val remainingMinutes: Int,
        val progress: Float
    ) : HeroClassState

    data class UpNext(
        val item: ClassSessionWithSubject,
        val minutesUntilStart: Int
    ) : HeroClassState

    data class DoneForToday(
        val nextSchoolDayLabel: String?
    ) : HeroClassState
}

data class TimelineClassItem(
    val sessionWithSubject: ClassSessionWithSubject,
    val isPast: Boolean,
    val isCurrent: Boolean
)

data class DueTaskPreview(
    val id: Long,
    val title: String,
    val subjectName: String,
    val subjectColorIndex: Int,
    val dueLabel: String,
    val kindLabel: String = "",
    val priority: TaskPriority? = null,
    val checklistDone: Int = 0,
    val checklistTotal: Int = 0,
    val isCompleted: Boolean = false,
    val isOverdue: Boolean = false
)

data class UpcomingExamPreview(
    val id: Long,
    val title: String,
    val subjectName: String,
    val subjectColorIndex: Int,
    val typeLabel: String,
    val dateTimeLine: String,
    val room: String,
    val daysUntil: Long,
    val countdownLabel: String,
    val countdownTimeLabel: String?,
    val ringProgress: Float,
    val isWarmTinted: Boolean,
    val coverage: List<String>
)

data class TodayUiState(
    val isLoading: Boolean = true,
    val greeting: String = "Hi there",
    val fullDateLabel: String = "",
    val termProgress: TermProgress? = null,
    val todayWeekday: Int = todayWeekdayNumber(),
    val heroState: HeroClassState = HeroClassState.DoneForToday(nextSchoolDayLabel = null),
    val upcomingExam: UpcomingExamPreview? = null,
    val todayTimeline: List<TimelineClassItem> = emptyList(),
    val dueSoonTasks: List<DueTaskPreview> = emptyList(),
    val studyStreakDays: Int = 0
)

class TodayViewModel(
    private val scheduleRepository: ScheduleRepository,
    private val taskRepository: TaskRepository,
    private val examRepository: ExamRepository,
    private val reviewRepository: ReviewRepository,
    profileRepository: ProfilePreferencesRepository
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

    val subjects: StateFlow<List<SubjectEntity>> = scheduleRepository.allSubjects
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val allSessions: StateFlow<List<ClassSessionWithSubject>> = scheduleRepository.allSessions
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

    private val examAndReviewDates = combine(
        examRepository.upcomingExamsWithSubject,
        reviewRepository.reviewDates
    ) { exams, dates -> exams to dates }

    val uiState: StateFlow<TodayUiState> = combine(
        scheduleRepository.allSessions,
        profileRepository.profile,
        minuteTicker,
        taskRepository.activeTasksWithSubject,
        examAndReviewDates
    ) { sessions, studentProfile, nowZoned, activeTasks, examAndDates ->
        val (upcomingExams, reviewDates) = examAndDates
        val previews = sortDueSoonTasks(activeTasks, nowZoned)
            .take(3)
            .map { entry -> entry.toDueTaskPreview(nowZoned) }
        val nextExamWithin7Days = findUpcomingExamWithin7Days(upcomingExams, nowZoned)
        val streakDays = StudyMaterialBuilder.computeStudyStreak(
            dateIsos = reviewDates,
            today = nowZoned.toLocalDate()
        )
        buildUiState(
            sessions = sessions,
            profile = studentProfile,
            now = nowZoned,
            tasks = previews,
            upcomingExam = nextExamWithin7Days,
            studyStreakDays = streakDays
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TodayUiState(isLoading = true)
    )

    fun toggleTaskCompleted(taskId: Long, isCompleted: Boolean) {
        viewModelScope.launch {
            taskRepository.setCompleted(taskId, isCompleted)
        }
    }

    fun saveTask(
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
            taskRepository.insertTask(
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
                scheduleRepository.createSubject(
                    name = newSubjectName,
                    teacher = teacher,
                    room = room,
                    colorIndex = subjectColorIndex
                )
            } else {
                val existingSubject = subjects.value.firstOrNull { it.id == existingSubjectId }
                if (existingSubject != null && existingSubject.colorIndex != subjectColorIndex) {
                    scheduleRepository.updateSubject(existingSubject.copy(colorIndex = subjectColorIndex))
                }
                existingSubjectId
            }

            scheduleRepository.saveClassSession(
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

    private fun buildUiState(
        sessions: List<ClassSessionWithSubject>,
        profile: StudentProfile,
        now: ZonedDateTime,
        tasks: List<DueTaskPreview>,
        upcomingExam: UpcomingExamPreview?,
        studyStreakDays: Int
    ): TodayUiState {
        val todayDate = now.toLocalDate()
        val todayWeekday = todayDate.dayOfWeek.value // 1 (Mon) .. 7 (Sun)
        val nowMinutes = now.hour * 60 + now.minute

        val name = profile.studentName.trim()
        val greeting = if (name.isEmpty()) {
            "Hi there"
        } else {
            val timeGreeting = when (now.hour) {
                in 5..11 -> "Good morning"
                in 12..16 -> "Good afternoon"
                else -> "Good evening"
            }
            "$timeGreeting, $name"
        }

        val fullDate = todayDate.format(DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.getDefault()))
        val termProgress = computeTermProgress(profile, todayDate)

        val todaysClasses = sessions
            .filter { it.session.weekday == todayWeekday }
            .sortedWith(compareBy({ it.session.startMinutes }, { it.session.endMinutes }))

        val currentClass = todaysClasses.firstOrNull {
            nowMinutes >= it.session.startMinutes && nowMinutes < it.session.endMinutes
        }

        val nextClassToday = todaysClasses.firstOrNull {
            it.session.startMinutes > nowMinutes
        }

        val heroState = when {
            currentClass != null -> {
                val duration = (currentClass.session.endMinutes - currentClass.session.startMinutes).coerceAtLeast(1)
                val elapsed = (nowMinutes - currentClass.session.startMinutes).coerceIn(0, duration)
                val remaining = (currentClass.session.endMinutes - nowMinutes).coerceAtLeast(1)
                HeroClassState.HappeningNow(
                    item = currentClass,
                    remainingMinutes = remaining,
                    progress = elapsed.toFloat() / duration.toFloat()
                )
            }
            nextClassToday != null -> {
                HeroClassState.UpNext(
                    item = nextClassToday,
                    minutesUntilStart = (nextClassToday.session.startMinutes - nowMinutes).coerceAtLeast(1)
                )
            }
            else -> {
                HeroClassState.DoneForToday(
                    nextSchoolDayLabel = findNextSchoolDaySummary(sessions, todayWeekday)
                )
            }
        }

        val timeline = todaysClasses.map { item ->
            val isCurrent = currentClass?.session?.id == item.session.id
            val isPast = item.session.endMinutes <= nowMinutes
            TimelineClassItem(
                sessionWithSubject = item,
                isPast = isPast,
                isCurrent = isCurrent
            )
        }

        return TodayUiState(
            isLoading = false,
            greeting = greeting,
            fullDateLabel = fullDate,
            termProgress = termProgress,
            todayWeekday = todayWeekday,
            heroState = heroState,
            upcomingExam = upcomingExam,
            todayTimeline = timeline,
            dueSoonTasks = tasks.take(3),
            studyStreakDays = studyStreakDays
        )
    }

    private fun findUpcomingExamWithin7Days(
        exams: List<ExamWithSubject>,
        now: ZonedDateTime
    ): UpcomingExamPreview? {
        val nearest = exams
            .asSequence()
            .filter { entry ->
                val exam = entry.exam
                exam.examStatus == ExamStatus.UPCOMING &&
                    !hasExamDatePassed(exam, now) &&
                    daysUntilExam(exam, now) in 0L..7L
            }
            .sortedWith(
                compareBy<ExamWithSubject>(
                    { it.exam.dateIso },
                    { it.exam.timeMinutes ?: Int.MAX_VALUE },
                    { it.exam.id }
                )
            )
            .firstOrNull() ?: return null

        val exam = nearest.exam
        val days = daysUntilExam(exam, now)
        return UpcomingExamPreview(
            id = exam.id,
            title = exam.title,
            subjectName = nearest.subject?.name.orEmpty(),
            subjectColorIndex = nearest.subject?.colorIndex ?: 0,
            typeLabel = exam.examType.label,
            dateTimeLine = formatExamDateTimeLine(exam),
            room = exam.room,
            daysUntil = days,
            countdownLabel = formatExamCountdownLabel(exam, now),
            countdownTimeLabel = exam.timeMinutes?.let { formatTimeMinutes(it) },
            ringProgress = examCountdownRingProgress(days),
            isWarmTinted = isExamWarmTinted(days),
            coverage = exam.coverage
        )
    }

    private fun findNextSchoolDaySummary(
        sessions: List<ClassSessionWithSubject>,
        todayWeekday: Int
    ): String? {
        for (offset in 1..7) {
            val candidateWeekday = ((todayWeekday - 1 + offset) % 7) + 1
            val firstClass = sessions
                .filter { it.session.weekday == candidateWeekday }
                .minWithOrNull(compareBy({ it.session.startMinutes }, { it.session.endMinutes }))
            if (firstClass != null) {
                val dayLabel = if (offset == 1) "Tomorrow" else weekdayFullName(candidateWeekday)
                val timeLabel = formatTimeMinutes(firstClass.session.startMinutes)
                val parts = buildList {
                    add(dayLabel)
                    add(timeLabel)
                    add(firstClass.subject.name)
                    if (firstClass.effectiveRoom.isNotBlank()) {
                        add(firstClass.effectiveRoom)
                    }
                }
                return parts.joinToString(", ")
            }
        }
        return null
    }

    private fun computeTermProgress(
        profile: StudentProfile,
        today: LocalDate
    ): TermProgress? {
        val start = parseLocalDateOrNull(profile.termStartDate)
        val end = parseLocalDateOrNull(profile.termEndDate)
        val termName = profile.termName.trim()

        if (start != null && end != null && !end.isBefore(start)) {
            val totalDays = ChronoUnit.DAYS.between(start, end).toInt() + 1
            val totalWeeks = ((totalDays + 6) / 7).coerceAtLeast(1)
            val elapsedDays = ChronoUnit.DAYS.between(start, today).toInt().coerceIn(0, totalDays)
            val currentWeek = (elapsedDays / 7 + 1).coerceIn(1, totalWeeks)
            val fraction = (elapsedDays.toFloat() / totalDays.toFloat()).coerceIn(0f, 1f)
            val weekText = "Week $currentWeek of $totalWeeks"
            val label = if (termName.isNotEmpty()) "$termName · $weekText" else weekText
            return TermProgress(label = label, fraction = fraction)
        }

        if (termName.isNotEmpty()) {
            return TermProgress(label = termName, fraction = 0f)
        }
        return null
    }

    private fun parseLocalDateOrNull(raw: String): LocalDate? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null
        val formatters = listOf(
            DateTimeFormatter.ISO_LOCAL_DATE,
            DateTimeFormatter.ofPattern("yyyy/MM/dd", Locale.US),
            DateTimeFormatter.ofPattern("MM/dd/yyyy", Locale.US),
            DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale.US),
            DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.US),
            DateTimeFormatter.ofPattern("d MMM yyyy", Locale.US)
        )
        for (formatter in formatters) {
            val parsed = runCatching { LocalDate.parse(trimmed, formatter) }.getOrNull()
            if (parsed != null) return parsed
        }
        return null
    }

    private fun TaskWithSubject.toDueTaskPreview(now: ZonedDateTime): DueTaskPreview {
        val checklist = task.checklist
        val overdue = isTaskOverdue(task, now)
        val dueText = formatTaskDueLabel(task, now)
        return DueTaskPreview(
            id = task.id,
            title = task.title,
            subjectName = subject?.name.orEmpty(),
            subjectColorIndex = subject?.colorIndex ?: 0,
            dueLabel = dueText,
            kindLabel = task.taskType.label,
            priority = task.taskPriority,
            checklistDone = checklist.count { it.done },
            checklistTotal = checklist.size,
            isCompleted = task.isCompleted,
            isOverdue = overdue
        )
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
                            ReminderScheduler.rescheduleAllAsync(appContext)
                        }
                    )
                    val taskRepo = TaskRepository(
                        taskDao = db.taskDao(),
                        syncRepository = syncRepo,
                        onTasksMutated = {
                            ReminderScheduler.rescheduleAllAsync(appContext)
                        }
                    )
                    val examRepo = ExamRepository(
                        examDao = db.examDao(),
                        syncRepository = syncRepo,
                        onExamsMutated = {
                            ReminderScheduler.rescheduleAllAsync(appContext)
                        }
                    )
                    val reviewRepo = ReviewRepository(
                        reviewDao = db.reviewDao(),
                        examDao = db.examDao(),
                        syncRepository = syncRepo
                    )
                    val profileRepo = ProfilePreferencesRepository(appContext)
                    return TodayViewModel(repo, taskRepo, examRepo, reviewRepo, profileRepo) as T
                }
            }
        }
    }
}
