package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.FormatListBulleted
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FormatBold
import androidx.compose.material.icons.outlined.FormatColorText
import androidx.compose.material.icons.outlined.FormatItalic
import androidx.compose.material.icons.outlined.FormatListNumbered
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Title
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.example.data.local.NoteTagsCodec
import com.example.data.local.SubjectEntity
import com.example.ui.components.GlassBackdrop
import com.example.ui.components.GlassChip
import com.example.ui.components.GlassIconButton
import com.example.ui.components.GlassSheet
import com.example.ui.components.GlassSnackbar
import com.example.ui.components.GlassTextField
import com.example.ui.theme.G2Shape
import com.example.ui.theme.GlassShapes
import com.example.ui.theme.KasamaColors
import com.example.ui.theme.KasamaMotion
import com.example.ui.theme.LocalKasamaTheme
import com.example.ui.theme.accentGlassTile
import com.example.ui.theme.glassBottom
import com.example.ui.theme.glassPress
import com.example.ui.theme.glassRim
import com.example.ui.theme.glassTile
import com.example.ui.theme.glassTop
import com.example.ui.theme.subjectColorAt
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun NoteEditorOverlay(
    visible: Boolean,
    noteId: Long?,
    initialSubjectId: Long?,
    sourceBounds: Rect?,
    subjects: List<SubjectEntity>,
    viewModel: NotesViewModel,
    onStudyNote: (Long) -> Unit = {},
    onDismiss: () -> Unit
) {
    var shouldRender by remember { mutableStateOf(false) }
    var activeNoteId by remember { mutableStateOf<Long?>(null) }
    var activeInitialSubjectId by remember { mutableStateOf<Long?>(null) }
    var activeBounds by remember { mutableStateOf<Rect?>(null) }
    var containerSize by remember { mutableStateOf(IntSize.Zero) }

    val progress = remember { Animatable(0f) }

    LaunchedEffect(visible, noteId, initialSubjectId) {
        if (visible) {
            activeNoteId = noteId
            activeInitialSubjectId = initialSubjectId
            activeBounds = sourceBounds
            shouldRender = true
            progress.snapTo(0f)
            progress.animateTo(1f, animationSpec = KasamaMotion.openTween())
        } else if (shouldRender) {
            progress.animateTo(0f, animationSpec = KasamaMotion.closeTween())
            shouldRender = false
        }
    }

    if (!shouldRender) return

    val p = progress.value
    val cornerDp = lerp(16f, 0f, p).coerceAtLeast(0f).dp
    val animatedShape = G2Shape(radius = cornerDp, power = 2.6f)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged { containerSize = it }
            .graphicsLayer {
                val cw = containerSize.width.toFloat()
                val ch = containerSize.height.toFloat()
                val bounds = activeBounds
                if (bounds != null && cw > 0f && ch > 0f) {
                    val startScaleX = (bounds.width / cw).coerceIn(0.25f, 1f)
                    val startScaleY = (bounds.height / ch).coerceIn(0.18f, 1f)
                    scaleX = lerp(startScaleX, 1f, p)
                    scaleY = lerp(startScaleY, 1f, p)
                    val startTx = bounds.center.x - cw / 2f
                    val startTy = bounds.center.y - ch / 2f
                    translationX = lerp(startTx, 0f, p)
                    translationY = lerp(startTy, 0f, p)
                    alpha = (p * 1.45f).coerceIn(0f, 1f)
                } else {
                    val s = lerp(0.93f, 1f, p)
                    scaleX = s
                    scaleY = s
                    translationY = lerp(42f, 0f, p)
                    alpha = p
                }
                shape = animatedShape
                clip = cornerDp > 0.5.dp
            }
    ) {
        NoteEditorScreen(
            noteId = activeNoteId,
            initialSubjectId = activeInitialSubjectId,
            subjects = subjects,
            viewModel = viewModel,
            onStudyNote = onStudyNote,
            onClose = onDismiss
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NoteEditorScreen(
    noteId: Long?,
    initialSubjectId: Long?,
    subjects: List<SubjectEntity>,
    viewModel: NotesViewModel,
    onStudyNote: (Long) -> Unit = {},
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val theme = LocalKasamaTheme.current
    val scope = rememberCoroutineScope()

    var currentNoteId by remember(noteId) { mutableLongStateOf(noteId ?: 0L) }
    var title by remember(noteId) { mutableStateOf("") }
    var contentValue by remember(noteId) { mutableStateOf(TextFieldValue("")) }
    var selectedSubjectId by remember(noteId, initialSubjectId) { mutableStateOf(initialSubjectId) }
    var pinned by remember(noteId) { mutableStateOf(false) }
    var tags by remember(noteId) { mutableStateOf<List<String>>(emptyList()) }
    var existingCreatedAt by remember(noteId) { mutableStateOf<Long?>(null) }
    var isLoaded by remember(noteId) { mutableStateOf(noteId == null || noteId <= 0L) }
    var lastSavedSignature by remember(noteId) { mutableStateOf("") }

    var showSavedPill by remember { mutableStateOf(false) }
    var showSubjectSheet by remember { mutableStateOf(false) }
    var showHighlightPalette by remember { mutableStateOf(false) }
    var showEmptyStudySnackbar by remember { mutableStateOf(false) }
    var tagDraft by remember { mutableStateOf("") }
    var showAddTagInput by remember { mutableStateOf(false) }

    LaunchedEffect(noteId) {
        if (noteId != null && noteId > 0L) {
            val loaded = viewModel.getNoteWithSubject(noteId)
            if (loaded != null) {
                val n = loaded.note
                currentNoteId = n.id
                title = n.title
                contentValue = TextFieldValue(
                    text = n.content,
                    selection = TextRange(n.content.length)
                )
                selectedSubjectId = n.subjectId
                pinned = n.pinned
                tags = n.tags
                existingCreatedAt = n.createdAt
                lastSavedSignature = buildNoteSignature(
                    title = n.title,
                    content = n.content,
                    subjectId = n.subjectId,
                    pinned = n.pinned,
                    tags = n.tags
                )
            }
            isLoaded = true
        }
    }

    val currentSignature = remember(title, contentValue.text, selectedSubjectId, pinned, tags) {
        buildNoteSignature(
            title = title,
            content = contentValue.text,
            subjectId = selectedSubjectId,
            pinned = pinned,
            tags = tags
        )
    }

    suspend fun persistNow(showBadge: Boolean) {
        val hasContent = title.isNotBlank() || contentValue.text.isNotBlank() || tags.isNotEmpty()
        if (!hasContent && currentNoteId <= 0L) return
        if (currentSignature == lastSavedSignature) return

        val savedId = viewModel.saveNoteSuspend(
            noteId = currentNoteId.takeIf { it > 0L },
            title = title,
            subjectId = selectedSubjectId,
            content = contentValue.text,
            pinned = pinned,
            tags = tags,
            existingCreatedAt = existingCreatedAt
        )
        currentNoteId = savedId
        lastSavedSignature = currentSignature
        if (showBadge) {
            showSavedPill = true
        }
    }

    // Auto-save debounced 600 ms while typing
    LaunchedEffect(currentSignature, isLoaded) {
        if (!isLoaded) return@LaunchedEffect
        val hasContent = title.isNotBlank() || contentValue.text.isNotBlank() || tags.isNotEmpty()
        if (!hasContent && currentNoteId <= 0L) return@LaunchedEffect
        if (currentSignature == lastSavedSignature) return@LaunchedEffect

        delay(600L)
        persistNow(showBadge = true)
    }

    LaunchedEffect(showSavedPill) {
        if (showSavedPill) {
            delay(1_600L)
            showSavedPill = false
        }
    }

    LaunchedEffect(showEmptyStudySnackbar) {
        if (showEmptyStudySnackbar) {
            delay(2_800L)
            showEmptyStudySnackbar = false
        }
    }

    val handleClose: () -> Unit = {
        scope.launch {
            persistNow(showBadge = false)
            onClose()
        }
    }

    BackHandler {
        handleClose()
    }

    val selectedSubject = subjects.firstOrNull { it.id == selectedSubjectId }

    val visualTransformation = remember(
        theme.textPrimary,
        theme.textSecondary,
        theme.accentColor,
        theme.dark
    ) {
        NoteMarkdownVisualTransformation(
            primaryTextColor = theme.textPrimary,
            syntaxTintColor = theme.textSecondary.copy(alpha = 0.65f),
            accentColor = theme.accentColor,
            dark = theme.dark
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("note_editor_screen")
    ) {
        GlassBackdrop()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .align(Alignment.TopCenter)
        ) {
            // Editor Top Glass Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .hazeEffect(
                        state = theme.hazeState,
                        style = HazeStyle(
                            backgroundColor = theme.backdropColor,
                            blurRadius = KasamaColors.BarBackdropBlurRadius,
                            tint = HazeTint(theme.panelTint)
                        )
                    )
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                glassTop(theme.dark, pressed = false),
                                glassBottom(theme.dark, pressed = false)
                            )
                        )
                    )
                    .border(0.5.dp, glassRim(theme.dark))
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                GlassIconButton(
                    onClick = handleClose,
                    contentDescription = "Back to notes",
                    modifier = Modifier.testTag("note_editor_back")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                }

                // Subject chip button
                val subjectInteraction = remember { MutableInteractionSource() }
                val subjectPressed by subjectInteraction.collectIsPressedAsState()
                val subjectShape = GlassShapes.Pill
                Row(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .defaultMinSize(minHeight = 40.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("note_editor_subject_button")
                        .semantics {
                            contentDescription = selectedSubject?.name?.let { "Subject $it" } ?: "Pick subject"
                        }
                        .glassPress(
                            interactionSource = subjectInteraction,
                            shape = subjectShape,
                            accentColor = theme.accentColor,
                            role = Role.Button,
                            onClick = { showSubjectSheet = true }
                        )
                        .then(
                            if (selectedSubject != null) {
                                Modifier.accentGlassTile(
                                    dark = theme.dark,
                                    accent = subjectColorAt(selectedSubject.colorIndex),
                                    pressed = subjectPressed,
                                    shape = subjectShape
                                )
                            } else {
                                Modifier.glassTile(
                                    dark = theme.dark,
                                    pressed = subjectPressed,
                                    shape = subjectShape
                                )
                            }
                        )
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (selectedSubject != null) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .background(subjectColorAt(selectedSubject.colorIndex), GlassShapes.Disc)
                        )
                    }
                    Text(
                        text = selectedSubject?.name ?: "Add subject",
                        style = MaterialTheme.typography.labelLarge,
                        color = theme.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.weight(1f))

                // Saved status pill (fades in and out)
                AnimatedVisibility(
                    visible = showSavedPill,
                    enter = fadeIn(KasamaMotion.openTween()) + scaleIn(
                        initialScale = 0.9f,
                        animationSpec = KasamaMotion.openTween()
                    ),
                    exit = fadeOut(KasamaMotion.closeTween()) + scaleOut(
                        targetScale = 0.9f,
                        animationSpec = KasamaMotion.closeTween()
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .testTag("note_editor_saved_pill")
                            .glassTile(dark = theme.dark, pressed = false, shape = GlassShapes.Pill)
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Check,
                            contentDescription = null,
                            tint = theme.accentColor,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Saved",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = theme.textPrimary
                        )
                    }
                }

                // Pin button
                GlassIconButton(
                    onClick = { pinned = !pinned },
                    contentDescription = if (pinned) "Unpin note" else "Pin note",
                    accentTinted = pinned,
                    modifier = Modifier.testTag("note_editor_pin_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.PushPin,
                        contentDescription = null,
                        modifier = Modifier.size(19.dp)
                    )
                }

                // "Study this" circular glass button
                GlassIconButton(
                    onClick = {
                        scope.launch {
                            val hasContent = title.isNotBlank() || contentValue.text.isNotBlank()
                            if (!hasContent && currentNoteId <= 0L) {
                                showEmptyStudySnackbar = true
                                return@launch
                            }
                            persistNow(showBadge = false)
                            if (currentNoteId > 0L) {
                                onStudyNote(currentNoteId)
                            } else {
                                showEmptyStudySnackbar = true
                            }
                        }
                    },
                    contentDescription = "Study this",
                    accentTinted = true,
                    modifier = Modifier.testTag("note_editor_study_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AutoAwesome,
                        contentDescription = null,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }

            // Large Editable Body
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                BasicTextField(
                    value = title,
                    onValueChange = { title = it },
                    textStyle = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = theme.textPrimary
                    ),
                    cursorBrush = SolidColor(theme.accentColor),
                    modifier = Modifier
                        .fillMaxWidth()
                        .semantics { contentDescription = "Note title" }
                        .testTag("note_editor_title_input"),
                    decorationBox = { inner ->
                        if (title.isEmpty()) {
                            Text(
                                text = "Note title",
                                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                                color = theme.textSecondary.copy(alpha = 0.6f)
                            )
                        }
                        inner()
                    }
                )

                // Subtle tags row
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    tags.forEach { tag ->
                        Row(
                            modifier = Modifier
                                .glassTile(dark = theme.dark, pressed = false, shape = GlassShapes.Pill)
                                .padding(start = 10.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "#$tag",
                                style = MaterialTheme.typography.labelSmall,
                                color = theme.textSecondary
                            )
                            GlassIconButton(
                                onClick = { tags = tags.filterNot { it == tag } },
                                contentDescription = "Remove tag $tag",
                                modifier = Modifier.size(22.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = null,
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                        }
                    }

                    GlassChip(
                        label = if (showAddTagInput) "Cancel tag" else "Tag",
                        selected = showAddTagInput,
                        onClick = { showAddTagInput = !showAddTagInput },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.Add,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp)
                            )
                        },
                        modifier = Modifier.testTag("note_editor_add_tag_chip")
                    )
                }

                AnimatedVisibility(visible = showAddTagInput) {
                    GlassTextField(
                        value = tagDraft,
                        onValueChange = { tagDraft = it },
                        placeholder = "Add tag and press Done",
                        accessibilityLabel = "Add note tag",
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                val clean = tagDraft.trim().removePrefix("#")
                                if (clean.isNotEmpty() && tags.none { it.equals(clean, ignoreCase = true) }) {
                                    tags = tags + clean
                                }
                                tagDraft = ""
                                showAddTagInput = false
                            }
                        ),
                        modifier = Modifier.testTag("note_editor_tag_input")
                    )
                }

                BasicTextField(
                    value = contentValue,
                    onValueChange = { contentValue = it },
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        color = theme.textPrimary
                    ),
                    cursorBrush = SolidColor(theme.accentColor),
                    visualTransformation = visualTransformation,
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 340.dp)
                        .semantics { contentDescription = "Note content" }
                        .testTag("note_editor_content_input"),
                    decorationBox = { inner ->
                        if (contentValue.text.isEmpty()) {
                            Text(
                                text = "Start writing... Use Bold, Highlight, Checkboxes, or Q&A below.",
                                style = MaterialTheme.typography.bodyLarge,
                                color = theme.textSecondary.copy(alpha = 0.65f)
                            )
                        }
                        inner()
                    }
                )

                Spacer(modifier = Modifier.height(80.dp))
            }
        }

        // Bottom Floating Toolbar & Highlight Palette above keyboard
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .widthIn(max = 680.dp)
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            GlassSnackbar(
                visible = showEmptyStudySnackbar,
                message = "Write something in your note to study it"
            )

            AnimatedVisibility(
                visible = showHighlightPalette,
                enter = slideInVertically(
                    animationSpec = KasamaMotion.openTween(),
                    initialOffsetY = { it / 2 }
                ) + fadeIn(KasamaMotion.openTween()),
                exit = slideOutVertically(
                    animationSpec = KasamaMotion.closeTween(),
                    targetOffsetY = { it / 2 }
                ) + fadeOut(KasamaMotion.closeTween())
            ) {
                Row(
                    modifier = Modifier
                        .clip(GlassShapes.Pill)
                        .hazeEffect(
                            state = theme.hazeState,
                            style = HazeStyle(
                                backgroundColor = theme.backdropColor,
                                blurRadius = KasamaColors.BarBackdropBlurRadius,
                                tint = HazeTint(theme.panelTint)
                            )
                        )
                        .glassTile(dark = theme.dark, pressed = false, shape = GlassShapes.Pill)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    NoteHighlightColor.entries.forEach { hl ->
                        val interaction = remember { MutableInteractionSource() }
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .minimumInteractiveComponentSize()
                                .testTag("note_highlight_color_${hl.key}")
                                .semantics { contentDescription = "Highlight ${hl.label}" }
                                .glassPress(
                                    interactionSource = interaction,
                                    shape = GlassShapes.Disc,
                                    accentColor = hl.pastelColor,
                                    role = Role.Button,
                                    onClick = {
                                        val res = NoteMarkdownEditor.applyHighlight(
                                            text = contentValue.text,
                                            selectionStart = contentValue.selection.start,
                                            selectionEnd = contentValue.selection.end,
                                            color = hl
                                        )
                                        contentValue = TextFieldValue(
                                            text = res.text,
                                            selection = TextRange(res.selectionStart, res.selectionEnd)
                                        )
                                        showHighlightPalette = false
                                    }
                                )
                                .background(
                                    hl.pastelColor.copy(alpha = if (theme.dark) 0.72f else 0.85f),
                                    GlassShapes.Disc
                                )
                                .border(1.dp, glassRim(theme.dark), GlassShapes.Disc)
                        )
                    }
                }
            }

            // Floating Glass Pill Markdown Helper Toolbar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(GlassShapes.Pill)
                    .hazeEffect(
                        state = theme.hazeState,
                        style = HazeStyle(
                            backgroundColor = theme.backdropColor,
                            blurRadius = KasamaColors.BarBackdropBlurRadius,
                            tint = HazeTint(theme.panelTint)
                        )
                    )
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                glassTop(theme.dark, pressed = false),
                                glassBottom(theme.dark, pressed = false)
                            )
                        ),
                        GlassShapes.Pill
                    )
                    .border(0.75.dp, glassRim(theme.dark), GlassShapes.Pill)
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 10.dp, vertical = 6.dp)
                    .testTag("note_markdown_toolbar"),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MarkdownToolIconButton(
                    icon = Icons.Outlined.FormatBold,
                    contentDescription = "Bold",
                    onClick = {
                        val res = NoteMarkdownEditor.wrapSelection(
                            text = contentValue.text,
                            selectionStart = contentValue.selection.start,
                            selectionEnd = contentValue.selection.end,
                            prefix = "**",
                            suffix = "**",
                            emptyPlaceholder = "bold"
                        )
                        contentValue = TextFieldValue(
                            text = res.text,
                            selection = TextRange(res.selectionStart, res.selectionEnd)
                        )
                    },
                    modifier = Modifier.testTag("note_tool_bold")
                )

                MarkdownToolIconButton(
                    icon = Icons.Outlined.FormatItalic,
                    contentDescription = "Italic",
                    onClick = {
                        val res = NoteMarkdownEditor.wrapSelection(
                            text = contentValue.text,
                            selectionStart = contentValue.selection.start,
                            selectionEnd = contentValue.selection.end,
                            prefix = "*",
                            suffix = "*",
                            emptyPlaceholder = "italic"
                        )
                        contentValue = TextFieldValue(
                            text = res.text,
                            selection = TextRange(res.selectionStart, res.selectionEnd)
                        )
                    },
                    modifier = Modifier.testTag("note_tool_italic")
                )

                MarkdownToolIconButton(
                    icon = Icons.Outlined.Title,
                    contentDescription = "Heading",
                    onClick = {
                        val res = NoteMarkdownEditor.toggleLinePrefix(
                            text = contentValue.text,
                            selectionStart = contentValue.selection.start,
                            selectionEnd = contentValue.selection.end,
                            prefix = "# "
                        )
                        contentValue = TextFieldValue(
                            text = res.text,
                            selection = TextRange(res.selectionStart, res.selectionEnd)
                        )
                    },
                    modifier = Modifier.testTag("note_tool_heading")
                )

                MarkdownToolIconButton(
                    icon = Icons.AutoMirrored.Outlined.FormatListBulleted,
                    contentDescription = "Bullet list",
                    onClick = {
                        val res = NoteMarkdownEditor.toggleLinePrefix(
                            text = contentValue.text,
                            selectionStart = contentValue.selection.start,
                            selectionEnd = contentValue.selection.end,
                            prefix = "- "
                        )
                        contentValue = TextFieldValue(
                            text = res.text,
                            selection = TextRange(res.selectionStart, res.selectionEnd)
                        )
                    },
                    modifier = Modifier.testTag("note_tool_bullet")
                )

                MarkdownToolIconButton(
                    icon = Icons.Outlined.FormatListNumbered,
                    contentDescription = "Numbered list",
                    onClick = {
                        val res = NoteMarkdownEditor.toggleLinePrefix(
                            text = contentValue.text,
                            selectionStart = contentValue.selection.start,
                            selectionEnd = contentValue.selection.end,
                            prefix = "1. "
                        )
                        contentValue = TextFieldValue(
                            text = res.text,
                            selection = TextRange(res.selectionStart, res.selectionEnd)
                        )
                    },
                    modifier = Modifier.testTag("note_tool_numbered")
                )

                MarkdownToolIconButton(
                    icon = Icons.Outlined.CheckBox,
                    contentDescription = "Checkbox list",
                    onClick = {
                        val res = NoteMarkdownEditor.toggleLinePrefix(
                            text = contentValue.text,
                            selectionStart = contentValue.selection.start,
                            selectionEnd = contentValue.selection.end,
                            prefix = "- [ ] "
                        )
                        contentValue = TextFieldValue(
                            text = res.text,
                            selection = TextRange(res.selectionStart, res.selectionEnd)
                        )
                    },
                    modifier = Modifier.testTag("note_tool_checkbox")
                )

                MarkdownToolIconButton(
                    icon = Icons.Outlined.FormatColorText,
                    contentDescription = "Highlight",
                    active = showHighlightPalette,
                    onClick = { showHighlightPalette = !showHighlightPalette },
                    modifier = Modifier.testTag("note_tool_highlight")
                )

                // "Q and A" flashcard pair pill button
                val qaInteraction = remember { MutableInteractionSource() }
                val qaPressed by qaInteraction.collectIsPressedAsState()
                Box(
                    modifier = Modifier
                        .defaultMinSize(minHeight = 38.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("note_tool_qa")
                        .semantics { contentDescription = "Insert Q and A pair" }
                        .glassPress(
                            interactionSource = qaInteraction,
                            shape = GlassShapes.Pill,
                            accentColor = theme.accentColor,
                            role = Role.Button,
                            onClick = {
                                val res = NoteMarkdownEditor.insertQaPair(
                                    text = contentValue.text,
                                    selectionStart = contentValue.selection.start,
                                    selectionEnd = contentValue.selection.end
                                )
                                contentValue = TextFieldValue(
                                    text = res.text,
                                    selection = TextRange(res.selectionStart, res.selectionEnd)
                                )
                            }
                        )
                        .accentGlassTile(
                            dark = theme.dark,
                            accent = theme.accentColor,
                            pressed = qaPressed,
                            shape = GlassShapes.Pill
                        )
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Q & A",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = if (theme.dark) Color.White else theme.accentColor
                    )
                }
            }
        }
    }

    // Subject Picker Sheet
    GlassSheet(
        visible = showSubjectSheet,
        onDismissRequest = { showSubjectSheet = false },
        title = "Note subject"
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            EditorSubjectRow(
                name = "No subject",
                color = null,
                selected = selectedSubjectId == null,
                onClick = {
                    selectedSubjectId = null
                    showSubjectSheet = false
                }
            )
            subjects.forEach { subject ->
                EditorSubjectRow(
                    name = subject.name,
                    color = subjectColorAt(subject.colorIndex),
                    selected = selectedSubjectId == subject.id,
                    onClick = {
                        selectedSubjectId = subject.id
                        showSubjectSheet = false
                    }
                )
            }
        }
    }
}

