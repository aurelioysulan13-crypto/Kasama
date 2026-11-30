package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.School
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.ClassSessionWithSubject
import com.example.ui.components.GlassButton
import com.example.ui.components.GlassButtonStyle
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassChip
import com.example.ui.components.GlassSheet
import com.example.ui.components.GlassSnackbar
import com.example.ui.theme.G2Shape
import com.example.ui.theme.GlassShapes
import com.example.ui.theme.KasamaMotion
import com.example.ui.theme.LocalKasamaTheme
import com.example.ui.theme.accentGlassTile
import com.example.ui.theme.glassDisc
import com.example.ui.theme.glassPress
import com.example.ui.theme.glassRim
import com.example.ui.theme.glassTile
import com.example.ui.theme.subjectColorAt
import kotlinx.coroutines.delay

@Composable
fun ScheduleScreen(
    viewModel: ScheduleViewModel,
    contentPadding: PaddingValues,
    bottomBarHeightPadding: androidx.compose.ui.unit.Dp,
    showAddClassSheet: Boolean,
    onOpenAddClassSheet: () -> Unit,
    onDismissAddClassSheet: () -> Unit,
    modifier: Modifier = Modifier
) {
    val theme = LocalKasamaTheme.current
    val selectedWeekday by viewModel.selectedWeekday.collectAsStateWithLifecycle()
    val allSessions by viewModel.allSessions.collectAsStateWithLifecycle()
    val subjects by viewModel.subjects.collectAsStateWithLifecycle()
    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val undoSession by viewModel.undoDeletedSession.collectAsStateWithLifecycle()

    var editingClass by remember { mutableStateOf<ClassSessionWithSubject?>(null) }
    var contextMenuClass by remember { mutableStateOf<ClassSessionWithSubject?>(null) }

    LaunchedEffect(undoSession) {
        if (undoSession != null) {
            delay(4_500)
            viewModel.dismissUndoSnackbar()
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = contentPadding.calculateTopPadding())
        ) {
            // 7-day weekday glass pill chip selector
            WeekdaySelectorRow(
                selectedWeekday = selectedWeekday,
                todayWeekday = viewModel.todayWeekday,
                onSelectWeekday = viewModel::selectWeekday,
                modifier = Modifier.padding(horizontal = 16.dp)
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Liquid horizontal slide on OpenEase when switching weekdays
            AnimatedContent(
                targetState = selectedWeekday,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                transitionSpec = {
                    val forward = targetState > initialState
                    val enter = slideInHorizontally(
                        animationSpec = KasamaMotion.openTween(),
                        initialOffsetX = { w -> if (forward) (w * 0.25f).toInt() else -(w * 0.25f).toInt() }
                    ) + fadeIn(animationSpec = KasamaMotion.openTween())

                    val exit = slideOutHorizontally(
                        animationSpec = KasamaMotion.closeTween(),
                        targetOffsetX = { w -> if (forward) -(w * 0.18f).toInt() else (w * 0.18f).toInt() }
                    ) + fadeOut(animationSpec = KasamaMotion.closeTween())

                    enter togetherWith exit
                },
                label = "weekdayScheduleTransition"
            ) { day ->
                val daySessions = remember(allSessions, day) {
                    allSessions
                        .filter { it.session.weekday == day }
                        .sortedWith(compareBy({ it.session.startMinutes }, { it.session.endMinutes }))
                }

                if (daySessions.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(
                                start = 16.dp,
                                end = 16.dp,
                                bottom = contentPadding.calculateBottomPadding()
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        GlassCard(
                            modifier = Modifier.testTag("schedule_empty_card")
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .glassDisc(dark = theme.dark),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.CalendarToday,
                                        contentDescription = null,
                                        tint = theme.accentColor,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Text(
                                    text = "No classes on this day",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = theme.textPrimary
                                )
                                GlassButton(
                                    onClick = onOpenAddClassSheet,
                                    style = GlassButtonStyle.Primary,
                                    modifier = Modifier.testTag("schedule_empty_add_button")
                                ) {
                                    Text("Add a class")
                                }
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 4.dp,
                            bottom = contentPadding.calculateBottomPadding()
                        ),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(
                            items = daySessions,
                            key = { it.session.id }
                        ) { item ->
                            SwipeToDeleteClassItem(
                                item = item,
                                onTap = { editingClass = item },
                                onLongPress = { contextMenuClass = item },
                                onDelete = { viewModel.deleteClass(item) },
                                modifier = Modifier.animateItem()
                            )
                        }
                    }
                }
            }
        }

        // Undo glass snackbar floating above the bottom navigation bar
        GlassSnackbar(
            visible = undoSession != null,
            message = undoSession?.let { "Removed ${it.subject.name}" } ?: "",
            actionLabel = "Undo",
            onActionClick = { viewModel.undoDeleteClass() },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(
                    start = 16.dp,
                    end = 16.dp,
                    bottom = bottomBarHeightPadding + 12.dp
                )
        )
    }

    // Add / Edit class bottom sheet
    AddEditClassSheet(
        visible = showAddClassSheet || editingClass != null,
        editingItem = editingClass,
        initialWeekday = selectedWeekday,
        subjects = subjects,
        profile = profile,
        onCheckOverlaps = viewModel::findOverlaps,
        onDismissRequest = {
            editingClass = null
            onDismissAddClassSheet()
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
            editingClass = null
            onDismissAddClassSheet()
        }
    )

    // Long-press context menu sheet
    ClassContextMenuSheet(
        item = contextMenuClass,
        onDismissRequest = { contextMenuClass = null },
        onEdit = { target ->
            contextMenuClass = null
            editingClass = target
        },
        onDuplicateToDay = { target, targetDay ->
            contextMenuClass = null
            viewModel.duplicateClassToDay(target.session, targetDay)
        },
        onDelete = { target ->
            contextMenuClass = null
            viewModel.deleteClass(target)
        }
    )
}

