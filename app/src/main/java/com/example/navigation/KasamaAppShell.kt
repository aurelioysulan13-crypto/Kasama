package com.example.navigation

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.local.ReviewMode
import com.example.ui.components.ExamModePickerSheet
import com.example.ui.components.GlassBackdrop
import com.example.ui.components.GlassBottomNavBar
import com.example.ui.components.GlassIconButton
import com.example.ui.components.GlassOverlayHost
import com.example.ui.components.GlassTopBar
import com.example.ui.components.ReviewLaunchSheet
import com.example.ui.components.ReviewSourcePickerSheet
import com.example.ui.screens.FlashcardReviewScreen
import com.example.ui.screens.MoreScreen
import com.example.ui.screens.NoteEditorOverlay
import com.example.ui.screens.NotesScreen
import com.example.ui.screens.NotesViewModel
import com.example.ui.screens.QuizReviewScreen
import com.example.ui.screens.RemindersScreen
import com.example.ui.screens.RemindersViewModel
import com.example.ui.screens.ReviewSource
import com.example.ui.screens.ReviewViewModel
import com.example.ui.screens.ScheduleScreen
import com.example.ui.screens.ScheduleViewModel
import com.example.ui.screens.StudyTimerScreen
import com.example.ui.screens.StudyTimerViewModel
import com.example.ui.screens.SubjectsScreen
import com.example.ui.screens.TaskQuickFilter
import com.example.ui.screens.TasksScreen
import com.example.ui.screens.TasksTabSegment
import com.example.ui.screens.TasksViewModel
import com.example.ui.screens.TodayScreen
import com.example.ui.screens.TodayViewModel
import com.example.ui.theme.KasamaMotion
import com.example.ui.theme.LocalKasamaTheme
import dev.chrisbanes.haze.hazeSource

