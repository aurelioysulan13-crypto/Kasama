package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Flip
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.ExamWarmTint
import com.example.ui.components.GlassBackdrop
import com.example.ui.components.GlassButton
import com.example.ui.components.GlassButtonStyle
import com.example.ui.components.GlassIconButton
import com.example.ui.theme.G2Shape
import com.example.ui.theme.GlassShapes
import com.example.ui.theme.KasamaMotion
import com.example.ui.theme.LocalKasamaTheme
import com.example.ui.theme.accentGlassTile
import com.example.ui.theme.glassDisc
import com.example.ui.theme.glassPress
import com.example.ui.theme.glassRim
import com.example.ui.theme.glassTile
import kotlinx.coroutines.launch
import kotlin.math.abs

@Composable
fun FlashcardReviewScreen(
    session: FlashcardSessionState,
    onFlipCard: () -> Unit,
    onAnswerCard: (gotIt: Boolean) -> Unit,
    onReviewMistakes: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onClose)

    val theme = LocalKasamaTheme.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val cardShape = remember { G2Shape(radius = 26.dp, power = 4f) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("flashcard_review_screen")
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
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Bar: Close + Progress Pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlassIconButton(
                    onClick = onClose,
                    contentDescription = "Close flashcards",
                    modifier = Modifier.testTag("flashcard_close_button")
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
                        .testTag("flashcard_progress_pill")
                        .glassTile(dark = theme.dark, pressed = false, shape = GlassShapes.Pill)
                        .padding(horizontal = 14.dp, vertical = 7.dp)
                ) {
                    val progressLabel = if (session.isFinished) {
                        "${session.totalCount} of ${session.totalCount}"
                    } else {
                        "${session.currentNumber} of ${session.totalCount}"
                    }
                    Text(
                        text = progressLabel,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = theme.textPrimary
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (session.isFinished || session.currentCard == null) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    FlashcardSummaryCard(
                        session = session,
                        cardShape = cardShape,
                        onReviewMistakes = onReviewMistakes,
                        onDone = onClose
                    )
                }
            } else {
                val activeCard = session.currentCard!!
                val swipeOffsetX = remember(activeCard.cardKey, session.queue.size) { Animatable(0f) }
                var isDismissing by remember(activeCard.cardKey, session.queue.size) { mutableStateOf(false) }

                val triggerSwipeAnswer: (Boolean) -> Unit = { gotIt ->
                    if (!isDismissing) {
                        isDismissing = true
                        scope.launch {
                            val targetX = if (gotIt) 1100f else -1100f
                            swipeOffsetX.animateTo(
                                targetValue = targetX,
                                animationSpec = KasamaMotion.liquidSpring()
                            )
                            onAnswerCard(gotIt)
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    AnimatedContent(
                        targetState = "${activeCard.cardKey}_${session.queue.size}",
                        transitionSpec = {
                            (slideInVertically(
                                animationSpec = KasamaMotion.liquidSpring(),
                                initialOffsetY = { it / 5 }
                            ) + fadeIn(KasamaMotion.openTween())) togetherWith fadeOut(tween(120))
                        },
                        label = "flashcardSlideUp"
                    ) { _ ->
                        val rotationY by animateFloatAsState(
                            targetValue = if (session.isFlipped) 180f else 0f,
                            animationSpec = tween(durationMillis = 420, easing = KasamaMotion.OpenEase),
                            label = "flashcard3DFlip"
                        )

                        val dragX = swipeOffsetX.value
                        val swipeThreshold = with(density) { 105.dp.toPx() }
                        val swipeProgress = (dragX / swipeThreshold).coerceIn(-1f, 1f)
                        val gotItAlpha = swipeProgress.coerceAtLeast(0f)
                        val againAlpha = (-swipeProgress).coerceAtLeast(0f)

                        val interactionSource = remember { MutableInteractionSource() }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(390.dp)
                                .graphicsLayer {
                                    translationX = dragX
                                    translationY = abs(dragX) * 0.04f
                                    rotationZ = (dragX / 45f).coerceIn(-14f, 14f)
                                    this.rotationY = rotationY
                                    cameraDistance = 14f * density.density
                                    alpha = (1f - (abs(dragX) / 1300f)).coerceIn(0.2f, 1f)
                                }
                                .pointerInput(activeCard.cardKey, session.queue.size) {
                                    detectHorizontalDragGestures(
                                        onDragEnd = {
                                            if (isDismissing) return@detectHorizontalDragGestures
                                            when {
                                                swipeOffsetX.value >= swipeThreshold -> triggerSwipeAnswer(true)
                                                swipeOffsetX.value <= -swipeThreshold -> triggerSwipeAnswer(false)
                                                else -> {
                                                    scope.launch {
                                                        swipeOffsetX.animateTo(
                                                            targetValue = 0f,
                                                            animationSpec = KasamaMotion.liquidSpring()
                                                        )
                                                    }
                                                }
                                            }
                                        },
                                        onDragCancel = {
                                            if (!isDismissing) {
                                                scope.launch {
                                                    swipeOffsetX.animateTo(0f, KasamaMotion.liquidSpring())
                                                }
                                            }
                                        },
                                        onHorizontalDrag = { _, dragAmount ->
                                            if (!isDismissing) {
                                                scope.launch {
                                                    swipeOffsetX.snapTo(swipeOffsetX.value + dragAmount)
                                                }
                                            }
                                        }
                                    )
                                }
                                .glassPress(
                                    interactionSource = interactionSource,
                                    shape = cardShape,
                                    accentColor = theme.accentColor,
                                    role = Role.Button,
                                    onClick = onFlipCard
                                )
                                .glassTile(dark = theme.dark, pressed = false, shape = cardShape)
                                .then(
                                    when {
                                        gotItAlpha > 0.05f -> Modifier.background(
                                            Color(0xFF30C48D).copy(alpha = 0.22f * gotItAlpha),
                                            cardShape
                                        )
                                        againAlpha > 0.05f -> Modifier.background(
                                            ExamWarmTint.copy(alpha = 0.22f * againAlpha),
                                            cardShape
                                        )
                                        else -> Modifier
                                    }
                                )
                                .padding(26.dp)
                                .testTag("flashcard_main_card"),
                            contentAlignment = Alignment.Center
                        ) {
                            val showingBack = rotationY > 90f
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        if (showingBack) this.rotationY = 180f
                                    },
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .accentGlassTile(
                                                dark = theme.dark,
                                                accent = if (showingBack) Color(0xFF30C48D) else theme.accentColor,
                                                pressed = false,
                                                shape = GlassShapes.Pill
                                            )
                                            .padding(horizontal = 12.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = if (showingBack) "Answer" else "Question",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = if (theme.dark) Color.White else if (showingBack) Color(0xFF1B8A5A) else theme.accentColor
                                        )
                                    }

                                    when {
                                        gotItAlpha > 0.2f -> Text(
                                            text = "Got it",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            color = if (theme.dark) Color(0xFF6FE3B5) else Color(0xFF1B8A5A)
                                        )
                                        againAlpha > 0.2f -> Text(
                                            text = "Again",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            color = ExamWarmTint
                                        )
                                        else -> Icon(
                                            imageVector = Icons.Outlined.Flip,
                                            contentDescription = "Tap to flip",
                                            tint = theme.textSecondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (showingBack) activeCard.answer else activeCard.question,
                                        fontSize = if (showingBack) 20.sp else 23.sp,
                                        lineHeight = if (showingBack) 28.sp else 31.sp,
                                        fontWeight = if (showingBack) FontWeight.Medium else FontWeight.SemiBold,
                                        color = theme.textPrimary,
                                        textAlign = TextAlign.Center
                                    )
                                }

                                Text(
                                    text = if (showingBack) "Swipe right if you got it, left for again" else "Tap card to flip",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = theme.textSecondary
                                )
                            }
                        }
                    }
                }

                // Bottom Circular Glass Buttons: Again & Got it
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(36.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularDecisionGlassButton(
                        label = "Again",
                        icon = Icons.Outlined.Refresh,
                        tint = ExamWarmTint,
                        onClick = { triggerSwipeAnswer(false) },
                        modifier = Modifier.testTag("flashcard_again_button")
                    )
                    CircularDecisionGlassButton(
                        label = "Got it",
                        icon = Icons.Outlined.Check,
                        tint = Color(0xFF30C48D),
                        onClick = { triggerSwipeAnswer(true) },
                        modifier = Modifier.testTag("flashcard_got_it_button")
                    )
                }
            }
        }
    }
}

