package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ReviewDao {
    @Query("SELECT * FROM study_cards ORDER BY strength ASC, updatedAt DESC")
    fun observeAllStudyCards(): Flow<List<StudyCardEntity>>

    @Query("SELECT * FROM study_cards WHERE noteId IN (:noteIds) ORDER BY strength ASC, updatedAt DESC")
    suspend fun getCardsForNotesSync(noteIds: List<Long>): List<StudyCardEntity>

    @Query("SELECT * FROM study_cards")
    suspend fun getAllStudyCardsSync(): List<StudyCardEntity>

    @Query("SELECT * FROM study_cards WHERE cardKey = :cardKey LIMIT 1")
    suspend fun getCardByKey(cardKey: String): StudyCardEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCards(cards: List<StudyCardEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCard(card: StudyCardEntity)

    @Query("UPDATE study_cards SET strength = :strength, updatedAt = :updatedAt WHERE cardKey = :cardKey")
    suspend fun updateCardStrength(cardKey: String, strength: Int, updatedAt: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReviewSession(session: ReviewSessionEntity): Long

    @Query("SELECT * FROM review_sessions ORDER BY completedAtMillis DESC")
    fun observeAllReviewSessions(): Flow<List<ReviewSessionEntity>>

    @Query("SELECT DISTINCT dateIso FROM review_sessions ORDER BY dateIso DESC")
    fun observeReviewDates(): Flow<List<String>>

    @Query("SELECT * FROM review_sessions WHERE examId = :examId AND mode = 'EXAM_MODE' ORDER BY completedAtMillis DESC LIMIT 5")
    suspend fun getRecentExamModeSessions(examId: Long): List<ReviewSessionEntity>
}
