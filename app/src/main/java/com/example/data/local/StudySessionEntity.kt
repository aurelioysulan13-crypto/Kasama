package com.example.data.local

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

enum class PomodoroPhase(val storageKey: String, val label: String) {
    FOCUS("FOCUS", "Focus"),
    SHORT_BREAK("SHORT_BREAK", "Short break"),
    LONG_BREAK("LONG_BREAK", "Long break");

    companion object {
        fun fromKey(key: String): PomodoroPhase =
            entries.firstOrNull { it.storageKey == key } ?: FOCUS
    }
}

@Entity(
    tableName = "study_sessions",
    foreignKeys = [
        ForeignKey(
            entity = Task::class,
            parentColumns = ["id"],
            childColumns = ["taskId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["userId"]),
        Index(value = ["taskId"]),
        Index(value = ["completedAtMillis"])
    ]
)
data class StudySessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: String = "",
    val taskId: Long? = null,
    val taskTitleSnapshot: String = "",
    val phase: String = PomodoroPhase.FOCUS.storageKey,
    val durationMinutes: Int,
    val completedAtMillis: Long
)

data class TaskFocusSummary(
    val taskId: Long,
    val completedCount: Int,
    val totalFocusMinutes: Int
)

@Dao
interface StudySessionDao {
    @Query("SELECT * FROM study_sessions WHERE userId = :userId ORDER BY completedAtMillis DESC")
    fun observeAllSessions(userId: String): Flow<List<StudySessionEntity>>

    @Query("SELECT * FROM study_sessions WHERE userId = :userId AND completedAtMillis >= :sinceMillis ORDER BY completedAtMillis DESC")
    fun observeSessionsSince(userId: String, sinceMillis: Long): Flow<List<StudySessionEntity>>

    @Query(
        """
        SELECT taskId AS taskId,
               COUNT(*) AS completedCount,
               COALESCE(SUM(durationMinutes), 0) AS totalFocusMinutes
        FROM study_sessions
        WHERE userId = :userId AND taskId IS NOT NULL AND phase = 'FOCUS'
        GROUP BY taskId
        """
    )
    fun observeTaskFocusSummaries(userId: String): Flow<List<TaskFocusSummary>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: StudySessionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSessions(sessions: List<StudySessionEntity>): List<Long>

    @Query("DELETE FROM study_sessions WHERE userId = :userId")
    suspend fun clearAllForUser(userId: String)
}
