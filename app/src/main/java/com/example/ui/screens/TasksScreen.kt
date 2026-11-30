package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.EventNote
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.ExamEntity
import com.example.data.local.NoteWithSubject
import com.example.data.local.Task
import com.example.data.local.TaskStatus
import com.example.ui.components.AddEditExamSheet
import com.example.ui.components.AddEditTaskSheet
import com.example.ui.components.AddExamResultSheet
import com.example.ui.components.GlassButton
import com.example.ui.components.GlassButtonStyle
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassChip
import com.example.ui.components.GlassExamCard
import com.example.ui.components.GlassSegmentOption
import com.example.ui.components.GlassSegmentedControl
import com.example.ui.components.GlassSnackbar
import com.example.ui.components.GlassTaskCard
import com.example.ui.components.LinkedExamNotesViewerSheet
import com.example.ui.theme.GlassShapes
import com.example.ui.theme.KasamaMotion
import com.example.ui.theme.LocalKasamaTheme
import com.example.ui.theme.glassDisc
import com.example.ui.theme.subjectColorAt
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TasksScreen(
    viewModel: TasksViewModel,
    timerState: StudyTimerUiState,
    contentPadding: PaddingValues,
    bottomBarHeightPadding: Dp,
    showAddSheet: Boolean,
    showFilterRow: Boolean,
    onOpenAddSheet: () -> Unit,
    onDismissAddSheet: () -> Unit,
    onOpenStudyTimer: () -> Unit,
    onFocusTask: (Task) -> Unit,
    onOpenNote: (Long) -> Unit = {},
    onReviewExam: (Long) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val theme = LocalKasamaTheme.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val undoDeletedTask by viewModel.undoDeletedTask.collectAsStateWithLifecycle()
    val undoDeletedExam by viewModel.undoDeletedExam.collectAsStateWithLifecycle()

    var editingTask by remember { mutableStateOf<Task?>(null) }
    var editingExam by remember { mutableStateOf<ExamEntity?>(null) }
    var editingExamLinkedNoteIds by remember { mutableStateOf<List<Long>>(emptyList()) }
    var resultExam by remember { mutableStateOf<ExamEntity?>(null) }
    var viewingNotesForExam by remember { mutableStateOf<ExamEntity?>(null) }
    var viewingLinkedNotes by remember { mutableStateOf<List<NoteWithSubject>>(emptyList()) }

    LaunchedEffect(editingExam?.id) {
        val id = editingExam?.id
        editingExamLinkedNoteIds = if (id != null) {
            viewModel.getLinkedNoteIdsForExam(id)
        } else {
            emptyList()
        }
    }

    LaunchedEffect(viewingNotesForExam?.id, state.availableNotes) {
        val id = viewingNotesForExam?.id
        viewingLinkedNotes = if (id != null) {
            viewModel.getLinkedNotesForExam(id)
        } else {
            emptyList()
        }
    }

    LaunchedEffect(undoDeletedTask) {
        if (undoDeletedTask != null) {
            delay(4_500)
            viewModel.dismissUndoSnackbar()
        }
    }

    LaunchedEffect(undoDeletedExam) {
        if (undoDeletedExam != null) {
            delay(4_500)
            viewModel.dismissUndoExamSnackbar()
        }
    }

    val segmentOptions = remember {
        TasksTabSegment.entries.map { segment ->
            GlassSegmentOption(
                value = segment,
                label = segment.label,
                testTag = "tasks_segment_${segment.name.lowercase()}"
            )
        }
    }

    val isExamsSegment = state.selectedSegment == TasksTabSegment.EXAMS
    val hasActiveFilter = if (isExamsSegment) {
        state.selectedSubjectId != null
    } else {
        state.selectedQuickFilter != TaskQuickFilter.ALL || state.selectedSubjectId != null
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = contentPadding,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Segmented Control: To do | Doing | Done | Exams
            item(key = "tasks_status_segmented") {
                GlassSegmentedControl(
                    options = segmentOptions,
                    selectedValue = state.selectedSegment,
                    onSelect = viewModel::selectSegment,
                    modifier = Modifier
                        .animateItem()
                        .testTag("tasks_status_segmented")
                )
            }

            // 2. Filter chips row
            item(key = "tasks_filter_chips_row") {
                AnimatedVisibility(
                    visible = showFilterRow,
                    enter = expandVertically(KasamaMotion.openTween()) + fadeIn(KasamaMotion.openTween()),
                    exit = shrinkVertically(KasamaMotion.closeTween()) + fadeOut(KasamaMotion.closeTween())
                ) {
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (isExamsSegment) {
                            item(key = "exam_filter_all") {
                                GlassChip(
                                    label = "All",
                                    selected = state.selectedSubjectId == null,
                                    onClick = { viewModel.selectSubjectFilter(null) },
                                    modifier = Modifier.testTag("exams_filter_all")
                                )
                            }
                        } else {
                            items(
                                items = TaskQuickFilter.entries,
                                key = { "quick_${it.name}" }
                            ) { filter ->
                                GlassChip(
                                    label = filter.label,
                                    selected = state.selectedQuickFilter == filter && state.selectedSubjectId == null,
                                    onClick = {
                                        viewModel.selectQuickFilter(filter)
                                        if (filter == TaskQuickFilter.ALL) {
                                            viewModel.selectSubjectFilter(null)
                                        }
                                    },
                                    modifier = Modifier.testTag("tasks_filter_${filter.name.lowercase()}")
                                )
                            }
                        }

                        items(
                            items = state.subjects,
                            key = { "subject_filter_${it.id}" }
                        ) { subject ->
                            val dotColor = subjectColorAt(subject.colorIndex)
                            GlassChip(
                                label = subject.name,
                                selected = state.selectedSubjectId == subject.id,
                                onClick = { viewModel.selectSubjectFilter(subject.id) },
                                leadingIcon = {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .background(dotColor, GlassShapes.Disc)
                                    )
                                },
                                modifier = Modifier.testTag("tasks_subject_filter_${subject.id}")
                            )
                        }
                    }
                }
            }

            if (isExamsSegment) {
                // EXAMS SEGMENT CONTENT
                if (state.upcomingExams.isEmpty() && state.pastExams.isEmpty()) {
                    item(key = "exams_empty_card") {
                        GlassCard(
                            modifier = Modifier
                                .animateItem()
                                .testTag("tasks_placeholder_card")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .glassDisc(dark = theme.dark),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.EventNote,
                                        contentDescription = null,
                                        tint = theme.accentColor,
                                        modifier = Modifier.size(21.dp)
                                    )
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = if (hasActiveFilter) "No matching exams" else "No exams scheduled",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = theme.textPrimary
                                    )
                                    Text(
                                        text = if (hasActiveFilter) {
                                            "Clear the subject filter to view all your exams."
                                        } else {
                                            "Add quizzes, midterms, or finals with coverage topics and countdown alerts."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = theme.textSecondary
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(14.dp))
                            if (hasActiveFilter) {
                                GlassButton(
                                    onClick = viewModel::clearAllFilters,
                                    style = GlassButtonStyle.Secondary,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("exams_clear_filters_button")
                                ) {
                                    Text("Clear filters")
                                }
                            } else {
                                GlassButton(
                                    onClick = onOpenAddSheet,
                                    style = GlassButtonStyle.Primary,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("exams_empty_add_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Add,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text("Add an exam")
                                }
                            }
                        }
                    }
                } else {
                    if (state.upcomingExams.isNotEmpty()) {
                        item(key = "exams_upcoming_header") {
                            Row(
                                modifier = Modifier
                                    .animateItem()
                                    .fillMaxWidth()
                                    .padding(horizontal = 4.dp, vertical = 2.dp)
                                    .semantics { heading() },
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Upcoming",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = theme.textPrimary
                                )
                                Text(
                                    text = state.upcomingExams.size.toString(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = theme.textSecondary
                                )
                            }
                        }

                        items(
                            items = state.upcomingExams,
                            key = { "exam_upcoming_${it.item.exam.id}" }
                        ) { display ->
                            val exam = display.item.exam
                            val subject = display.item.subject
                            SwipeDeleteExamRow(
                                onDelete = { viewModel.deleteExam(exam) },
                                modifier = Modifier.animateItem()
                            ) {
                                GlassExamCard(
                                    title = exam.title,
                                    typeLabel = exam.examType.label,
                                    dateTimeLine = display.dateTimeLine,
                                    room = exam.room,
                                    subjectName = subject?.name.orEmpty(),
                                    subjectColorIndex = subject?.colorIndex ?: 0,
                                    coverage = exam.coverage,
                                    weightLabel = display.weightLabel,
                                    isPast = false,
                                    daysUntil = display.daysUntil,
                                    countdownLabel = display.countdownLabel,
                                    countdownTimeLabel = display.countdownTimeLabel,
                                    ringProgress = display.ringProgress,
                                    isWarmTinted = display.isWarmTinted,
                                    percentageChip = display.percentageChip,
                                    scoreDetail = display.scoreDetail,
                                    readinessPercent = exam.readinessPercent,
                                    linkedNotesCount = display.linkedNotesCount,
                                    onLinkedNotesClick = { viewingNotesForExam = exam },
                                    onReviewClick = { onReviewExam(exam.id) },
                                    onClick = { editingExam = exam },
                                    modifier = Modifier.testTag("exam_card_${exam.id}")
                                )
                            }
                        }
                    }

                    if (state.pastExams.isNotEmpty()) {
                        item(key = "exams_past_header") {
                            Row(
                                modifier = Modifier
                                    .animateItem()
                                    .fillMaxWidth()
                                    .padding(start = 4.dp, end = 4.dp, top = 6.dp)
                                    .semantics { heading() }
                                    .testTag("exams_past_header"),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Past exams",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = theme.textPrimary
                                )
                                Text(
                                    text = state.pastExams.size.toString(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = theme.textSecondary
                                )
                            }
                        }

                        items(
                            items = state.pastExams,
                            key = { "exam_past_${it.item.exam.id}" }
                        ) { display ->
                            val exam = display.item.exam
                            val subject = display.item.subject
                            SwipeDeleteExamRow(
                                onDelete = { viewModel.deleteExam(exam) },
                                modifier = Modifier.animateItem()
                            ) {
                                GlassExamCard(
                                    title = exam.title,
                                    typeLabel = exam.examType.label,
                                    dateTimeLine = display.dateTimeLine,
                                    room = exam.room,
                                    subjectName = subject?.name.orEmpty(),
                                    subjectColorIndex = subject?.colorIndex ?: 0,
                                    coverage = exam.coverage,
                                    weightLabel = display.weightLabel,
                                    isPast = true,
                                    daysUntil = display.daysUntil,
                                    countdownLabel = display.countdownLabel,
                                    countdownTimeLabel = display.countdownTimeLabel,
                                    ringProgress = display.ringProgress,
                                    isWarmTinted = false,
                                    percentageChip = display.percentageChip,
                                    scoreDetail = display.scoreDetail,
                                    readinessPercent = exam.readinessPercent,
                                    linkedNotesCount = display.linkedNotesCount,
                                    onLinkedNotesClick = { viewingNotesForExam = exam },
                                    onReviewClick = { onReviewExam(exam.id) },
                                    onClick = { editingExam = exam },
                                    onAddResultClick = { resultExam = exam },
                                    modifier = Modifier.testTag("exam_card_${exam.id}")
                                )
                            }
                        }
                    }
                }
            } else {
                // TASKS SEGMENTS CONTENT (To do | Doing | Done)
                item(key = "tasks_study_timer_card") {
                    GlassCard(
                        onClick = onOpenStudyTimer,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        modifier = Modifier
                            .animateItem()
                            .testTag("tasks_study_timer_card")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .glassDisc(dark = theme.dark),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Timer,
                                    contentDescription = null,
                                    tint = theme.accentColor,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(1.dp)
                            ) {
                                val titleText = when {
                                    timerState.isRunning ->
                                        "${timerState.phase.label} · ${formatCountdownMillis(timerState.remainingMillis)}"
                                    timerState.hasStarted ->
                                        "Paused · ${formatCountdownMillis(timerState.remainingMillis)}"
                                    else -> "Study Timer"
                                }
                                val subtitleText = when {
                                    timerState.selectedTask != null && (timerState.isRunning || timerState.hasStarted) ->
                                        "Linked to ${timerState.selectedTask.title}"
                                    timerState.todayFocusMinutes > 0 ->
                                        "${timerState.todayCompletedRounds} sessions · ${timerState.todayFocusMinutes} min today"
                                    else -> "Focus in Pomodoro intervals"
                                }
                                Text(
                                    text = titleText,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = theme.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = subtitleText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = theme.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            GlassButton(
                                onClick = onOpenStudyTimer,
                                style = GlassButtonStyle.Primary,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                modifier = Modifier.testTag("tasks_open_timer_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.PlayArrow,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(if (timerState.isRunning || timerState.hasStarted) "View" else "Focus")
                            }
                        }
                    }
                }

                if (state.selectedSegment == TasksTabSegment.DONE && state.doneCount > 0) {
                    item(key = "tasks_clear_done_row") {
                        Row(
                            modifier = Modifier
                                .animateItem()
                                .fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            GlassChip(
                                label = "Clear done",
                                selected = false,
                                onClick = viewModel::clearCompletedTasks,
                                modifier = Modifier.testTag("tasks_clear_done")
                            )
                        }
                    }
                }

                if (state.sections.isEmpty()) {
                    item(key = "tasks_empty_card") {
                        GlassCard(
                            modifier = Modifier
                                .animateItem()
                                .testTag("tasks_placeholder_card")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .glassDisc(dark = theme.dark),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.TaskAlt,
                                        contentDescription = null,
                                        tint = theme.accentColor,
                                        modifier = Modifier.size(21.dp)
                                    )
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = when {
                                            hasActiveFilter -> "No matching tasks"
                                            state.selectedSegment == TasksTabSegment.DOING -> "Nothing in progress"
                                            state.selectedSegment == TasksTabSegment.DONE -> "No completed tasks"
                                            else -> "No tasks yet"
                                        },
                                        style = MaterialTheme.typography.titleMedium,
                                        color = theme.textPrimary
                                    )
                                    Text(
                                        text = when {
                                            hasActiveFilter -> "Try clearing your active filters to see more tasks."
                                            state.selectedSegment == TasksTabSegment.DONE -> "Complete tasks by tapping their circle or swiping right."
                                            else -> "Add assignments, projects, or exam prep with checklists and reminders."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = theme.textSecondary
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))
                            if (hasActiveFilter) {
                                GlassButton(
                                    onClick = viewModel::clearAllFilters,
                                    style = GlassButtonStyle.Secondary,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("tasks_clear_filters_button")
                                ) {
                                    Text("Clear filters")
                                }
                            } else if (state.selectedSegment != TasksTabSegment.DONE) {
                                GlassButton(
                                    onClick = onOpenAddSheet,
                                    style = GlassButtonStyle.Primary,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("tasks_empty_add_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Add,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text("Add a task")
                                }
                            }
                        }
                    }
                } else {
                    state.sections.forEach { section ->
                        item(key = "section_header_${section.group.name}") {
                            TaskGroupHeader(
                                group = section.group,
                                count = section.items.size,
                                modifier = Modifier
                                    .animateItem()
                                    .padding(top = 4.dp)
                            )
                        }

                        items(
                            items = section.items,
                            key = { it.item.task.id }
                        ) { displayItem ->
                            val task = displayItem.item.task
                            val subject = displayItem.item.subject
                            val checklist = remember(task.checklistJson) { task.checklist }
                            val checklistDone = checklist.count { it.done }
                            val summary = state.focusSummaries[task.id]
                            val focusSummaryLabel = if (summary != null && summary.completedCount > 0) {
                                "${summary.completedCount} · ${summary.totalFocusMinutes}m"
                            } else {
                                ""
                            }
                            val isVisuallyCompleted = task.isCompleted || task.id in state.completingTaskIds
                            val isExiting = task.id in state.exitingTaskIds

                            AnimatedVisibility(
                                visible = !isExiting,
                                exit = slideOutHorizontally(
                                    animationSpec = KasamaMotion.closeTween(),
                                    targetOffsetX = { it / 2 }
                                ) + fadeOut(animationSpec = KasamaMotion.closeTween()),
                                modifier = Modifier.animateItem()
                            ) {
                                SwipeableTaskRow(
                                    allowSwipeComplete = !task.isCompleted && task.taskStatus != TaskStatus.DONE,
                                    onComplete = { viewModel.completeTaskImmediate(task) },
                                    onDelete = { viewModel.deleteTask(task) }
                                ) {
                                    GlassTaskCard(
                                        title = task.title,
                                        dueLabel = displayItem.dueLabel,
                                        subjectName = subject?.name.orEmpty(),
                                        subjectColorIndex = subject?.colorIndex ?: 0,
                                        kindLabel = task.taskType.label,
                                        priority = task.taskPriority,
                                        checklistDone = checklistDone,
                                        checklistTotal = checklist.size,
                                        focusSummaryLabel = focusSummaryLabel,
                                        isCompleted = isVisuallyCompleted,
                                        isOverdue = displayItem.isOverdue,
                                        onToggleComplete = { viewModel.onTaskCheckClicked(task) },
                                        onFocusClick = { onFocusTask(task) },
                                        onClick = { editingTask = task },
                                        modifier = Modifier.testTag("task_item_${task.id}")
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        val snackbarMessage = when {
            undoDeletedTask != null -> "Removed ${undoDeletedTask?.title.orEmpty()}"
            undoDeletedExam != null -> "Removed ${undoDeletedExam?.title.orEmpty()}"
            else -> ""
        }
        GlassSnackbar(
            visible = undoDeletedTask != null || undoDeletedExam != null,
            message = snackbarMessage,
            actionLabel = "Undo",
            onActionClick = {
                if (undoDeletedTask != null) viewModel.undoDeleteTask()
                if (undoDeletedExam != null) viewModel.undoDeleteExam()
            },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 16.dp)
                .padding(bottom = bottomBarHeightPadding + 14.dp)
        )
    }

    AddEditTaskSheet(
        visible = (!isExamsSegment && showAddSheet) || editingTask != null,
        editingTask = editingTask,
        subjects = state.subjects,
        onDismissRequest = {
            onDismissAddSheet()
            editingTask = null
        },
        onSave = { title, subjectId, type, dueDateIso, dueTimeMinutes, priority, status, details, checklist, reminderTiming ->
            viewModel.saveTask(
                editingTask = editingTask,
                title = title,
                subjectId = subjectId,
                type = type,
                dueDateIso = dueDateIso,
                dueTimeMinutes = dueTimeMinutes,
                priority = priority,
                status = status,
                details = details,
                checklist = checklist,
                reminderTiming = reminderTiming
            )
            onDismissAddSheet()
            editingTask = null
        },
        onDelete = { task ->
            viewModel.deleteTask(task)
            editingTask = null
        },
        onStartFocus = { task ->
            editingTask = null
            onFocusTask(task)
        }
    )

    AddEditExamSheet(
        visible = (isExamsSegment && showAddSheet) || editingExam != null,
        editingExam = editingExam,
        subjects = state.subjects,
        availableNotes = state.availableNotes,
        initialLinkedNoteIds = if (editingExam != null) editingExamLinkedNoteIds else emptyList(),
        onDismissRequest = {
            onDismissAddSheet()
            editingExam = null
        },
        onSave = { title, subjectId, dateIso, timeMinutes, room, type, coverage, weightPercent, status, score, total, linkedNoteIds ->
            viewModel.saveExam(
                editingExam = editingExam,
                title = title,
                subjectId = subjectId,
                dateIso = dateIso,
                timeMinutes = timeMinutes,
                room = room,
                type = type,
                coverage = coverage,
                weightPercent = weightPercent,
                status = status,
                score = score,
                total = total,
                linkedNoteIds = linkedNoteIds
            )
            onDismissAddSheet()
            editingExam = null
        },
        onDelete = { exam ->
            viewModel.deleteExam(exam)
            editingExam = null
        }
    )

    AddExamResultSheet(
        exam = resultExam,
        onDismissRequest = { resultExam = null },
        onSaveResult = { examId, score, total ->
            viewModel.saveExamResult(examId = examId, score = score, total = total)
            resultExam = null
        }
    )

    LinkedExamNotesViewerSheet(
        visible = viewingNotesForExam != null,
        examTitle = viewingNotesForExam?.title.orEmpty(),
        linkedNotes = viewingLinkedNotes,
        onOpenNote = { noteId ->
            viewingNotesForExam = null
            onOpenNote(noteId)
        },
        onDismissRequest = { viewingNotesForExam = null }
    )
}

@Composable
private fun TaskGroupHeader(
    group: TaskDateGroup,
    count: Int,
    modifier: Modifier = Modifier
) {
    val theme = LocalKasamaTheme.current
    val overdueTint = if (theme.dark) Color(0xFFFF8A8E) else Color(0xFFC62828)
    val overdueBg = Color(0xFFE5484D).copy(alpha = if (theme.dark) 0.20f else 0.12f)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp)
            .semantics { heading() }
            .testTag("tasks_group_header_${group.name.lowercase()}"),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (group.isOverdueTint) {
            Box(
                modifier = Modifier
                    .background(overdueBg, GlassShapes.Pill)
                    .border(0.75.dp, Color(0xFFE5484D).copy(alpha = 0.50f), GlassShapes.Pill)
                    .padding(horizontal = 10.dp, vertical = 3.dp)
            ) {
                Text(
                    text = "${group.label} · $count",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = overdueTint
                )
            }
        } else {
            Text(
                text = group.label,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = theme.textPrimary
            )
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.bodySmall,
                color = theme.textSecondary
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeableTaskRow(
    allowSwipeComplete: Boolean,
    onComplete: () -> Unit,
    onDelete: () -> Unit,
    content: @Composable () -> Unit
) {
    val theme = LocalKasamaTheme.current
    val cardShape = GlassShapes.Card
    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            when (value) {
                SwipeToDismissBoxValue.StartToEnd -> {
                    if (allowSwipeComplete) {
                        onComplete()
                        true
                    } else {
                        false
                    }
                }
                SwipeToDismissBoxValue.EndToStart -> {
                    onDelete()
                    true
                }
                SwipeToDismissBoxValue.Settled -> false
            }
        }
    )

    SwipeToDismissBox(
        state = dismissState,
        modifier = Modifier.fillMaxWidth(),
        enableDismissFromStartToEnd = allowSwipeComplete,
        enableDismissFromEndToStart = true,
        backgroundContent = {
            val direction = dismissState.dismissDirection
            if (direction == SwipeToDismissBoxValue.StartToEnd && allowSwipeComplete) {
                val completeTint = Color(0xFF30C48D)
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(completeTint.copy(alpha = if (theme.dark) 0.28f else 0.18f), cardShape)
                        .border(0.75.dp, completeTint.copy(alpha = 0.55f), cardShape)
                        .clip(cardShape)
                        .padding(horizontal = 24.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CheckCircle,
                            contentDescription = "Complete task",
                            tint = if (theme.dark) Color(0xFF6FE3B5) else Color(0xFF1B8A5A)
                        )
                        Text(
                            text = "Done",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (theme.dark) Color(0xFF6FE3B5) else Color(0xFF1B8A5A)
                        )
                    }
                }
            } else {
                val deleteTint = Color(0xFFE5484D)
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(deleteTint.copy(alpha = if (theme.dark) 0.30f else 0.20f), cardShape)
                        .border(0.75.dp, deleteTint.copy(alpha = 0.55f), cardShape)
                        .clip(cardShape)
                        .padding(horizontal = 24.dp),
                    contentAlignment = Alignment.CenterEnd
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = "Delete task",
                            tint = if (theme.dark) Color(0xFFFF8A8E) else Color(0xFFC62828)
                        )
                        Text(
                            text = "Delete",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (theme.dark) Color(0xFFFF8A8E) else Color(0xFFC62828)
                        )
                    }
                }
            }
        }
    ) {
        content()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeDeleteExamRow(
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val theme = LocalKasamaTheme.current
    val cardShape = GlassShapes.Card
    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            if (value == SwipeToDismissBoxValue.EndToStart) {
                onDelete()
                true
            } else {
                false
            }
        }
    )

    SwipeToDismissBox(
        state = dismissState,
        modifier = modifier.fillMaxWidth(),
        enableDismissFromStartToEnd = false,
        enableDismissFromEndToStart = true,
        backgroundContent = {
            val deleteTint = Color(0xFFE5484D)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(deleteTint.copy(alpha = if (theme.dark) 0.30f else 0.20f), cardShape)
                    .border(0.75.dp, deleteTint.copy(alpha = 0.55f), cardShape)
                    .clip(cardShape)
                    .padding(horizontal = 24.dp),
                contentAlignment = Alignment.CenterEnd
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = "Delete exam",
                        tint = if (theme.dark) Color(0xFFFF8A8E) else Color(0xFFC62828)
                    )
                    Text(
                        text = "Delete",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (theme.dark) Color(0xFFFF8A8E) else Color(0xFFC62828)
                    )
                }
            }
        }
    ) {
        content()
    }
}
