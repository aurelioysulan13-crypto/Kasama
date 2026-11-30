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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.example.ai.AppCheckDebugState
import com.example.data.local.ExamWithSubject
import com.example.data.local.NoteWithSubject
import com.example.data.local.ReviewMode
import com.example.data.local.SubjectEntity
import com.example.ui.screens.AiGenerationState
import com.example.ui.screens.EditableAiFlashcard
import com.example.ui.screens.EditableAiQuizQuestion
import com.example.ui.screens.ReviewSetupPreview
import com.example.ui.screens.ReviewSource
import com.example.ui.screens.daysUntilExam
import com.example.ui.screens.formatExamCountdownLabel
import com.example.ui.theme.GlassShapes
import com.example.ui.theme.LocalKasamaTheme
import com.example.ui.theme.accentGlassTile
import com.example.ui.theme.glassDisc
import com.example.ui.theme.glassPress
import com.example.ui.theme.glassRim
import com.example.ui.theme.glassTile
import com.example.ui.theme.subjectColorAt
import java.time.ZoneId
import java.time.ZonedDateTime

@Composable
fun ReviewSourcePickerSheet(
    visible: Boolean,
    mode: ReviewMode,
    subjects: List<SubjectEntity>,
    notes: List<NoteWithSubject>,
    onSelectSource: (ReviewSource) -> Unit,
    onDismissRequest: () -> Unit
) {
    val theme = LocalKasamaTheme.current
    val title = if (mode == ReviewMode.QUIZ) "Quiz source" else "Flashcards source"

    GlassSheet(
        visible = visible,
        onDismissRequest = onDismissRequest,
        title = title
    ) {
        if (notes.isEmpty()) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Write a note first using Q: / A:, Term: definition, or **bold** terms to build study material.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = theme.textSecondary
                )
                GlassButton(
                    onClick = onDismissRequest,
                    style = GlassButtonStyle.Secondary,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Close")
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 440.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ReviewPickerRow(
                    title = "All notes",
                    subtitle = "${notes.size} ${if (notes.size == 1) "note" else "notes"}",
                    dotColor = theme.accentColor,
                    onClick = { onSelectSource(ReviewSource.AllNotes) },
                    modifier = Modifier.testTag("review_source_all_notes")
                )

                val subjectsWithNotes = subjects.filter { subject ->
                    notes.any { it.note.subjectId == subject.id }
                }
                if (subjectsWithNotes.isNotEmpty()) {
                    Text(
                        text = "By subject",
                        style = MaterialTheme.typography.labelLarge,
                        color = theme.textSecondary,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                    subjectsWithNotes.forEach { subject ->
                        val count = notes.count { it.note.subjectId == subject.id }
                        ReviewPickerRow(
                            title = subject.name,
                            subtitle = "$count ${if (count == 1) "note" else "notes"}",
                            dotColor = subjectColorAt(subject.colorIndex),
                            onClick = { onSelectSource(ReviewSource.SubjectNotes(subject.id)) },
                            modifier = Modifier.testTag("review_source_subject_${subject.id}")
                        )
                    }
                }

                Text(
                    text = "Individual notes",
                    style = MaterialTheme.typography.labelLarge,
                    color = theme.textSecondary,
                    modifier = Modifier.padding(top = 4.dp)
                )
                notes.forEach { entry ->
                    val subject = entry.subject
                    ReviewPickerRow(
                        title = entry.note.title.ifBlank { "Untitled note" },
                        subtitle = subject?.name ?: "General",
                        dotColor = subject?.let { subjectColorAt(it.colorIndex) },
                        onClick = { onSelectSource(ReviewSource.SingleNote(entry.note.id)) },
                        modifier = Modifier.testTag("review_source_note_${entry.note.id}")
                    )
                }
            }
        }
    }
}