@Composable
private fun CircularDecisionGlassButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val theme = LocalKasamaTheme.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = modifier
                .size(64.dp)
                .minimumInteractiveComponentSize()
                .semantics { contentDescription = label }
                .glassPress(
                    interactionSource = interaction,
                    shape = GlassShapes.Disc,
                    accentColor = tint,
                    role = Role.Button,
                    onClick = onClick
                )
                .glassDisc(
                    dark = theme.dark,
                    pressed = pressed,
                    accentTint = tint,
                    shape = GlassShapes.Disc
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (theme.dark) Color.White else tint,
                modifier = Modifier.size(26.dp)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
            color = theme.textPrimary
        )
    }
}

@Composable
private fun FlashcardSummaryCard(
    session: FlashcardSessionState,
    cardShape: G2Shape,
    onReviewMistakes: () -> Unit,
    onDone: () -> Unit
) {
    val theme = LocalKasamaTheme.current
    val fraction = if (session.totalCount > 0) {
        session.firstTryCorrectCount.toFloat() / session.totalCount.toFloat()
    } else {
        1f
    }
    val pct = (fraction * 100f).toInt().coerceIn(0, 100)
    val animatedRing by animateFloatAsState(
        targetValue = fraction.coerceIn(0.02f, 1f),
        animationSpec = KasamaMotion.liquidSpring(),
        label = "flashcardSummaryRing"
    )
    val trackColor = if (theme.dark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.08f)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("flashcard_summary_card")
            .glassTile(dark = theme.dark, pressed = false, shape = cardShape)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Text(
            text = "Session complete",
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
            color = theme.textPrimary
        )

        Box(
            modifier = Modifier.size(132.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val stroke = 10.dp.toPx()
                val inset = stroke / 2f
                val arcSize = Size(
                    width = (size.width - stroke).coerceAtLeast(1f),
                    height = (size.height - stroke).coerceAtLeast(1f)
                )
                drawArc(
                    color = trackColor,
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
                drawArc(
                    color = theme.accentColor,
                    startAngle = -90f,
                    sweepAngle = animatedRing * 360f,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "$pct%",
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    color = theme.textPrimary
                )
                Text(
                    text = "first try",
                    style = MaterialTheme.typography.bodySmall,
                    color = theme.textSecondary
                )
            }
        }

        Text(
            text = "${session.firstTryCorrectCount} of ${session.totalCount} right on the first try",
            style = MaterialTheme.typography.titleMedium,
            color = theme.textPrimary,
            textAlign = TextAlign.Center
        )

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (session.missedCards.isNotEmpty()) {
                GlassButton(
                    onClick = onReviewMistakes,
                    style = GlassButtonStyle.Secondary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("flashcard_review_mistakes_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Text("Review mistakes (${session.missedCards.size})")
                }
            }
            GlassButton(
                onClick = onDone,
                style = GlassButtonStyle.Primary,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("flashcard_done_button")
            ) {
                Text("Done")
            }
        }
    }
}
