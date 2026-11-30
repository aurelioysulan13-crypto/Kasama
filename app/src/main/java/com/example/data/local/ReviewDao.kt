package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ReviewDao {
    @Query("SELECT * FROM study_cards WHERE userId = :userId ORDER BY strength ASC, updatedAt DESC")
    fun observeAllStudyCards(userId: String): Flow<List<StudyCardEntity>>

    @Query("SELECT * FROM study_cards WHERE userId = :userId AND noteId IN (:noteIds) ORDER BY strength ASC, updatedAt DESC")
    suspend fun getCardsForNotesSync(noteIds: List<Long>, userId: String): List<StudyCardEntity>

    @Query("SELECT * FROM study_cards WHERE userId = :userId")
    suspend fun getAllStudyCardsSync(userId: String): List<StudyCardEntity>

    @Query("SELECT * FROM study_cards WHERE cardKey = :cardKey AND userId = :userId LIMIT 1")
    suspend fun getCardByKey(cardKey: String, userId: String): StudyCardEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCards(cards: List<StudyCardEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCard(card: StudyCardEntity)

    @Query("UPDATE study_cards SET strength = :strength, updatedAt = :updatedAt WHERE cardKey = :cardKey AND userId = :userId")
    suspend fun updateCardStrength(cardKey: String, userId: String, strength: Int, updatedAt: Long)

    @Query("DELETE FROM study_cards WHERE cardKey = :cardKey AND userId = :userId")
    suspend fun deleteCardByKey(cardKey: String, userId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReviewSession(session: ReviewSessionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReviewSessions(sessions: List<ReviewSessionEntity>): List<Long>

    @Query("SELECT * FROM review_sessions WHERE userId = :userId ORDER BY completedAtMillis DESC")
    fun observeAllReviewSessions(userId: String): Flow<List<ReviewSessionEntity>>

    @Query("SELECT DISTINCT dateIso FROM review_sessions WHERE userId = :userId ORDER BY dateIso DESC")
    fun observeReviewDates(userId: String): Flow<List<String>>

    @Query("SELECT * FROM review_sessions WHERE userId = :userId AND examId = :examId AND mode = 'EXAM_MODE' ORDER BY completedAtMillis DESC LIMIT 5")
    suspend fun getRecentExamModeSessions(examId: Long, userId: String): List<ReviewSessionEntity>

    @Query("DELETE FROM study_cards WHERE userId = :userId")
    suspend fun clearAllCardsForUser(userId: String)

    @Query("DELETE FROM review_sessions WHERE userId = :userId")
    suspend fun clearAllSessionsForUser(userId: String)
}
