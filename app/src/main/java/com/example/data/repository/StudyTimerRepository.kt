package com.example.data.repository

import com.example.data.local.PomodoroPhase
import com.example.data.local.StudySessionDao
import com.example.data.local.StudySessionEntity
import com.example.data.local.TaskFocusSummary
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.time.ZoneId

class StudyTimerRepository(
    private val studySessionDao: StudySessionDao
) {
    val allSessions: Flow<List<StudySessionEntity>> = studySessionDao.observeAllSessions()

    val taskFocusSummaries: Flow<Map<Long, TaskFocusSummary>> =
        studySessionDao.observeTaskFocusSummaries().map { list ->
            list.associateBy { it.taskId }
        }

    fun observeTodaySessions(): Flow<List<StudySessionEntity>> {
        val startOfDayMillis = LocalDate.now(ZoneId.systemDefault())
            .atStartOfDay(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()
        return studySessionDao.observeSessionsSince(startOfDayMillis)
    }

    suspend fun recordCompletedSession(
        taskId: Long?,
        taskTitleSnapshot: String,
        phase: PomodoroPhase,
        durationMinutes: Int,
        completedAtMillis: Long = System.currentTimeMillis()
    ) {
        studySessionDao.insertSession(
            StudySessionEntity(
                taskId = taskId,
                taskTitleSnapshot = taskTitleSnapshot.trim(),
                phase = phase.storageKey,
                durationMinutes = durationMinutes,
                completedAtMillis = completedAtMillis
            )
        )
    }
}
