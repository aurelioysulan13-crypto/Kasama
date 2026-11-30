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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Schedule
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
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.ExamEntity
import com.example.data.local.ExamStatus
import com.example.data.local.ExamType
import com.example.data.local.NoteWithSubject
import com.example.data.local.SubjectEntity
import com.example.ui.screens.formatTimeMinutes
import com.example.ui.theme.GlassShapes
import com.example.ui.theme.KasamaMotion
import com.example.ui.theme.LocalKasamaTheme
import com.example.ui.theme.glassPress
import com.example.ui.theme.glassRim
import com.example.ui.theme.glassTile
import com.example.ui.theme.subjectColorAt
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddEditExamSheet(
    visible: Boolean,
    editingExam: ExamEntity?,
    subjects: List<SubjectEntity>,
    availableNotes: List<NoteWithSubject> = emptyList(),
    initialLinkedNoteIds: List<Long> = emptyList(),
    onDismissRequest: () -> Unit,
    onSave: (
        title: String,
        subjectId: Long?,
        dateIso: String,
        timeMinutes: Int?,
        room: String,
        type: ExamType,
        coverage: List<String>,
        weightPercent: Double?,
        status: ExamStatus,
        score: Double?,
        total: Double?,
        linkedNoteIds: List<Long>
    ) -> Unit,
    onDelete: ((ExamEntity) -> Unit)? = null
) {
    val theme = LocalKasamaTheme.current
    var title by remember(visible, editingExam?.id) { mutableStateOf(editingExam?.title.orEmpty()) }
    var selectedSubjectId by remember(visible, editingExam?.id) { mutableStateOf(editingExam?.subjectId) }
    var subjectDropdownExpanded by remember(visible) { mutableStateOf(false) }
    var selectedDate by remember(visible, editingExam?.id) {
        mutableStateOf(editingExam?.examLocalDate() ?: LocalDate.now().plusDays(7))
    }
    var selectedTimeMinutes by remember(visible, editingExam?.id) {
        mutableStateOf(editingExam?.timeMinutes)
    }
    var room by remember(visible, editingExam?.id) { mutableStateOf(editingExam?.room.orEmpty()) }
    var selectedType by remember(visible, editingExam?.id) {
        mutableStateOf(editingExam?.examType ?: ExamType.MIDTERM)
    }
    var coverage by remember(visible, editingExam?.id) {
        mutableStateOf(editingExam?.coverage ?: emptyList())
    }
    var topicDraft by remember(visible) { mutableStateOf("") }
    var weightText by remember(visible, editingExam?.id) {
        mutableStateOf(editingExam?.weightPercent?.let { formatNumericDraft(it) }.orEmpty())
    }
    var status by remember(visible, editingExam?.id) {
        mutableStateOf(editingExam?.examStatus ?: ExamStatus.UPCOMING)
    }
    var scoreText by remember(visible, editingExam?.id) {
        mutableStateOf(editingExam?.score?.let { formatNumericDraft(it) }.orEmpty())
    }
    var totalText by remember(visible, editingExam?.id) {
        mutableStateOf(editingExam?.total?.let { formatNumericDraft(it) }.orEmpty())
    }
    var linkedNoteIds by remember(visible, editingExam?.id, initialLinkedNoteIds) {
        mutableStateOf(initialLinkedNoteIds.toSet())
    }

    var showCalendarSheet by remember { mutableStateOf(false) }
    var showTimeSheet by remember { mutableStateOf(false) }
    var showLinkNotesSheet by remember { mutableStateOf(false) }

    LaunchedEffect(visible, editingExam?.id, initialLinkedNoteIds) {
        if (visible) {
            title = editingExam?.title.orEmpty()
            selectedSubjectId = editingExam?.subjectId
            subjectDropdownExpanded = false
            selectedDate = editingExam?.examLocalDate() ?: LocalDate.now().plusDays(7)
            selectedTimeMinutes = editingExam?.timeMinutes
            room = editingExam?.room.orEmpty()
            selectedType = editingExam?.examType ?: ExamType.MIDTERM
            coverage = editingExam?.coverage ?: emptyList()
            topicDraft = ""
            weightText = editingExam?.weightPercent?.let { formatNumericDraft(it) }.orEmpty()
            status = editingExam?.examStatus ?: ExamStatus.UPCOMING
            scoreText = editingExam?.score?.let { formatNumericDraft(it) }.orEmpty()
            totalText = editingExam?.total?.let { formatNumericDraft(it) }.orEmpty()
            linkedNoteIds = initialLinkedNoteIds.toSet()
        }
    }

    val addTopicChip: () -> Unit = {
        val clean = topicDraft.replace("\n", "").trim()
        if (clean.isNotEmpty() && coverage.none { it.equals(clean, ignoreCase = true) }) {
            coverage = coverage + clean
        }
        topicDraft = ""
    }

    val selectedSubject = subjects.firstOrNull { it.id == selectedSubjectId }
    val statusOptions = remember {
        ExamStatus.entries.map {
            GlassSegmentOption(
                value = it,
                label = it.label,
                testTag = "exam_status_${it.storageKey.lowercase()}"
            )
        }
    }

    GlassSheet(
        visible = visible,
        onDismissRequest = onDismissRequest,
        title = if (editingExam == null) "Add exam" else "Edit exam"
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
                placeholder = "Exam title (e.g. Calculus Midterm)",
                accessibilityLabel = "Exam title",
                modifier = Modifier.testTag("exam_title_input")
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
                            .testTag("exam_subject_dropdown_trigger")
                            .semantics { contentDescription = "Select exam subject" }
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
                            ExamSubjectRow(
                                name = "No subject",
                                color = null,
                                selected = selectedSubjectId == null,
                                onClick = {
                                    selectedSubjectId = null
                                    subjectDropdownExpanded = false
                                }
                            )
                            subjects.forEach { subject ->
                                ExamSubjectRow(
                                    name = subject.name,
                                    color = subjectColorAt(subject.colorIndex),
                                    selected = selectedSubjectId == subject.id,
                                    onClick = {
                                        selectedSubjectId = subject.id
                                        if (room.isBlank() && subject.room.isNotBlank()) {
                                            room = subject.room
                                        }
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
                    ExamType.entries.forEach { examType ->
                        GlassChip(
                            label = examType.label,
                            selected = selectedType == examType,
                            onClick = { selectedType = examType },
                            modifier = Modifier.testTag("exam_type_${examType.storageKey.lowercase()}")
                        )
                    }
                }
            }

            // Date & Time
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Date & time",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                    color = theme.textSecondary
                )
                GlassButton(
                    onClick = { showCalendarSheet = true },
                    style = GlassButtonStyle.Secondary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("exam_date_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CalendarMonth,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        selectedDate.format(
                            DateTimeFormatter.ofPattern("EEEE, d MMM yyyy", Locale.getDefault())
                        )
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GlassButton(
                        onClick = { showTimeSheet = true },
                        style = GlassButtonStyle.Secondary,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("exam_time_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Schedule,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(selectedTimeMinutes?.let { formatTimeMinutes(it) } ?: "Optional time")
                    }
                    if (selectedTimeMinutes != null) {
                        GlassIconButton(
                            onClick = { selectedTimeMinutes = null },
                            contentDescription = "Clear exam time",
                            modifier = Modifier.testTag("exam_clear_time_button")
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

            // Room + Weight %
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(
                    modifier = Modifier.weight(1.4f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Room",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = theme.textSecondary
                    )
                    GlassTextField(
                        value = room,
                        onValueChange = { room = it },
                        placeholder = "Room 301",
                        accessibilityLabel = "Exam room",
                        modifier = Modifier.testTag("exam_room_input")
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Weight %",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = theme.textSecondary
                    )
                    GlassTextField(
                        value = weightText,
                        onValueChange = { input ->
                            weightText = input.filter { it.isDigit() || it == '.' }
                        },
                        placeholder = "Optional",
                        accessibilityLabel = "Exam weight percentage",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.testTag("exam_weight_input")
                    )
                }
            }

            // Coverage editor (type topic and press Enter to add chip)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Coverage",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                    color = theme.textSecondary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GlassTextField(
                        value = topicDraft,
                        onValueChange = { incoming ->
                            if (incoming.contains('\n')) {
                                val parts = incoming.split('\n')
                                parts.dropLast(1).forEach { line ->
                                    val clean = line.trim()
                                    if (clean.isNotEmpty() && coverage.none { it.equals(clean, ignoreCase = true) }) {
                                        coverage = coverage + clean
                                    }
                                }
                                topicDraft = parts.last()
                            } else {
                                topicDraft = incoming
                            }
                        },
                        placeholder = "Type a topic and press Enter",
                        accessibilityLabel = "Coverage topic",
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { addTopicChip() }),
                        modifier = Modifier
                            .weight(1f)
                            .onPreviewKeyEvent { event ->
                                if (event.type == KeyEventType.KeyDown &&
                                    (event.key == Key.Enter || event.key == Key.NumPadEnter)
                                ) {
                                    addTopicChip()
                                    true
                                } else {
                                    false
                                }
                            }
                            .testTag("exam_coverage_input")
                    )
                    GlassIconButton(
                        onClick = addTopicChip,
                        contentDescription = "Add coverage topic",
                        accentTinted = topicDraft.trim().isNotEmpty(),
                        modifier = Modifier.testTag("exam_coverage_add_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                if (coverage.isNotEmpty()) {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        coverage.forEach { topic ->
                            Row(
                                modifier = Modifier
                                    .glassTile(dark = theme.dark, pressed = false, shape = GlassShapes.Pill)
                                    .padding(start = 12.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = topic,
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                    color = theme.textPrimary
                                )
                                GlassIconButton(
                                    onClick = { coverage = coverage.filterNot { it == topic } },
                                    contentDescription = "Remove topic $topic",
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Link notes button (wired to Notes)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val linkedNotes = availableNotes.filter { it.note.id in linkedNoteIds }
                GlassButton(
                    onClick = { showLinkNotesSheet = true },
                    enabled = true,
                    style = GlassButtonStyle.Secondary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("exam_link_notes_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Description,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        if (linkedNotes.isEmpty()) {
                            "Link notes"
                        } else {
                            val noun = if (linkedNotes.size == 1) "note" else "notes"
                            "Link notes (${linkedNotes.size} $noun)"
                        }
                    )
                }
                if (linkedNotes.isNotEmpty()) {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        linkedNotes.forEach { entry ->
                            Row(
                                modifier = Modifier
                                    .glassTile(dark = theme.dark, pressed = false, shape = GlassShapes.Pill)
                                    .padding(start = 10.dp, end = 6.dp, top = 5.dp, bottom = 5.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = entry.note.title.ifBlank { "Untitled note" },
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                    color = theme.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                GlassIconButton(
                                    onClick = { linkedNoteIds = linkedNoteIds - entry.note.id },
                                    contentDescription = "Unlink ${entry.note.title}",
                                    modifier = Modifier.size(24.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = null,
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (editingExam != null) {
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
                        modifier = Modifier.testTag("exam_status_segmented")
                    )
                }

                if (status == ExamStatus.DONE) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Score",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = theme.textSecondary
                            )
                            GlassTextField(
                                value = scoreText,
                                onValueChange = { s -> scoreText = s.filter { it.isDigit() || it == '.' } },
                                placeholder = "e.g. 42",
                                accessibilityLabel = "Exam score",
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.testTag("exam_score_input")
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Total",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = theme.textSecondary
                            )
                            GlassTextField(
                                value = totalText,
                                onValueChange = { t -> totalText = t.filter { it.isDigit() || it == '.' } },
                                placeholder = "e.g. 50",
                                accessibilityLabel = "Exam total points",
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.testTag("exam_total_input")
                            )
                        }
                    }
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
            if (editingExam != null && onDelete != null) {
                GlassIconButton(
                    onClick = { onDelete(editingExam) },
                    contentDescription = "Delete exam",
                    modifier = Modifier.testTag("exam_delete_button")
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
                    val pendingTopic = topicDraft.replace("\n", "").trim()
                    val finalCoverage = if (pendingTopic.isNotEmpty() && coverage.none { it.equals(pendingTopic, ignoreCase = true) }) {
                        coverage + pendingTopic
                    } else {
                        coverage
                    }
                    val weight = weightText.toDoubleOrNull()?.takeIf { it > 0.0 && it <= 100.0 }
                    val scoreVal = scoreText.toDoubleOrNull()
                    val totalVal = totalText.toDoubleOrNull()?.takeIf { it > 0.0 }
                    onSave(
                        title,
                        selectedSubjectId,
                        selectedDate.format(DateTimeFormatter.ISO_LOCAL_DATE),
                        selectedTimeMinutes,
                        room,
                        selectedType,
                        finalCoverage,
                        weight,
                        status,
                        if (scoreVal != null && totalVal != null) scoreVal else null,
                        if (scoreVal != null && totalVal != null) totalVal else null,
                        linkedNoteIds.toList()
                    )
                },
                enabled = title.trim().isNotEmpty(),
                style = GlassButtonStyle.Primary,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("exam_save_button")
            ) {
                Text("Save")
            }
        }
    }

    GlassCalendarSheet(
        visible = showCalendarSheet,
        title = "Exam date",
        initialDate = selectedDate,
        onDismissRequest = { showCalendarSheet = false },
        onConfirm = { picked ->
            selectedDate = picked
            showCalendarSheet = false
        }
    )

    GlassTimePickerSheet(
        visible = showTimeSheet,
        title = "Exam time",
        initialMinutes = selectedTimeMinutes ?: (9 * 60),
        onDismissRequest = { showTimeSheet = false },
        onConfirm = { picked ->
            selectedTimeMinutes = picked
            showTimeSheet = false
        }
    )

    LinkExamNotesPickerSheet(
        visible = showLinkNotesSheet,
        availableNotes = availableNotes,
        selectedNoteIds = linkedNoteIds,
        onToggleNote = { noteId ->
            linkedNoteIds = if (noteId in linkedNoteIds) {
                linkedNoteIds - noteId
            } else {
                linkedNoteIds + noteId
            }
        },
        onDismissRequest = { showLinkNotesSheet = false }
    )
}

@Composable
private fun ExamSubjectRow(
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

private fun formatNumericDraft(value: Double): String {
    val asLong = value.toLong()
    return if (value == asLong.toDouble()) asLong.toString() else value.toString()
}
