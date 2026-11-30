package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.NoteWithSubject
import com.example.ui.screens.buildNoteMarkdownPreview
import com.example.ui.screens.formatNoteEditedDate
import com.example.ui.theme.GlassShapes
import com.example.ui.theme.LocalKasamaTheme
import com.example.ui.theme.accentGlassTile
import com.example.ui.theme.glassDisc
import com.example.ui.theme.glassPress
import com.example.ui.theme.glassRim
import com.example.ui.theme.glassTile
import com.example.ui.theme.subjectColorAt

@Composable
fun LinkExamNotesPickerSheet(
    visible: Boolean,
    availableNotes: List<NoteWithSubject>,
    selectedNoteIds: Set<Long>,
    onToggleNote: (Long) -> Unit,
    onDismissRequest: () -> Unit
) {
    val theme = LocalKasamaTheme.current
    var query by remember(visible) { mutableStateOf("") }

    val filtered = remember(availableNotes, query) {
        val q = query.trim()
        if (q.isEmpty()) {
            availableNotes
        } else {
            availableNotes.filter {
                it.note.title.contains(q, ignoreCase = true) ||
                    it.note.content.contains(q, ignoreCase = true)
            }
        }
    }

    GlassSheet(
        visible = visible,
        onDismissRequest = onDismissRequest,
        title = "Link notes"
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (availableNotes.isNotEmpty()) {
                GlassTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = "Search notes to link",
                    accessibilityLabel = "Search notes to link",
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    modifier = Modifier.testTag("link_notes_search_input")
                )
            }

            if (filtered.isEmpty()) {
                GlassCard(
                    contentPadding = PaddingValues(16.dp),
                    modifier = Modifier.testTag("link_notes_empty_card")
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .glassDisc(dark = theme.dark),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Description,
                                contentDescription = null,
                                tint = theme.accentColor,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        Text(
                            text = if (availableNotes.isEmpty()) {
                                "No notes yet. Create notes in the Notes tab to link them to exams."
                            } else {
                                "No notes match \"$query\"."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = theme.textSecondary
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    filtered.forEach { entry ->
                        val note = entry.note
                        val subject = entry.subject
                        val selected = note.id in selectedNoteIds
                        val interaction = remember { MutableInteractionSource() }
                        val pressed by interaction.collectIsPressedAsState()
                        val shape = GlassShapes.TileSmall
                        val preview = remember(note.content) { buildNoteMarkdownPreview(note.content) }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 52.dp)
                                .minimumInteractiveComponentSize()
                                .testTag("link_note_row_${note.id}")
                                .glassPress(
                                    interactionSource = interaction,
                                    shape = shape,
                                    accentColor = theme.accentColor,
                                    role = Role.Checkbox,
                                    onClick = { onToggleNote(note.id) }
                                )
                                .then(
                                    if (selected) {
                                        Modifier.accentGlassTile(
                                            dark = theme.dark,
                                            accent = theme.accentColor,
                                            pressed = pressed,
                                            shape = shape
                                        )
                                    } else {
                                        Modifier.glassTile(
                                            dark = theme.dark,
                                            pressed = pressed,
                                            shape = shape
                                        )
                                    }
                                )
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (subject != null) {
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .background(subjectColorAt(subject.colorIndex), GlassShapes.Disc)
                                        )
                                    }
                                    Text(
                                        text = note.title.ifBlank { "Untitled note" },
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = theme.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (preview.isNotBlank()) {
                                    Text(
                                        text = preview,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = theme.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .then(
                                        if (selected) {
                                            Modifier.background(theme.accentColor, GlassShapes.Disc)
                                        } else {
                                            Modifier
                                                .glassDisc(dark = theme.dark)
                                                .border(0.75.dp, glassRim(theme.dark), GlassShapes.Disc)
                                        }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Outlined.Check,
                                        contentDescription = "Linked",
                                        tint = Color.White,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        GlassButton(
            onClick = onDismissRequest,
            style = GlassButtonStyle.Primary,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("link_notes_done_button")
        ) {
            Text(
                if (selectedNoteIds.isEmpty()) "Done" else "Done (${selectedNoteIds.size})"
            )
        }
    }
}

@Composable
fun LinkedExamNotesViewerSheet(
    visible: Boolean,
    examTitle: String,
    linkedNotes: List<NoteWithSubject>,
    onOpenNote: (Long) -> Unit,
    onDismissRequest: () -> Unit
) {
    val theme = LocalKasamaTheme.current

    GlassSheet(
        visible = visible,
        onDismissRequest = onDismissRequest,
        title = if (examTitle.isBlank()) "Linked notes" else "$examTitle · Notes"
    ) {
        if (linkedNotes.isEmpty()) {
            Text(
                text = "No notes linked to this exam yet.",
                style = MaterialTheme.typography.bodyMedium,
                color = theme.textSecondary
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                linkedNotes.forEach { entry ->
                    val note = entry.note
                    val subject = entry.subject
                    val preview = remember(note.content) { buildNoteMarkdownPreview(note.content) }

                    GlassCard(
                        onClick = { onOpenNote(note.id) },
                        contentPadding = PaddingValues(14.dp),
                        modifier = Modifier.testTag("linked_exam_note_item_${note.id}")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (subject != null) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .background(subjectColorAt(subject.colorIndex), GlassShapes.Disc)
                                    )
                                }
                                Text(
                                    text = note.title.ifBlank { "Untitled note" },
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = theme.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = formatNoteEditedDate(note.updatedAt),
                                style = MaterialTheme.typography.labelSmall,
                                color = theme.textSecondary
                            )
                        }
                        if (preview.isNotBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = preview,
                                style = MaterialTheme.typography.bodySmall,
                                color = theme.textSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        GlassButton(
            onClick = onDismissRequest,
            style = GlassButtonStyle.Secondary,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Close")
        }
    }
}
