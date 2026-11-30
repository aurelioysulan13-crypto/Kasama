package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.ReviewMode
import com.example.ui.components.ExamWarmTint
import com.example.ui.components.GlassBackdrop
import com.example.ui.components.GlassButton
import com.example.ui.components.GlassButtonStyle
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassIconButton
import com.example.ui.theme.G2Shape
import com.example.ui.theme.GlassShapes
import com.example.ui.theme.KasamaMotion
import com.example.ui.theme.LocalKasamaTheme
import com.example.ui.theme.accentGlassTile
import com.example.ui.theme.glassPress
import com.example.ui.theme.glassTile
import kotlinx.coroutines.delay

private const val QUIZ_QUESTION_DURATION_MS = 30_000L

@Composable
fun QuizReviewScreen(
    session: QuizSessionState,
    onSelectOption: (String) -> Unit,
    onTimerExpired: () -> Unit,
    onNextQuestion: () -> Unit,
    onRetryMissed: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onClose)

    val theme = LocalKasamaTheme.current
    val currentQuestion = session.currentQuestion

    var remainingMillis by remember(session.currentIndex, session.timerEnabled, session.isFinished) {
        mutableLongStateOf(QUIZ_QUESTION_DURATION_MS)
    }

    LaunchedEffect(
        session.currentIndex,
        session.timerEnabled,
        session.hasSubmittedAnswer,
        session.isFinished
    ) {
        if (!session.timerEnabled || session.hasSubmittedAnswer || session.isFinished) return@LaunchedEffect
        val start = System.currentTimeMillis()
        while (true) {
            val elapsed = System.currentTimeMillis() - start
            val left = (QUIZ_QUESTION_DURATION_MS - elapsed).coerceAtLeast(0L)
            remainingMillis = left
            if (left <= 0L) {
                onTimerExpired()
                break
            }
            delay(80L)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("quiz_review_screen")
    ) {
        GlassBackdrop()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlassIconButton(
                    onClick = onClose,
                    contentDescription = "Close quiz",
                    modifier = Modifier.testTag("quiz_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 12.dp)
                ) {
                    Text(
                        text = session.setTitle,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = theme.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Box(
                    modifier = Modifier
                        .testTag("quiz_progress_pill")
                        .glassTile(dark = theme.dark, pressed = false, shape = GlassShapes.Pill)
                        .padding(horizontal = 14.dp, vertical = 7.dp)
                ) {
                    val label = if (session.isFinished) {
                        "${session.totalQuestions} of ${session.totalQuestions}"
                    } else {
                        "${session.currentIndex + 1} of ${session.totalQuestions}"
                    }
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = theme.textPrimary
                    )
                }
            }

            // Exam Mode Countdown Header
            if (session.mode == ReviewMode.EXAM_MODE && !session.examCountdownLabel.isNullOrBlank()) {
                val badgeAccent = if (session.examIsWarmTinted) ExamWarmTint else theme.accentColor
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("exam_mode_countdown_banner")
                        .accentGlassTile(
                            dark = theme.dark,
                            accent = badgeAccent,
                            pressed = false,
                            shape = GlassShapes.Pill
                        )
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.School,
                            contentDescription = null,
                            tint = if (theme.dark) Color.White else badgeAccent,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Exam mode",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = if (theme.dark) Color.White else badgeAccent
                        )
                    }
                    Text(
                        text = session.examCountdownLabel,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = theme.textPrimary
                    )
                }
            }

            if (session.isFinished || currentQuestion == null) {
                QuizResultsContent(
                    session = session,
                    onRetryMissed = onRetryMissed,
                    onDone = onClose,
                    modifier = Modifier.weight(1f)
                )
            } else {
                // Optional 30s thin glass timer bar
                if (session.timerEnabled) {
                    val fraction = (remainingMillis.toFloat() / QUIZ_QUESTION_DURATION_MS.toFloat()).coerceIn(0f, 1f)
                    val secondsLeft = ((remainingMillis + 999L) / 1000L).coerceAtLeast(0L)
                    val barColor = if (secondsLeft <= 5L) ExamWarmTint else theme.accentColor

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("quiz_timer_bar"),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(7.dp)
                                .glassTile(dark = theme.dark, pressed = false, shape = GlassShapes.Pill)
                        ) {
                            if (fraction > 0f) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(fraction)
                                        .fillMaxHeight()
                                        .background(barColor, GlassShapes.Pill)
                                        .clip(GlassShapes.Pill)
                                )
                            }
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Timer,
                                contentDescription = null,
                                tint = barColor,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "${secondsLeft}s",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = if (secondsLeft <= 5L) barColor else theme.textPrimary
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    val questionShape = remember { G2Shape(radius = 22.dp, power = 4f) }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("quiz_question_card")
                            .glassTile(dark = theme.dark, pressed = false, shape = questionShape)
                            .padding(22.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .glassTile(dark = theme.dark, pressed = false, shape = GlassShapes.Pill)
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = if (currentQuestion.isTrueFalse) "True or False" else "Multiple choice",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = theme.textSecondary
                            )
                        }
                        Text(
                            text = currentQuestion.prompt,
                            fontSize = 20.sp,
                            lineHeight = 27.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = theme.textPrimary
                        )
                    }

                    currentQuestion.options.forEachIndexed { idx, option ->
                        val isChosen = session.hasSubmittedAnswer && session.selectedOption == option
                        val isCorrectOption = option == currentQuestion.correctAnswer
                        val showRightHighlight = session.hasSubmittedAnswer && isCorrectOption
                        val showWrongHighlight = session.hasSubmittedAnswer && isChosen && !isCorrectOption

                        QuizOptionGlassTile(
                            text = option,
                            enabled = !session.hasSubmittedAnswer,
                            showRight = showRightHighlight,
                            showWrong = showWrongHighlight,
                            onClick = { onSelectOption(option) },
                            modifier = Modifier.testTag("quiz_option_$idx")
                        )
                    }

                    if (session.timedOutCurrent) {
                        Text(
                            text = "Time's up — correct answer highlighted above.",
                            style = MaterialTheme.typography.bodySmall,
                            color = ExamWarmTint,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                    }
                }

                // Rising "Next" button after answering
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 56.dp)
                ) {
                    androidx.compose.animation.AnimatedVisibility(
                        visible = session.hasSubmittedAnswer,
                        enter = slideInVertically(
                            animationSpec = KasamaMotion.openTween(),
                            initialOffsetY = { it / 2 }
                        ) + fadeIn(KasamaMotion.openTween()),
                        exit = slideOutVertically(
                            animationSpec = KasamaMotion.closeTween(),
                            targetOffsetY = { it / 2 }
                        ) + fadeOut(KasamaMotion.closeTween())
                    ) {
                        val isLast = session.currentIndex >= session.totalQuestions - 1
                        GlassButton(
                            onClick = onNextQuestion,
                            style = GlassButtonStyle.Primary,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("quiz_next_button")
                        ) {
                            Text(if (isLast) "See results" else "Next")
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuizOptionGlassTile(
    text: String,
    enabled: Boolean,
    showRight: Boolean,
    showWrong: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val theme = LocalKasamaTheme.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val shape = GlassShapes.TileSmall

    val shakeOffset = remember(text) { Animatable(0f) }
    LaunchedEffect(showWrong) {
        if (showWrong) {
            val sequence = listOf(-16f, 16f, -11f, 11f, -5f, 5f, 0f)
            sequence.forEach { target ->
                shakeOffset.animateTo(target, animationSpec = tween(durationMillis = 42))
            }
        } else {
            shakeOffset.snapTo(0f)
        }
    }

    val greenTint = Color(0xFF30C48D)
    val redTint = Color(0xFFE5484D)

    val tileModifier = when {
        showRight -> Modifier
            .background(greenTint.copy(alpha = if (theme.dark) 0.28f else 0.20f), shape)
            .border(1.2.dp, greenTint.copy(alpha = 0.78f), shape)
            .clip(shape)
        showWrong -> Modifier
            .background(redTint.copy(alpha = if (theme.dark) 0.28f else 0.20f), shape)
            .border(1.2.dp, redTint.copy(alpha = 0.78f), shape)
            .clip(shape)
        else -> Modifier.glassTile(dark = theme.dark, pressed = pressed && enabled, shape = shape)
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 56.dp)
            .minimumInteractiveComponentSize()
            .graphicsLayer { translationX = shakeOffset.value }
            .glassPress(
                interactionSource = interaction,
                shape = shape,
                accentColor = when {
                    showRight -> greenTint
                    showWrong -> redTint
                    else -> theme.accentColor
                },
                enabled = enabled,
                role = Role.Button,
                onClick = onClick
            )
            .then(tileModifier)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyLarge.copy(
                fontWeight = if (showRight || showWrong) FontWeight.SemiBold else FontWeight.Medium
            ),
            color = theme.textPrimary,
            modifier = Modifier.weight(1f)
        )
        if (showRight) {
            Icon(
                imageVector = Icons.Outlined.CheckCircle,
                contentDescription = "Correct",
                tint = if (theme.dark) Color(0xFF6FE3B5) else Color(0xFF1B8A5A),
                modifier = Modifier.size(20.dp)
            )
        } else if (showWrong) {
            Icon(
                imageVector = Icons.Outlined.Close,
                contentDescription = "Incorrect",
                tint = if (theme.dark) Color(0xFFFF8A8E) else Color(0xFFC62828),
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun QuizResultsContent(
    session: QuizSessionState,
    onRetryMissed: () -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier
) {
    val theme = LocalKasamaTheme.current
    val summaryShape = remember { G2Shape(radius = 24.dp, power = 4f) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("quiz_results_card")
                    .glassTile(dark = theme.dark, pressed = false, shape = summaryShape)
                    .padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = if (session.mode == ReviewMode.EXAM_MODE) "Exam prep score" else "Quiz score",
                            style = MaterialTheme.typography.labelLarge,
                            color = theme.textSecondary
                        )
                        Text(
                            text = "${session.correctCount} / ${session.totalQuestions}",
                            fontSize = 32.sp,
                            fontWeight = FontWeight.Bold,
                            color = theme.textPrimary
                        )
                    }
                    Box(
                        modifier = Modifier
                            .accentGlassTile(
                                dark = theme.dark,
                                accent = theme.accentColor,
                                pressed = false,
                                shape = GlassShapes.Pill
                            )
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = "${session.percentage}%",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (theme.dark) Color.White else theme.accentColor
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .glassTile(dark = theme.dark, pressed = false, shape = GlassShapes.Pill)
                            .padding(horizontal = 12.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = "Time: ${formatDurationCompact(session.durationSeconds)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = theme.textSecondary
                        )
                    }

                    session.updatedReadinessPercent?.let { readiness ->
                        Box(
                            modifier = Modifier
                                .testTag("quiz_readiness_pill")
                                .accentGlassTile(
                                    dark = theme.dark,
                                    accent = theme.accentColor,
                                    pressed = false,
                                    shape = GlassShapes.Pill
                                )
                                .padding(horizontal = 12.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = "Ready: $readiness%",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = if (theme.dark) Color.White else theme.accentColor
                            )
                        }
                    }
                }
            }

            if (session.missedQuestions.isNotEmpty()) {
                Text(
                    text = "Missed questions (${session.missedQuestions.size})",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = theme.textPrimary,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )

                session.missedQuestions.forEach { missed ->
                    GlassCard {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = missed.prompt,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = theme.textPrimary
                            )
                            Text(
                                text = "Answer: ${missed.correctAnswer}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (theme.dark) Color(0xFF6FE3B5) else Color(0xFF1B8A5A)
                            )
                        }
                    }
                }
            } else {
                GlassCard {
                    Text(
                        text = "Perfect score! Every question answered correctly.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = theme.textPrimary
                    )
                }
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (session.missedQuestions.isNotEmpty()) {
                GlassButton(
                    onClick = onRetryMissed,
                    style = GlassButtonStyle.Secondary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quiz_retry_missed_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Text("Retry missed (${session.missedQuestions.size})")
                }
            }

            GlassButton(
                onClick = onDone,
                style = GlassButtonStyle.Primary,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("quiz_done_button")
            ) {
                Text("Done")
            }
        }
    }
}

private fun formatDurationCompact(seconds: Int): String {
    val mins = seconds / 60
    val secs = seconds % 60
    return if (mins > 0) "${mins}m ${secs}s" else "${secs}s"
}