@Composable
fun KasamaAppShell(
    modifier: Modifier = Modifier,
    openTodaySignal: Int = 0,
    openTasksSignal: Int = 0,
    openExamsSignal: Int = 0,
    openStudyTimerSignal: Int = 0,
    accountEmail: String? = null,
    accountSchool: String? = null,
    onSignOut: (() -> Unit)? = null
) {
    val theme = LocalKasamaTheme.current
    val context = LocalContext.current
    val scheduleViewModel: ScheduleViewModel = viewModel(
        factory = remember(context) { ScheduleViewModel.factory(context) }
    )
    val todayViewModel: TodayViewModel = viewModel(
        factory = remember(context) { TodayViewModel.factory(context) }
    )
    val remindersViewModel: RemindersViewModel = viewModel(
        factory = remember(context) { RemindersViewModel.factory(context) }
    )
    val tasksViewModel: TasksViewModel = viewModel(
        factory = remember(context) { TasksViewModel.factory(context) }
    )
    val studyTimerViewModel: StudyTimerViewModel = viewModel(
        factory = remember(context) { StudyTimerViewModel.factory(context) }
    )
    val notesViewModel: NotesViewModel = viewModel(
        factory = remember(context) { NotesViewModel.factory(context) }
    )
    val reviewViewModel: ReviewViewModel = viewModel(
        factory = remember(context) { ReviewViewModel.factory(context) }
    )
    val tasksState by tasksViewModel.uiState.collectAsStateWithLifecycle()
    val timerState by studyTimerViewModel.uiState.collectAsStateWithLifecycle()
    val notesState by notesViewModel.uiState.collectAsStateWithLifecycle()
    val reviewHomeData by reviewViewModel.homeData.collectAsStateWithLifecycle()
    val reviewSetupPreview by reviewViewModel.setupPreview.collectAsStateWithLifecycle()
    val reviewAiState by reviewViewModel.aiState.collectAsStateWithLifecycle()
    val flashcardSession by reviewViewModel.flashcardSession.collectAsStateWithLifecycle()
    val quizSession by reviewViewModel.quizSession.collectAsStateWithLifecycle()

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination

    LaunchedEffect(openTodaySignal) {
        if (openTodaySignal > 0) {
            navController.navigate(TodayRoute) {
                popUpTo(navController.graph.findStartDestination().id) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    LaunchedEffect(openTasksSignal) {
        if (openTasksSignal > 0) {
            navController.navigate(TasksRoute) {
                popUpTo(navController.graph.findStartDestination().id) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    LaunchedEffect(openExamsSignal) {
        if (openExamsSignal > 0) {
            tasksViewModel.selectSegment(TasksTabSegment.EXAMS)
            navController.navigate(TasksRoute) {
                popUpTo(navController.graph.findStartDestination().id) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    LaunchedEffect(openStudyTimerSignal) {
        if (openStudyTimerSignal > 0) {
            navController.navigate(StudyTimerRoute) {
                launchSingleTop = true
            }
        }
    }

    val isSubjectsRoute = currentDestination?.hasRoute<SubjectsRoute>() == true
    val isRemindersRoute = currentDestination?.hasRoute<RemindersRoute>() == true
    val isStudyTimerRoute = currentDestination?.hasRoute<StudyTimerRoute>() == true
    val isFlashcardReviewRoute = currentDestination?.hasRoute<FlashcardReviewRoute>() == true
    val isQuizReviewRoute = currentDestination?.hasRoute<QuizReviewRoute>() == true
    val isFullScreenReviewRoute = isFlashcardReviewRoute || isQuizReviewRoute
    val tabs = remember { KasamaTab.entries }
    val selectedTab = remember(currentDestination, isSubjectsRoute, isRemindersRoute, isStudyTimerRoute) {
        when {
            isSubjectsRoute -> KasamaTab.SCHEDULE
            isRemindersRoute -> KasamaTab.MORE
            isStudyTimerRoute -> KasamaTab.TASKS
            else -> tabs.firstOrNull { tab ->
                when (tab) {
                    KasamaTab.TODAY -> currentDestination?.hasRoute<TodayRoute>() == true
                    KasamaTab.SCHEDULE -> currentDestination?.hasRoute<ScheduleRoute>() == true
                    KasamaTab.TASKS -> currentDestination?.hasRoute<TasksRoute>() == true
                    KasamaTab.NOTES -> currentDestination?.hasRoute<NotesRoute>() == true
                    KasamaTab.MORE -> currentDestination?.hasRoute<MoreRoute>() == true
                }
            } ?: KasamaTab.TODAY
        }
    }

    val density = LocalDensity.current
    var topBarHeightDp by remember { mutableStateOf(96.dp) }
    var bottomBarHeightDp by remember { mutableStateOf(96.dp) }

    var showAddClassSheet by remember { mutableStateOf(false) }
    var showAddSubjectSheet by remember { mutableStateOf(false) }
    var showAddTaskSheet by remember { mutableStateOf(false) }
    var showTaskFilters by remember { mutableStateOf(true) }
    var showTimerSettingsSheet by remember { mutableStateOf(false) }
    var reviewSourcePickerMode by remember { mutableStateOf<ReviewMode?>(null) }
    var showExamModePicker by remember { mutableStateOf(false) }

    var noteEditorVisible by remember { mutableStateOf(false) }
    var editingNoteId by remember { mutableStateOf<Long?>(null) }
    var noteEditorInitialSubjectId by remember { mutableStateOf<Long?>(null) }
    var noteEditorSourceBounds by remember { mutableStateOf<Rect?>(null) }

    LaunchedEffect(flashcardSession != null) {
        if (flashcardSession != null) {
            noteEditorVisible = false
            if (currentDestination?.hasRoute<FlashcardReviewRoute>() != true) {
                navController.navigate(FlashcardReviewRoute) {
                    launchSingleTop = true
                }
            }
        }
    }

    LaunchedEffect(quizSession != null) {
        if (quizSession != null) {
            noteEditorVisible = false
            if (currentDestination?.hasRoute<QuizReviewRoute>() != true) {
                navController.navigate(QuizReviewRoute) {
                    launchSingleTop = true
                }
            }
        }
    }

    val openNoteEditor: (Long?, Rect?, Long?) -> Unit = { noteId, bounds, subjectId ->
        editingNoteId = noteId
        noteEditorSourceBounds = bounds
        noteEditorInitialSubjectId = subjectId
        noteEditorVisible = true
    }

    val screenPadding = PaddingValues(
        start = 16.dp,
        end = 16.dp,
        top = topBarHeightDp + 16.dp,
        bottom = bottomBarHeightDp + 20.dp
    )

    GlassOverlayHost(modifier = modifier.fillMaxSize()) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Haze source wraps the drifting backdrop + scrolling content
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .hazeSource(state = theme.hazeState)
            ) {
                GlassBackdrop()

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 600.dp)
                        .align(Alignment.TopCenter)
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = TodayRoute,
                        enterTransition = {
                            slideInHorizontally(
                                animationSpec = KasamaMotion.openTween(),
                                initialOffsetX = { fullWidth -> (fullWidth * 0.08f).toInt() }
                            ) + fadeIn(animationSpec = KasamaMotion.openTween())
                        },
                        exitTransition = {
                            slideOutHorizontally(
                                animationSpec = KasamaMotion.closeTween(),
                                targetOffsetX = { fullWidth -> -(fullWidth * 0.06f).toInt() }
                            ) + fadeOut(animationSpec = KasamaMotion.closeTween())
                        },
                        popEnterTransition = {
                            slideInHorizontally(
                                animationSpec = KasamaMotion.openTween(),
                                initialOffsetX = { fullWidth -> -(fullWidth * 0.08f).toInt() }
                            ) + fadeIn(animationSpec = KasamaMotion.openTween())
                        },
                        popExitTransition = {
                            slideOutHorizontally(
                                animationSpec = KasamaMotion.closeTween(),
                                targetOffsetX = { fullWidth -> (fullWidth * 0.06f).toInt() }
                            ) + fadeOut(animationSpec = KasamaMotion.closeTween())
                        }
                    ) {
                        composable<TodayRoute> {
                            TodayScreen(
                                viewModel = todayViewModel,
                                contentPadding = screenPadding,
                                activeTimerState = timerState,
                                onOpenStudyTimer = {
                                    navController.navigate(StudyTimerRoute) {
                                        launchSingleTop = true
                                    }
                                },
                                onFocusTask = { taskId ->
                                    studyTimerViewModel.focusOnTask(taskId)
                                    navController.navigate(StudyTimerRoute) {
                                        launchSingleTop = true
                                    }
                                },
                                onOpenExams = {
                                    tasksViewModel.selectSegment(TasksTabSegment.EXAMS)
                                    navController.navigate(TasksRoute) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                onNewNote = { openNoteEditor(null, null, null) },
                                onOpenReview = { reviewSourcePickerMode = ReviewMode.FLASHCARDS }
                            )
                        }
                        composable<ScheduleRoute> {
                            ScheduleScreen(
                                viewModel = scheduleViewModel,
                                contentPadding = screenPadding,
                                bottomBarHeightPadding = bottomBarHeightDp,
                                showAddClassSheet = showAddClassSheet,
                                onOpenAddClassSheet = { showAddClassSheet = true },
                                onDismissAddClassSheet = { showAddClassSheet = false }
                            )
                        }
                        composable<SubjectsRoute> {
                            SubjectsScreen(
                                viewModel = scheduleViewModel,
                                contentPadding = screenPadding,
                                showAddSheet = showAddSubjectSheet,
                                onDismissAddSheet = { showAddSubjectSheet = false },
                                onOpenAddSheet = { showAddSubjectSheet = true }
                            )
                        }
                        composable<TasksRoute> {
                            TasksScreen(
                                viewModel = tasksViewModel,
                                timerState = timerState,
                                contentPadding = screenPadding,
                                bottomBarHeightPadding = bottomBarHeightDp,
                                showAddSheet = showAddTaskSheet,
                                showFilterRow = showTaskFilters,
                                onOpenAddSheet = { showAddTaskSheet = true },
                                onDismissAddSheet = { showAddTaskSheet = false },
                                onOpenStudyTimer = {
                                    navController.navigate(StudyTimerRoute) {
                                        launchSingleTop = true
                                    }
                                },
                                onFocusTask = { task ->
                                    studyTimerViewModel.focusOnTask(task.id)
                                    navController.navigate(StudyTimerRoute) {
                                        launchSingleTop = true
                                    }
                                },
                                onOpenNote = { noteId -> openNoteEditor(noteId, null, null) },
                                onReviewExam = { examId ->
                                    reviewViewModel.openReviewSetup(
                                        source = ReviewSource.Exam(examId),
                                        preferredMode = ReviewMode.EXAM_MODE
                                    )
                                }
                            )
                        }
                        composable<StudyTimerRoute> {
                            StudyTimerScreen(
                                viewModel = studyTimerViewModel,
                                contentPadding = screenPadding,
                                bottomBarHeightPadding = bottomBarHeightDp,
                                showSettingsSheet = showTimerSettingsSheet,
                                onDismissSettingsSheet = { showTimerSettingsSheet = false }
                            )
                        }
                        composable<NotesRoute> {
                            NotesScreen(
                                viewModel = notesViewModel,
                                contentPadding = screenPadding,
                                bottomBarHeightPadding = bottomBarHeightDp,
                                onOpenNote = { noteId, bounds ->
                                    openNoteEditor(noteId, bounds, notesState.selectedSubjectId)
                                },
                                onReviewFlashcards = {
                                    reviewSourcePickerMode = ReviewMode.FLASHCARDS
                                },
                                onReviewQuiz = {
                                    reviewSourcePickerMode = ReviewMode.QUIZ
                                },
                                onReviewExamMode = {
                                    showExamModePicker = true
                                }
                            )
                        }
                        composable<MoreRoute> {
                            MoreScreen(
                                contentPadding = screenPadding,
                                onOpenReminders = {
                                    navController.navigate(RemindersRoute) {
                                        launchSingleTop = true
                                    }
                                },
                                accountEmail = accountEmail,
                                accountSchool = accountSchool,
                                onSignOut = onSignOut
                            )
                        }
                        composable<RemindersRoute> {
                            RemindersScreen(
                                viewModel = remindersViewModel,
                                contentPadding = screenPadding,
                                bottomBarHeightPadding = bottomBarHeightDp
                            )
                        }
                        composable<FlashcardReviewRoute> {
                            val session = flashcardSession
                            if (session == null) {
                                LaunchedEffect(Unit) {
                                    navController.popBackStack()
                                }
                            } else {
                                FlashcardReviewScreen(
                                    session = session,
                                    onFlipCard = reviewViewModel::toggleFlashcardFlip,
                                    onAnswerCard = reviewViewModel::answerFlashcard,
                                    onReviewMistakes = reviewViewModel::reviewMissedFlashcards,
                                    onClose = {
                                        reviewViewModel.closeFlashcardSession()
                                        navController.popBackStack()
                                    }
                                )
                            }
                        }
                        composable<QuizReviewRoute> {
                            val session = quizSession
                            if (session == null) {
                                LaunchedEffect(Unit) {
                                    navController.popBackStack()
                                }
                            } else {
                                QuizReviewScreen(
                                    session = session,
                                    onSelectOption = reviewViewModel::submitQuizOption,
                                    onTimerExpired = reviewViewModel::onQuizTimerExpired,
                                    onNextQuestion = reviewViewModel::advanceQuizQuestion,
                                    onRetryMissed = reviewViewModel::retryMissedQuiz,
                                    onClose = {
                                        reviewViewModel.closeQuizSession()
                                        navController.popBackStack()
                                    }
                                )
                            }
                        }
                    }
                }
            }

            if (!isFullScreenReviewRoute) {
                // Frosted Glass Top Bar
                GlassTopBar(
                title = when {
                    isSubjectsRoute -> "Subjects"
                    isRemindersRoute -> "Reminders"
                    isStudyTimerRoute -> "Study Timer"
                    else -> selectedTab.label
                },
                navigationIcon = if (isSubjectsRoute || isRemindersRoute || isStudyTimerRoute) {
                    {
                        GlassIconButton(
                            onClick = { navController.popBackStack() },
                            contentDescription = when {
                                isSubjectsRoute -> "Back to Schedule"
                                isRemindersRoute -> "Back to More"
                                else -> "Back"
                            },
                            modifier = Modifier.testTag(
                                when {
                                    isSubjectsRoute -> "subjects_back_button"
                                    isRemindersRoute -> "reminders_back_button"
                                    else -> "study_timer_back_button"
                                }
                            )
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                } else {
                    null
                },
                actions = when {
                    isStudyTimerRoute -> {
                        {
                            GlassIconButton(
                                onClick = { showTimerSettingsSheet = true },
                                contentDescription = "Timer interval settings",
                                modifier = Modifier.testTag("study_timer_settings_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Tune,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                    isSubjectsRoute -> {
                        {
                            GlassIconButton(
                                onClick = { showAddSubjectSheet = true },
                                contentDescription = "Add subject",
                                accentTinted = true,
                                modifier = Modifier.testTag("subjects_add_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Add,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                    selectedTab == KasamaTab.TODAY -> {
                        {
                            GlassIconButton(
                                onClick = {
                                    navController.navigate(StudyTimerRoute) {
                                        launchSingleTop = true
                                    }
                                },
                                contentDescription = "Study timer",
                                accentTinted = timerState.isRunning,
                                modifier = Modifier.testTag("today_study_timer_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Timer,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                    selectedTab == KasamaTab.TASKS -> {
                        {
                            val filtersActive = tasksState.selectedQuickFilter != TaskQuickFilter.ALL ||
                                tasksState.selectedSubjectId != null
                            GlassIconButton(
                                onClick = { showTaskFilters = !showTaskFilters },
                                contentDescription = if (showTaskFilters) "Hide filters" else "Show filters",
                                accentTinted = showTaskFilters || filtersActive,
                                modifier = Modifier.testTag("tasks_filter_toggle_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.FilterList,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            GlassIconButton(
                                onClick = { showAddTaskSheet = true },
                                contentDescription = if (tasksState.selectedSegment == TasksTabSegment.EXAMS) {
                                    "Add exam"
                                } else {
                                    "Add task"
                                },
                                accentTinted = true,
                                modifier = Modifier.testTag("tasks_add_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Add,
                                    contentDescription = null,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                        }
                    }
                    selectedTab == KasamaTab.SCHEDULE -> {
                        {
                            GlassIconButton(
                                onClick = {
                                    navController.navigate(SubjectsRoute) {
                                        launchSingleTop = true
                                    }
                                },
                                contentDescription = "Subjects",
                                modifier = Modifier.testTag("schedule_subjects_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Bookmarks,
                                    contentDescription = null,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                            GlassIconButton(
                                onClick = { showAddClassSheet = true },
                                contentDescription = "Add class",
                                accentTinted = true,
                                modifier = Modifier.testTag("schedule_add_class_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Add,
                                    contentDescription = null,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                        }
                    }
                    selectedTab == KasamaTab.NOTES -> {
                        {
                            GlassIconButton(
                                onClick = {
                                    openNoteEditor(null, null, notesState.selectedSubjectId)
                                },
                                contentDescription = "New note",
                                accentTinted = true,
                                modifier = Modifier.testTag("notes_add_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Add,
                                    contentDescription = null,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                        }
                    }
                    else -> null
                },
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .onSizeChanged { size ->
                        topBarHeightDp = with(density) { size.height.toDp() }
                    }
            )

                // Floating Frosted Glass Bottom Navigation Bar
                GlassBottomNavBar(
                    tabs = tabs,
                    selectedTab = selectedTab,
                    tasksBadgeCount = tasksState.overdueAndTodayCount,
                    onTabSelected = { tab ->
                        if ((isSubjectsRoute && tab == KasamaTab.SCHEDULE) ||
                            (isRemindersRoute && tab == KasamaTab.MORE) ||
                            (isStudyTimerRoute && tab == KasamaTab.TASKS)
                        ) {
                            navController.popBackStack()
                        } else if (tab != selectedTab || isSubjectsRoute || isRemindersRoute || isStudyTimerRoute) {
                            navController.navigate(tab.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .widthIn(max = 600.dp)
                        .onSizeChanged { size ->
                            bottomBarHeightDp = with(density) { size.height.toDp() }
                        }
                )
            }

            // Full-screen liquid expand Note Editor
            NoteEditorOverlay(
                visible = noteEditorVisible,
                noteId = editingNoteId,
                initialSubjectId = noteEditorInitialSubjectId,
                sourceBounds = noteEditorSourceBounds,
                subjects = notesState.subjects,
                viewModel = notesViewModel,
                onStudyNote = { id ->
                    reviewViewModel.openReviewSetup(
                        source = ReviewSource.SingleNote(id),
                        preferredMode = ReviewMode.FLASHCARDS
                    )
                },
                onDismiss = { noteEditorVisible = false }
            )

            ReviewSourcePickerSheet(
                visible = reviewSourcePickerMode != null,
                mode = reviewSourcePickerMode ?: ReviewMode.FLASHCARDS,
                subjects = reviewHomeData.subjects,
                notes = reviewHomeData.notes,
                onSelectSource = { source ->
                    val mode = reviewSourcePickerMode ?: ReviewMode.FLASHCARDS
                    reviewSourcePickerMode = null
                    reviewViewModel.openReviewSetup(source = source, preferredMode = mode)
                },
                onDismissRequest = { reviewSourcePickerMode = null }
            )

            ExamModePickerSheet(
                visible = showExamModePicker,
                exams = reviewHomeData.exams,
                examNoteCounts = reviewHomeData.examNoteCounts,
                onSelectExam = { examId ->
                    showExamModePicker = false
                    reviewViewModel.openReviewSetup(
                        source = ReviewSource.Exam(examId),
                        preferredMode = ReviewMode.EXAM_MODE
                    )
                },
                onDismissRequest = { showExamModePicker = false }
            )

            ReviewLaunchSheet(
                preview = reviewSetupPreview,
                aiState = reviewAiState,
                isAiSupported = reviewViewModel.isAiSupported,
                onModeChange = reviewViewModel::updateSetupMode,
                onStartFlashcards = {
                    noteEditorVisible = false
                    reviewViewModel.startFlashcardsFromSetup()
                },
                onStartQuiz = { timerEnabled ->
                    noteEditorVisible = false
                    reviewViewModel.startQuizFromSetup(timerEnabled)
                },
                onGenerateWithAi = reviewViewModel::generateMoreWithAi,
                onSaveAiDrafts = reviewViewModel::saveAcceptedAiDrafts,
                onDismissAiDrafts = reviewViewModel::dismissAiDraftSheet,
                onDismissRequest = reviewViewModel::dismissReviewSetup
            )
        }
    }
}
