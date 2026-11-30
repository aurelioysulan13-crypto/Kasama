package com.example.ui.screens

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.ai.AiFlashcardDraft
import com.example.ai.AiQuizQuestionDraft
import com.example.ai.ReviewAiGenerator
import com.example.ai.isFirebaseAiAvailable
import com.example.data.local.ExamEntity
import com.example.data.local.ExamWithSubject
import com.example.data.local.KasamaDatabase
import com.example.data.local.NoteEntity
import com.example.data.local.NoteWithSubject
import com.example.data.local.ReviewMode
import com.example.data.local.StudyCardEntity
import com.example.data.local.SubjectEntity
import com.example.data.local.WrongOptionsCodec
import com.example.data.repository.ExamRepository
import com.example.data.repository.NoteRepository
import com.example.data.repository.ReviewRepository
import com.example.data.repository.ScheduleRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.UUID

sealed interface ReviewSource {
    data class SingleNote(val noteId: Long) : ReviewSource
    data class SubjectNotes(val subjectId: Long) : ReviewSource
    data object AllNotes : ReviewSource
    data class Exam(val examId: Long) : ReviewSource
}

data class ReviewSetupPreview(
    val source: ReviewSource,
    val title: String,
    val subtitle: String,
    val preferredMode: ReviewMode,
    val notes: List<NoteEntity>,
    val cards: List<StudyCardItem>,
    val exam: ExamEntity? = null,
    val examCountdownLabel: String? = null,
    val examIsWarmTinted: Boolean = false
)

data class EditableAiFlashcard(
    val id: String = UUID.randomUUID().toString(),
    val question: String,
    val answer: String,
    val selected: Boolean = true
)

data class EditableAiQuizQuestion(
    val id: String = UUID.randomUUID().toString(),
    val question: String,
    val correctAnswer: String,
    val wrongAnswers: List<String>,
    val selected: Boolean = true
)

sealed interface AiGenerationState {
    data object Idle : AiGenerationState
    data object Loading : AiGenerationState
    data class DraftReady(
        val flashcards: List<EditableAiFlashcard>,
        val quizQuestions: List<EditableAiQuizQuestion>
    ) : AiGenerationState
    data class Error(val message: String) : AiGenerationState
}

data class FlashcardSessionState(
    val setTitle: String,
    val allSetCards: List<StudyCardItem>,
    val queue: List<StudyCardItem>,
    val uniqueKeysInSession: Set<String>,
    val clearedKeys: Set<String> = emptySet(),
    val missedKeys: Set<String> = emptySet(),
    val isFlipped: Boolean = false,
    val isFinished: Boolean = false,
    val startedAtMillis: Long = System.currentTimeMillis()
) {
    val totalCount: Int get() = uniqueKeysInSession.size
    val currentNumber: Int get() = if (totalCount == 0) 0 else (clearedKeys.size + 1).coerceAtMost(totalCount)
    val currentCard: StudyCardItem? get() = queue.firstOrNull()
    val firstTryCorrectCount: Int get() = (totalCount - missedKeys.size).coerceAtLeast(0)
    val missedCards: List<StudyCardItem> get() = allSetCards.filter { it.cardKey in missedKeys }
}

data class QuizSessionState(
    val setTitle: String,
    val mode: ReviewMode,
    val examId: Long? = null,
    val examCountdownLabel: String? = null,
    val examIsWarmTinted: Boolean = false,
    val timerEnabled: Boolean = false,
    val questions: List<QuizQuestionItem>,
    val currentIndex: Int = 0,
    val selectedOption: String? = null,
    val hasSubmittedAnswer: Boolean = false,
    val timedOutCurrent: Boolean = false,
    val correctCount: Int = 0,
    val missedQuestions: List<QuizQuestionItem> = emptyList(),
    val isFinished: Boolean = false,
    val durationSeconds: Int = 0,
    val updatedReadinessPercent: Int? = null,
    val startedAtMillis: Long = System.currentTimeMillis()
) {
    val totalQuestions: Int get() = questions.size
    val currentQuestion: QuizQuestionItem? get() = questions.getOrNull(currentIndex)
    val percentage: Int
        get() = if (totalQuestions > 0) ((correctCount.toFloat() / totalQuestions) * 100f).toInt().coerceIn(0, 100) else 0
}

