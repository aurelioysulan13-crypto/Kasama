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
    @Query("SELECT * FROM exams ORDER BY dateIso ASC, COALESCE(timeMinutes, 1440) ASC, id ASC")
    fun observeAllExamsWithSubject(): Flow<List<ExamWithSubject>>

    @Transaction
    @Query("SELECT * FROM exams WHERE status = 'UPCOMING' ORDER BY dateIso ASC, COALESCE(timeMinutes, 1440) ASC, id ASC")
    fun observeUpcomingExamsWithSubject(): Flow<List<ExamWithSubject>>

    @Transaction
    @Query("SELECT * FROM exams WHERE status = 'UPCOMING'")
    suspend fun getAllUpcomingExamsSync(): List<ExamWithSubject>

    @Transaction
    @Query("SELECT * FROM exams WHERE id = :id LIMIT 1")
    suspend fun getExamWithSubjectById(id: Long): ExamWithSubject?

    @Query("SELECT * FROM exams WHERE id = :id LIMIT 1")
    suspend fun getExamById(id: Long): ExamEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExam(exam: ExamEntity): Long

    @Update
    suspend fun updateExam(exam: ExamEntity)

    @Query("DELETE FROM exams WHERE id = :id")
    suspend fun deleteExamById(id: Long)

    @Query("UPDATE exams SET score = :score, total = :total, status = :status WHERE id = :id")
    suspend fun setExamResult(id: Long, score: Double?, total: Double?, status: String)

    @Query("UPDATE exams SET readinessPercent = :readinessPercent WHERE id = :id")
    suspend fun updateExamReadiness(id: Long, readinessPercent: Int)
}
