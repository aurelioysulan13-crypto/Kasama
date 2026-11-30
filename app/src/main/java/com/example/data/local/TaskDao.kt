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
        ORDER BY isCompleted ASC,
                 CASE WHEN deadline IS NULL THEN 1 ELSE 0 END ASC,
                 deadline ASC,
                 priority DESC,
                 id DESC
        """
    )
    fun observeAllTasks(): Flow<List<Task>>

    @Transaction
    @Query(
        """
        SELECT * FROM tasks
        ORDER BY isCompleted ASC,
                 CASE WHEN deadline IS NULL THEN 1 ELSE 0 END ASC,
                 deadline ASC,
                 priority DESC,
                 id DESC
        """
    )
    fun observeAllTasksWithSubject(): Flow<List<TaskWithSubject>>

    @Transaction
    @Query(
        """
        SELECT * FROM tasks
        WHERE isCompleted = 0
        ORDER BY CASE WHEN deadline IS NULL THEN 1 ELSE 0 END ASC,
                 deadline ASC,
                 priority DESC,
                 id DESC
        """
    )
    fun observeActiveTasksWithSubject(): Flow<List<TaskWithSubject>>

    @Query(
        """
        SELECT * FROM tasks
        WHERE isCompleted = 0
        ORDER BY CASE WHEN deadline IS NULL THEN 1 ELSE 0 END ASC,
                 deadline ASC,
                 priority DESC,
                 id DESC
        LIMIT :limit
        """
    )
    fun observeDueSoonTasks(limit: Int = 3): Flow<List<Task>>

    @Query("SELECT * FROM tasks WHERE id = :id LIMIT 1")
    suspend fun getTaskById(id: Long): Task?

    @Transaction
    @Query("SELECT * FROM tasks WHERE id = :id LIMIT 1")
    suspend fun getTaskWithSubjectById(id: Long): TaskWithSubject?

    @Query("SELECT * FROM tasks WHERE isCompleted = 0 AND dueDateIso IS NOT NULL AND reminderTiming != 'NONE'")
    suspend fun getTasksWithRemindersSync(): List<Task>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTask(task: Task): Long

    @Update
    suspend fun updateTask(task: Task)

    @Query("UPDATE tasks SET isCompleted = :isCompleted, status = :status, completedAt = :completedAt WHERE id = :id")
    suspend fun setTaskStatus(
        id: Long,
        status: String,
        isCompleted: Boolean,
        completedAt: Long?
    )

    @Query("UPDATE tasks SET isCompleted = :isCompleted WHERE id = :id")
    suspend fun setTaskCompleted(id: Long, isCompleted: Boolean)

    @Query("DELETE FROM tasks WHERE id = :id")
    suspend fun deleteTaskById(id: Long)

    @Query("DELETE FROM tasks WHERE isCompleted = 1")
    suspend fun deleteCompletedTasks()
}