@Composable
fun ExamModePickerSheet(
    visible: Boolean,
    exams: List<ExamWithSubject>,
    examNoteCounts: Map<Long, Int>,
    onSelectExam: (Long) -> Unit,
    onDismissRequest: () -> Unit
) {
    val theme = LocalKasamaTheme.current
    val now = remember(visible) { ZonedDateTime.now(ZoneId.systemDefault()) }

    GlassSheet(
        visible = visible,
        onDismissRequest = onDismissRequest,
        title = "Pick an exam"
    ) {
        if (exams.isEmpty()) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Add an exam in the Tasks tab (Exams segment) and link your notes to study in Exam mode.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = theme.textSecondary
                )
                GlassButton(
                    onClick = onDismissRequest,
                    style = GlassButtonStyle.Secondary,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Close")
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 440.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                exams.forEach { entry ->
                    val exam = entry.exam
                    val linkedCount = examNoteCounts[exam.id] ?: 0
                    val countdown = formatExamCountdownLabel(exam, now)
                    val readiness = exam.readinessPercent?.let { " · Ready: $it%" }.orEmpty()
                    val notesLabel = if (linkedCount == 1) "1 linked note" else "$linkedCount linked notes"
                    val days = daysUntilExam(exam, now)
                    val dot = entry.subject?.let { subjectColorAt(it.colorIndex) }
                        ?: if (days in 0L..2L) ExamWarmTint else theme.accentColor

                    ReviewPickerRow(
                        title = exam.title,
                        subtitle = "$countdown · $notesLabel$readiness",
                        dotColor = dot,
                        onClick = { onSelectExam(exam.id) },
                        modifier = Modifier.testTag("exam_mode_pick_${exam.id}")
                    )
                }
            }
        }
    }
}

@Composable
fun ReviewLaunchSheet(
    preview: ReviewSetupPreview?,
    aiState: AiGenerationState,
    isAiSupported: Boolean,
    onModeChange: (ReviewMode) -> Unit,
    onStartFlashcards: () -> Unit,
    onStartQuiz: (timerEnabled: Boolean) -> Unit,
    onGenerateWithAi: () -> Unit,
    onSaveAiDrafts: (List<EditableAiFlashcard>, List<EditableAiQuizQuestion>) -> Unit,
    onDismissAiDrafts: () -> Unit,
    onDismissRequest: () -> Unit
) {
    val theme = LocalKasamaTheme.current
    var timerEnabled by remember(preview?.source) { mutableStateOf(false) }

    val draftReady = aiState as? AiGenerationState.DraftReady

    GlassSheet(
        visible = preview != null && draftReady == null,
        onDismissRequest = onDismissRequest,
        title = preview?.title ?: "Review"
    ) {
        if (preview != null) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 520.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = preview.subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = theme.textSecondary,
                        modifier = Modifier.weight(1f)
                    )

                    Box(
                        modifier = Modifier
                            .accentGlassTile(
                                dark = theme.dark,
                                accent = theme.accentColor,
                                pressed = false,
                                shape = GlassShapes.Pill
                            )
                            .padding(horizontal = 12.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = "${preview.cards.size} ${if (preview.cards.size == 1) "card" else "cards"}",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = if (theme.dark) Color.White else theme.accentColor
                        )
                    }
                }

                if (preview.exam == null) {
                    GlassSegmentedControl(
                        options = listOf(
                            GlassSegmentOption(
                                value = ReviewMode.FLASHCARDS,
                                label = "Flashcards",
                                testTag = "review_mode_flashcards"
                            ),
                            GlassSegmentOption(
                                value = ReviewMode.QUIZ,
                                label = "Quiz",
                                testTag = "review_mode_quiz"
                            )
                        ),
                        selectedValue = if (preview.preferredMode == ReviewMode.QUIZ) {
                            ReviewMode.QUIZ
                        } else {
                            ReviewMode.FLASHCARDS
                        },
                        onSelect = onModeChange
                    )
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .glassTile(dark = theme.dark, pressed = false, shape = GlassShapes.TileSmall)
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.School,
                            contentDescription = null,
                            tint = if (preview.examIsWarmTinted) ExamWarmTint else theme.accentColor,
                            modifier = Modifier.size(19.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Exam mode · Random order",
                                style = MaterialTheme.typography.labelLarge,
                                color = theme.textPrimary
                            )
                            preview.examCountdownLabel?.let { countdown ->
                                Text(
                                    text = countdown,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = theme.textSecondary
                                )
                            }
                        }
                    }
                }

                if (preview.preferredMode == ReviewMode.QUIZ || preview.preferredMode == ReviewMode.EXAM_MODE) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Question timer",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            color = theme.textPrimary
                        )
                        Box(modifier = Modifier.fillMaxWidth(0.55f)) {
                            GlassSegmentedControl(
                                options = listOf(
                                    GlassSegmentOption(false, "Off", testTag = "quiz_timer_off"),
                                    GlassSegmentOption(true, "30 s", testTag = "quiz_timer_30s")
                                ),
                                selectedValue = timerEnabled,
                                onSelect = { timerEnabled = it }
                            )
                        }
                    }
                }

                if (preview.cards.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .glassTile(dark = theme.dark, pressed = false, shape = GlassShapes.TileSmall)
                            .padding(14.dp)
                    ) {
                        Text(
                            text = "No study cards found yet. Add Q: / A: pairs, Term: definition lines, or **bold** terms in your notes — or generate cards with AI below.",
                            style = MaterialTheme.typography.bodySmall,
                            color = theme.textSecondary
                        )
                    }
                }

                if (aiState is AiGenerationState.Error) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFFE5484D).copy(alpha = 0.14f), GlassShapes.TileSmall)
                            .border(0.75.dp, Color(0xFFE5484D).copy(alpha = 0.45f), GlassShapes.TileSmall)
                            .padding(12.dp)
                            .testTag("review_ai_error_text")
                    ) {
                        Text(
                            text = aiState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (theme.dark) Color(0xFFFF8A8E) else Color(0xFFC62828)
                        )
                    }
                }

                if (BuildConfig.DEBUG) {
                    AppCheckDebugTokenCard()
                }

                if (isAiSupported && preview.notes.isNotEmpty()) {
                    GlassButton(
                        onClick = onGenerateWithAi,
                        style = GlassButtonStyle.Secondary,
                        enabled = aiState !is AiGenerationState.Loading,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("review_generate_ai_button")
                    ) {
                        if (aiState is AiGenerationState.Loading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = theme.accentColor
                            )
                            Text("Generating cards...")
                        } else {
                            Icon(
                                imageVector = Icons.Outlined.AutoAwesome,
                                contentDescription = null,
                                tint = theme.accentColor,
                                modifier = Modifier.size(18.dp)
                            )
                            Text("Generate more with AI")
                        }
                    }
                }

                val isQuizMode = preview.preferredMode == ReviewMode.QUIZ || preview.preferredMode == ReviewMode.EXAM_MODE
                GlassButton(
                    onClick = {
                        if (isQuizMode) onStartQuiz(timerEnabled) else onStartFlashcards()
                    },
                    style = GlassButtonStyle.Primary,
                    enabled = preview.cards.isNotEmpty() && aiState !is AiGenerationState.Loading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("review_start_button")
                ) {
                    Icon(
                        imageVector = if (isQuizMode) Icons.Outlined.Quiz else Icons.Outlined.Style,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        when {
                            preview.exam != null -> "Start Exam Mode"
                            isQuizMode -> "Start Quiz"
                            else -> "Start Flashcards"
                        }
                    )
                }
            }
        }
    }

    if (draftReady != null) {
        AiGeneratedReviewSheet(
            visible = true,
            flashcards = draftReady.flashcards,
            quizQuestions = draftReady.quizQuestions,
            onSaveSelected = onSaveAiDrafts,
            onDismissRequest = onDismissAiDrafts
        )
    }
}

