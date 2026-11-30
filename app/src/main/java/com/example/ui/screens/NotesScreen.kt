package com.example.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DriveFileMove
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Style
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
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.example.data.local.NoteEntity
import com.example.data.local.SubjectEntity
import com.example.ui.components.AppCheckDebugTokenCard
import com.example.ui.components.GlassButton
import com.example.ui.components.GlassButtonStyle
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassChip
import com.example.ui.components.GlassIconButton
import com.example.ui.components.GlassSheet
import com.example.ui.components.GlassSnackbar
import com.example.ui.theme.GlassShapes
import com.example.ui.theme.KasamaMotion
import com.example.ui.theme.LocalKasamaTheme
import com.example.ui.theme.glassDisc
import com.example.ui.theme.glassPress
import com.example.ui.theme.glassRim
import com.example.ui.theme.glassTile
import com.example.ui.theme.subjectColorAt
import kotlinx.coroutines.delay

@Composable
fun NotesScreen(
    viewModel: NotesViewModel,
    contentPadding: PaddingValues,
    bottomBarHeightPadding: Dp,
    onOpenNote: (noteId: Long?, sourceBounds: Rect?) -> Unit,
    onReviewFlashcards: () -> Unit = {},
    onReviewQuiz: () -> Unit = {},
    onReviewExamMode: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val theme = LocalKasamaTheme.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val undoDeletedNote by viewModel.undoDeletedNote.collectAsStateWithLifecycle()

    var contextNote by remember { mutableStateOf<NoteEntity?>(null) }

    LaunchedEffect(undoDeletedNote) {
        if (undoDeletedNote != null) {
            delay(4_500)
            viewModel.dismissUndoSnackbar()
        }
    }

    val hasActiveFilter = state.searchQuery.isNotBlank() || state.selectedSubjectId != null

    Box(modifier = modifier.fillMaxSize()) {
        LazyVerticalStaggeredGrid(
            columns = StaggeredGridCells.Fixed(2),
            modifier = Modifier.fillMaxSize(),
            contentPadding = contentPadding,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalItemSpacing = 12.dp
        ) {
            // 0. Review Section at the top of Notes tab
            item(
                key = "notes_review_section",
                span = StaggeredGridItemSpan.FullLine
            ) {
                NotesReviewSection(
                    onFlashcards = onReviewFlashcards,
                    onQuiz = onReviewQuiz,
                    onExamMode = onReviewExamMode
                )
            }

            // 1. Pill Glass Search Field
            item(
                key = "notes_search_bar",
                span = StaggeredGridItemSpan.FullLine
            ) {
                GlassSearchPillField(
                    value = state.searchQuery,
                    onValueChange = viewModel::setSearchQuery,
                    modifier = Modifier.testTag("notes_search_input")
                )
            }

            // 2. Subject Filter Chips Row (All, then one per subject)
            if (state.subjects.isNotEmpty()) {
                item(
                    key = "notes_subject_chips",
                    span = StaggeredGridItemSpan.FullLine
                ) {
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        item(key = "notes_filter_all") {
                            GlassChip(
                                label = "All",
                                selected = state.selectedSubjectId == null,
                                onClick = { viewModel.selectSubjectFilter(null) },
                                modifier = Modifier.testTag("notes_filter_all")
                            )
                        }
                        items(
                            items = state.subjects,
                            key = { "note_subject_filter_${it.id}" }
                        ) { subject ->
                            val dotColor = subjectColorAt(subject.colorIndex)
                            GlassChip(
                                label = subject.name,
                                selected = state.selectedSubjectId == subject.id,
                                onClick = { viewModel.selectSubjectFilter(subject.id) },
                                leadingIcon = {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .background(dotColor, GlassShapes.Disc)
                                    )
                                },
                                modifier = Modifier.testTag("notes_subject_filter_${subject.id}")
                            )
                        }
                    }
                }
            }

            // 3. Empty State or 2-column staggered notes grid
            if (state.notes.isEmpty()) {
                item(
                    key = "notes_empty_card",
                    span = StaggeredGridItemSpan.FullLine
                ) {
                    GlassCard(
                        modifier = Modifier.testTag("notes_placeholder_card")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .glassDisc(dark = theme.dark),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.EditNote,
                                    contentDescription = null,
                                    tint = theme.accentColor,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = if (hasActiveFilter) "No matching notes" else "Write your first note",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = theme.textPrimary
                                )
                                Text(
                                    text = if (hasActiveFilter) {
                                        "Try a different search term or clear your subject filter."
                                    } else {
                                        "Capture lecture highlights, checklists, and Q&A flashcards for your exams."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = theme.textSecondary
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        if (hasActiveFilter) {
                            GlassButton(
                                onClick = viewModel::clearFilters,
                                style = GlassButtonStyle.Secondary,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("notes_clear_filters_button")
                            ) {
                                Text("Clear filters")
                            }
                        } else {
                            GlassButton(
                                onClick = { onOpenNote(null, null) },
                                style = GlassButtonStyle.Primary,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("notes_empty_add_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Add,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text("New note")
                            }
                        }
                    }
                }
            } else {
                items(
                    items = state.notes,
                    key = { it.item.note.id }
                ) { display ->
                    NoteStaggeredCard(
                        display = display,
                        onTap = { bounds -> onOpenNote(display.item.note.id, bounds) },
                        onLongPress = { contextNote = display.item.note }
                    )
                }
            }
        }

        GlassSnackbar(
            visible = undoDeletedNote != null,
            message = undoDeletedNote?.let {
                "Removed ${it.title.ifBlank { "Untitled note" }}"
            }.orEmpty(),
            actionLabel = "Undo",
            onActionClick = viewModel::undoDeleteNote,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 16.dp)
                .padding(bottom = bottomBarHeightPadding + 14.dp)
        )
    }

    NoteContextMenuSheet(
        note = contextNote,
        subjects = state.subjects,
        onDismissRequest = { contextNote = null },
        onTogglePin = { note ->
            viewModel.togglePin(note)
            contextNote = null
        },
        onMoveToSubject = { note, subjectId ->
            viewModel.moveNoteToSubject(note.id, subjectId)
            contextNote = null
        },
        onDelete = { note ->
            viewModel.deleteNote(note)
            contextNote = null
        }
    )
}

