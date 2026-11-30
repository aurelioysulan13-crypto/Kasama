package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.SubjectEntity
import com.example.data.local.Task
import com.example.data.local.TaskChecklistCodec
import com.example.data.local.TaskChecklistItem
import com.example.data.local.TaskPriority
import com.example.data.local.TaskReminderTiming
import com.example.data.local.TaskStatus
import com.example.data.local.TaskType
import com.example.ui.screens.formatTimeMinutes
import com.example.ui.theme.GlassShapes
import com.example.ui.theme.KasamaMotion
import com.example.ui.theme.LocalKasamaTheme
import com.example.ui.theme.glassDisc
import com.example.ui.theme.glassPress
import com.example.ui.theme.glassRim
import com.example.ui.theme.glassTile
import com.example.ui.theme.subjectColorAt
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.UUID

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddEditTaskSheet(
    visible: Boolean,
    editingTask: Task?,
    subjects: List<SubjectEntity> = emptyList(),
    onDismissRequest: () -> Unit,
    onSave: (
        title: String,
        subjectId: Long?,
        type: TaskType,
        dueDateIso: String?,
        dueTimeMinutes: Int?,
        priority: Int,
        status: TaskStatus,
        details: String,
        checklist: List<TaskChecklistItem>,
        reminderTiming: TaskReminderTiming
    ) -> Unit,
    onDelete: ((Task) -> Unit)? = null,
    onStartFocus: ((Task) -> Unit)? = null
) {
    val theme = LocalKasamaTheme.current
    var title by remember(visible, editingTask?.id) { mutableStateOf(editingTask?.title.orEmpty()) }
    var selectedSubjectId by remember(visible, editingTask?.id) { mutableStateOf(editingTask?.subjectId) }
    var subjectDropdownExpanded by remember(visible) { mutableStateOf(false) }
    var selectedType by remember(visible, editingTask?.id) {
        mutableStateOf(editingTask?.taskType ?: TaskType.ASSIGNMENT)
    }
    var selectedDate by remember(visible, editingTask?.id) {
        mutableStateOf(editingTask?.dueLocalDate())
    }
    var selectedTimeMinutes by remember(visible, editingTask?.id) {
        mutableStateOf(editingTask?.dueTimeMinutes)
    }
    var priority by remember(visible, editingTask?.id) {
        mutableIntStateOf(editingTask?.priority ?: TaskPriority.MEDIUM.value)
    }
    var status by remember(visible, editingTask?.id) {
        mutableStateOf(editingTask?.taskStatus ?: TaskStatus.TO_DO)
    }
    var details by remember(visible, editingTask?.id) { mutableStateOf(editingTask?.description.orEmpty()) }
    var checklist by remember(visible, editingTask?.id) {
        mutableStateOf(editingTask?.checklist ?: emptyList())
    }
    var newChecklistText by remember(visible) { mutableStateOf("") }
    var reminderTiming by remember(visible, editingTask?.id) {
        mutableStateOf(editingTask?.taskReminderTiming ?: TaskReminderTiming.NONE)
    }

    var showCalendarSheet by remember { mutableStateOf(false) }
    var showTimeSheet by remember { mutableStateOf(false) }

    LaunchedEffect(visible, editingTask?.id) {
        if (visible) {
            title = editingTask?.title.orEmpty()
            selectedSubjectId = editingTask?.subjectId
            subjectDropdownExpanded = false
            selectedType = editingTask?.taskType ?: TaskType.ASSIGNMENT
            selectedDate = editingTask?.dueLocalDate()
            selectedTimeMinutes = editingTask?.dueTimeMinutes
            priority = editingTask?.priority ?: TaskPriority.MEDIUM.value
            status = editingTask?.taskStatus ?: TaskStatus.TO_DO
            details = editingTask?.description.orEmpty()
            checklist = editingTask?.checklist ?: emptyList()
            newChecklistText = ""
            reminderTiming = editingTask?.taskReminderTiming ?: TaskReminderTiming.NONE
        }
    }

    val selectedSubject = subjects.firstOrNull { it.id == selectedSubjectId }

    val priorityOptions = remember {
        TaskPriority.entries.map {
            GlassSegmentOption(
                value = it.value,
                label = it.label,
                testTag = "task_priority_${it.label.lowercase()}"
            )
        }
    }

    val statusOptions = remember {
        TaskStatus.entries.map {
            GlassSegmentOption(
                value = it,
                label = it.label,
                testTag = "task_status_${it.storageKey.lowercase()}"
            )
        }
    }

    GlassSheet(
        visible = visible,
        onDismissRequest = onDismissRequest,
        title = if (editingTask == null) "Add task" else "Edit task"
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            GlassTextField(
                value = title,
                onValueChange = { title = it },
                placeholder = "Task title (e.g. Calculus Problem Set)",
                accessibilityLabel = "Task title",
                modifier = Modifier.testTag("task_title_input")
            )

            // Subject dropdown
            if (subjects.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Subject",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = theme.textSecondary
                    )
                    val dropdownInteraction = remember { MutableInteractionSource() }
                    val dropdownPressed by dropdownInteraction.collectIsPressedAsState()
                    val tileShape = GlassShapes.TileSmall

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("task_subject_dropdown_trigger")
                            .semantics { contentDescription = "Select subject" }
                            .glassPress(
                                interactionSource = dropdownInteraction,
                                shape = tileShape,
                                accentColor = theme.accentColor,
                                role = Role.DropdownList,
                                onClick = { subjectDropdownExpanded = !subjectDropdownExpanded }
                            )
                            .glassTile(
                                dark = theme.dark,
                                pressed = dropdownPressed || subjectDropdownExpanded,
                                shape = tileShape
                            )
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (selectedSubject != null) {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .background(subjectColorAt(selectedSubject.colorIndex), GlassShapes.Disc)
                                    .border(0.75.dp, glassRim(theme.dark), GlassShapes.Disc)
                            )
                            Text(
                                text = selectedSubject.name,
                                style = MaterialTheme.typography.bodyLarge,
                                color = theme.textPrimary,
                                modifier = Modifier.weight(1f)
                            )
                        } else {
                            Text(
                                text = "No subject",
                                style = MaterialTheme.typography.bodyLarge,
                                color = theme.textSecondary,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Icon(
                            imageVector = Icons.Outlined.KeyboardArrowDown,
                            contentDescription = null,
                            tint = theme.textSecondary
                        )
                    }

                    AnimatedVisibility(
                        visible = subjectDropdownExpanded,
                        enter = expandVertically(KasamaMotion.openTween()) + fadeIn(KasamaMotion.openTween()),
                        exit = shrinkVertically(KasamaMotion.closeTween()) + fadeOut(KasamaMotion.closeTween())
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .glassTile(dark = theme.dark, pressed = false, shape = GlassShapes.TileSmall)
                                .padding(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            SubjectDropdownRow(
                                name = "No subject",
                                color = null,
                                selected = selectedSubjectId == null,
                                onClick = {
                                    selectedSubjectId = null
                                    subjectDropdownExpanded = false
                                }
                            )
                            subjects.forEach { subject ->
                                SubjectDropdownRow(
                                    name = subject.name,
                                    color = subjectColorAt(subject.colorIndex),
                                    selected = selectedSubjectId == subject.id,
                                    onClick = {
                                        selectedSubjectId = subject.id
                                        subjectDropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Type chips
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Type",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                    color = theme.textSecondary
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TaskType.entries.forEach { taskType ->
                        GlassChip(
                            label = taskType.label,
                            selected = selectedType == taskType,
                            onClick = { selectedType = taskType },
                            modifier = Modifier.testTag("task_type_${taskType.storageKey.lowercase()}")
                        )
                    }
                }
            }

            // Date + Time buttons (Custom Glass Month Calendar & Glass Time Picker)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Due date & time",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                    color = theme.textSecondary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GlassButton(
                        onClick = { showCalendarSheet = true },
                        style = GlassButtonStyle.Secondary,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("task_due_date_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CalendarMonth,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = selectedDate?.format(
                                DateTimeFormatter.ofPattern("EEE, d MMM", Locale.getDefault())
                            ) ?: "Date",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (selectedDate != null) {
                        GlassIconButton(
                            onClick = {
                                selectedDate = null
                                selectedTimeMinutes = null
                                reminderTiming = TaskReminderTiming.NONE
                            },
                            contentDescription = "Clear due date",
                            modifier = Modifier.testTag("task_clear_date_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GlassButton(
                        onClick = {
                            if (selectedDate == null) {
                                selectedDate = LocalDate.now()
                            }
                            showTimeSheet = true
                        },
                        style = GlassButtonStyle.Secondary,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("task_due_time_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Schedule,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = selectedTimeMinutes?.let { formatTimeMinutes(it) } ?: "Optional time"
                        )
                    }
                    if (selectedTimeMinutes != null) {
                        GlassIconButton(
                            onClick = { selectedTimeMinutes = null },
                            contentDescription = "Clear due time",
                            modifier = Modifier.testTag("task_clear_time_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            // Priority segmented control
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Priority",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                    color = theme.textSecondary
                )
                GlassSegmentedControl(
                    options = priorityOptions,
                    selectedValue = priority,
                    onSelect = { priority = it },
                    modifier = Modifier.testTag("task_priority_segmented")
                )
            }

            // Status segmented control (when editing, or also allow setting Doing directly)
            if (editingTask != null) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Status",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = theme.textSecondary
                    )
                    GlassSegmentedControl(
                        options = statusOptions,
                        selectedValue = status,
                        onSelect = { status = it },
                        modifier = Modifier.testTag("task_status_segmented")
                    )
                }
            }

            // Details (multi-line)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Details",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                    color = theme.textSecondary
                )
                GlassTextField(
                    value = details,
                    onValueChange = { details = it },
                    placeholder = "Notes, chapters, rubric links...",
                    accessibilityLabel = "Task details",
                    singleLine = false,
                    modifier = Modifier
                        .defaultMinSize(minHeight = 84.dp)
                        .testTag("task_description_input")
                )
            }

            // Checklist editor (add, toggle, remove, reorder)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Checklist",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                    color = theme.textSecondary
                )
                checklist.forEachIndexed { index, item ->
                    ChecklistEditorRow(
                        item = item,
                        canMoveUp = index > 0,
                        canMoveDown = index < checklist.lastIndex,
                        onToggleDone = {
                            checklist = checklist.map {
                                if (it.id == item.id) it.copy(done = !it.done) else it
                            }
                        },
                        onMoveUp = {
                            if (index > 0) {
                                val mutable = checklist.toMutableList()
                                val swapped = mutable.removeAt(index)
                                mutable.add(index - 1, swapped)
                                checklist = mutable
                            }
                        },
                        onMoveDown = {
                            if (index < checklist.lastIndex) {
                                val mutable = checklist.toMutableList()
                                val swapped = mutable.removeAt(index)
                                mutable.add(index + 1, swapped)
                                checklist = mutable
                            }
                        },
                        onRemove = {
                            checklist = checklist.filterNot { it.id == item.id }
                        }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GlassTextField(
                        value = newChecklistText,
                        onValueChange = { newChecklistText = it },
                        placeholder = "Add sub-item",
                        accessibilityLabel = "New checklist item",
                        modifier = Modifier
                            .weight(1f)
                            .testTag("task_checklist_input")
                    )
                    GlassIconButton(
                        onClick = {
                            val clean = newChecklistText.trim()
                            if (clean.isNotEmpty()) {
                                checklist = checklist + TaskChecklistItem(
                                    id = UUID.randomUUID().toString(),
                                    text = clean,
                                    done = false
                                )
                                newChecklistText = ""
                            }
                        },
                        contentDescription = "Add checklist item",
                        accentTinted = newChecklistText.trim().isNotEmpty(),
                        modifier = Modifier.testTag("task_checklist_add_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // Remind me option (schedules via Stage 4 ReminderScheduler)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.NotificationsActive,
                        contentDescription = null,
                        tint = theme.accentColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Remind me",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = theme.textSecondary
                    )
                }
                if (selectedDate == null) {
                    Text(
                        text = "Pick a due date above to enable a reminder.",
                        style = MaterialTheme.typography.bodySmall,
                        color = theme.textSecondary.copy(alpha = 0.78f)
                    )
                }
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TaskReminderTiming.entries.forEach { timing ->
                        val enabled = timing == TaskReminderTiming.NONE || selectedDate != null
                        GlassChip(
                            label = timing.label,
                            selected = reminderTiming == timing,
                            enabled = enabled,
                            onClick = { reminderTiming = timing },
                            modifier = Modifier.testTag("task_reminder_${timing.storageKey.lowercase()}")
                        )
                    }
                }
            }

            if (editingTask != null && onStartFocus != null && !editingTask.isCompleted) {
                GlassButton(
                    onClick = { onStartFocus(editingTask) },
                    style = GlassButtonStyle.Secondary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("task_sheet_focus_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Timer,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Text("Focus on this task")
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (editingTask != null && onDelete != null) {
                GlassIconButton(
                    onClick = { onDelete(editingTask) },
                    contentDescription = "Delete task",
                    modifier = Modifier.testTag("task_delete_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            GlassButton(
                onClick = onDismissRequest,
                style = GlassButtonStyle.Secondary,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text("Cancel")
            }

            GlassButton(
                onClick = {
                    val finalChecklist = if (newChecklistText.trim().isNotEmpty()) {
                        checklist + TaskChecklistItem(
                            id = UUID.randomUUID().toString(),
                            text = newChecklistText.trim(),
                            done = false
                        )
                    } else {
                        checklist
                    }
                    onSave(
                        title,
                        selectedSubjectId,
                        selectedType,
                        selectedDate?.format(DateTimeFormatter.ISO_LOCAL_DATE),
                        selectedTimeMinutes,
                        priority,
                        status,
                        details,
                        finalChecklist,
                        if (selectedDate == null) TaskReminderTiming.NONE else reminderTiming
                    )
                },
                enabled = title.trim().isNotEmpty(),
                style = GlassButtonStyle.Primary,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("task_save_button")
            ) {
                Text("Save")
            }
        }
    }

    GlassCalendarSheet(
        visible = showCalendarSheet,
        title = "Task due date",
        initialDate = selectedDate ?: LocalDate.now(),
        onDismissRequest = { showCalendarSheet = false },
        onConfirm = { picked ->
            selectedDate = picked
            showCalendarSheet = false
        }
    )

    GlassTimePickerSheet(
        visible = showTimeSheet,
        title = "Task due time",
        initialMinutes = selectedTimeMinutes ?: (17 * 60),
        onDismissRequest = { showTimeSheet = false },
        onConfirm = { picked ->
            selectedTimeMinutes = picked
            showTimeSheet = false
        }
    )
}

@Composable
private fun SubjectDropdownRow(
    name: String,
    color: Color?,
    selected: Boolean,
    onClick: () -> Unit
) {
    val theme = LocalKasamaTheme.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .glassPress(
                interactionSource = interactionSource,
                shape = GlassShapes.TileSmall,
                accentColor = theme.accentColor,
                onClick = onClick
            )
            .glassTile(
                dark = theme.dark,
                pressed = pressed || selected,
                shape = GlassShapes.TileSmall
            )
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (color != null) {
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .background(color, GlassShapes.Disc)
            )
        }
        Text(
            text = name,
            style = MaterialTheme.typography.bodyLarge,
            color = theme.textPrimary,
            modifier = Modifier.weight(1f)
        )
        if (selected) {
            Icon(
                imageVector = Icons.Outlined.Check,
                contentDescription = "Selected",
                tint = theme.accentColor,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun ChecklistEditorRow(
    item: TaskChecklistItem,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onToggleDone: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onRemove: () -> Unit
) {
    val theme = LocalKasamaTheme.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .glassTile(dark = theme.dark, pressed = false, shape = GlassShapes.TileSmall)
            .padding(start = 8.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .glassPress(
                    interactionSource = interactionSource,
                    shape = GlassShapes.Disc,
                    accentColor = theme.accentColor,
                    role = Role.Checkbox,
                    onClick = onToggleDone
                ),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .glassDisc(
                        dark = theme.dark,
                        pressed = pressed,
                        accentTint = if (item.done) theme.accentColor else null
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (item.done) {
                    Icon(
                        imageVector = Icons.Outlined.Check,
                        contentDescription = null,
                        tint = if (theme.dark) Color.White else theme.accentColor,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
        }

        Text(
            text = item.text,
            style = MaterialTheme.typography.bodyMedium.copy(
                textDecoration = if (item.done) TextDecoration.LineThrough else TextDecoration.None
            ),
            color = if (item.done) theme.textSecondary else theme.textPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )

        if (canMoveUp) {
            GlassIconButton(
                onClick = onMoveUp,
                contentDescription = "Move ${item.text} up"
            ) {
                Icon(
                    imageVector = Icons.Outlined.ArrowUpward,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        if (canMoveDown) {
            GlassIconButton(
                onClick = onMoveDown,
                contentDescription = "Move ${item.text} down"
            ) {
                Icon(
                    imageVector = Icons.Outlined.ArrowDownward,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        GlassIconButton(
            onClick = onRemove,
            contentDescription = "Remove ${item.text}"
        ) {
            Icon(
                imageVector = Icons.Outlined.Close,
                contentDescription = null,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}
