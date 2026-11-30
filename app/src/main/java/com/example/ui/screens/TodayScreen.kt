package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.ClassSessionWithSubject
import androidx.compose.material.icons.outlined.Timer
import com.example.ui.components.AddEditTaskSheet
import com.example.ui.components.ExamCountdownBadge
import com.example.ui.components.ExamWarmTint
import com.example.ui.components.GlassButton
import com.example.ui.components.GlassButtonStyle
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassSheet
import com.example.ui.components.GlassTaskCard
import com.example.ui.theme.G2Shape
import com.example.ui.theme.GlassShapes
import com.example.ui.theme.KasamaMotion
import com.example.ui.theme.LocalKasamaTheme
import com.example.ui.theme.accentGlassTile
import com.example.ui.theme.glassDisc
import com.example.ui.theme.glassPress
import com.example.ui.theme.glassRim
import com.example.ui.theme.glassTile
import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.local.ReminderPreferences
import com.example.data.local.ReminderPreferencesRepository
import com.example.notifications.NotificationChannels
import com.example.notifications.ReminderScheduler
import kotlinx.coroutines.launch
import com.example.ui.theme.subjectColorAt

@Composable
fun TodayScreen(
    viewModel: TodayViewModel,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
    activeTimerState: StudyTimerUiState? = null,
    onOpenStudyTimer: () -> Unit = {},
    onFocusTask: (Long) -> Unit = {},
    onOpenExams: () -> Unit = {},
    onNewNote: () -> Unit = {},
    onOpenReview: () -> Unit = {}
) {
    val theme = LocalKasamaTheme.current
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    val reminderRepo = remember(context) { ReminderPreferencesRepository(context.applicationContext) }
    val reminderPrefs by reminderRepo.preferences.collectAsStateWithLifecycle(
        initialValue = ReminderPreferences()
    )

    var hasNotificationPermission by remember {
        mutableStateOf(NotificationChannels.hasNotificationPermission(context))
    }
    var showPermissionRationaleSheet by remember { mutableStateOf(false) }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasNotificationPermission = NotificationChannels.hasNotificationPermission(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotificationPermission = granted
        if (granted) {
            ReminderScheduler.rescheduleAllAsync(context.applicationContext)
        }
    }

    LaunchedEffect(hasNotificationPermission, reminderPrefs.hasShownPermissionPrompt, reminderPrefs.classRemindersEnabled, reminderPrefs.dailySummaryEnabled) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !hasNotificationPermission &&
            !reminderPrefs.hasShownPermissionPrompt &&
            (reminderPrefs.classRemindersEnabled || reminderPrefs.dailySummaryEnabled)
        ) {
            showPermissionRationaleSheet = true
        }
    }

    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val subjects by viewModel.subjects.collectAsStateWithLifecycle()
    val profile by viewModel.profile.collectAsStateWithLifecycle()

    var showAddClassSheet by remember { mutableStateOf(false) }
    var editingClass by remember { mutableStateOf<ClassSessionWithSubject?>(null) }
    var showAddTaskSheet by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // 1. HEADER: greeting, full date, optional term progress pill
        item(key = "today_header") {
            TodayHeaderSection(
                greeting = state.greeting,
                fullDateLabel = state.fullDateLabel,
                termProgress = state.termProgress,
                modifier = Modifier.animateItem()
            )
        }

        if (!hasNotificationPermission &&
            reminderPrefs.hasShownPermissionPrompt &&
            (reminderPrefs.classRemindersEnabled || reminderPrefs.dailySummaryEnabled)
        ) {
            item(key = "today_notifications_denied_banner") {
                TodayNotificationDeniedBanner(
                    onOpenSettings = {
                        context.startActivity(
                            NotificationChannels.buildAppNotificationSettingsIntent(context)
                        )
                    },
                    modifier = Modifier.animateItem()
                )
            }
        }

        if (activeTimerState != null && (activeTimerState.isRunning || activeTimerState.hasStarted)) {
            item(key = "today_active_timer_banner") {
                TodayActiveTimerBanner(
                    timerState = activeTimerState,
                    onClick = onOpenStudyTimer,
                    modifier = Modifier.animateItem()
                )
            }
        }

        if (state.isLoading) {
            item(key = "today_loading_skeleton") {
                TodayLoadingPlaceholder(modifier = Modifier.animateItem())
            }
        } else {
            // 2. NOW AND NEXT HERO CARD (26 dp G2, accent-tinted)
            item(key = "today_hero_card") {
                NowAndNextHeroCard(
                    heroState = state.heroState,
                    modifier = Modifier.animateItem()
                )
            }

            // 2b. EXAM COMING UP (within 7 days)
            state.upcomingExam?.let { upcomingExam ->
                item(key = "today_exam_coming_up") {
                    ExamComingUpCard(
                        exam = upcomingExam,
                        onClick = onOpenExams,
                        modifier = Modifier.animateItem()
                    )
                }
            }

            // 3. QUICK ACTIONS (3 G2 12 dp tiles)
            item(key = "today_quick_actions") {
                QuickActionsRow(
                    onAddClass = { showAddClassSheet = true },
                    onAddTask = { showAddTaskSheet = true },
                    onNewNote = onNewNote,
                    modifier = Modifier.animateItem()
                )
            }

            // 4. TODAY'S CLASSES TIMELINE
            item(key = "today_classes_header") {
                Text(
                    text = "Today's classes",
                    style = MaterialTheme.typography.titleLarge,
                    color = theme.textPrimary,
                    modifier = Modifier
                        .animateItem()
                        .padding(horizontal = 4.dp)
                        .semantics { heading() }
                )
            }

            if (state.todayTimeline.isEmpty()) {
                item(key = "today_classes_empty") {
                    GlassCard(
                        modifier = Modifier
                            .animateItem()
                            .testTag("today_classes_empty_card")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .glassDisc(dark = theme.dark),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.EventAvailable,
                                    contentDescription = null,
                                    tint = theme.accentColor,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "No classes today",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = theme.textPrimary
                                )
                                Text(
                                    text = "Use Add class above or the Schedule tab to add sessions.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = theme.textSecondary
                                )
                            }
                        }
                    }
                }
            } else {
                itemsIndexed(
                    items = state.todayTimeline,
                    key = { _, entry -> entry.sessionWithSubject.session.id }
                ) { index, timelineItem ->
                    TimelineClassRow(
                        timelineItem = timelineItem,
                        isFirst = index == 0,
                        isLast = index == state.todayTimeline.lastIndex,
                        onClick = { editingClass = timelineItem.sessionWithSubject },
                        modifier = Modifier.animateItem()
                    )
                }
            }

            // 5. DUE SOON SECTION
            item(key = "today_due_soon") {
                DueSoonSection(
                    tasks = state.dueSoonTasks,
                    onTaskToggleComplete = { task ->
                        viewModel.toggleTaskCompleted(task.id, !task.isCompleted)
                    },
                    onTaskFocusClick = { task ->
                        onFocusTask(task.id)
                    },
                    onTaskClick = { task ->
                        onFocusTask(task.id)
                    },
                    modifier = Modifier.animateItem()
                )
            }

            // 6. STUDY STREAK COMPACT GLASS CARD
            item(key = "today_study_streak") {
                StudyStreakCard(
                    streakDays = state.studyStreakDays,
                    onClick = onOpenReview,
                    modifier = Modifier.animateItem()
                )
            }
        }
    }

    // Real Add / Edit Class Sheet wired to Room
    AddEditClassSheet(
        visible = showAddClassSheet || editingClass != null,
        editingItem = editingClass,
        initialWeekday = state.todayWeekday,
        subjects = subjects,
        profile = profile,
        onCheckOverlaps = viewModel::findOverlaps,
        onDismissRequest = {
            showAddClassSheet = false
            editingClass = null
        },
        onSave = { editingId, existingWeekday, existingSubjectId, isNewSubject, newSubjectName,
                   colorIndex, teacher, room, yearLevel, section, weekdays, startMin, endMin ->
            viewModel.saveClass(
                editingSessionId = editingId,
                existingWeekday = existingWeekday,
                existingSubjectId = existingSubjectId,
                isNewSubject = isNewSubject,
                newSubjectName = newSubjectName,
                subjectColorIndex = colorIndex,
                teacher = teacher,
                room = room,
                yearLevel = yearLevel,
                section = section,
                selectedWeekdays = weekdays,
                startMinutes = startMin,
                endMinutes = endMin
            )
            showAddClassSheet = false
            editingClass = null
        }
    )

    // Real Add Task Sheet wired to Room
    AddEditTaskSheet(
        visible = showAddTaskSheet,
        editingTask = null,
        subjects = subjects,
        onDismissRequest = { showAddTaskSheet = false },
        onSave = { title, subjectId, type, dueDateIso, dueTimeMinutes, priority, status, details, checklist, reminderTiming ->
            viewModel.saveTask(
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
            showAddTaskSheet = false
        }
    )

    NotificationPermissionRationaleSheet(
        visible = showPermissionRationaleSheet,
        onAllow = {
            showPermissionRationaleSheet = false
            scope.launch {
                reminderRepo.markPermissionPromptShown()
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        },
        onDismiss = {
            showPermissionRationaleSheet = false
            scope.launch {
                reminderRepo.markPermissionPromptShown()
            }
        }
    )
}

@Composable
private fun TodayNotificationDeniedBanner(
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val theme = LocalKasamaTheme.current
    GlassCard(
        modifier = modifier.testTag("today_notification_denied_banner"),
        contentPadding = PaddingValues(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .glassDisc(dark = theme.dark),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.NotificationsOff,
                    contentDescription = null,
                    tint = theme.accentColor,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "Notifications are off",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = theme.textPrimary
                )
                Text(
                    text = "Allow notifications in system settings to receive class reminders.",
                    style = MaterialTheme.typography.bodySmall,
                    color = theme.textSecondary
                )
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        GlassButton(
            onClick = onOpenSettings,
            style = GlassButtonStyle.Secondary,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("today_open_notification_settings")
        ) {
            Text("Open settings")
        }
    }
}

@Composable
private fun TodayActiveTimerBanner(
    timerState: StudyTimerUiState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val theme = LocalKasamaTheme.current
    GlassCard(
        onClick = onClick,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        modifier = modifier.testTag("today_active_timer_banner")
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
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "${timerState.phase.label} · ${formatCountdownMillis(timerState.remainingMillis)}",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = theme.textPrimary
                )
                Text(
                    text = timerState.selectedTask?.title ?: if (timerState.isRunning) "Timer running" else "Timer paused",
                    style = MaterialTheme.typography.bodySmall,
                    color = theme.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = "Open",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = theme.accentColor
            )
        }
    }
}

