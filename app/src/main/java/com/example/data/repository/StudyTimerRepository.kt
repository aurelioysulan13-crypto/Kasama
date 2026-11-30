package com.example.data.repository

import com.example.data.local.PomodoroPhase
import com.example.data.local.StudySessionDao
import com.example.data.local.StudySessionEntity
import com.example.data.local.TaskFocusSummary
import com.example.data.repository.SyncRepository.Companion.toFirestoreMap
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.time.ZoneId

class StudyTimerRepository(
    private val studySessionDao: StudySessionDao,
    private val syncRepository: SyncRepository? = null,
    private val userIdProvider: () -> String = { Firebase.auth.currentUser?.uid.orEmpty() }
) {
    private val currentUserId: String get() = userIdProvider()

    val allSessions: Flow<List<StudySessionEntity>> = flow {
        emitAll(studySessionDao.observeAllSessions(currentUserId))
    }

    val taskFocusSummaries: Flow<Map<Long, TaskFocusSummary>> = flow {
        emitAll(
            studySessionDao.observeTaskFocusSummaries(currentUserId).map { list ->
                list.associateBy { it.taskId }
            }
        )
    }

    fun observeTodaySessions(): Flow<List<StudySessionEntity>> {
        val uid = currentUserId
        val startOfDayMillis = LocalDate.now(ZoneId.systemDefault())
            .atStartOfDay(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()
        return studySessionDao.observeSessionsSince(uid, startOfDayMillis)
    }

    suspend fun recordCompletedSession(
        taskId: Long?,
        taskTitleSnapshot: String,
        phase: PomodoroPhase,
        durationMinutes: Int,
        completedAtMillis: Long = System.currentTimeMillis()
    ) {
        val uid = currentUserId
        val entity = StudySessionEntity(
            userId = uid,
            taskId = taskId,
            taskTitleSnapshot = taskTitleSnapshot.trim(),
            phase = phase.storageKey,
            durationMinutes = durationMinutes,
            completedAtMillis = completedAtMillis
        )
        val id = studySessionDao.insertSession(entity)
        val inserted = entity.copy(id = id)
        syncRepository?.syncUpsert("study_sessions", id.toString(), inserted.toFirestoreMap())
    }
}
