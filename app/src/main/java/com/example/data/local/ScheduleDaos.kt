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
    @Query("SELECT * FROM subjects WHERE userId = :userId ORDER BY name COLLATE NOCASE ASC")
    fun observeAllSubjects(userId: String): Flow<List<SubjectEntity>>

    @Query(
        """
        SELECT s.*, COUNT(c.id) AS classCount
        FROM subjects s
        LEFT JOIN class_sessions c ON s.id = c.subjectId AND c.userId = :userId
        WHERE s.userId = :userId
        GROUP BY s.id
        ORDER BY s.name COLLATE NOCASE ASC
        """
    )
    fun observeSubjectsWithCount(userId: String): Flow<List<SubjectWithCount>>

    @Query("SELECT * FROM subjects WHERE id = :id AND userId = :userId LIMIT 1")
    suspend fun getSubjectById(id: Long, userId: String): SubjectEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSubject(subject: SubjectEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSubjects(subjects: List<SubjectEntity>): List<Long>

    @Update
    suspend fun updateSubject(subject: SubjectEntity)

    @Query("DELETE FROM subjects WHERE id = :id AND userId = :userId")
    suspend fun deleteSubjectById(id: Long, userId: String)

    @Query("DELETE FROM subjects WHERE userId = :userId")
    suspend fun clearAllForUser(userId: String)
}

@Dao
interface ClassSessionDao {
    @Transaction
    @Query(
        """
        SELECT * FROM class_sessions
        WHERE weekday = :weekday AND userId = :userId
        ORDER BY startMinutes ASC, endMinutes ASC
        """
    )
    fun observeSessionsForWeekday(weekday: Int, userId: String): Flow<List<ClassSessionWithSubject>>

    @Transaction
    @Query("SELECT * FROM class_sessions WHERE userId = :userId ORDER BY weekday ASC, startMinutes ASC, endMinutes ASC")
    fun observeAllSessions(userId: String): Flow<List<ClassSessionWithSubject>>

    @Transaction
    @Query("SELECT * FROM class_sessions WHERE userId = :userId ORDER BY weekday ASC, startMinutes ASC, endMinutes ASC")
    suspend fun getAllSessionsSync(userId: String): List<ClassSessionWithSubject>

    @Transaction
    @Query("SELECT * FROM class_sessions WHERE id = :id AND userId = :userId LIMIT 1")
    suspend fun getSessionWithSubjectById(id: Long, userId: String): ClassSessionWithSubject?

    @Query("SELECT * FROM class_sessions WHERE id = :id AND userId = :userId LIMIT 1")
    suspend fun getSessionById(id: Long, userId: String): ClassSessionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: ClassSessionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSessions(sessions: List<ClassSessionEntity>): List<Long>

    @Update
    suspend fun updateSession(session: ClassSessionEntity)

    @Query("DELETE FROM class_sessions WHERE id = :id AND userId = :userId")
    suspend fun deleteSessionById(id: Long, userId: String)

    @Query("DELETE FROM class_sessions WHERE userId = :userId")
    suspend fun clearAllForUser(userId: String)
}