@Composable
fun AiGeneratedReviewSheet(
    visible: Boolean,
    flashcards: List<EditableAiFlashcard>,
    quizQuestions: List<EditableAiQuizQuestion>,
    onSaveSelected: (List<EditableAiFlashcard>, List<EditableAiQuizQuestion>) -> Unit,
    onDismissRequest: () -> Unit
) {
    val theme = LocalKasamaTheme.current
    val editedFlashcards = remember(flashcards) {
        mutableStateListOf<EditableAiFlashcard>().apply { addAll(flashcards) }
    }
    val editedQuiz = remember(quizQuestions) {
        mutableStateListOf<EditableAiQuizQuestion>().apply { addAll(quizQuestions) }
    }

    GlassSheet(
        visible = visible,
        onDismissRequest = onDismissRequest,
        title = "AI study suggestions"
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 480.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Review or edit generated items before saving them to your deck.",
                style = MaterialTheme.typography.bodySmall,
                color = theme.textSecondary
            )

            if (editedFlashcards.isNotEmpty()) {
                Text(
                    text = "Flashcards",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = theme.textPrimary
                )
                editedFlashcards.forEachIndexed { index, card ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .glassTile(dark = theme.dark, pressed = false, shape = GlassShapes.TileSmall)
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Card ${index + 1}",
                                style = MaterialTheme.typography.labelMedium,
                                color = theme.textSecondary
                            )
                            GlassChip(
                                label = if (card.selected) "Keep" else "Skip",
                                selected = card.selected,
                                onClick = {
                                    editedFlashcards[index] = card.copy(selected = !card.selected)
                                },
                                leadingIcon = if (card.selected) {
                                    {
                                        Icon(
                                            imageVector = Icons.Outlined.Check,
                                            contentDescription = null,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                } else null
                            )
                        }
                        GlassTextField(
                            value = card.question,
                            onValueChange = { next ->
                                editedFlashcards[index] = card.copy(question = next)
                            },
                            placeholder = "Question"
                        )
                        GlassTextField(
                            value = card.answer,
                            onValueChange = { next ->
                                editedFlashcards[index] = card.copy(answer = next)
                            },
                            placeholder = "Answer"
                        )
                    }
                }
            }

            if (editedQuiz.isNotEmpty()) {
                Text(
                    text = "Quiz questions",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = theme.textPrimary
                )
                editedQuiz.forEachIndexed { index, item ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .glassTile(dark = theme.dark, pressed = false, shape = GlassShapes.TileSmall)
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Question ${index + 1}",
                                style = MaterialTheme.typography.labelMedium,
                                color = theme.textSecondary
                            )
                            GlassChip(
                                label = if (item.selected) "Keep" else "Skip",
                                selected = item.selected,
                                onClick = {
                                    editedQuiz[index] = item.copy(selected = !item.selected)
                                },
                                leadingIcon = if (item.selected) {
                                    {
                                        Icon(
                                            imageVector = Icons.Outlined.Check,
                                            contentDescription = null,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                } else null
                            )
                        }
                        GlassTextField(
                            value = item.question,
                            onValueChange = { next ->
                                editedQuiz[index] = item.copy(question = next)
                            },
                            placeholder = "Question"
                        )
                        GlassTextField(
                            value = item.correctAnswer,
                            onValueChange = { next ->
                                editedQuiz[index] = item.copy(correctAnswer = next)
                            },
                            placeholder = "Correct answer"
                        )
                        if (item.wrongAnswers.isNotEmpty()) {
                            Text(
                                text = "Distractors: ${item.wrongAnswers.joinToString(" · ")}",
                                style = MaterialTheme.typography.bodySmall,
                                color = theme.textSecondary
                            )
                        }
                    }
                }
            }

            val selectedCount = editedFlashcards.count { it.selected } + editedQuiz.count { it.selected }
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                GlassButton(
                    onClick = onDismissRequest,
                    style = GlassButtonStyle.Secondary,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Cancel")
                }
                GlassButton(
                    onClick = { onSaveSelected(editedFlashcards.toList(), editedQuiz.toList()) },
                    style = GlassButtonStyle.Primary,
                    enabled = selectedCount > 0,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("ai_drafts_save_button")
                ) {
                    Text("Save ($selectedCount)")
                }
            }
        }
    }
}

