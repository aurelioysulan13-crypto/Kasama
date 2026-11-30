package com.example.ui.components

import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ui.theme.GlassShapes
import com.example.ui.theme.LocalKasamaTheme
import com.example.ui.theme.accentGlassTile
import com.example.ui.theme.glassPress
import com.example.ui.theme.glassTile
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun GlassCalendarSheet(
    visible: Boolean,
    title: String,
    initialDate: LocalDate,
    onDismissRequest: () -> Unit,
    onConfirm: (LocalDate) -> Unit
) {
    val theme = LocalKasamaTheme.current
    val today = remember { LocalDate.now() }
    var selectedDate by remember(visible, initialDate) { mutableStateOf(initialDate) }
    var displayMonth by remember(visible, initialDate) { mutableStateOf(YearMonth.from(initialDate)) }

    LaunchedEffect(visible, initialDate) {
        if (visible) {
            selectedDate = initialDate
            displayMonth = YearMonth.from(initialDate)
        }
    }

    val monthTitle = remember(displayMonth) {
        displayMonth.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault()))
    }
    val dayHeaders = remember { listOf("M", "T", "W", "T", "F", "S", "S") }

    val firstOfMonth = displayMonth.atDay(1)
    val leadingEmpty = firstOfMonth.dayOfWeek.value - 1 // Mon = 1 -> 0 leading
    val daysInMonth = displayMonth.lengthOfMonth()
    val totalCells = ((leadingEmpty + daysInMonth + 6) / 7) * 7
    val cellShape = GlassShapes.TileSmall

    GlassSheet(
        visible = visible,
        onDismissRequest = onDismissRequest,
        title = title
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Month navigation row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlassIconButton(
                    onClick = { displayMonth = displayMonth.minusMonths(1) },
                    contentDescription = "Previous month",
                    modifier = Modifier.testTag("calendar_prev_month")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Text(
                    text = monthTitle,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = theme.textPrimary
                )

                GlassIconButton(
                    onClick = { displayMonth = displayMonth.plusMonths(1) },
                    contentDescription = "Next month",
                    modifier = Modifier.testTag("calendar_next_month")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Weekday labels
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                dayHeaders.forEach { header ->
                    Text(
                        text = header,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = theme.textSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Month calendar G2 grid
            val rows = totalCells / 7
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                for (rowIdx in 0 until rows) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        for (colIdx in 0 until 7) {
                            val cellIndex = rowIdx * 7 + colIdx
                            val dayNumber = cellIndex - leadingEmpty + 1
                            if (dayNumber in 1..daysInMonth) {
                                val cellDate = displayMonth.atDay(dayNumber)
                                val isSelected = cellDate == selectedDate
                                val isToday = cellDate == today
                                val interactionSource = remember(cellDate) { MutableInteractionSource() }
                                val isPressed by interactionSource.collectIsPressedAsState()

                                val tileModifier = if (isSelected) {
                                    Modifier.accentGlassTile(
                                        dark = theme.dark,
                                        accent = theme.accentColor,
                                        pressed = isPressed,
                                        shape = cellShape
                                    )
                                } else {
                                    Modifier
                                        .glassTile(
                                            dark = theme.dark,
                                            pressed = isPressed,
                                            shape = cellShape
                                        )
                                        .then(
                                            if (isToday) {
                                                Modifier.border(1.2.dp, theme.accentColor, cellShape)
                                            } else {
                                                Modifier
                                            }
                                        )
                                }

                                val textColor = when {
                                    isSelected && !theme.dark -> theme.accentColor
                                    isSelected && theme.dark -> Color.White
                                    isToday -> theme.accentColor
                                    else -> theme.textPrimary
                                }

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                        .minimumInteractiveComponentSize()
                                        .testTag("calendar_day_${cellDate}")
                                        .semantics { this.selected = isSelected }
                                        .glassPress(
                                            interactionSource = interactionSource,
                                            shape = cellShape,
                                            accentColor = theme.accentColor,
                                            role = Role.Button,
                                            onClick = { selectedDate = cellDate }
                                        )
                                        .then(tileModifier),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = dayNumber.toString(),
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontWeight = if (isSelected || isToday) FontWeight.SemiBold else FontWeight.Medium
                                        ),
                                        color = textColor
                                    )
                                }
                            } else {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlassChip(
                    label = "Today",
                    selected = selectedDate == today,
                    onClick = {
                        selectedDate = today
                        displayMonth = YearMonth.from(today)
                    },
                    modifier = Modifier.testTag("calendar_jump_today")
                )
                GlassChip(
                    label = "Tomorrow",
                    selected = selectedDate == today.plusDays(1),
                    onClick = {
                        val tmr = today.plusDays(1)
                        selectedDate = tmr
                        displayMonth = YearMonth.from(tmr)
                    },
                    modifier = Modifier.testTag("calendar_jump_tomorrow")
                )
            }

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
                    onClick = { onConfirm(selectedDate) },
                    style = GlassButtonStyle.Primary,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("calendar_confirm_button")
                ) {
                    Text("Set date")
                }
            }
        }
    }
}
