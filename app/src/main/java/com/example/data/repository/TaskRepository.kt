package com.example.data.repository

import com.example.data.local.Task
import com.example.data.local.TaskChecklistCodec
import com.example.data.local.TaskDao
import com.example.data.local.TaskStatus
import com.example.data.local.TaskWithSubject
import com.example.data.repository.SyncRepository.Companion.toFirestoreMap
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow

class TaskRepository(
    private val taskDao: TaskDao,
    private val syncRepository: SyncRepository? = null,
    private val userIdProvider: () -> String = { Firebase.auth.currentUser?.uid.orEmpty() },
    private val onTasksMutated: () -> Unit = {}
) {
    private val currentUserId: String get() = userIdProvider()

    val allTasks: Flow<List<Task>> = flow {
        emitAll(taskDao.observeAllTasks(currentUserId))
    }

    val allTasksWithSubject: Flow<List<TaskWithSubject>> = flow {
        emitAll(taskDao.observeAllTasksWithSubject(currentUserId))
    }

    val activeTasksWithSubject: Flow<List<TaskWithSubject>> = flow {
        emitAll(taskDao.observeActiveTasksWithSubject(currentUserId))
    }

    fun dueSoonTasks(limit: Int = 3): Flow<List<Task>> = flow {
        emitAll(taskDao.observeDueSoonTasks(currentUserId, limit))
    }

    suspend fun getTaskById(id: Long): Task? = taskDao.getTaskById(id, currentUserId)

    suspend fun insertTask(task: Task): Long {
        val uid = currentUserId
        val isDone = task.status == TaskStatus.DONE.storageKey || task.isCompleted
        val normalizedStatus = if (isDone) TaskStatus.DONE.storageKey else task.status
        val toInsert = task.copy(
            userId = uid,
            title = task.title.trim(),
            description = task.description.trim(),
            status = normalizedStatus,
            isCompleted = isDone,
            completedAt = if (isDone) (task.completedAt ?: System.currentTimeMillis()) else null,
            deadline = task.deadline ?: Task.computeDeadlineMillis(task.dueDateIso, task.dueTimeMinutes)
        )
        val id = taskDao.insertTask(toInsert)
        val inserted = toInsert.copy(id = id)
        syncRepository?.syncUpsert("tasks", id.toString(), inserted.toFirestoreMap())
        onTasksMutated()
        return id
    }

    suspend fun updateTask(task: Task) {
        val uid = currentUserId
        val isDone = task.status == TaskStatus.DONE.storageKey || task.isCompleted
        val normalizedStatus = if (isDone) TaskStatus.DONE.storageKey else task.status
        val toUpdate = task.copy(
            userId = if (task.userId.isNotBlank()) task.userId else uid,
            title = task.title.trim(),
            description = task.description.trim(),
            status = normalizedStatus,
            isCompleted = isDone,
            completedAt = if (isDone) (task.completedAt ?: System.currentTimeMillis()) else null,
            deadline = Task.computeDeadlineMillis(task.dueDateIso, task.dueTimeMinutes) ?: task.deadline
        )
        taskDao.updateTask(toUpdate)
        syncRepository?.syncUpsert("tasks", toUpdate.id.toString(), toUpdate.toFirestoreMap())
        onTasksMutated()
    }

    suspend fun setStatus(taskId: Long, status: TaskStatus) {
        val uid = currentUserId
        val isDone = status == TaskStatus.DONE
        val completedAt = if (isDone) System.currentTimeMillis() else null
        taskDao.setTaskStatus(
            id = taskId,
            userId = uid,
            status = status.storageKey,
            isCompleted = isDone,
            completedAt = completedAt
        )
        val updated = taskDao.getTaskById(taskId, uid)
        if (updated != null) {
            syncRepository?.syncUpsert("tasks", taskId.toString(), updated.toFirestoreMap())
        }
        onTasksMutated()
    }

    suspend fun setCompleted(taskId: Long, isCompleted: Boolean) {
        setStatus(
            taskId = taskId,
            status = if (isCompleted) TaskStatus.DONE else TaskStatus.TO_DO
        )
    }

    suspend fun toggleChecklistItem(taskId: Long, itemId: String) {
        val uid = currentUserId
        val task = taskDao.getTaskById(taskId, uid) ?: return
        val updated = task.checklist.map { item ->
            if (item.id == itemId) item.copy(done = !item.done) else item
        }
        val updatedTask = task.copy(checklistJson = TaskChecklistCodec.encode(updated))
        taskDao.updateTask(updatedTask)
        syncRepository?.syncUpsert("tasks", taskId.toString(), updatedTask.toFirestoreMap())
    }

    suspend fun deleteTask(taskId: Long) {
        val uid = currentUserId
        taskDao.deleteTaskById(taskId, uid)
        syncRepository?.syncDelete("tasks", taskId.toString())
        onTasksMutated()
    }

    suspend fun deleteCompletedTasks() {
        val uid = currentUserId
        val completed = taskDao.getCompletedTasksSync(uid)
        taskDao.deleteCompletedTasks(uid)
        completed.forEach { task ->
            syncRepository?.syncDelete("tasks", task.id.toString())
        }
        onTasksMutated()
    }
}