@Composable
private fun ReviewPickerRow(
    title: String,
    subtitle: String,
    dotColor: Color?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val theme = LocalKasamaTheme.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val shape = GlassShapes.TileSmall

    Row(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 56.dp)
            .minimumInteractiveComponentSize()
            .glassPress(
                interactionSource = interactionSource,
                shape = shape,
                accentColor = theme.accentColor,
                role = Role.Button,
                onClick = onClick
            )
            .glassTile(dark = theme.dark, pressed = pressed, shape = shape)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (dotColor != null) {
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .background(dotColor, GlassShapes.Disc)
            )
        } else {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .glassDisc(dark = theme.dark),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Description,
                    contentDescription = null,
                    tint = theme.accentColor,
                    modifier = Modifier.size(15.dp)
                )
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = theme.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = theme.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
internal fun AppCheckDebugTokenCard(
    modifier: Modifier = Modifier
) {
    if (!BuildConfig.DEBUG) return
    val debugToken by AppCheckDebugState.debugToken.collectAsStateWithLifecycle()
    val dismissed by AppCheckDebugState.isDismissed.collectAsStateWithLifecycle()
    val token = debugToken
    if (token.isNullOrBlank() || dismissed) return

    val theme = LocalKasamaTheme.current
    @Suppress("DEPRECATION")
    val clipboard = LocalClipboardManager.current
    var copied by remember(token) { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .glassTile(dark = theme.dark, pressed = false, shape = GlassShapes.TileSmall)
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("app_check_debug_token_card"),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "App Check debug token",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = theme.textPrimary
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlassChip(
                    label = if (copied) "Copied" else "Copy",
                    selected = copied,
                    onClick = {
                        clipboard.setText(AnnotatedString(token))
                        copied = true
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = if (copied) Icons.Outlined.Check else Icons.Outlined.ContentCopy,
                            contentDescription = "Copy debug token",
                            modifier = Modifier.size(14.dp)
                        )
                    },
                    modifier = Modifier.testTag("app_check_debug_copy_button")
                )
                IconButton(
                    onClick = AppCheckDebugState::dismiss,
                    modifier = Modifier
                        .size(32.dp)
                        .testTag("app_check_debug_dismiss_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Dismiss debug token card",
                        tint = theme.textSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
        Text(
            text = token,
            style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
            color = theme.textSecondary,
            modifier = Modifier.testTag("app_check_debug_token_value")
        )
    }
}
