package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.LinkOff
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.SkipNext
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.PomodoroPhase
import com.example.data.local.StudySessionEntity
import com.example.data.local.TaskPriority
import com.example.ui.components.AddEditTaskSheet
import com.example.ui.components.GlassButton
import com.example.ui.components.GlassButtonStyle
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassIconButton
import com.example.ui.components.GlassSegmentOption
import com.example.ui.components.GlassSegmentedControl
import com.example.ui.components.GlassSheet
import com.example.ui.components.GlassSnackbar
import com.example.ui.components.GlassSwitch
import com.example.ui.theme.G2Shape
import com.example.ui.theme.GlassShapes
import com.example.ui.theme.KasamaMotion
import com.example.ui.theme.LocalKasamaTheme
import com.example.ui.theme.accentGlassTile
import com.example.ui.theme.glassDisc
import com.example.ui.theme.glassRim
import com.example.ui.theme.glassTile
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun StudyTimerScreen(
    viewModel: StudyTimerViewModel,
    contentPadding: PaddingValues,
    bottomBarHeightPadding: Dp,
    showSettingsSheet: Boolean,
    onDismissSettingsSheet: () -> Unit,
    modifier: Modifier = Modifier
) {
    val theme = LocalKasamaTheme.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    var showTaskPickerSheet by remember { mutableStateOf(false) }
    var showNewTaskSheet by remember { mutableStateOf(false) }

    LaunchedEffect(state.completionBanner) {
        if (state.completionBanner != null) {
            delay(4_000)
            viewModel.dismissCompletionBanner()
        }
    }

    val phaseOptions = remember {
        listOf(
            GlassSegmentOption(PomodoroPhase.FOCUS, "Focus", "pomodoro_phase_focus"),
            GlassSegmentOption(PomodoroPhase.SHORT_BREAK, "Short", "pomodoro_phase_short"),
            GlassSegmentOption(PomodoroPhase.LONG_BREAK, "Long", "pomodoro_phase_long")
        )
    }

    val presetOptions = remember {
        listOf(
            GlassSegmentOption(15, "15 min", "pomodoro_preset_15"),
            GlassSegmentOption(25, "25 min", "pomodoro_preset_25"),
            GlassSegmentOption(45, "45 min", "pomodoro_preset_45"),
            GlassSegmentOption(50, "50 min", "pomodoro_preset_50")
        )
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = contentPadding,
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Phase selector
            item(key = "pomodoro_phase_selector") {
                GlassSegmentedControl(
                    options = phaseOptions,
                    selectedValue = state.phase,
                    onSelect = viewModel::selectPhase,
                    modifier = Modifier
                        .animateItem()
                        .testTag("pomodoro_phase_segmented")
                )
            }

            // Hero Timer Dial Card (26 dp G2, accent-tinted)
            item(key = "pomodoro_hero_dial") {
                PomodoroHeroDialCard(
                    state = state,
                    presetOptions = presetOptions,
                    onStartOrPause = viewModel::startOrPause,
                    onReset = viewModel::resetTimer,
                    onSkip = viewModel::skipPhase,
                    onSelectPreset = viewModel::selectFocusPreset,
                    modifier = Modifier.animateItem()
                )
            }

            // Linked Task Card
            item(key = "pomodoro_linked_task_header") {
                Text(
                    text = "Focusing on",
                    style = MaterialTheme.typography.titleLarge,
                    color = theme.textPrimary,
                    modifier = Modifier
                        .animateItem()
                        .padding(horizontal = 4.dp)
                        .semantics { heading() }
                )
            }

            item(key = "pomodoro_linked_task") {
                val linkedTask = state.selectedTask
                val taskSummary = linkedTask?.let { state.taskFocusSummaries[it.id] }
                GlassCard(
                    onClick = { showTaskPickerSheet = true },
                    modifier = Modifier
                        .animateItem()
                        .testTag("pomodoro_linked_task_card")
                ) {
                    if (linkedTask == null) {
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
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "No task linked",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = theme.textPrimary
                                )
                                Text(
                                    text = "Tap to pick a task from your list and track focus time against it.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = theme.textSecondary
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        GlassButton(
                            onClick = { showTaskPickerSheet = true },
                            style = GlassButtonStyle.Secondary,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pomodoro_pick_task_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.SwapHoriz,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Text("Choose a task")
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .glassDisc(dark = theme.dark),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (linkedTask.isCompleted) {
                                        Icons.Outlined.CheckCircle
                                    } else {
                                        Icons.Outlined.Timer
                                    },
                                    contentDescription = null,
                                    tint = theme.accentColor,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = linkedTask.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = theme.textPrimary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val metaParts = buildList {
                                    add("${TaskPriority.fromValue(linkedTask.priority).label} priority")
                                    if (taskSummary != null && taskSummary.completedCount > 0) {
                                        add("${taskSummary.completedCount} sessions · ${taskSummary.totalFocusMinutes} min")
                                    }
                                }
                                Text(
                                    text = metaParts.joinToString(" · "),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = theme.textSecondary
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            GlassButton(
                                onClick = { showTaskPickerSheet = true },
                                style = GlassButtonStyle.Secondary,
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("pomodoro_change_task_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.SwapHoriz,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text("Change")
                            }
                            if (!linkedTask.isCompleted) {
                                GlassButton(
                                    onClick = viewModel::markSelectedTaskCompleted,
                                    style = GlassButtonStyle.Primary,
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("pomodoro_complete_task_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Check,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text("Mark done")
                                }
                            }
                        }
                    }
                }
            }

            // Today's Progress Summary
            item(key = "pomodoro_today_stats") {
                Row(
                    modifier = Modifier
                        .animateItem()
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    GlassCard(
                        modifier = Modifier
                            .weight(1f)
                            .testTag("pomodoro_stat_sessions")
                    ) {
                        Text(
                            text = "Sessions today",
                            style = MaterialTheme.typography.bodySmall,
                            color = theme.textSecondary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = state.todayCompletedRounds.toString(),
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                            color = theme.textPrimary
                        )
                    }
                    GlassCard(
                        modifier = Modifier
                            .weight(1f)
                            .testTag("pomodoro_stat_minutes")
                    ) {
                        Text(
                            text = "Focus time today",
                            style = MaterialTheme.typography.bodySmall,
                            color = theme.textSecondary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = formatMinutesTotal(state.todayFocusMinutes),
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                            color = theme.textPrimary
                        )
                    }
                }
            }

            if (state.todaySessions.isNotEmpty()) {
                item(key = "pomodoro_recent_header") {
                    Text(
                        text = "Today's log",
                        style = MaterialTheme.typography.titleMedium,
                        color = theme.textPrimary,
                        modifier = Modifier
                            .animateItem()
                            .padding(horizontal = 4.dp)
                            .semantics { heading() }
                    )
                }

                items(
                    items = state.todaySessions.take(8),
                    key = { "study_log_${it.id}" }
                ) { session ->
                    StudySessionLogRow(
                        session = session,
                        modifier = Modifier.animateItem()
                    )
                }
            }
        }

        GlassSnackbar(
            visible = state.completionBanner != null,
            message = state.completionBanner.orEmpty(),
            actionLabel = "OK",
            onActionClick = viewModel::dismissCompletionBanner,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 16.dp)
                .padding(bottom = bottomBarHeightPadding + 14.dp)
        )
    }

    // Task Picker Sheet
    GlassSheet(
        visible = showTaskPickerSheet,
        onDismissRequest = { showTaskPickerSheet = false },
        title = "Link a task"
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                GlassButton(
                    onClick = {
                        viewModel.selectTask(null)
                        showTaskPickerSheet = false
                    },
                    style = GlassButtonStyle.Secondary,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("pomodoro_free_study_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.LinkOff,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Text("Free study")
                }
                GlassButton(
                    onClick = {
                        showTaskPickerSheet = false
                        showNewTaskSheet = true
                    },
                    style = GlassButtonStyle.Primary,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("pomodoro_new_task_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Text("New task")
                }
            }

            if (state.activeTasks.isEmpty()) {
                GlassCard(contentPadding = PaddingValues(16.dp)) {
                    Text(
                        text = "No active tasks yet. Tap \"New task\" to add one right now.",
                        style = MaterialTheme.typography.bodySmall,
                        color = theme.textSecondary
                    )
                }
            } else {
                state.activeTasks.take(8).forEach { task ->
                    val isSelected = state.selectedTask?.id == task.id
                    val summary = state.taskFocusSummaries[task.id]
                    GlassCard(
                        onClick = {
                            viewModel.selectTask(task.id)
                            showTaskPickerSheet = false
                        },
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                        modifier = Modifier.testTag("pomodoro_task_option_${task.id}")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = task.title,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = theme.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val subtitle = buildList {
                                    add(TaskPriority.fromValue(task.priority).label)
                                    if (summary != null && summary.completedCount > 0) {
                                        add("${summary.completedCount} · ${summary.totalFocusMinutes} min")
                                    }
                                }.joinToString(" · ")
                                Text(
                                    text = subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = theme.textSecondary
                                )
                            }
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Outlined.CheckCircle,
                                    contentDescription = "Selected",
                                    tint = theme.accentColor,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Quick add task directly from Study Timer
    AddEditTaskSheet(
        visible = showNewTaskSheet,
        editingTask = null,
        subjects = state.subjects,
        onDismissRequest = { showNewTaskSheet = false },
        onSave = { title, subjectId, type, dueDateIso, dueTimeMinutes, priority, status, details, checklist, reminderTiming ->
            viewModel.createAndSelectTask(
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
            showNewTaskSheet = false
        }
    )

    // Pomodoro Interval & Automation Settings Sheet
    PomodoroSettingsSheet(
        visible = showSettingsSheet,
        initialFocusMinutes = state.preferences.focusMinutes,
        initialShortBreakMinutes = state.preferences.shortBreakMinutes,
        initialLongBreakMinutes = state.preferences.longBreakMinutes,
        initialRounds = state.preferences.roundsBeforeLongBreak,
        initialAutoBreak = state.preferences.autoStartBreak,
        initialAutoFocus = state.preferences.autoStartNextFocus,
        initialNotify = state.preferences.notifyOnComplete,
        onDismissRequest = onDismissSettingsSheet,
        onSave = { focus, shortBreak, longBreak, rounds, autoBreak, autoFocus, notify ->
            viewModel.updateSettings(
                focusMinutes = focus,
                shortBreakMinutes = shortBreak,
                longBreakMinutes = longBreak,
                roundsBeforeLongBreak = rounds,
                autoStartBreak = autoBreak,
                autoStartNextFocus = autoFocus,
                notifyOnComplete = notify
            )
            onDismissSettingsSheet()
        }
    )
}

@Composable
private fun PomodoroHeroDialCard(
    state: StudyTimerUiState,
    presetOptions: List<GlassSegmentOption<Int>>,
    onStartOrPause: () -> Unit,
    onReset: () -> Unit,
    onSkip: () -> Unit,
    onSelectPreset: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val theme = LocalKasamaTheme.current
    val heroShape = remember { G2Shape(radius = 26.dp, power = 4f) }
    val animatedProgress by animateFloatAsState(
        targetValue = state.progress.coerceIn(0f, 1f),
        animationSpec = KasamaMotion.liquidSpring(),
        label = "pomodoroDialProgress"
    )
    val phaseAccent = when (state.phase) {
        PomodoroPhase.FOCUS -> theme.accentColor
        PomodoroPhase.SHORT_BREAK -> Color(0xFF30C48D)
        PomodoroPhase.LONG_BREAK -> Color(0xFF8B7DFF)
    }
    val trackColor = if (theme.dark) {
        Color.White.copy(alpha = 0.14f)
    } else {
        Color.Black.copy(alpha = 0.08f)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .testTag("pomodoro_hero_card")
            .accentGlassTile(
                dark = theme.dark,
                accent = phaseAccent,
                pressed = false,
                shape = heroShape
            )
            .padding(22.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Top bar inside card: phase pill + cycle dots
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .glassTile(dark = theme.dark, pressed = false, shape = GlassShapes.Pill)
                        .padding(horizontal = 12.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = state.phase.label,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = if (theme.dark) Color.White else phaseAccent
                    )
                }

                // Cycle round dots
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val totalRounds = state.preferences.roundsBeforeLongBreak.coerceIn(2, 6)
                    for (idx in 0 until totalRounds) {
                        val filled = idx < state.completedRoundsInCycle
                        val activeNow = idx == state.completedRoundsInCycle && state.phase == PomodoroPhase.FOCUS
                        Box(
                            modifier = Modifier
                                .size(if (activeNow) 10.dp else 8.dp)
                                .then(
                                    when {
                                        filled -> Modifier.background(phaseAccent, GlassShapes.Disc)
                                        activeNow -> Modifier
                                            .background(phaseAccent.copy(alpha = 0.35f), GlassShapes.Disc)
                                            .border(1.dp, phaseAccent, GlassShapes.Disc)
                                        else -> Modifier.background(trackColor, GlassShapes.Disc)
                                    }
                                )
                        )
                    }
                }
            }

            // Circular liquid glass dial
            Box(
                modifier = Modifier.size(216.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokeWidth = 14.dp.toPx()
                    val inset = strokeWidth / 2f + 6.dp.toPx()
                    val arcSize = Size(
                        width = (size.width - inset * 2f).coerceAtLeast(1f),
                        height = (size.height - inset * 2f).coerceAtLeast(1f)
                    )
                    val topLeft = Offset(inset, inset)

                    drawArc(
                        color = trackColor,
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                    )

                    val sweep = (animatedProgress * 360f).coerceIn(0f, 360f)
                    if (sweep > 0.5f) {
                        drawArc(
                            brush = Brush.sweepGradient(
                                colors = listOf(
                                    phaseAccent.copy(alpha = 0.72f),
                                    phaseAccent,
                                    Color.White.copy(alpha = if (theme.dark) 0.92f else 0.8f),
                                    phaseAccent
                                )
                            ),
                            startAngle = -90f,
                            sweepAngle = sweep,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                        )

                        val angleRad = Math.toRadians((-90f + sweep).toDouble())
                        val radius = arcSize.width / 2f
                        val cx = size.width / 2f + (radius * cos(angleRad)).toFloat()
                        val cy = size.height / 2f + (radius * sin(angleRad)).toFloat()
                        drawCircle(
                            color = phaseAccent.copy(alpha = 0.32f),
                            radius = strokeWidth * 0.95f,
                            center = Offset(cx, cy)
                        )
                        drawCircle(
                            color = Color.White,
                            radius = strokeWidth * 0.36f,
                            center = Offset(cx, cy)
                        )
                    }
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = formatCountdownMillis(state.remainingMillis),
                        style = TextStyle(
                            fontSize = 46.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-1).sp,
                            fontFeatureSettings = "tnum"
                        ),
                        color = theme.textPrimary,
                        modifier = Modifier.testTag("pomodoro_countdown_text")
                    )
                    Text(
                        text = when {
                            state.isRunning -> "Stay focused"
                            state.hasStarted -> "Paused"
                            else -> "${state.totalDurationMillis / 60_000L} min interval"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = theme.textSecondary
                    )
                }
            }

            // Focus duration presets (visible when in Focus phase and ready)
            AnimatedVisibility(
                visible = state.phase == PomodoroPhase.FOCUS && !state.isRunning && !state.hasStarted,
                enter = expandVertically(KasamaMotion.openTween()) + fadeIn(KasamaMotion.openTween()),
                exit = shrinkVertically(KasamaMotion.closeTween()) + fadeOut(KasamaMotion.closeTween())
            ) {
                GlassSegmentedControl(
                    options = presetOptions,
                    selectedValue = state.preferences.focusMinutes,
                    onSelect = onSelectPreset,
                    modifier = Modifier.testTag("pomodoro_preset_segmented")
                )
            }

            // Controls Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlassIconButton(
                    onClick = onReset,
                    contentDescription = "Reset timer",
                    modifier = Modifier.testTag("pomodoro_reset_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                }

                GlassButton(
                    onClick = onStartOrPause,
                    style = GlassButtonStyle.Primary,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("pomodoro_start_pause_button")
                ) {
                    Icon(
                        imageVector = if (state.isRunning) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = when {
                            state.isRunning -> "Pause"
                            state.hasStarted -> "Resume"
                            else -> "Start ${state.phase.label.lowercase()}"
                        }
                    )
                }

                GlassIconButton(
                    onClick = onSkip,
                    contentDescription = "Skip to next interval",
                    modifier = Modifier.testTag("pomodoro_skip_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.SkipNext,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun StudySessionLogRow(
    session: StudySessionEntity,
    modifier: Modifier = Modifier
) {
    val theme = LocalKasamaTheme.current
    val phase = remember(session.phase) { PomodoroPhase.fromKey(session.phase) }
    val timeText = remember(session.completedAtMillis) {
        Instant.ofEpochMilli(session.completedAtMillis)
            .atZone(ZoneId.systemDefault())
            .format(DateTimeFormatter.ofPattern("h:mm a", Locale.getDefault()))
    }

    GlassCard(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 12.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = if (session.taskTitleSnapshot.isNotBlank()) {
                        session.taskTitleSnapshot
                    } else {
                        "${phase.label} session"
                    },
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = theme.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${phase.label} · $timeText",
                    style = MaterialTheme.typography.bodySmall,
                    color = theme.textSecondary
                )
            }
            Box(
                modifier = Modifier
                    .glassTile(dark = theme.dark, pressed = false, shape = GlassShapes.Pill)
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Text(
                    text = "${session.durationMinutes} min",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                    color = theme.textPrimary
                )
            }
        }
    }
}

@Composable
private fun PomodoroSettingsSheet(
    visible: Boolean,
    initialFocusMinutes: Int,
    initialShortBreakMinutes: Int,
    initialLongBreakMinutes: Int,
    initialRounds: Int,
    initialAutoBreak: Boolean,
    initialAutoFocus: Boolean,
    initialNotify: Boolean,
    onDismissRequest: () -> Unit,
    onSave: (
        focusMinutes: Int,
        shortBreakMinutes: Int,
        longBreakMinutes: Int,
        rounds: Int,
        autoBreak: Boolean,
        autoFocus: Boolean,
        notify: Boolean
    ) -> Unit
) {
    var focusMinutes by remember(visible, initialFocusMinutes) { mutableIntStateOf(initialFocusMinutes) }
    var shortBreakMinutes by remember(visible, initialShortBreakMinutes) { mutableIntStateOf(initialShortBreakMinutes) }
    var longBreakMinutes by remember(visible, initialLongBreakMinutes) { mutableIntStateOf(initialLongBreakMinutes) }
    var rounds by remember(visible, initialRounds) { mutableIntStateOf(initialRounds) }
    var autoBreak by remember(visible, initialAutoBreak) { mutableStateOf(initialAutoBreak) }
    var autoFocus by remember(visible, initialAutoFocus) { mutableStateOf(initialAutoFocus) }
    var notify by remember(visible, initialNotify) { mutableStateOf(initialNotify) }

    GlassSheet(
        visible = visible,
        onDismissRequest = onDismissRequest,
        title = "Timer intervals"
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            IntervalStepperRow(
                label = "Focus interval",
                valueLabel = "$focusMinutes min",
                onDecrement = { focusMinutes = (focusMinutes - 5).coerceAtLeast(5) },
                onIncrement = { focusMinutes = (focusMinutes + 5).coerceAtMost(90) }
            )
            IntervalStepperRow(
                label = "Short break",
                valueLabel = "$shortBreakMinutes min",
                onDecrement = { shortBreakMinutes = (shortBreakMinutes - 1).coerceAtLeast(1) },
                onIncrement = { shortBreakMinutes = (shortBreakMinutes + 1).coerceAtMost(30) }
            )
            IntervalStepperRow(
                label = "Long break",
                valueLabel = "$longBreakMinutes min",
                onDecrement = { longBreakMinutes = (longBreakMinutes - 5).coerceAtLeast(5) },
                onIncrement = { longBreakMinutes = (longBreakMinutes + 5).coerceAtMost(60) }
            )
            IntervalStepperRow(
                label = "Rounds before long break",
                valueLabel = "$rounds",
                onDecrement = { rounds = (rounds - 1).coerceAtLeast(2) },
                onIncrement = { rounds = (rounds + 1).coerceAtMost(6) }
            )

            SettingsSwitchRow(
                label = "Auto-start breaks",
                checked = autoBreak,
                onCheckedChange = { autoBreak = it }
            )
            SettingsSwitchRow(
                label = "Auto-start next focus",
                checked = autoFocus,
                onCheckedChange = { autoFocus = it }
            )
            SettingsSwitchRow(
                label = "Completion alert notification",
                checked = notify,
                onCheckedChange = { notify = it }
            )

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                GlassButton(
                    onClick = onDismissRequest,
                    style = GlassButtonStyle.Secondary,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Cancel")
                }
                GlassButton(
                    onClick = {
                        onSave(
                            focusMinutes,
                            shortBreakMinutes,
                            longBreakMinutes,
                            rounds,
                            autoBreak,
                            autoFocus,
                            notify
                        )
                    },
                    style = GlassButtonStyle.Primary,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("pomodoro_settings_save")
                ) {
                    Text("Save")
                }
            }
        }
    }
}

@Composable
private fun IntervalStepperRow(
    label: String,
    valueLabel: String,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit
) {
    val theme = LocalKasamaTheme.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .glassTile(dark = theme.dark, pressed = false, shape = GlassShapes.TileSmall)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = theme.textPrimary,
            modifier = Modifier.weight(1f)
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            GlassIconButton(
                onClick = onDecrement,
                contentDescription = "Decrease $label"
            ) {
                Icon(
                    imageVector = Icons.Outlined.Remove,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = valueLabel,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = theme.textPrimary,
                modifier = Modifier.width(56.dp)
            )
            GlassIconButton(
                onClick = onIncrement,
                contentDescription = "Increase $label"
            ) {
                Icon(
                    imageVector = Icons.Outlined.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val theme = LocalKasamaTheme.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .glassTile(dark = theme.dark, pressed = false, shape = GlassShapes.TileSmall)
            .padding(horizontal = 14.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = theme.textPrimary,
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp)
        )
        GlassSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            accessibilityLabel = label
        )
    }
}

fun formatCountdownMillis(millis: Long): String {
    val totalSeconds = ((millis + 999L) / 1_000L).coerceAtLeast(0L)
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return "${minutes.toString().padStart(2, '0')}:${seconds.toString().padStart(2, '0')}"
}

private fun formatMinutesTotal(minutes: Int): String {
    if (minutes < 60) return "$minutes min"
    val h = minutes / 60
    val m = minutes % 60
    return if (m == 0) "${h}h" else "${h}h ${m}m"
}
