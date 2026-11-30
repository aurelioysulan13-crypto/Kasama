package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface SubjectDao {
    @Query("SELECT * FROM subjects ORDER BY name COLLATE NOCASE ASC")
    fun observeAllSubjects(): Flow<List<SubjectEntity>>

    @Query(
        """
        SELECT s.*, COUNT(c.id) AS classCount
        FROM subjects s
        LEFT JOIN class_sessions c ON s.id = c.subjectId
        GROUP BY s.id
        ORDER BY s.name COLLATE NOCASE ASC
        """
    )
    fun observeSubjectsWithCount(): Flow<List<SubjectWithCount>>

    @Query("SELECT * FROM subjects WHERE id = :id LIMIT 1")
    suspend fun getSubjectById(id: Long): SubjectEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSubject(subject: SubjectEntity): Long

    @Update
    suspend fun updateSubject(subject: SubjectEntity)

    @Query("DELETE FROM subjects WHERE id = :id")
    suspend fun deleteSubjectById(id: Long)
}

@Dao
interface ClassSessionDao {
    @Transaction
    @Query(
        """
        SELECT * FROM class_sessions
        WHERE weekday = :weekday
        ORDER BY startMinutes ASC, endMinutes ASC
        """
    )
    fun observeSessionsForWeekday(weekday: Int): Flow<List<ClassSessionWithSubject>>

    @Transaction
    @Query("SELECT * FROM class_sessions ORDER BY weekday ASC, startMinutes ASC, endMinutes ASC")
    fun observeAllSessions(): Flow<List<ClassSessionWithSubject>>

    @Transaction
    @Query("SELECT * FROM class_sessions ORDER BY weekday ASC, startMinutes ASC, endMinutes ASC")
    suspend fun getAllSessionsSync(): List<ClassSessionWithSubject>

    @Transaction
    @Query("SELECT * FROM class_sessions WHERE id = :id LIMIT 1")
    suspend fun getSessionWithSubjectById(id: Long): ClassSessionWithSubject?

    @Query("SELECT * FROM class_sessions WHERE id = :id LIMIT 1")
    suspend fun getSessionById(id: Long): ClassSessionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: ClassSessionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSessions(sessions: List<ClassSessionEntity>): List<Long>

    @Update
    suspend fun updateSession(session: ClassSessionEntity)

    @Query("DELETE FROM class_sessions WHERE id = :id")
    suspend fun deleteSessionById(id: Long)
}