data class ReviewHomeData(
    val notes: List<NoteWithSubject> = emptyList(),
    val subjects: List<SubjectEntity> = emptyList(),
    val exams: List<ExamWithSubject> = emptyList(),
    val examNoteCounts: Map<Long, Int> = emptyMap(),
    val studyCards: List<StudyCardEntity> = emptyList(),
    val reviewDates: List<String> = emptyList()
)

class ReviewViewModel(
    private val noteRepository: NoteRepository,
    private val examRepository: ExamRepository,
    private val reviewRepository: ReviewRepository,
    scheduleRepository: ScheduleRepository,
    val isAiSupported: Boolean,
    private val aiGenerator: ReviewAiGenerator = ReviewAiGenerator()
) : ViewModel() {

    private val notesAndCounts = combine(
        noteRepository.allNotesWithSubject,
        noteRepository.examNoteCounts
    ) { notes, counts -> notes to counts }

    val homeData: StateFlow<ReviewHomeData> = combine(
        notesAndCounts,
        scheduleRepository.allSubjects,
        examRepository.allExamsWithSubject,
        reviewRepository.allStudyCards,
        reviewRepository.reviewDates
    ) { notesPair, subjects, exams, cards, dates ->
        ReviewHomeData(
            notes = notesPair.first,
            subjects = subjects,
            exams = exams,
            examNoteCounts = notesPair.second,
            studyCards = cards,
            reviewDates = dates
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ReviewHomeData()
    )

    private val _setupPreview = MutableStateFlow<ReviewSetupPreview?>(null)
    val setupPreview: StateFlow<ReviewSetupPreview?> = _setupPreview.asStateFlow()

    private val _aiState = MutableStateFlow<AiGenerationState>(AiGenerationState.Idle)
    val aiState: StateFlow<AiGenerationState> = _aiState.asStateFlow()

    private val _flashcardSession = MutableStateFlow<FlashcardSessionState?>(null)
    val flashcardSession: StateFlow<FlashcardSessionState?> = _flashcardSession.asStateFlow()

    private val _quizSession = MutableStateFlow<QuizSessionState?>(null)
    val quizSession: StateFlow<QuizSessionState?> = _quizSession.asStateFlow()

    fun openReviewSetup(source: ReviewSource, preferredMode: ReviewMode) {
        viewModelScope.launch {
            _aiState.value = AiGenerationState.Idle
            val preview = buildSetupPreview(source, preferredMode)
            _setupPreview.value = preview
        }
    }

    fun updateSetupMode(mode: ReviewMode) {
        _setupPreview.update { it?.copy(preferredMode = mode) }
    }

    fun dismissReviewSetup() {
        _setupPreview.value = null
        _aiState.value = AiGenerationState.Idle
    }

    fun launchExamModeDirectly(examId: Long, timerEnabled: Boolean = false) {
        viewModelScope.launch {
            val preview = buildSetupPreview(ReviewSource.Exam(examId), ReviewMode.EXAM_MODE) ?: return@launch
            if (preview.cards.isEmpty()) {
                _setupPreview.value = preview
            } else {
                startQuizFromPreview(preview, timerEnabled = timerEnabled)
            }
        }
    }

    private suspend fun buildSetupPreview(
        source: ReviewSource,
        preferredMode: ReviewMode
    ): ReviewSetupPreview? {
        val data = homeData.value
        val now = ZonedDateTime.now(ZoneId.systemDefault())
        val persistedCards = reviewRepository.getAllStudyCardsSync()

        return when (source) {
            is ReviewSource.SingleNote -> {
                val noteWithSubject = noteRepository.getNoteWithSubjectById(source.noteId) ?: return null
                val note = noteWithSubject.note
                val notes = listOf(note)
                val cards = StudyMaterialBuilder.buildStudyDeck(notes, persistedCards)
                ReviewSetupPreview(
                    source = source,
                    title = note.title.ifBlank { "Untitled note" },
                    subtitle = noteWithSubject.subject?.name ?: "Note review",
                    preferredMode = preferredMode,
                    notes = notes,
                    cards = cards
                )
            }
            is ReviewSource.SubjectNotes -> {
                val subject = data.subjects.firstOrNull { it.id == source.subjectId }
                val notes = data.notes.map { it.note }.filter { it.subjectId == source.subjectId }
                val cards = StudyMaterialBuilder.buildStudyDeck(notes, persistedCards)
                ReviewSetupPreview(
                    source = source,
                    title = subject?.name ?: "Subject notes",
                    subtitle = "${notes.size} ${if (notes.size == 1) "note" else "notes"}",
                    preferredMode = preferredMode,
                    notes = notes,
                    cards = cards
                )
            }
            ReviewSource.AllNotes -> {
                val notes = data.notes.map { it.note }
                val cards = StudyMaterialBuilder.buildStudyDeck(notes, persistedCards)
                ReviewSetupPreview(
                    source = source,
                    title = "All notes",
                    subtitle = "${notes.size} ${if (notes.size == 1) "note" else "notes"}",
                    preferredMode = preferredMode,
                    notes = notes,
                    cards = cards
                )
            }
            is ReviewSource.Exam -> {
                val examWithSubject = data.exams.firstOrNull { it.exam.id == source.examId }
                    ?: examRepository.getExamById(source.examId)?.let { ExamWithSubject(it, null) }
                    ?: return null
                val exam = examWithSubject.exam
                val linkedNotes = noteRepository.getLinkedNotesForExamSync(exam.id).map { it.note }
                val fallbackSubjectNotes = if (linkedNotes.isEmpty() && exam.subjectId != null) {
                    data.notes.map { it.note }.filter { it.subjectId == exam.subjectId }
                } else {
                    emptyList()
                }
                val notes = if (linkedNotes.isNotEmpty()) linkedNotes else fallbackSubjectNotes
                val cards = StudyMaterialBuilder.buildStudyDeck(notes, persistedCards)
                val days = daysUntilExam(exam, now)
                val countdown = formatExamCountdownLabel(exam, now)
                val subtitle = when {
                    linkedNotes.isNotEmpty() ->
                        "${linkedNotes.size} linked ${if (linkedNotes.size == 1) "note" else "notes"}"
                    fallbackSubjectNotes.isNotEmpty() ->
                        "Using ${fallbackSubjectNotes.size} ${examWithSubject.subject?.name ?: "subject"} notes"
                    else -> "No linked notes yet"
                }
                ReviewSetupPreview(
                    source = source,
                    title = exam.title,
                    subtitle = subtitle,
                    preferredMode = ReviewMode.EXAM_MODE,
                    notes = notes,
                    cards = cards,
                    exam = exam,
                    examCountdownLabel = countdown,
                    examIsWarmTinted = isExamWarmTinted(days)
                )
            }
        }
    }

    fun generateMoreWithAi() {
        val preview = _setupPreview.value ?: return
        if (!isAiSupported) {
            _aiState.value = AiGenerationState.Error(
                "Firebase AI Logic is not configured in this build."
            )
            return
        }
        val hasMeaningfulContent = preview.notes.any {
            it.title.isNotBlank() || it.content.isNotBlank()
        }
        val combinedText = preview.notes.joinToString("\n\n---\n\n") { note ->
            val heading = note.title.ifBlank { "Untitled" }
            "# $heading\n${note.content}".trim()
        }.trim()

        if (!hasMeaningfulContent || combinedText.isBlank()) {
            _aiState.value = AiGenerationState.Error("Add content to your notes before generating AI cards.")
            return
        }

        _aiState.value = AiGenerationState.Loading
        viewModelScope.launch {
            try {
                val result = aiGenerator.generateFromNoteText(
                    setTitle = preview.title,
                    noteText = combinedText
                )
                result.fold(
                    onSuccess = { batch ->
                        val fc = batch.flashcards.map {
                            EditableAiFlashcard(question = it.question.trim(), answer = it.answer.trim())
                        }.filter { it.question.isNotEmpty() && it.answer.isNotEmpty() }

                        val qq = batch.quizQuestions.map {
                            EditableAiQuizQuestion(
                                question = it.question.trim(),
                                correctAnswer = it.correctAnswer.trim(),
                                wrongAnswers = it.wrongAnswers.map { w -> w.trim() }.filter { w -> w.isNotEmpty() }
                            )
                        }.filter { it.question.isNotEmpty() && it.correctAnswer.isNotEmpty() }

                        if (fc.isEmpty() && qq.isEmpty()) {
                            _aiState.value = AiGenerationState.Error("No study items were generated from this note. Try adding more detail.")
                        } else {
                            _aiState.value = AiGenerationState.DraftReady(flashcards = fc, quizQuestions = qq)
                        }
                    },
                    onFailure = { error ->
                        _aiState.value = AiGenerationState.Error(
                            error.message?.takeIf { it.isNotBlank() }
                                ?: error::class.java.simpleName
                        )
                    }
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _aiState.value = AiGenerationState.Error(
                    e.localizedMessage?.takeIf { it.isNotBlank() }
                        ?: e.message?.takeIf { it.isNotBlank() }
                        ?: e::class.java.simpleName
                )
            }
        }
    }

    fun saveAcceptedAiDrafts(
        flashcards: List<EditableAiFlashcard>,
        quizQuestions: List<EditableAiQuizQuestion>
    ) {
        val preview = _setupPreview.value ?: return
        val primaryNote = preview.notes.firstOrNull()
        val now = System.currentTimeMillis()
        val toSave = mutableListOf<StudyCardEntity>()

        flashcards.filter { it.selected && it.question.isNotBlank() && it.answer.isNotBlank() }.forEach { item ->
            val q = item.question.trim()
            val a = item.answer.trim()
            toSave.add(
                StudyCardEntity(
                    cardKey = StudyMaterialBuilder.stableCardKey(primaryNote?.id, q, a),
                    noteId = primaryNote?.id,
                    subjectId = primaryNote?.subjectId ?: preview.exam?.subjectId,
                    question = q,
                    answer = a,
                    strength = 0,
                    isCustom = true,
                    wrongOptionsJson = "[]",
                    updatedAt = now
                )
            )
        }

        quizQuestions.filter { it.selected && it.question.isNotBlank() && it.correctAnswer.isNotBlank() }.forEach { item ->
            val q = item.question.trim()
            val a = item.correctAnswer.trim()
            toSave.add(
                StudyCardEntity(
                    cardKey = StudyMaterialBuilder.stableCardKey(primaryNote?.id, q, a),
                    noteId = primaryNote?.id,
                    subjectId = primaryNote?.subjectId ?: preview.exam?.subjectId,
                    question = q,
                    answer = a,
                    strength = 0,
                    isCustom = true,
                    wrongOptionsJson = WrongOptionsCodec.encode(item.wrongAnswers),
                    updatedAt = now
                )
            )
        }

        viewModelScope.launch {
            if (toSave.isNotEmpty()) {
                reviewRepository.upsertCustomCards(toSave)
            }
            _aiState.value = AiGenerationState.Idle
            val refreshed = buildSetupPreview(preview.source, preview.preferredMode)
            if (refreshed != null) {
                _setupPreview.value = refreshed
            }
        }
    }

    fun dismissAiDraftSheet() {
        _aiState.value = AiGenerationState.Idle
    }

    fun startFlashcardsFromSetup() {
        val preview = _setupPreview.value ?: return
        if (preview.cards.isEmpty()) return
        _setupPreview.value = null
        _aiState.value = AiGenerationState.Idle
        _flashcardSession.value = FlashcardSessionState(
            setTitle = preview.title,
            allSetCards = preview.cards,
            queue = preview.cards,
            uniqueKeysInSession = preview.cards.map { it.cardKey }.toSet()
        )
    }

    fun startQuizFromSetup(timerEnabled: Boolean) {
        val preview = _setupPreview.value ?: return
        if (preview.cards.isEmpty()) return
        startQuizFromPreview(preview, timerEnabled)
    }

    private fun startQuizFromPreview(preview: ReviewSetupPreview, timerEnabled: Boolean) {
        val isExamMode = preview.preferredMode == ReviewMode.EXAM_MODE || preview.exam != null
        val questions = StudyMaterialBuilder.buildQuizQuestions(
            cards = preview.cards,
            shuffleOrder = isExamMode
        )
        if (questions.isEmpty()) return
        _setupPreview.value = null
        _aiState.value = AiGenerationState.Idle
        _quizSession.value = QuizSessionState(
            setTitle = preview.title,
            mode = if (isExamMode) ReviewMode.EXAM_MODE else ReviewMode.QUIZ,
            examId = preview.exam?.id,
            examCountdownLabel = preview.examCountdownLabel,
            examIsWarmTinted = preview.examIsWarmTinted,
            timerEnabled = timerEnabled,
            questions = questions
        )
    }

    fun toggleFlashcardFlip() {
        _flashcardSession.update { session ->
            session?.copy(isFlipped = !session.isFlipped)
        }
    }

    fun answerFlashcard(gotIt: Boolean) {
        val session = _flashcardSession.value ?: return
        val current = session.currentCard ?: return
        val remaining = session.queue.drop(1)

        viewModelScope.launch {
            reviewRepository.recordCardOutcome(
                cardKey = current.cardKey,
                noteId = current.noteId,
                subjectId = current.subjectId,
                question = current.question,
                answer = current.answer,
                isCustom = current.isCustom,
                wrongOptionsJson = WrongOptionsCodec.encode(current.wrongOptions),
                gotIt = gotIt
            )
        }

        if (gotIt) {
            val nextCleared = session.clearedKeys + current.cardKey
            val finished = remaining.isEmpty()
            _flashcardSession.value = session.copy(
                queue = remaining,
                clearedKeys = nextCleared,
                isFlipped = false,
                isFinished = finished
            )
            if (finished) {
                val duration = ((System.currentTimeMillis() - session.startedAtMillis) / 1_000L).toInt()
                    .coerceAtLeast(1)
                viewModelScope.launch {
                    reviewRepository.saveReviewSession(
                        setTitle = session.setTitle,
                        mode = ReviewMode.FLASHCARDS,
                        score = session.firstTryCorrectCount,
                        total = session.totalCount,
                        durationSeconds = duration
                    )
                }
            }
        } else {
            val updatedQueue = StudyMaterialBuilder.insertAgainCardAtOffset3(remaining, current)
            _flashcardSession.value = session.copy(
                queue = updatedQueue,
                missedKeys = session.missedKeys + current.cardKey,
                isFlipped = false
            )
        }
    }

    fun reviewMissedFlashcards() {
        val session = _flashcardSession.value ?: return
        val missed = session.missedCards
        if (missed.isEmpty()) return
        _flashcardSession.value = FlashcardSessionState(
            setTitle = "${session.setTitle} · Mistakes",
            allSetCards = missed,
            queue = missed,
            uniqueKeysInSession = missed.map { it.cardKey }.toSet()
        )
    }

    fun closeFlashcardSession() {
        _flashcardSession.value = null
    }

    fun submitQuizOption(option: String) {
        val session = _quizSession.value ?: return
        if (session.hasSubmittedAnswer || session.isFinished) return
        val current = session.currentQuestion ?: return
        val isCorrect = option == current.correctAnswer

        viewModelScope.launch {
            reviewRepository.recordCardOutcome(
                cardKey = current.card.cardKey,
                noteId = current.card.noteId,
                subjectId = current.card.subjectId,
                question = current.card.question,
                answer = current.card.answer,
                isCustom = current.card.isCustom,
                wrongOptionsJson = WrongOptionsCodec.encode(current.card.wrongOptions),
                gotIt = isCorrect
            )
        }

        _quizSession.value = session.copy(
            selectedOption = option,
            hasSubmittedAnswer = true,
            timedOutCurrent = false,
            correctCount = if (isCorrect) session.correctCount + 1 else session.correctCount,
            missedQuestions = if (isCorrect) session.missedQuestions else session.missedQuestions + current
        )
    }

    fun onQuizTimerExpired() {
        val session = _quizSession.value ?: return
        if (session.hasSubmittedAnswer || session.isFinished) return
        val current = session.currentQuestion ?: return

        viewModelScope.launch {
            reviewRepository.recordCardOutcome(
                cardKey = current.card.cardKey,
                noteId = current.card.noteId,
                subjectId = current.card.subjectId,
                question = current.card.question,
                answer = current.card.answer,
                isCustom = current.card.isCustom,
                wrongOptionsJson = WrongOptionsCodec.encode(current.card.wrongOptions),
                gotIt = false
            )
        }

        _quizSession.value = session.copy(
            selectedOption = "",
            hasSubmittedAnswer = true,
            timedOutCurrent = true,
            missedQuestions = session.missedQuestions + current
        )
    }

    fun advanceQuizQuestion() {
        val session = _quizSession.value ?: return
        val nextIndex = session.currentIndex + 1
        if (nextIndex < session.questions.size) {
            _quizSession.value = session.copy(
                currentIndex = nextIndex,
                selectedOption = null,
                hasSubmittedAnswer = false,
                timedOutCurrent = false
            )
        } else {
            val duration = ((System.currentTimeMillis() - session.startedAtMillis) / 1_000L).toInt()
                .coerceAtLeast(1)
            _quizSession.value = session.copy(
                isFinished = true,
                durationSeconds = duration
            )
            viewModelScope.launch {
                val readiness = reviewRepository.saveReviewSession(
                    setTitle = session.setTitle,
                    mode = session.mode,
                    score = session.correctCount,
                    total = session.totalQuestions,
                    durationSeconds = duration,
                    examId = session.examId
                )
                if (readiness != null) {
                    _quizSession.update { it?.copy(updatedReadinessPercent = readiness) }
                }
            }
        }
    }

    fun retryMissedQuiz() {
        val session = _quizSession.value ?: return
        if (session.missedQuestions.isEmpty()) return
        val missedCards = session.missedQuestions.map { it.card }
        val rebuilt = StudyMaterialBuilder.buildQuizQuestions(missedCards, shuffleOrder = true)
        _quizSession.value = QuizSessionState(
            setTitle = "${session.setTitle} · Retry",
            mode = session.mode,
            examId = session.examId,
            examCountdownLabel = session.examCountdownLabel,
            examIsWarmTinted = session.examIsWarmTinted,
            timerEnabled = session.timerEnabled,
            questions = rebuilt
        )
    }

    fun closeQuizSession() {
        _quizSession.value = null
    }

    companion object {
        fun factory(context: Context): ViewModelProvider.Factory {
            val appContext = context.applicationContext
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    val db = KasamaDatabase.getInstance(appContext)
                    val syncRepo = com.example.data.repository.SyncRepository.getInstance(appContext)
                    return ReviewViewModel(
                        noteRepository = NoteRepository(
                            noteDao = db.noteDao(),
                            syncRepository = syncRepo
                        ),
                        examRepository = ExamRepository(
                            examDao = db.examDao(),
                            syncRepository = syncRepo
                        ),
                        reviewRepository = ReviewRepository(
                            reviewDao = db.reviewDao(),
                            examDao = db.examDao(),
                            syncRepository = syncRepo
                        ),
                        scheduleRepository = ScheduleRepository(
                            subjectDao = db.subjectDao(),
                            classSessionDao = db.classSessionDao(),
                            syncRepository = syncRepo
                        ),
                        isAiSupported = isFirebaseAiAvailable(appContext)
                    ) as T
                }
            }
        }
    }
}
