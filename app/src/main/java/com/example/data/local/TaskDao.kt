package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDao {
    @Query(
        """
        SELECT * FROM tasks
        WHERE userId = :userId
        ORDER BY isCompleted ASC,
                 CASE WHEN deadline IS NULL THEN 1 ELSE 0 END ASC,
                 deadline ASC,
                 priority DESC,
                 id DESC
        """
    )
    fun observeAllTasks(userId: String): Flow<List<Task>>

    @Transaction
    @Query(
        """
        SELECT * FROM tasks
        WHERE userId = :userId
        ORDER BY isCompleted ASC,
                 CASE WHEN deadline IS NULL THEN 1 ELSE 0 END ASC,
                 deadline ASC,
                 priority DESC,
                 id DESC
        """
    )
    fun observeAllTasksWithSubject(userId: String): Flow<List<TaskWithSubject>>

    @Transaction
    @Query(
        """
        SELECT * FROM tasks
        WHERE userId = :userId AND isCompleted = 0
        ORDER BY CASE WHEN deadline IS NULL THEN 1 ELSE 0 END ASC,
                 deadline ASC,
                 priority DESC,
                 id DESC
        """
    )
    fun observeActiveTasksWithSubject(userId: String): Flow<List<TaskWithSubject>>

    @Query(
        """
        SELECT * FROM tasks
        WHERE userId = :userId AND isCompleted = 0
        ORDER BY CASE WHEN deadline IS NULL THEN 1 ELSE 0 END ASC,
                 deadline ASC,
                 priority DESC,
                 id DESC
        LIMIT :limit
        """
    )
    fun observeDueSoonTasks(userId: String, limit: Int = 3): Flow<List<Task>>

    @Query("SELECT * FROM tasks WHERE id = :id AND userId = :userId LIMIT 1")
    suspend fun getTaskById(id: Long, userId: String): Task?

    @Transaction
    @Query("SELECT * FROM tasks WHERE id = :id AND userId = :userId LIMIT 1")
    suspend fun getTaskWithSubjectById(id: Long, userId: String): TaskWithSubject?

    @Query("SELECT * FROM tasks WHERE userId = :userId AND isCompleted = 0 AND dueDateIso IS NOT NULL AND reminderTiming != 'NONE'")
    suspend fun getTasksWithRemindersSync(userId: String): List<Task>

    @Query("SELECT * FROM tasks WHERE userId = :userId AND isCompleted = 1")
    suspend fun getCompletedTasksSync(userId: String): List<Task>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTask(task: Task): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTasks(tasks: List<Task>): List<Long>

    @Update
    suspend fun updateTask(task: Task)

    @Query("UPDATE tasks SET isCompleted = :isCompleted, status = :status, completedAt = :completedAt WHERE id = :id AND userId = :userId")
    suspend fun setTaskStatus(
        id: Long,
        userId: String,
        status: String,
        isCompleted: Boolean,
        completedAt: Long?
    )

    @Query("UPDATE tasks SET isCompleted = :isCompleted WHERE id = :id AND userId = :userId")
    suspend fun setTaskCompleted(id: Long, userId: String, isCompleted: Boolean)

    @Query("DELETE FROM tasks WHERE id = :id AND userId = :userId")
    suspend fun deleteTaskById(id: Long, userId: String)

    @Query("DELETE FROM tasks WHERE userId = :userId AND isCompleted = 1")
    suspend fun deleteCompletedTasks(userId: String)

    @Query("DELETE FROM tasks WHERE userId = :userId")
    suspend fun clearAllForUser(userId: String)
}
