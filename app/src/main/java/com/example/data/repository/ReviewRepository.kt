package com.example.data.repository

import com.example.data.local.ExamDao
import com.example.data.local.ReviewDao
import com.example.data.local.ReviewMode
import com.example.data.local.ReviewSessionEntity
import com.example.data.local.StudyCardEntity
import com.example.data.repository.SyncRepository.Companion.toFirestoreMap
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

class ReviewRepository(
    private val reviewDao: ReviewDao,
    private val examDao: ExamDao,
    private val syncRepository: SyncRepository? = null,
    private val userIdProvider: () -> String = { Firebase.auth.currentUser?.uid.orEmpty() }
) {
    private val currentUserId: String get() = userIdProvider()

    val allStudyCards: Flow<List<StudyCardEntity>> = flow {
        emitAll(reviewDao.observeAllStudyCards(currentUserId))
    }

    val allReviewSessions: Flow<List<ReviewSessionEntity>> = flow {
        emitAll(reviewDao.observeAllReviewSessions(currentUserId))
    }

    val reviewDates: Flow<List<String>> = flow {
        emitAll(reviewDao.observeReviewDates(currentUserId))
    }

    suspend fun getCardsForNotesSync(noteIds: List<Long>): List<StudyCardEntity> {
        if (noteIds.isEmpty()) return emptyList()
        return reviewDao.getCardsForNotesSync(noteIds, currentUserId)
    }

    suspend fun getAllStudyCardsSync(): List<StudyCardEntity> =
        reviewDao.getAllStudyCardsSync(currentUserId)

    suspend fun upsertCustomCards(cards: List<StudyCardEntity>) {
        if (cards.isEmpty()) return
        val uid = currentUserId
        val scoped = cards.map { it.copy(userId = if (it.userId.isNotBlank()) it.userId else uid) }
        reviewDao.upsertCards(scoped)
        scoped.forEach { card ->
            syncRepository?.syncUpsert("study_cards", card.cardKey, card.toFirestoreMap())
        }
    }

    suspend fun recordCardOutcome(
        cardKey: String,
        noteId: Long?,
        subjectId: Long?,
        question: String,
        answer: String,
        isCustom: Boolean,
        wrongOptionsJson: String,
        gotIt: Boolean
    ): Int {
        val uid = currentUserId
        val existing = reviewDao.getCardByKey(cardKey, uid)
        val currentStrength = existing?.strength ?: 0
        val nextStrength = if (gotIt) {
            (currentStrength + 1).coerceIn(0, 5)
        } else {
            (currentStrength - 1).coerceIn(0, 5)
        }
        val now = System.currentTimeMillis()
        val card = StudyCardEntity(
            cardKey = cardKey,
            userId = uid,
            noteId = noteId,
            subjectId = subjectId,
            question = question,
            answer = answer,
            strength = nextStrength,
            isCustom = isCustom,
            wrongOptionsJson = wrongOptionsJson,
            updatedAt = now
        )
        if (existing == null) {
            reviewDao.upsertCard(card)
        } else {
            reviewDao.updateCardStrength(
                cardKey = cardKey,
                userId = uid,
                strength = nextStrength,
                updatedAt = now
            )
        }
        syncRepository?.syncUpsert("study_cards", cardKey, card.toFirestoreMap())
        return nextStrength
    }

    suspend fun saveReviewSession(
        setTitle: String,
        mode: ReviewMode,
        score: Int,
        total: Int,
        durationSeconds: Int,
        examId: Long? = null,
        today: LocalDate = LocalDate.now(ZoneId.systemDefault())
    ): Int? {
        val uid = currentUserId
        val dateIso = today.format(DateTimeFormatter.ISO_LOCAL_DATE)
        val session = ReviewSessionEntity(
            userId = uid,
            dateIso = dateIso,
            completedAtMillis = System.currentTimeMillis(),
            setTitle = setTitle,
            mode = mode.storageKey,
            score = score,
            total = total.coerceAtLeast(1),
            durationSeconds = durationSeconds.coerceAtLeast(0),
            examId = examId
        )
        val id = reviewDao.insertReviewSession(session)
        val inserted = session.copy(id = id)
        syncRepository?.syncUpsert("review_sessions", id.toString(), inserted.toFirestoreMap())

        if (examId != null && mode == ReviewMode.EXAM_MODE && total > 0) {
            val recent = reviewDao.getRecentExamModeSessions(examId, uid)
            val percentages = recent.filter { it.total > 0 }.map { (it.score.toDouble() / it.total) * 100.0 }
            if (percentages.isNotEmpty()) {
                val readiness = percentages.average().roundToInt().coerceIn(0, 100)
                examDao.updateExamReadiness(examId, uid, readiness)
                val updatedExam = examDao.getExamById(examId, uid)
                if (updatedExam != null) {
                    syncRepository?.syncUpsert("exams", examId.toString(), updatedExam.toFirestoreMap())
                }
                return readiness
            }
        }
        return null
    }
}
