package com.example.data.repository

import com.example.data.local.Task
import com.example.data.local.TaskChecklistCodec
import com.example.data.local.TaskDao
import com.example.data.local.TaskStatus
import com.example.data.local.TaskWithSubject
import kotlinx.coroutines.flow.Flow

class TaskRepository(
    private val taskDao: TaskDao,
    private val onTasksMutated: () -> Unit = {}
) {
    val allTasks: Flow<List<Task>> = taskDao.observeAllTasks()

    val allTasksWithSubject: Flow<List<TaskWithSubject>> = taskDao.observeAllTasksWithSubject()

    val activeTasksWithSubject: Flow<List<TaskWithSubject>> = taskDao.observeActiveTasksWithSubject()

    fun dueSoonTasks(limit: Int = 3): Flow<List<Task>> = taskDao.observeDueSoonTasks(limit)

    suspend fun getTaskById(id: Long): Task? = taskDao.getTaskById(id)

    suspend fun insertTask(task: Task): Long {
        val isDone = task.status == TaskStatus.DONE.storageKey || task.isCompleted
        val normalizedStatus = if (isDone) TaskStatus.DONE.storageKey else task.status
        val id = taskDao.insertTask(
            task.copy(
                title = task.title.trim(),
                description = task.description.trim(),
                status = normalizedStatus,
                isCompleted = isDone,
                completedAt = if (isDone) (task.completedAt ?: System.currentTimeMillis()) else null,
                deadline = task.deadline ?: Task.computeDeadlineMillis(task.dueDateIso, task.dueTimeMinutes)
            )
        )
        onTasksMutated()
        return id
    }

    suspend fun updateTask(task: Task) {
        val isDone = task.status == TaskStatus.DONE.storageKey || task.isCompleted
        val normalizedStatus = if (isDone) TaskStatus.DONE.storageKey else task.status
        taskDao.updateTask(
            task.copy(
                title = task.title.trim(),
                description = task.description.trim(),
                status = normalizedStatus,
                isCompleted = isDone,
                completedAt = if (isDone) (task.completedAt ?: System.currentTimeMillis()) else null,
                deadline = Task.computeDeadlineMillis(task.dueDateIso, task.dueTimeMinutes) ?: task.deadline
            )
        )
        onTasksMutated()
    }

    suspend fun setStatus(taskId: Long, status: TaskStatus) {
        val isDone = status == TaskStatus.DONE
        taskDao.setTaskStatus(
            id = taskId,
            status = status.storageKey,
            isCompleted = isDone,
            completedAt = if (isDone) System.currentTimeMillis() else null
        )
        onTasksMutated()
    }

    suspend fun setCompleted(taskId: Long, isCompleted: Boolean) {
        setStatus(
            taskId = taskId,
            status = if (isCompleted) TaskStatus.DONE else TaskStatus.TO_DO
        )
    }

    suspend fun toggleChecklistItem(taskId: Long, itemId: String) {
        val task = taskDao.getTaskById(taskId) ?: return
        val updated = task.checklist.map { item ->
            if (item.id == itemId) item.copy(done = !item.done) else item
        }
        taskDao.updateTask(task.copy(checklistJson = TaskChecklistCodec.encode(updated)))
    }

    suspend fun deleteTask(taskId: Long) {
        taskDao.deleteTaskById(taskId)
        onTasksMutated()
    }

    suspend fun deleteCompletedTasks() {
        taskDao.deleteCompletedTasks()
        onTasksMutated()
    }
}