@Composable
private fun WeekdaySelectorRow(
    selectedWeekday: Int,
    todayWeekday: Int,
    onSelectWeekday: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val theme = LocalKasamaTheme.current
    val shape = GlassShapes.Pill

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        (1..7).forEach { day ->
            val isSelected = day == selectedWeekday
            val isToday = day == todayWeekday
            val interactionSource = remember(day) { MutableInteractionSource() }
            val isPressed by interactionSource.collectIsPressedAsState()

            val tileModifier = if (isSelected) {
                Modifier.accentGlassTile(
                    dark = theme.dark,
                    accent = theme.accentColor,
                    pressed = isPressed,
                    shape = shape
                )
            } else {
                Modifier.glassTile(
                    dark = theme.dark,
                    pressed = isPressed,
                    shape = shape
                )
            }

            val textColor = when {
                isSelected && !theme.dark -> theme.accentColor
                isSelected && theme.dark -> Color.White
                else -> theme.textPrimary
            }

            val dotColor = when {
                isSelected && theme.dark -> Color.White
                else -> theme.accentColor
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp)
                    .minimumInteractiveComponentSize()
                    .testTag("weekday_chip_$day")
                    .semantics {
                        contentDescription = weekdayFullName(day) + if (isToday) ", Today" else ""
                        selected = isSelected
                    }
                    .glassPress(
                        interactionSource = interactionSource,
                        shape = shape,
                        accentColor = theme.accentColor,
                        role = Role.Tab,
                        onClick = { onSelectWeekday(day) }
                    )
                    .then(tileModifier)
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = weekdayShortName(day),
                    fontSize = 12.sp,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                    color = textColor,
                    maxLines = 1,
                    softWrap = false
                )
                Spacer(modifier = Modifier.height(3.dp))
                Box(
                    modifier = Modifier
                        .size(5.dp)
                        .background(
                            color = if (isToday) dotColor else Color.Transparent,
                            shape = GlassShapes.Disc
                        )
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeToDeleteClassItem(
    item: ClassSessionWithSubject,
    onTap: () -> Unit,
    onLongPress: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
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
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFFE5484D).copy(alpha = if (theme.dark) 0.30f else 0.22f), cardShape)
                    .border(0.75.dp, Color(0xFFE5484D).copy(alpha = 0.55f), cardShape)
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
                        contentDescription = "Delete class",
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
        ClassSessionCard(
            item = item,
            onTap = onTap,
            onLongPress = onLongPress
        )
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
private fun ClassSessionCard(
    item: ClassSessionWithSubject,
    onTap: () -> Unit,
    onLongPress: () -> Unit,
    modifier: Modifier = Modifier
) {
    val theme = LocalKasamaTheme.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val cardShape = GlassShapes.Card
    val subjectColor = subjectColorAt(item.subject.colorIndex)
    val barShape = remember { G2Shape(radius = 4.dp, power = 4f) }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .testTag("class_card_${item.session.id}")
            .glassPress(
                interactionSource = interactionSource,
                shape = cardShape,
                accentColor = theme.accentColor,
                onClick = null
            )
            .glassTile(
                dark = theme.dark,
                pressed = isPressed,
                shape = cardShape
            )
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onTap,
                onLongClick = onLongPress
            )
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Left vertical colour bar (G2 shape)
            Box(
                modifier = Modifier
                    .width(5.dp)
                    .fillMaxHeight()
                    .background(subjectColor, barShape)
                    .clip(barShape)
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = item.subject.name,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = theme.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    // Duration pill chip
                    Box(
                        modifier = Modifier
                            .glassTile(dark = theme.dark, pressed = false, shape = GlassShapes.Pill)
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = formatDuration(item.session.startMinutes, item.session.endMinutes),
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = theme.textSecondary,
                            maxLines = 1
                        )
                    }
                }

                Text(
                    text = formatTimeRange(item.session.startMinutes, item.session.endMinutes),
                    style = MaterialTheme.typography.bodyLarge,
                    color = theme.textPrimary
                )

                val yearSection = listOfNotNull(
                    item.session.yearLevel.takeIf { it.isNotBlank() },
                    item.session.section.takeIf { it.isNotBlank() }
                ).joinToString(" · ")

                val hasInfoChips = item.effectiveRoom.isNotBlank() ||
                    yearSection.isNotBlank() ||
                    item.effectiveTeacher.isNotBlank()

                if (hasInfoChips) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (item.effectiveRoom.isNotBlank()) {
                            SmallInfoPill(
                                icon = Icons.Outlined.Place,
                                text = item.effectiveRoom
                            )
                        }
                        if (yearSection.isNotBlank()) {
                            SmallInfoPill(
                                icon = Icons.Outlined.School,
                                text = yearSection
                            )
                        }
                        if (item.effectiveTeacher.isNotBlank()) {
                            SmallInfoPill(
                                icon = Icons.Outlined.Person,
                                text = item.effectiveTeacher
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SmallInfoPill(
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
            modifier = Modifier.size(13.dp)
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ClassContextMenuSheet(
    item: ClassSessionWithSubject?,
    onDismissRequest: () -> Unit,
    onEdit: (ClassSessionWithSubject) -> Unit,
    onDuplicateToDay: (ClassSessionWithSubject, Int) -> Unit,
    onDelete: (ClassSessionWithSubject) -> Unit
) {
    val theme = LocalKasamaTheme.current
    var pickingDuplicateDay by remember(item) { mutableStateOf(false) }

    GlassSheet(
        visible = item != null,
        onDismissRequest = onDismissRequest,
        title = item?.subject?.name ?: "Class options"
    ) {
        if (item != null) {
            if (!pickingDuplicateDay) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ContextActionRow(
                        icon = Icons.Outlined.Edit,
                        label = "Edit",
                        onClick = { onEdit(item) },
                        modifier = Modifier.testTag("context_menu_edit")
                    )
                    ContextActionRow(
                        icon = Icons.Outlined.ContentCopy,
                        label = "Duplicate to another day",
                        onClick = { pickingDuplicateDay = true },
                        modifier = Modifier.testTag("context_menu_duplicate")
                    )
                    ContextActionRow(
                        icon = Icons.Outlined.DeleteOutline,
                        label = "Delete",
                        tint = if (theme.dark) Color(0xFFFF8A8E) else Color(0xFFC62828),
                        onClick = { onDelete(item) },
                        modifier = Modifier.testTag("context_menu_delete")
                    )
                }
            } else {
                Text(
                    text = "Duplicate to which day?",
                    style = MaterialTheme.typography.bodyLarge,
                    color = theme.textSecondary
                )
                Spacer(modifier = Modifier.height(12.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    (1..7).forEach { day ->
                        GlassChip(
                            label = weekdayFullName(day),
                            selected = day == item.session.weekday,
                            onClick = { onDuplicateToDay(item, day) },
                            modifier = Modifier.testTag("duplicate_day_$day")
                        )
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
                GlassButton(
                    onClick = { pickingDuplicateDay = false },
                    style = GlassButtonStyle.Secondary,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Back")
                }
            }
        }
    }
}

@Composable
private fun ContextActionRow(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color? = null
) {
    val theme = LocalKasamaTheme.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val shape = GlassShapes.TileSmall
    val contentColor = tint ?: theme.textPrimary

    Row(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 52.dp)
            .minimumInteractiveComponentSize()
            .glassPress(
                interactionSource = interactionSource,
                shape = shape,
                accentColor = tint ?: theme.accentColor,
                role = Role.Button,
                onClick = onClick
            )
            .glassTile(
                dark = theme.dark,
                pressed = isPressed,
                shape = shape
            )
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
            color = contentColor
        )
    }
}
