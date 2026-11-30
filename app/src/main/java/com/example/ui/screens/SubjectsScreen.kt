package com.example.ui.screens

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.SubjectEntity
import com.example.data.local.SubjectWithCount
import com.example.ui.components.GlassButton
import com.example.ui.components.GlassButtonStyle
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassDialog
import com.example.ui.components.GlassIconButton
import com.example.ui.components.GlassSheet
import com.example.ui.components.GlassTextField
import com.example.ui.components.SubjectColorRow
import com.example.ui.theme.GlassShapes
import com.example.ui.theme.LocalKasamaTheme
import com.example.ui.theme.glassDisc
import com.example.ui.theme.glassRim
import com.example.ui.theme.subjectColorAt

@Composable
fun SubjectsScreen(
    viewModel: ScheduleViewModel,
    contentPadding: PaddingValues,
    showAddSheet: Boolean,
    onDismissAddSheet: () -> Unit,
    onOpenAddSheet: () -> Unit,
    modifier: Modifier = Modifier
) {
    val theme = LocalKasamaTheme.current
    val subjects by viewModel.subjectsWithCount.collectAsStateWithLifecycle()

    var editingSubject by remember { mutableStateOf<SubjectEntity?>(null) }
    var deletingSubject by remember { mutableStateOf<SubjectWithCount?>(null) }

    Box(modifier = modifier.fillMaxSize()) {
        if (subjects.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(contentPadding),
                contentAlignment = Alignment.Center
            ) {
                GlassCard(
                    modifier = Modifier.testTag("subjects_empty_card")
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
                                imageVector = Icons.Outlined.Book,
                                contentDescription = null,
                                tint = theme.accentColor,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Text(
                            text = "No subjects yet",
                            style = MaterialTheme.typography.titleLarge,
                            color = theme.textPrimary
                        )
                        Text(
                            text = "Add subjects to organize your classes, rooms, and tint colours.",
                            style = MaterialTheme.typography.bodySmall,
                            color = theme.textSecondary
                        )
                        GlassButton(
                            onClick = onOpenAddSheet,
                            style = GlassButtonStyle.Primary,
                            modifier = Modifier.testTag("subjects_empty_add_button")
                        ) {
                            Text("Add a subject")
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = contentPadding,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(
                    items = subjects,
                    key = { it.subject.id }
                ) { item ->
                    val subject = item.subject
                    val color = subjectColorAt(subject.colorIndex)

                    GlassCard(
                        modifier = Modifier
                            .animateItem()
                            .testTag("subject_card_${subject.id}"),
                        onClick = { editingSubject = subject }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .background(color, GlassShapes.Disc)
                                    .border(0.75.dp, glassRim(theme.dark), GlassShapes.Disc)
                            )

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = subject.name,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = theme.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val countLabel = when (item.classCount) {
                                    0 -> "No classes"
                                    1 -> "1 class"
                                    else -> "${item.classCount} classes"
                                }
                                val meta = listOfNotNull(
                                    countLabel,
                                    subject.room.takeIf { it.isNotBlank() },
                                    subject.teacher.takeIf { it.isNotBlank() }
                                ).joinToString(" · ")
                                Text(
                                    text = meta,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = theme.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            GlassIconButton(
                                onClick = { editingSubject = subject },
                                contentDescription = "Edit ${subject.name}",
                                modifier = Modifier.testTag("subject_edit_${subject.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Edit,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            GlassIconButton(
                                onClick = { deletingSubject = item },
                                contentDescription = "Delete ${subject.name}",
                                modifier = Modifier.testTag("subject_delete_${subject.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.DeleteOutline,
                                    contentDescription = null,
                                    tint = Color(0xFFE5484D),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    val sheetVisible = showAddSheet || editingSubject != null
    SubjectEditorSheet(
        visible = sheetVisible,
        editingSubject = editingSubject,
        onDismissRequest = {
            editingSubject = null
            onDismissAddSheet()
        },
        onSave = { name, teacher, room, colorIndex, notes ->
            val current = editingSubject
            if (current == null) {
                viewModel.createSubject(name, teacher, room, colorIndex, notes)
            } else {
                viewModel.updateSubject(
                    current.copy(
                        name = name,
                        teacher = teacher,
                        room = room,
                        colorIndex = colorIndex,
                        notes = notes
                    )
                )
            }
            editingSubject = null
            onDismissAddSheet()
        }
    )

    val targetDelete = deletingSubject
    GlassDialog(
        visible = targetDelete != null,
        onDismissRequest = { deletingSubject = null },
        title = "Delete subject?"
    ) {
        if (targetDelete != null) {
            val classNote = when (targetDelete.classCount) {
                0 -> "This subject has no scheduled classes."
                1 -> "This will also remove 1 scheduled class for ${targetDelete.subject.name}."
                else -> "This will also remove ${targetDelete.classCount} scheduled classes for ${targetDelete.subject.name}."
            }
            Text(
                text = "Remove \"${targetDelete.subject.name}\"? $classNote",
                style = MaterialTheme.typography.bodyLarge,
                color = theme.textSecondary
            )
            Spacer(modifier = Modifier.height(20.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                GlassButton(
                    onClick = { deletingSubject = null },
                    style = GlassButtonStyle.Secondary,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Cancel")
                }
                GlassButton(
                    onClick = {
                        viewModel.deleteSubject(targetDelete.subject.id)
                        deletingSubject = null
                    },
                    style = GlassButtonStyle.Primary,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("confirm_delete_subject_button")
                ) {
                    Text(
                        text = "Delete",
                        color = if (theme.dark) Color(0xFFFF7A7E) else Color(0xFFC62828)
                    )
                }
            }
        }
    }
}

@Composable
private fun SubjectEditorSheet(
    visible: Boolean,
    editingSubject: SubjectEntity?,
    onDismissRequest: () -> Unit,
    onSave: (name: String, teacher: String, room: String, colorIndex: Int, notes: String) -> Unit
) {
    val theme = LocalKasamaTheme.current
    var name by remember(visible, editingSubject) { mutableStateOf(editingSubject?.name ?: "") }
    var teacher by remember(visible, editingSubject) { mutableStateOf(editingSubject?.teacher ?: "") }
    var room by remember(visible, editingSubject) { mutableStateOf(editingSubject?.room ?: "") }
    var colorIndex by remember(visible, editingSubject) { mutableIntStateOf(editingSubject?.colorIndex ?: 0) }
    var notes by remember(visible, editingSubject) { mutableStateOf(editingSubject?.notes ?: "") }
    var nameError by remember(visible) { mutableStateOf(false) }

    GlassSheet(
        visible = visible,
        onDismissRequest = onDismissRequest,
        title = if (editingSubject == null) "New subject" else "Edit subject"
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            GlassTextField(
                value = name,
                onValueChange = {
                    name = it
                    nameError = false
                },
                placeholder = "Subject name",
                accessibilityLabel = "Subject name",
                modifier = Modifier.testTag("subject_editor_name_input")
            )
            if (nameError) {
                Text(
                    text = "Please enter a subject name.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFE5484D)
                )
            }
            GlassTextField(
                value = teacher,
                onValueChange = { teacher = it },
                placeholder = "Default teacher",
                accessibilityLabel = "Default teacher"
            )
            GlassTextField(
                value = room,
                onValueChange = { room = it },
                placeholder = "Default room",
                accessibilityLabel = "Default room"
            )
            GlassTextField(
                value = notes,
                onValueChange = { notes = it },
                placeholder = "Notes",
                accessibilityLabel = "Notes",
                singleLine = false
            )
            Text(
                text = "Subject colour",
                style = MaterialTheme.typography.bodySmall,
                color = theme.textSecondary
            )
            SubjectColorRow(
                selectedIndex = colorIndex,
                onColorSelected = { colorIndex = it }
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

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
                    if (name.isBlank()) {
                        nameError = true
                    } else {
                        onSave(name, teacher, room, colorIndex, notes)
                    }
                },
                style = GlassButtonStyle.Primary,
                modifier = Modifier
                    .weight(1f)
                    .testTag("subject_editor_save_button")
            ) {
                Text("Save")
            }
        }
    }
}