@Composable
private fun TodayHeaderSection(
    greeting: String,
    fullDateLabel: String,
    termProgress: TermProgress?,
    modifier: Modifier = Modifier
) {
    val theme = LocalKasamaTheme.current
    val pillShape = GlassShapes.Pill

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = greeting,
            style = MaterialTheme.typography.headlineLarge,
            color = theme.textPrimary,
            modifier = Modifier.testTag("today_greeting")
        )

        if (fullDateLabel.isNotBlank()) {
            Text(
                text = fullDateLabel,
                style = MaterialTheme.typography.bodyLarge,
                color = theme.textSecondary,
                modifier = Modifier.testTag("today_full_date")
            )
        }

        if (termProgress != null) {
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .glassTile(dark = theme.dark, pressed = false, shape = pillShape)
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = termProgress.label,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                    color = theme.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(6.dp)
                        .glassTile(dark = theme.dark, pressed = false, shape = pillShape)
                ) {
                    if (termProgress.fraction > 0f) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(termProgress.fraction.coerceIn(0.04f, 1f))
                                .fillMaxHeight()
                                .background(theme.accentColor, pillShape)
                                .clip(pillShape)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NowAndNextHeroCard(
    heroState: HeroClassState,
    modifier: Modifier = Modifier
) {
    val theme = LocalKasamaTheme.current
    val heroShape = remember { G2Shape(radius = 26.dp, power = 4f) }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .testTag("today_hero_card")
            .accentGlassTile(
                dark = theme.dark,
                accent = theme.accentColor,
                pressed = false,
                shape = heroShape
            )
            .padding(22.dp)
    ) {
        AnimatedContent(
            targetState = heroState,
            transitionSpec = {
                val enter = slideInVertically(
                    animationSpec = KasamaMotion.openTween(),
                    initialOffsetY = { it / 8 }
                ) + fadeIn(animationSpec = KasamaMotion.openTween())

                val exit = slideOutVertically(
                    animationSpec = KasamaMotion.closeTween(),
                    targetOffsetY = { -it / 8 }
                ) + fadeOut(animationSpec = KasamaMotion.closeTween())

                enter togetherWith exit
            },
            label = "nowAndNextTransition"
        ) { currentState ->
            when (currentState) {
                is HeroClassState.HappeningNow -> HeroNowContent(currentState)
                is HeroClassState.UpNext -> HeroUpNextContent(currentState)
                is HeroClassState.DoneForToday -> HeroDoneContent(currentState)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HeroNowContent(state: HeroClassState.HappeningNow) {
    val theme = LocalKasamaTheme.current
    val item = state.item
    val subjectColor = subjectColorAt(item.subject.colorIndex)
    val pillShape = GlassShapes.Pill

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .glassTile(dark = theme.dark, pressed = false, shape = pillShape)
                    .padding(horizontal = 12.dp, vertical = 4.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .background(subjectColor, GlassShapes.Disc)
                    )
                    Text(
                        text = "Now",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = if (theme.dark) Color.White else theme.accentColor
                    )
                }
            }
            Text(
                text = formatTimeRange(item.session.startMinutes, item.session.endMinutes),
                style = MaterialTheme.typography.bodySmall,
                color = theme.textSecondary
            )
        }

        Text(
            text = item.subject.name,
            fontSize = 24.sp,
            lineHeight = 30.sp,
            fontWeight = FontWeight.Bold,
            color = theme.textPrimary
        )

        val yearSection = listOfNotNull(
            item.session.yearLevel.takeIf { it.isNotBlank() },
            item.session.section.takeIf { it.isNotBlank() }
        ).joinToString(" · ")

        if (item.effectiveRoom.isNotBlank() || item.effectiveTeacher.isNotBlank() || yearSection.isNotBlank()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (item.effectiveRoom.isNotBlank()) {
                    HeroMetaPill(icon = Icons.Outlined.Place, text = item.effectiveRoom)
                }
                if (item.effectiveTeacher.isNotBlank()) {
                    HeroMetaPill(icon = Icons.Outlined.Person, text = item.effectiveTeacher)
                }
                if (yearSection.isNotBlank()) {
                    HeroMetaPill(icon = Icons.Outlined.School, text = yearSection)
                }
            }
        }

        // Live progress bar + time left
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(8.dp)
                    .glassTile(dark = theme.dark, pressed = false, shape = pillShape)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(state.progress.coerceIn(0.05f, 1f))
                        .fillMaxHeight()
                        .background(
                            if (theme.dark) Color.White.copy(alpha = 0.85f) else theme.accentColor,
                            pillShape
                        )
                        .clip(pillShape)
                )
            }
            Text(
                text = "${formatMinutesCompact(state.remainingMinutes)} left",
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                color = theme.textPrimary
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HeroUpNextContent(state: HeroClassState.UpNext) {
    val theme = LocalKasamaTheme.current
    val item = state.item
    val subjectColor = subjectColorAt(item.subject.colorIndex)
    val pillShape = GlassShapes.Pill

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .glassTile(dark = theme.dark, pressed = false, shape = pillShape)
                    .padding(horizontal = 12.dp, vertical = 4.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .background(subjectColor, GlassShapes.Disc)
                    )
                    Text(
                        text = "Up next",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = if (theme.dark) Color.White else theme.accentColor
                    )
                }
            }

            Box(
                modifier = Modifier
                    .glassTile(dark = theme.dark, pressed = false, shape = pillShape)
                    .padding(horizontal = 12.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "in ${formatMinutesCompact(state.minutesUntilStart)}",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                    color = theme.textPrimary
                )
            }
        }

        Text(
            text = item.subject.name,
            fontSize = 24.sp,
            lineHeight = 30.sp,
            fontWeight = FontWeight.Bold,
            color = theme.textPrimary
        )

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            HeroMetaPill(
                icon = Icons.Outlined.Schedule,
                text = formatTimeMinutes(item.session.startMinutes)
            )
            if (item.effectiveRoom.isNotBlank()) {
                HeroMetaPill(
                    icon = Icons.Outlined.Place,
                    text = item.effectiveRoom
                )
            }
        }
    }
}

