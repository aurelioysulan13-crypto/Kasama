package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ExamDao {
    @Transaction
    @Query("SELECT * FROM exams WHERE userId = :userId ORDER BY dateIso ASC, COALESCE(timeMinutes, 1440) ASC, id ASC")
    fun observeAllExamsWithSubject(userId: String): Flow<List<ExamWithSubject>>

    @Transaction
    @Query("SELECT * FROM exams WHERE userId = :userId AND status = 'UPCOMING' ORDER BY dateIso ASC, COALESCE(timeMinutes, 1440) ASC, id ASC")
    fun observeUpcomingExamsWithSubject(userId: String): Flow<List<ExamWithSubject>>

    @Transaction
    @Query("SELECT * FROM exams WHERE userId = :userId AND status = 'UPCOMING'")
    suspend fun getAllUpcomingExamsSync(userId: String): List<ExamWithSubject>

    @Transaction
    @Query("SELECT * FROM exams WHERE id = :id AND userId = :userId LIMIT 1")
    suspend fun getExamWithSubjectById(id: Long, userId: String): ExamWithSubject?

    @Query("SELECT * FROM exams WHERE id = :id AND userId = :userId LIMIT 1")
    suspend fun getExamById(id: Long, userId: String): ExamEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExam(exam: ExamEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExams(exams: List<ExamEntity>): List<Long>

    @Update
    suspend fun updateExam(exam: ExamEntity)

    @Query("DELETE FROM exams WHERE id = :id AND userId = :userId")
    suspend fun deleteExamById(id: Long, userId: String)

    @Query("UPDATE exams SET score = :score, total = :total, status = :status WHERE id = :id AND userId = :userId")
    suspend fun setExamResult(id: Long, userId: String, score: Double?, total: Double?, status: String)

    @Query("UPDATE exams SET readinessPercent = :readinessPercent WHERE id = :id AND userId = :userId")
    suspend fun updateExamReadiness(id: Long, userId: String, readinessPercent: Int)

    @Query("DELETE FROM exams WHERE userId = :userId")
    suspend fun clearAllForUser(userId: String)
}
