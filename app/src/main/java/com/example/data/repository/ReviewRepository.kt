package com.example.data.repository

import com.example.data.local.ExamDao
import com.example.data.local.ReviewDao
import com.example.data.local.ReviewMode
import com.example.data.local.ReviewSessionEntity
import com.example.data.local.StudyCardEntity
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

class ReviewRepository(
    private val reviewDao: ReviewDao,
    private val examDao: ExamDao
) {
    val allStudyCards: Flow<List<StudyCardEntity>> = reviewDao.observeAllStudyCards()

    val allReviewSessions: Flow<List<ReviewSessionEntity>> = reviewDao.observeAllReviewSessions()

    val reviewDates: Flow<List<String>> = reviewDao.observeReviewDates()

    suspend fun getCardsForNotesSync(noteIds: List<Long>): List<StudyCardEntity> {
        if (noteIds.isEmpty()) return emptyList()
        return reviewDao.getCardsForNotesSync(noteIds)
    }

    suspend fun getAllStudyCardsSync(): List<StudyCardEntity> =
        reviewDao.getAllStudyCardsSync()

    suspend fun upsertCustomCards(cards: List<StudyCardEntity>) {
        if (cards.isEmpty()) return
        reviewDao.upsertCards(cards)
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
        val existing = reviewDao.getCardByKey(cardKey)
        val currentStrength = existing?.strength ?: 0
        val nextStrength = if (gotIt) {
            (currentStrength + 1).coerceIn(0, 5)
        } else {
            (currentStrength - 1).coerceIn(0, 5)
        }
        val now = System.currentTimeMillis()
        if (existing == null) {
            reviewDao.upsertCard(
                StudyCardEntity(
                    cardKey = cardKey,
                    noteId = noteId,
                    subjectId = subjectId,
                    question = question,
                    answer = answer,
                    strength = nextStrength,
                    isCustom = isCustom,
                    wrongOptionsJson = wrongOptionsJson,
                    updatedAt = now
                )
            )
        } else {
            reviewDao.updateCardStrength(
                cardKey = cardKey,
                strength = nextStrength,
                updatedAt = now
            )
        }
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
        val dateIso = today.format(DateTimeFormatter.ISO_LOCAL_DATE)
        reviewDao.insertReviewSession(
            ReviewSessionEntity(
                dateIso = dateIso,
                completedAtMillis = System.currentTimeMillis(),
                setTitle = setTitle,
                mode = mode.storageKey,
                score = score,
                total = total.coerceAtLeast(1),
                durationSeconds = durationSeconds.coerceAtLeast(0),
                examId = examId
            )
        )

        if (examId != null && mode == ReviewMode.EXAM_MODE && total > 0) {
            val recent = reviewDao.getRecentExamModeSessions(examId)
            val percentages = recent.filter { it.total > 0 }.map { (it.score.toDouble() / it.total) * 100.0 }
            if (percentages.isNotEmpty()) {
                val readiness = percentages.average().roundToInt().coerceIn(0, 100)
                examDao.updateExamReadiness(examId, readiness)
                return readiness
            }
        }
        return null
    }
}
