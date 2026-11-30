package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddChart
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.School
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.GlassShapes
import com.example.ui.theme.KasamaMotion
import com.example.ui.theme.LocalKasamaTheme
import com.example.ui.theme.accentGlassTile
import com.example.ui.theme.glassDisc
import com.example.ui.theme.glassPress
import com.example.ui.theme.glassTile
import com.example.ui.theme.subjectColorAt

val ExamWarmTint = Color(0xFFFF8A3D)

@Composable
fun ExamCountdownBadge(
    daysUntil: Long,
    countdownLabel: String,
    ringProgress: Float,
    isWarmTinted: Boolean,
    timeLabel: String? = null,
    size: Dp = 80.dp,
    modifier: Modifier = Modifier
) {
    val theme = LocalKasamaTheme.current
    val animatedProgress by animateFloatAsState(
        targetValue = ringProgress.coerceIn(0.04f, 1f),
        animationSpec = KasamaMotion.liquidSpring(),
        label = "examCountdownRingProgress"
    )

    val ringColor = if (isWarmTinted) ExamWarmTint else theme.accentColor
    val trackColor = if (theme.dark) {
        Color.White.copy(alpha = 0.14f)
    } else {
        Color.Black.copy(alpha = 0.08f)
    }

    val primaryText = when {
        daysUntil == 0L -> "Today"
        daysUntil == 1L -> "Tomorrow"
        daysUntil >= 2L -> daysUntil.toString()
        else -> "Done"
    }
    val secondaryText = when {
        daysUntil == 0L -> timeLabel?.let { "at $it" }
        daysUntil == 1L -> timeLabel
        daysUntil >= 2L -> "days"
        else -> null
    }

    val textColor = when {
        isWarmTinted && theme.dark -> Color(0xFFFFC194)
        isWarmTinted -> Color(0xFFC85000)
        theme.dark -> Color.White
        else -> theme.accentColor
    }

    Box(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = countdownLabel }
            .glassDisc(
                dark = theme.dark,
                pressed = false,
                accentTint = if (isWarmTinted) ExamWarmTint else theme.accentColor,
                shape = GlassShapes.Disc
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size - 6.dp)) {
            val stroke = 2.6.dp.toPx()
            val inset = stroke / 2f
            val arcSize = Size(
                width = (this.size.width - stroke).coerceAtLeast(1f),
                height = (this.size.height - stroke).coerceAtLeast(1f)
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
                color = ringColor,
                startAngle = -90f,
                sweepAngle = animatedProgress * 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
        }

        Column(
            modifier = Modifier.padding(horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = primaryText,
                fontSize = when {
                    daysUntil >= 2L -> 21.sp
                    daysUntil == 1L -> 12.sp
                    else -> 14.sp
                },
                lineHeight = 22.sp,
                fontWeight = FontWeight.Bold,
                color = textColor,
                textAlign = TextAlign.Center,
                maxLines = 1
            )
            if (!secondaryText.isNullOrBlank()) {
                Text(
                    text = secondaryText,
                    fontSize = 10.sp,
                    lineHeight = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isWarmTinted) textColor.copy(alpha = 0.88f) else theme.textSecondary,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GlassExamCard(
    title: String,
    typeLabel: String,
    dateTimeLine: String,
    room: String,
    subjectName: String,
    subjectColorIndex: Int,
    coverage: List<String>,
    weightLabel: String?,
    isPast: Boolean,
    daysUntil: Long,
    countdownLabel: String,
    countdownTimeLabel: String?,
    ringProgress: Float,
    isWarmTinted: Boolean,
    percentageChip: String?,
    scoreDetail: String?,
    readinessPercent: Int? = null,
    linkedNotesCount: Int = 0,
    onLinkedNotesClick: (() -> Unit)? = null,
    onReviewClick: (() -> Unit)? = null,
    onClick: () -> Unit,
    onAddResultClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val theme = LocalKasamaTheme.current
    val subjectColor = subjectColorAt(subjectColorIndex)

    GlassCard(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        onClick = onClick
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
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (subjectName.isNotBlank()) {
                        Row(
                            modifier = Modifier
                                .glassTile(dark = theme.dark, pressed = false, shape = GlassShapes.Pill)
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .background(subjectColor, GlassShapes.Disc)
                            )
                            Text(
                                text = subjectName,
                                style = MaterialTheme.typography.bodySmall,
                                color = theme.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .glassTile(dark = theme.dark, pressed = false, shape = GlassShapes.Pill)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = typeLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = theme.textSecondary,
                            maxLines = 1
                        )
                    }

                    if (!weightLabel.isNullOrBlank()) {
                        Box(
                            modifier = Modifier
                                .glassTile(dark = theme.dark, pressed = false, shape = GlassShapes.Pill)
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = weightLabel,
                                style = MaterialTheme.typography.bodySmall,
                                color = theme.textSecondary,
                                maxLines = 1
                            )
                        }
                    }
                }

                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = theme.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CalendarMonth,
                            contentDescription = null,
                            tint = theme.textSecondary,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = dateTimeLine,
                            style = MaterialTheme.typography.bodySmall,
                            color = theme.textSecondary
                        )
                    }

                    if (room.isNotBlank()) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Place,
                                contentDescription = null,
                                tint = theme.textSecondary,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = room,
                                style = MaterialTheme.typography.bodySmall,
                                color = theme.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                if (coverage.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        coverage.forEach { topic ->
                            Box(
                                modifier = Modifier
                                    .glassTile(dark = theme.dark, pressed = false, shape = GlassShapes.Pill)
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

                if (linkedNotesCount > 0 || readinessPercent != null) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (linkedNotesCount > 0) {
                            val notesLabel = if (linkedNotesCount == 1) "1 note" else "$linkedNotesCount notes"
                            val notesInteraction = remember { MutableInteractionSource() }
                            val notesPressed by notesInteraction.collectIsPressedAsState()
                            Row(
                                modifier = Modifier
                                    .testTag("exam_linked_notes_chip")
                                    .then(
                                        if (onLinkedNotesClick != null) {
                                            Modifier
                                                .minimumInteractiveComponentSize()
                                                .glassPress(
                                                    interactionSource = notesInteraction,
                                                    shape = GlassShapes.Pill,
                                                    accentColor = theme.accentColor,
                                                    role = Role.Button,
                                                    onClick = onLinkedNotesClick
                                                )
                                        } else {
                                            Modifier
                                        }
                                    )
                                    .accentGlassTile(
                                        dark = theme.dark,
                                        accent = theme.accentColor,
                                        pressed = notesPressed,
                                        shape = GlassShapes.Pill
                                    )
                                    .padding(horizontal = 10.dp, vertical = 5.dp),
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Description,
                                    contentDescription = null,
                                    tint = if (theme.dark) Color.White else theme.accentColor,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = notesLabel,
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (theme.dark) Color.White else theme.accentColor
                                )
                            }
                        }

                        if (readinessPercent != null) {
                            Box(
                                modifier = Modifier
                                    .testTag("exam_readiness_chip")
                                    .accentGlassTile(
                                        dark = theme.dark,
                                        accent = Color(0xFF30C48D),
                                        pressed = false,
                                        shape = GlassShapes.Pill
                                    )
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    text = "Ready: $readinessPercent%",
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (theme.dark) Color(0xFF6FE3B5) else Color(0xFF1B8A5A)
                                )
                            }
                        }
                    }
                }

                if (isPast && percentageChip != null) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .accentGlassTile(
                                    dark = theme.dark,
                                    accent = theme.accentColor,
                                    pressed = false,
                                    shape = GlassShapes.Pill
                                )
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                                .testTag("exam_percentage_chip")
                        ) {
                            Text(
                                text = percentageChip,
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                color = if (theme.dark) Color.White else theme.accentColor
                            )
                        }
                        if (!scoreDetail.isNullOrBlank()) {
                            Text(
                                text = scoreDetail,
                                style = MaterialTheme.typography.bodySmall,
                                color = theme.textSecondary
                            )
                        }
                    }
                }
            }

            if (!isPast) {
                ExamCountdownBadge(
                    daysUntil = daysUntil,
                    countdownLabel = countdownLabel,
                    ringProgress = ringProgress,
                    isWarmTinted = isWarmTinted,
                    timeLabel = countdownTimeLabel,
                    modifier = Modifier.testTag("exam_countdown_badge")
                )
            }
        }

        val showAddResult = isPast && percentageChip == null && onAddResultClick != null
        if (onReviewClick != null || showAddResult) {
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (onReviewClick != null) {
                    GlassButton(
                        onClick = onReviewClick,
                        style = GlassButtonStyle.Primary,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("exam_review_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.School,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp)
                        )
                        Text("Review")
                    }
                }
                if (showAddResult && onAddResultClick != null) {
                    GlassButton(
                        onClick = onAddResultClick,
                        style = GlassButtonStyle.Secondary,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("exam_add_result_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AddChart,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp)
                        )
                        Text("Add result")
                    }
                }
            }
        }
    }
}