@Composable
private fun HeroDoneContent(state: HeroClassState.DoneForToday) {
    val theme = LocalKasamaTheme.current
    val pillShape = GlassShapes.Pill

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .glassTile(dark = theme.dark, pressed = false, shape = pillShape)
                .padding(horizontal = 12.dp, vertical = 4.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Outlined.CheckCircle,
                    contentDescription = null,
                    tint = if (theme.dark) Color.White else theme.accentColor,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "All clear",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                    color = if (theme.dark) Color.White else theme.accentColor
                )
            }
        }

        Text(
            text = "You're done for today",
            fontSize = 22.sp,
            lineHeight = 28.sp,
            fontWeight = FontWeight.Bold,
            color = theme.textPrimary
        )

        Text(
            text = state.nextSchoolDayLabel ?: "No upcoming classes scheduled yet.",
            style = MaterialTheme.typography.bodyLarge,
            color = theme.textSecondary
        )
    }
}

@Composable
private fun HeroMetaPill(
    icon: ImageVector,
    text: String
) {
    val theme = LocalKasamaTheme.current
    Row(
        modifier = Modifier
            .glassTile(dark = theme.dark, pressed = false, shape = GlassShapes.Pill)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = theme.textSecondary,
            modifier = Modifier.size(14.dp)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = theme.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ExamComingUpCard(
    exam: UpcomingExamPreview,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val theme = LocalKasamaTheme.current
    val subjectColor = subjectColorAt(exam.subjectColorIndex)
    val badgeTint = if (exam.isWarmTinted) ExamWarmTint else theme.accentColor
    val pillShape = GlassShapes.Pill

    GlassCard(
        onClick = onClick,
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
        modifier = modifier.testTag("today_exam_coming_up_card")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .accentGlassTile(
                                dark = theme.dark,
                                accent = badgeTint,
                                pressed = false,
                                shape = pillShape
                            )
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "Exam coming up",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = if (theme.dark) Color.White else badgeTint
                        )
                    }

                    if (exam.subjectName.isNotBlank()) {
                        Row(
                            modifier = Modifier
                                .glassTile(dark = theme.dark, pressed = false, shape = pillShape)
                                .padding(horizontal = 9.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .background(subjectColor, GlassShapes.Disc)
                            )
                            Text(
                                text = exam.subjectName,
                                style = MaterialTheme.typography.bodySmall,
                                color = theme.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Text(
                    text = exam.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = theme.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                val metaText = listOfNotNull(
                    exam.dateTimeLine.takeIf { it.isNotBlank() },
                    exam.room.takeIf { it.isNotBlank() }
                ).joinToString(" · ")
                if (metaText.isNotBlank()) {
                    Text(
                        text = metaText,
                        style = MaterialTheme.typography.bodySmall,
                        color = theme.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (exam.coverage.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        exam.coverage.forEach { topic ->
                            Box(
                                modifier = Modifier
                                    .glassTile(dark = theme.dark, pressed = false, shape = pillShape)
                                    .padding(horizontal = 9.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = topic,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = theme.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            ExamCountdownBadge(
                daysUntil = exam.daysUntil,
                countdownLabel = exam.countdownLabel,
                ringProgress = exam.ringProgress,
                isWarmTinted = exam.isWarmTinted,
                timeLabel = exam.countdownTimeLabel,
                size = 76.dp,
                modifier = Modifier.testTag("today_exam_countdown_badge")
            )
        }
    }
}

@Composable
private fun QuickActionsRow(
    onAddClass: () -> Unit,
    onAddTask: () -> Unit,
    onNewNote: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        QuickActionTile(
            icon = Icons.Outlined.Add,
            label = "Add class",
            onClick = onAddClass,
            modifier = Modifier
                .weight(1f)
                .testTag("quick_action_add_class")
        )
        QuickActionTile(
            icon = Icons.Outlined.TaskAlt,
            label = "Add task",
            onClick = onAddTask,
            modifier = Modifier
                .weight(1f)
                .testTag("quick_action_add_task")
        )
        QuickActionTile(
            icon = Icons.Outlined.EditNote,
            label = "New note",
            onClick = onNewNote,
            modifier = Modifier
                .weight(1f)
                .testTag("quick_action_new_note")
        )
    }
}

@Composable
private fun QuickActionTile(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val theme = LocalKasamaTheme.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val shape = GlassShapes.TileSmall

    Column(
        modifier = modifier
            .defaultMinSize(minHeight = 68.dp)
            .minimumInteractiveComponentSize()
            .glassPress(
                interactionSource = interactionSource,
                shape = shape,
                accentColor = theme.accentColor,
                role = Role.Button,
                onClick = onClick
            )
            .glassTile(
                dark = theme.dark,
                pressed = isPressed,
                radius = 12.dp,
                power = 4f
            )
            .padding(horizontal = 8.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = theme.accentColor,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
            color = theme.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TimelineClassRow(
    timelineItem: TimelineClassItem,
    isFirst: Boolean,
    isLast: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val theme = LocalKasamaTheme.current
    val item = timelineItem.sessionWithSubject
    val subjectColor = subjectColorAt(item.subject.colorIndex)
    val lineColor = glassRim(theme.dark)
    val accent = theme.accentColor
    val barShape = remember { G2Shape(radius = 4.dp, power = 4f) }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Vertical timeline rail + circular glass dot
        Box(
            modifier = Modifier
                .width(22.dp)
                .fillMaxHeight(),
            contentAlignment = Alignment.TopCenter
        ) {
            // Top connector segment
            if (!isFirst) {
                Box(
                    modifier = Modifier
                        .width(1.5.dp)
                        .height(18.dp)
                        .background(lineColor)
                )
            }
            // Bottom connector segment
            if (!isLast) {
                Box(
                    modifier = Modifier
                        .padding(top = 24.dp)
                        .width(1.5.dp)
                        .fillMaxHeight()
                        .background(lineColor)
                )
            }

            // Timeline dot
            Box(
                modifier = Modifier
                    .padding(top = 14.dp)
                    .size(14.dp)
                    .then(
                        if (timelineItem.isCurrent) {
                            Modifier.drawBehind {
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(
                                            accent.copy(alpha = 0.55f),
                                            accent.copy(alpha = 0f)
                                        )
                                    ),
                                    radius = size.maxDimension * 1.15f
                                )
                            }
                        } else {
                            Modifier
                        }
                    )
                    .then(
                        if (timelineItem.isCurrent) {
                            Modifier
                                .background(accent, GlassShapes.Disc)
                                .border(1.dp, Color.White.copy(alpha = 0.85f), GlassShapes.Disc)
                        } else {
                            Modifier.glassDisc(dark = theme.dark)
                        }
                    )
                    .alpha(if (timelineItem.isPast) 0.55f else 1f),
                contentAlignment = Alignment.Center
            ) {
                if (timelineItem.isPast) {
                    Icon(
                        imageVector = Icons.Outlined.Check,
                        contentDescription = "Completed",
                        tint = theme.textPrimary,
                        modifier = Modifier.size(9.dp)
                    )
                }
            }
        }

        // Smaller compact class glass card
        GlassCard(
            modifier = Modifier
                .weight(1f)
                .alpha(if (timelineItem.isPast) 0.55f else 1f)
                .testTag("today_timeline_card_${item.session.id}"),
            contentPadding = PaddingValues(14.dp),
            onClick = onClick
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .fillMaxHeight()
                        .background(subjectColor, barShape)
                        .clip(barShape)
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = item.subject.name,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = theme.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (timelineItem.isPast) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.Outlined.Check,
                                contentDescription = "Completed",
                                tint = theme.textSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    Text(
                        text = formatTimeRange(item.session.startMinutes, item.session.endMinutes),
                        style = MaterialTheme.typography.bodySmall,
                        color = theme.textSecondary
                    )

                    val yearSection = listOfNotNull(
                        item.session.yearLevel.takeIf { it.isNotBlank() },
                        item.session.section.takeIf { it.isNotBlank() }
                    ).joinToString(" · ")

                    if (item.effectiveRoom.isNotBlank() || yearSection.isNotBlank() || item.effectiveTeacher.isNotBlank()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (item.effectiveRoom.isNotBlank()) {
                                TimelineMiniPill(Icons.Outlined.Place, item.effectiveRoom)
                            }
                            if (yearSection.isNotBlank()) {
                                TimelineMiniPill(Icons.Outlined.School, yearSection)
                            }
                            if (item.effectiveTeacher.isNotBlank()) {
                                TimelineMiniPill(Icons.Outlined.Person, item.effectiveTeacher)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TimelineMiniPill(
    icon: ImageVector,
    text: String
) {
    val theme = LocalKasamaTheme.current
    Row(
        modifier = Modifier
            .glassTile(dark = theme.dark, pressed = false, shape = GlassShapes.Pill)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = theme.textSecondary,
            modifier = Modifier.size(12.dp)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = theme.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun DueSoonSection(
    tasks: List<DueTaskPreview>,
    modifier: Modifier = Modifier,
    onTaskClick: (DueTaskPreview) -> Unit = {},
    onTaskFocusClick: ((DueTaskPreview) -> Unit)? = null,
    onTaskToggleComplete: ((DueTaskPreview) -> Unit)? = null
) {
    val theme = LocalKasamaTheme.current

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Due soon",
            style = MaterialTheme.typography.titleLarge,
            color = theme.textPrimary,
            modifier = Modifier
                .padding(horizontal = 4.dp)
                .semantics { heading() }
        )

        if (tasks.isEmpty()) {
            GlassCard(
                modifier = Modifier.testTag("today_due_soon_empty_card")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .glassDisc(dark = theme.dark),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.TaskAlt,
                            contentDescription = null,
                            tint = theme.accentColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Text(
                        text = "Nothing due. Add tasks in the Tasks tab.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = theme.textSecondary,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                tasks.take(3).forEach { task ->
                    GlassTaskCard(
                        title = task.title,
                        dueLabel = task.dueLabel,
                        subjectName = task.subjectName,
                        subjectColorIndex = task.subjectColorIndex,
                        kindLabel = task.kindLabel,
                        priority = task.priority,
                        checklistDone = task.checklistDone,
                        checklistTotal = task.checklistTotal,
                        isCompleted = task.isCompleted,
                        isOverdue = task.isOverdue,
                        onToggleComplete = onTaskToggleComplete?.let { callback ->
                            { callback(task) }
                        },
                        onFocusClick = onTaskFocusClick?.let { callback ->
                            { callback(task) }
                        },
                        onClick = { onTaskClick(task) },
                        modifier = Modifier.testTag("due_soon_task_card_${task.id}")
                    )
                }
            }
        }
    }
}

@Composable
private fun StudyStreakCard(
    streakDays: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val theme = LocalKasamaTheme.current
    val hasStreak = streakDays > 0
    val streakTitle = when {
        streakDays <= 0 -> "Start your study streak"
        streakDays == 1 -> "1 day study streak"
        else -> "$streakDays day study streak"
    }
    val streakSubtitle = if (hasStreak) {
        "Keep reviewing flashcards or quizzes each day"
    } else {
        "Tap to review flashcards from your notes"
    }

    GlassCard(
        onClick = onClick,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        modifier = modifier.testTag("today_study_streak_card")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .glassDisc(
                        dark = theme.dark,
                        accentTint = if (hasStreak) ExamWarmTint else theme.accentColor
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.LocalFireDepartment,
                    contentDescription = null,
                    tint = if (theme.dark) Color.White else if (hasStreak) ExamWarmTint else theme.accentColor,
                    modifier = Modifier.size(21.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = streakTitle,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = theme.textPrimary
                )
                Text(
                    text = streakSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = theme.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = "Review",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = theme.accentColor
            )
        }
    }
}

@Composable
private fun TodayLoadingPlaceholder(
    modifier: Modifier = Modifier
) {
    val theme = LocalKasamaTheme.current
    val pulseTransition = rememberInfiniteTransition(label = "todaySkeletonPulse")
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.70f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1_100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "skeletonAlpha"
    )
    val barColor = if (theme.dark) {
        Color.White.copy(alpha = 0.14f * pulseAlpha / 0.5f)
    } else {
        Color.Black.copy(alpha = 0.08f * pulseAlpha / 0.5f)
    }
    val heroShape = remember { G2Shape(radius = 26.dp, power = 4f) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(148.dp)
                .accentGlassTile(dark = theme.dark, accent = theme.accentColor, shape = heroShape)
                .padding(22.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(
                    modifier = Modifier
                        .width(72.dp)
                        .height(22.dp)
                        .background(barColor, GlassShapes.Pill)
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.65f)
                        .height(26.dp)
                        .background(barColor, GlassShapes.TileSmall)
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.45f)
                        .height(18.dp)
                        .background(barColor, GlassShapes.TileSmall)
                )
            }
        }

        GlassCard {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.55f)
                        .height(20.dp)
                        .background(barColor, GlassShapes.TileSmall)
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.80f)
                        .height(16.dp)
                        .background(barColor, GlassShapes.TileSmall)
                )
            }
        }
    }
}

private fun formatMinutesCompact(minutes: Int): String {
    val clamped = minutes.coerceAtLeast(1)
    val hours = clamped / 60
    val mins = clamped % 60
    return when {
        hours > 0 && mins > 0 -> "$hours h $mins min"
        hours > 0 -> "$hours h"
        else -> "$mins min"
    }
}
