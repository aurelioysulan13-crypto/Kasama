package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.TaskPriority
import com.example.ui.theme.GlassShapes
import com.example.ui.theme.KasamaMotion
import com.example.ui.theme.LocalKasamaTheme
import com.example.ui.theme.glassDisc
import com.example.ui.theme.glassPress
import com.example.ui.theme.glassTile
import com.example.ui.theme.subjectColorAt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GlassTaskCard(
    title: String,
    dueLabel: String,
    modifier: Modifier = Modifier,
    subjectName: String = "",
    subjectColorIndex: Int = 0,
    kindLabel: String = "",
    priority: TaskPriority? = null,
    checklistDone: Int = 0,
    checklistTotal: Int = 0,
    focusSummaryLabel: String = "",
    isCompleted: Boolean = false,
    isOverdue: Boolean = false,
    onToggleComplete: (() -> Unit)? = null,
    onFocusClick: (() -> Unit)? = null,
    onClick: (() -> Unit)? = null
) {
    val theme = LocalKasamaTheme.current
    val subjectColor = subjectColorAt(subjectColorIndex)
    val contentAlpha by animateFloatAsState(
        targetValue = if (isCompleted) 0.58f else 1f,
        animationSpec = if (isCompleted) KasamaMotion.closeTween() else KasamaMotion.openTween(),
        label = "taskCardAlpha"
    )

    val priorityColor = when (priority) {
        TaskPriority.HIGH -> Color(0xFFE5484D)
        TaskPriority.MEDIUM -> Color(0xFFFF9F0A)
        TaskPriority.LOW -> Color(0xFF30C48D)
        null -> null
    }

    GlassCard(
        modifier = modifier
            .fillMaxWidth()
            .alpha(contentAlpha),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Round glass circle checkbox with spring-drawn checkmark
            GlassTaskCircleCheckbox(
                checked = isCompleted,
                accentColor = if (subjectName.isNotBlank()) subjectColor else theme.accentColor,
                label = title,
                onClick = { onToggleComplete?.invoke() },
                enabled = onToggleComplete != null
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (priorityColor != null) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .background(priorityColor, GlassShapes.Disc)
                        )
                    }
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium.copy(
                            textDecoration = if (isCompleted) TextDecoration.LineThrough else TextDecoration.None
                        ),
                        color = theme.textPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }

                if (subjectName.isNotBlank() || dueLabel.isNotBlank() || kindLabel.isNotBlank() || focusSummaryLabel.isNotBlank()) {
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

                        if (dueLabel.isNotBlank()) {
                            val overdueTint = Color(0xFFE5484D)
                            val pillShape = GlassShapes.Pill
                            val dueBg = if (isOverdue && !isCompleted) {
                                Modifier
                                    .background(
                                        overdueTint.copy(alpha = if (theme.dark) 0.24f else 0.14f),
                                        pillShape
                                    )
                                    .border(0.75.dp, overdueTint.copy(alpha = 0.55f), pillShape)
                                    .clip(pillShape)
                            } else {
                                Modifier.glassTile(dark = theme.dark, pressed = false, shape = pillShape)
                            }
                            val dueTextColor = when {
                                isOverdue && !isCompleted && theme.dark -> Color(0xFFFF8A8E)
                                isOverdue && !isCompleted -> Color(0xFFC62828)
                                else -> theme.textSecondary
                            }

                            Row(
                                modifier = dueBg.padding(horizontal = 8.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Schedule,
                                    contentDescription = null,
                                    tint = dueTextColor,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = dueLabel,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontWeight = if (isOverdue && !isCompleted) FontWeight.SemiBold else FontWeight.Medium
                                    ),
                                    color = dueTextColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        if (kindLabel.isNotBlank()) {
                            Box(
                                modifier = Modifier
                                    .glassTile(dark = theme.dark, pressed = false, shape = GlassShapes.Pill)
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = kindLabel,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = theme.textSecondary,
                                    maxLines = 1
                                )
                            }
                        }

                        if (focusSummaryLabel.isNotBlank()) {
                            Row(
                                modifier = Modifier
                                    .glassTile(dark = theme.dark, pressed = false, shape = GlassShapes.Pill)
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Timer,
                                    contentDescription = null,
                                    tint = theme.accentColor,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = focusSummaryLabel,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = theme.textSecondary,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                // Checklist mini progress bar ("2 of 5")
                if (checklistTotal > 0) {
                    val clampedDone = checklistDone.coerceIn(0, checklistTotal)
                    val fraction = clampedDone.toFloat() / checklistTotal.toFloat()
                    val pillShape = GlassShapes.Pill
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(5.dp)
                                .glassTile(dark = theme.dark, pressed = false, shape = pillShape)
                        ) {
                            if (fraction > 0f) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(fraction.coerceIn(0.05f, 1f))
                                        .fillMaxHeight()
                                        .background(theme.accentColor, pillShape)
                                        .clip(pillShape)
                                )
                            }
                        }
                        Text(
                            text = "$clampedDone of $checklistTotal",
                            style = MaterialTheme.typography.bodySmall,
                            color = theme.textSecondary
                        )
                    }
                }
            }

            if (onFocusClick != null && !isCompleted) {
                GlassIconButton(
                    onClick = onFocusClick,
                    contentDescription = "Start focus timer for $title",
                    accentTinted = true,
                    modifier = Modifier.testTag("task_focus_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun GlassTaskCircleCheckbox(
    checked: Boolean,
    accentColor: Color,
    label: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val theme = LocalKasamaTheme.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val discShape = GlassShapes.Disc

    // Spring-drawn check progress (0f -> 1f)
    val checkProgress by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = 460f),
        label = "circleCheckDrawProgress"
    )
    val checkColor = if (theme.dark) Color.White else accentColor

    Box(
        modifier = Modifier
            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .testTag("task_checkbox")
            .semantics {
                contentDescription = if (checked) "Mark $label incomplete" else "Mark $label complete"
                toggleableState = if (checked) ToggleableState.On else ToggleableState.Off
            }
            .glassPress(
                interactionSource = interactionSource,
                shape = discShape,
                accentColor = accentColor,
                enabled = enabled,
                role = Role.Checkbox,
                onClick = if (enabled) onClick else null
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(26.dp)
                .glassDisc(
                    dark = theme.dark,
                    pressed = isPressed && enabled,
                    accentTint = if (checked) accentColor else null,
                    shape = discShape
                ),
            contentAlignment = Alignment.Center
        ) {
            if (checkProgress > 0.02f) {
                Canvas(modifier = Modifier.size(14.dp)) {
                    val p = checkProgress.coerceIn(0f, 1f)
                    val start = Offset(size.width * 0.16f, size.height * 0.52f)
                    val mid = Offset(size.width * 0.42f, size.height * 0.78f)
                    val end = Offset(size.width * 0.86f, size.height * 0.24f)

                    val strokeWidth = 2.1.dp.toPx()
                    val firstSeg = (p / 0.42f).coerceIn(0f, 1f)
                    if (firstSeg > 0f) {
                        val currentMid = Offset(
                            x = start.x + (mid.x - start.x) * firstSeg,
                            y = start.y + (mid.y - start.y) * firstSeg
                        )
                        drawLine(
                            color = checkColor,
                            start = start,
                            end = currentMid,
                            strokeWidth = strokeWidth,
                            cap = StrokeCap.Round
                        )
                    }
                    if (p > 0.42f) {
                        val secondSeg = ((p - 0.42f) / 0.58f).coerceIn(0f, 1f)
                        val currentEnd = Offset(
                            x = mid.x + (end.x - mid.x) * secondSeg,
                            y = mid.y + (end.y - mid.y) * secondSeg
                        )
                        drawLine(
                            color = checkColor,
                            start = mid,
                            end = currentEnd,
                            strokeWidth = strokeWidth,
                            cap = StrokeCap.Round
                        )
                    }
                }
            }
        }
    }
}