@Composable
private fun MarkdownToolIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    active: Boolean = false
) {
    val theme = LocalKasamaTheme.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()

    Box(
        modifier = modifier
            .size(38.dp)
            .minimumInteractiveComponentSize()
            .semantics { this.contentDescription = contentDescription }
            .glassPress(
                interactionSource = interaction,
                shape = GlassShapes.Disc,
                accentColor = theme.accentColor,
                role = Role.Button,
                onClick = onClick
            )
            .then(
                if (active) {
                    Modifier.accentGlassTile(
                        dark = theme.dark,
                        accent = theme.accentColor,
                        pressed = pressed,
                        shape = GlassShapes.Disc
                    )
                } else {
                    Modifier.glassTile(
                        dark = theme.dark,
                        pressed = pressed,
                        shape = GlassShapes.Disc
                    )
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (active && !theme.dark) theme.accentColor else theme.textPrimary,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun EditorSubjectRow(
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
            .minimumInteractiveComponentSize()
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

private fun buildNoteSignature(
    title: String,
    content: String,
    subjectId: Long?,
    pinned: Boolean,
    tags: List<String>
): String {
    return "${title.trim()}\u0000$content\u0000${subjectId ?: -1L}\u0000$pinned\u0000${NoteTagsCodec.encode(tags)}"
}
