package com.example.ui.screens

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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.WarningAmber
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.ClassSessionWithSubject
import com.example.data.local.StudentProfile
import com.example.data.local.SubjectEntity
import com.example.ui.components.GlassButton
import com.example.ui.components.GlassButtonStyle
import com.example.ui.components.GlassChip
import com.example.ui.components.GlassSheet
import com.example.ui.components.GlassTextField
import com.example.ui.components.GlassTimePickerSheet
import com.example.ui.components.SubjectColorRow
import com.example.ui.theme.GlassShapes
import com.example.ui.theme.KasamaMotion
import com.example.ui.theme.LocalKasamaTheme
import com.example.ui.theme.glassPress
import com.example.ui.theme.glassRim
import com.example.ui.theme.glassTile
import com.example.ui.theme.subjectColorAt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddEditClassSheet(
    visible: Boolean,
    editingItem: ClassSessionWithSubject?,
    initialWeekday: Int,
    subjects: List<SubjectEntity>,
    profile: StudentProfile,
    onCheckOverlaps: (weekdays: List<Int>, startMinutes: Int, endMinutes: Int, excludingSessionId: Long?) -> List<ClassOverlapWarning>,
    onDismissRequest: () -> Unit,
    onSave: (
        editingSessionId: Long?,
        existingWeekday: Int?,
        existingSubjectId: Long?,
        isNewSubject: Boolean,
        newSubjectName: String,
        subjectColorIndex: Int,
        teacher: String,
        room: String,
        yearLevel: String,
        section: String,
        selectedWeekdays: List<Int>,
        startMinutes: Int,
        endMinutes: Int
    ) -> Unit
) {
    val theme = LocalKasamaTheme.current
    val isEditing = editingItem != null

    var selectedSubjectId by remember(visible, editingItem) {
        mutableStateOf(editingItem?.subject?.id ?: subjects.firstOrNull()?.id)
    }
    var isNewSubject by remember(visible, editingItem, subjects.size) {
        mutableStateOf(editingItem == null && subjects.isEmpty())
    }
    var subjectDropdownExpanded by remember(visible) { mutableStateOf(false) }

    var newSubjectName by remember(visible, editingItem) { mutableStateOf("") }
    var colorIndex by remember(visible, editingItem) {
        mutableIntStateOf(editingItem?.subject?.colorIndex ?: 0)
    }
    var teacher by remember(visible, editingItem) {
        mutableStateOf(editingItem?.session?.teacher ?: "")
    }
    var room by remember(visible, editingItem) {
        mutableStateOf(editingItem?.session?.room ?: "")
    }
    var yearLevel by remember(visible, editingItem) {
        mutableStateOf(editingItem?.session?.yearLevel ?: profile.defaultYearLevel)
    }
    var section by remember(visible, editingItem) {
        mutableStateOf(editingItem?.session?.section ?: profile.defaultSection)
    }
    var selectedWeekdays by remember(visible, editingItem, initialWeekday) {
        mutableStateOf(
            if (editingItem != null) listOf(editingItem.session.weekday) else listOf(initialWeekday)
        )
    }
    var startMinutes by remember(visible, editingItem) {
        mutableIntStateOf(editingItem?.session?.startMinutes ?: 8 * 60)
    }
    var endMinutes by remember(visible, editingItem) {
        mutableIntStateOf(editingItem?.session?.endMinutes ?: 9 * 60 + 30)
    }

    var validationError by remember(visible) { mutableStateOf<String?>(null) }
    var showStartPicker by remember(visible) { mutableStateOf(false) }
    var showEndPicker by remember(visible) { mutableStateOf(false) }

    LaunchedEffect(visible, editingItem, subjects) {
        if (visible && editingItem == null && !isNewSubject && selectedSubjectId == null && subjects.isNotEmpty()) {
            selectedSubjectId = subjects.first().id
            colorIndex = subjects.first().colorIndex
        }
    }

    val selectedSubject = subjects.firstOrNull { it.id == selectedSubjectId }

    val timeInvalid = endMinutes <= startMinutes
    val overlapWarnings = remember(visible, selectedWeekdays, startMinutes, endMinutes, editingItem) {
        if (!visible || timeInvalid || selectedWeekdays.isEmpty()) {
            emptyList()
        } else {
            onCheckOverlaps(selectedWeekdays, startMinutes, endMinutes, editingItem?.session?.id)
        }
    }

    GlassSheet(
        visible = visible,
        onDismissRequest = onDismissRequest,
        title = if (isEditing) "Edit class" else "Add class"
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Subject selector / dropdown + New subject option
            Text(
                text = "Subject",
                style = MaterialTheme.typography.bodySmall,
                color = theme.textSecondary
            )

            if (subjects.isNotEmpty()) {
                val dropdownInteraction = remember { MutableInteractionSource() }
                val dropdownPressed by dropdownInteraction.collectIsPressedAsState()
                val tileShape = GlassShapes.TileSmall

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("subject_dropdown_trigger")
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
                    if (!isNewSubject && selectedSubject != null) {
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
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = null,
                            tint = theme.accentColor,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "New subject",
                            style = MaterialTheme.typography.bodyLarge,
                            color = theme.accentColor,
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
                        subjects.forEach { subject ->
                            val itemInteraction = remember(subject.id) { MutableInteractionSource() }
                            val itemPressed by itemInteraction.collectIsPressedAsState()
                            val isChosen = !isNewSubject && selectedSubjectId == subject.id

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .glassPress(
                                        interactionSource = itemInteraction,
                                        shape = GlassShapes.TileSmall,
                                        accentColor = theme.accentColor,
                                        onClick = {
                                            isNewSubject = false
                                            selectedSubjectId = subject.id
                                            colorIndex = subject.colorIndex
                                            subjectDropdownExpanded = false
                                            validationError = null
                                        }
                                    )
                                    .glassTile(
                                        dark = theme.dark,
                                        pressed = itemPressed || isChosen,
                                        shape = GlassShapes.TileSmall
                                    )
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .background(subjectColorAt(subject.colorIndex), GlassShapes.Disc)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = subject.name,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = theme.textPrimary
                                    )
                                    val subMeta = listOfNotNull(
                                        subject.room.takeIf { it.isNotBlank() },
                                        subject.teacher.takeIf { it.isNotBlank() }
                                    ).joinToString(" · ")
                                    if (subMeta.isNotBlank()) {
                                        Text(
                                            text = subMeta,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = theme.textSecondary
                                        )
                                    }
                                }
                            }
                        }

                        // "New subject" option
                        val newInteraction = remember { MutableInteractionSource() }
                        val newPressed by newInteraction.collectIsPressedAsState()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("subject_dropdown_new_option")
                                .glassPress(
                                    interactionSource = newInteraction,
                                    shape = GlassShapes.TileSmall,
                                    accentColor = theme.accentColor,
                                    onClick = {
                                        isNewSubject = true
                                        selectedSubjectId = null
                                        subjectDropdownExpanded = false
                                        validationError = null
                                    }
                                )
                                .glassTile(
                                    dark = theme.dark,
                                    pressed = newPressed || isNewSubject,
                                    shape = GlassShapes.TileSmall
                                )
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Add,
                                contentDescription = null,
                                tint = theme.accentColor,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "New subject",
                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = if (theme.dark) Color.White else theme.accentColor
                            )
                        }
                    }
                }
            }

            if (isNewSubject || subjects.isEmpty()) {
                GlassTextField(
                    value = newSubjectName,
                    onValueChange = {
                        newSubjectName = it
                        validationError = null
                    },
                    placeholder = "Subject name (e.g. Calculus)",
                    accessibilityLabel = "Subject name",
                    modifier = Modifier.testTag("class_subject_name_input")
                )
            }

            GlassTextField(
                value = teacher,
                onValueChange = { teacher = it },
                placeholder = if (!isNewSubject && selectedSubject?.teacher?.isNotBlank() == true) {
                    "Teacher (default: ${selectedSubject.teacher})"
                } else {
                    "Teacher"
                },
                accessibilityLabel = "Teacher",
                modifier = Modifier.testTag("class_teacher_input")
            )

            GlassTextField(
                value = room,
                onValueChange = { room = it },
                placeholder = if (!isNewSubject && selectedSubject?.room?.isNotBlank() == true) {
                    "Room (default: ${selectedSubject.room})"
                } else {
                    "Room"
                },
                accessibilityLabel = "Room",
                modifier = Modifier.testTag("class_room_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                GlassTextField(
                    value = yearLevel,
                    onValueChange = { yearLevel = it },
                    placeholder = "Year level",
                    accessibilityLabel = "Year level",
                    modifier = Modifier
                        .weight(1f)
                        .testTag("class_year_level_input")
                )
                GlassTextField(
                    value = section,
                    onValueChange = { section = it },
                    placeholder = "Section",
                    accessibilityLabel = "Section",
                    modifier = Modifier
                        .weight(1f)
                        .testTag("class_section_input")
                )
            }

            // Weekday multi-select row
            Text(
                text = "Days",
                style = MaterialTheme.typography.bodySmall,
                color = theme.textSecondary
            )
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                (1..7).forEach { day ->
                    val isDaySelected = day in selectedWeekdays
                    GlassChip(
                        label = weekdayShortName(day),
                        selected = isDaySelected,
                        onClick = {
                            selectedWeekdays = if (isDaySelected) {
                                selectedWeekdays - day
                            } else {
                                (selectedWeekdays + day).sorted()
                            }
                            validationError = null
                        },
                        modifier = Modifier.testTag("class_day_chip_$day")
                    )
                }
            }

            // Start & End time buttons
            Text(
                text = "Time",
                style = MaterialTheme.typography.bodySmall,
                color = theme.textSecondary
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                GlassButton(
                    onClick = { showStartPicker = true },
                    style = GlassButtonStyle.Secondary,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("class_start_time_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Schedule,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(text = formatTimeMinutes(startMinutes))
                }
                GlassButton(
                    onClick = { showEndPicker = true },
                    style = GlassButtonStyle.Secondary,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("class_end_time_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Schedule,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(text = formatTimeMinutes(endMinutes))
                }
            }

            // Colour picker row of 8 circular swatches
            Text(
                text = "Subject colour",
                style = MaterialTheme.typography.bodySmall,
                color = theme.textSecondary
            )
            SubjectColorRow(
                selectedIndex = colorIndex,
                onColorSelected = { colorIndex = it }
            )

            // Validation error banner
            if (timeInvalid || validationError != null) {
                val errText = validationError ?: "End time must be after start time."
                InlineGlassMessage(
                    message = errText,
                    tintColor = Color(0xFFE5484D)
                )
            }

            // Overlap warning banner (still allows saving)
            if (overlapWarnings.isNotEmpty()) {
                val first = overlapWarnings.first()
                val extra = if (overlapWarnings.size > 1) " (+${overlapWarnings.size - 1} more)" else ""
                InlineGlassMessage(
                    message = "Overlaps with ${first.conflictingClassName} on ${weekdayShortName(first.weekday)} (${formatTimeRange(first.startMinutes, first.endMinutes)})$extra",
                    tintColor = Color(0xFFFF8A3D)
                )
            }

            Spacer(modifier = Modifier.height(4.dp))
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            GlassButton(
                onClick = onDismissRequest,
                style = GlassButtonStyle.Secondary,
                modifier = Modifier
                    .weight(1f)
                    .testTag("class_cancel_button")
            ) {
                Text("Cancel")
            }
            GlassButton(
                onClick = {
                    val creatingNew = isNewSubject || subjects.isEmpty() || selectedSubjectId == null
                    when {
                        creatingNew && newSubjectName.isBlank() -> {
                            validationError = "Please enter a subject name."
                        }
                        selectedWeekdays.isEmpty() -> {
                            validationError = "Please choose at least one day."
                        }
                        endMinutes <= startMinutes -> {
                            validationError = "End time must be after start time."
                        }
                        else -> {
                            onSave(
                                editingItem?.session?.id,
                                editingItem?.session?.weekday,
                                if (creatingNew) null else selectedSubjectId,
                                creatingNew,
                                newSubjectName,
                                colorIndex,
                                teacher,
                                room,
                                yearLevel,
                                section,
                                selectedWeekdays,
                                startMinutes,
                                endMinutes
                            )
                            onDismissRequest()
                        }
                    }
                },
                style = GlassButtonStyle.Primary,
                modifier = Modifier
                    .weight(1f)
                    .testTag("class_save_button")
            ) {
                Text("Save")
            }
        }
    }

    GlassTimePickerSheet(
        visible = showStartPicker,
        title = "Start time",
        initialMinutes = startMinutes,
        onDismissRequest = { showStartPicker = false },
        onConfirm = { picked ->
            startMinutes = picked
            if (endMinutes <= picked) {
                endMinutes = (picked + 60).coerceAtMost(23 * 60 + 55)
            }
            validationError = null
            showStartPicker = false
        }
    )

    GlassTimePickerSheet(
        visible = showEndPicker,
        title = "End time",
        initialMinutes = endMinutes,
        onDismissRequest = { showEndPicker = false },
        onConfirm = { picked ->
            endMinutes = picked
            validationError = null
            showEndPicker = false
        }
    )
}

@Composable
private fun InlineGlassMessage(
    message: String,
    tintColor: Color,
    modifier: Modifier = Modifier
) {
    val theme = LocalKasamaTheme.current
    val shape = GlassShapes.TileSmall
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(tintColor.copy(alpha = if (theme.dark) 0.18f else 0.14f), shape)
            .border(0.75.dp, tintColor.copy(alpha = 0.50f), shape)
            .clip(shape)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Outlined.WarningAmber,
            contentDescription = null,
            tint = tintColor,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = theme.textPrimary
        )
    }
}