@Composable
private fun NotesReviewSection(
    onFlashcards: () -> Unit,
    onQuiz: () -> Unit,
    onExamMode: () -> Unit
) {
    val theme = LocalKasamaTheme.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("notes_review_section"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "Review",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            color = theme.textPrimary,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            NotesReviewTile(
                icon = Icons.Outlined.Style,
                label = "Flashcards",
                onClick = onFlashcards,
                modifier = Modifier
                    .weight(1f)
                    .testTag("notes_review_flashcards_tile")
            )
            NotesReviewTile(
                icon = Icons.Outlined.Quiz,
                label = "Quiz",
                onClick = onQuiz,
                modifier = Modifier
                    .weight(1f)
                    .testTag("notes_review_quiz_tile")
            )
            NotesReviewTile(
                icon = Icons.Outlined.School,
                label = "Exam mode",
                onClick = onExamMode,
                modifier = Modifier
                    .weight(1f)
                    .testTag("notes_review_exam_mode_tile")
            )
        }
        if (BuildConfig.DEBUG) {
            AppCheckDebugTokenCard()
        }
    }
}

@Composable
private fun NotesReviewTile(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val theme = LocalKasamaTheme.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val shape = GlassShapes.TileSmall

    Column(
        modifier = modifier
            .defaultMinSize(minHeight = 68.dp)
            .minimumInteractiveComponentSize()
            .glassPress(
                interactionSource = interactionSource,
                shape = shape,
                accentColor = theme.accentColor,
                role = Role.Button,
                onClick = onClick
            )
            .glassTile(dark = theme.dark, pressed = pressed, shape = shape)
            .padding(horizontal = 8.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = theme.accentColor,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
            color = theme.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun GlassSearchPillField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val theme = LocalKasamaTheme.current
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val pillShape = GlassShapes.Pill

    val borderColor = if (isFocused) {
        theme.accentColor.copy(alpha = 0.65f)
    } else {
        glassRim(theme.dark)
    }

    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        textStyle = MaterialTheme.typography.bodyLarge.copy(color = theme.textPrimary),
        cursorBrush = SolidColor(theme.accentColor),
        interactionSource = interactionSource,
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .semantics { contentDescription = "Search notes" }
            .glassTile(dark = theme.dark, pressed = isFocused, shape = pillShape)
            .border(1.dp, borderColor, pillShape),
        decorationBox = { innerTextField ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Search,
                    contentDescription = null,
                    tint = if (isFocused) theme.accentColor else theme.textSecondary,
                    modifier = Modifier.size(19.dp)
                )
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (value.isEmpty()) {
                        Text(
                            text = "Search notes",
                            style = MaterialTheme.typography.bodyLarge,
                            color = theme.textSecondary
                        )
                    }
                    innerTextField()
                }
                if (value.isNotEmpty()) {
                    GlassIconButton(
                        onClick = { onValueChange("") },
                        contentDescription = "Clear search",
                        modifier = Modifier
                            .size(32.dp)
                            .testTag("notes_search_clear")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    )
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
private fun NoteStaggeredCard(
    display: NoteDisplayItem,
    onTap: (Rect?) -> Unit,
    onLongPress: () -> Unit
) {
    val theme = LocalKasamaTheme.current
    val note = display.item.note
    val subject = display.item.subject
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val cardShape = GlassShapes.Card
    var cardBounds by remember { mutableStateOf<Rect?>(null) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .onGloballyPositioned { coords -> cardBounds = coords.boundsInRoot() }
            .minimumInteractiveComponentSize()
            .testTag("note_card_${note.id}")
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
                onClick = { onTap(cardBounds) },
                onLongClick = onLongPress
            )
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Text(
                text = note.title.ifBlank { "Untitled note" },
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = if (note.title.isBlank()) theme.textSecondary else theme.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (note.pinned) {
                Icon(
                    imageVector = Icons.Outlined.PushPin,
                    contentDescription = "Pinned",
                    tint = theme.accentColor,
                    modifier = Modifier
                        .padding(start = 6.dp, top = 2.dp)
                        .size(15.dp)
                )
            }
        }

        if (display.previewText.isNotBlank()) {
            Text(
                text = display.previewText,
                style = MaterialTheme.typography.bodySmall,
                color = theme.textSecondary,
                maxLines = 4,
                overflow = TextOverflow.Ellipsis
            )
        }

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (subject != null) {
                val dotColor = subjectColorAt(subject.colorIndex)
                Row(
                    modifier = Modifier
                        .glassTile(dark = theme.dark, pressed = false, shape = GlassShapes.Pill)
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .background(dotColor, GlassShapes.Disc)
                    )
                    Text(
                        text = subject.name,
                        style = MaterialTheme.typography.labelSmall,
                        color = theme.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Box(
                modifier = Modifier
                    .padding(vertical = 3.dp)
            ) {
                Text(
                    text = display.editedDateLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = theme.textSecondary.copy(alpha = 0.85f),
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun NoteContextMenuSheet(
    note: NoteEntity?,
    subjects: List<SubjectEntity>,
    onDismissRequest: () -> Unit,
    onTogglePin: (NoteEntity) -> Unit,
    onMoveToSubject: (NoteEntity, Long?) -> Unit,
    onDelete: (NoteEntity) -> Unit
) {
    val theme = LocalKasamaTheme.current
    var pickingSubject by remember(note?.id) { mutableStateOf(false) }

    GlassSheet(
        visible = note != null,
        onDismissRequest = onDismissRequest,
        title = note?.title?.ifBlank { "Untitled note" } ?: "Note options"
    ) {
        if (note != null) {
            if (!pickingSubject) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    NoteContextActionRow(
                        icon = Icons.Outlined.PushPin,
                        label = if (note.pinned) "Unpin" else "Pin",
                        onClick = { onTogglePin(note) },
                        modifier = Modifier.testTag("note_context_pin")
                    )
                    NoteContextActionRow(
                        icon = Icons.Outlined.DriveFileMove,
                        label = "Move to subject",
                        onClick = { pickingSubject = true },
                        modifier = Modifier.testTag("note_context_move_subject")
                    )
                    NoteContextActionRow(
                        icon = Icons.Outlined.DeleteOutline,
                        label = "Delete",
                        tint = if (theme.dark) Color(0xFFFF8A8E) else Color(0xFFC62828),
                        onClick = { onDelete(note) },
                        modifier = Modifier.testTag("note_context_delete")
                    )
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Move to subject",
                        style = MaterialTheme.typography.bodyLarge,
                        color = theme.textSecondary
                    )
                    NoteSubjectOptionRow(
                        name = "No subject",
                        color = null,
                        selected = note.subjectId == null,
                        onClick = { onMoveToSubject(note, null) }
                    )
                    subjects.forEach { subject ->
                        NoteSubjectOptionRow(
                            name = subject.name,
                            color = subjectColorAt(subject.colorIndex),
                            selected = note.subjectId == subject.id,
                            onClick = { onMoveToSubject(note, subject.id) }
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    GlassButton(
                        onClick = { pickingSubject = false },
                        style = GlassButtonStyle.Secondary,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Back")
                    }
                }
            }
        }
    }
}

@Composable
private fun NoteContextActionRow(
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

@Composable
private fun NoteSubjectOptionRow(
    name: String,
    color: Color?,
    selected: Boolean,
    onClick: () -> Unit
) {
    val theme = LocalKasamaTheme.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .minimumInteractiveComponentSize()
            .glassPress(
                interactionSource = interactionSource,
                shape = GlassShapes.TileSmall,
                accentColor = theme.accentColor,
                onClick = onClick
            )
            .glassTile(
                dark = theme.dark,
                pressed = isPressed || selected,
                shape = GlassShapes.TileSmall
            )
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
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
