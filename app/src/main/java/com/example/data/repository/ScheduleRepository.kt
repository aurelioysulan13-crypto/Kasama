package com.example.data.repository

import com.example.data.local.ClassSessionDao
import com.example.data.local.ClassSessionEntity
import com.example.data.local.ClassSessionWithSubject
import com.example.data.local.SubjectDao
import com.example.data.local.SubjectEntity
import com.example.data.local.SubjectWithCount
import com.example.data.repository.SyncRepository.Companion.toFirestoreMap
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow

class ScheduleRepository(
    private val subjectDao: SubjectDao,
    private val classSessionDao: ClassSessionDao,
    private val syncRepository: SyncRepository? = null,
    private val userIdProvider: () -> String = { Firebase.auth.currentUser?.uid.orEmpty() },
    private val onScheduleMutated: () -> Unit = {}
) {
    private val currentUserId: String get() = userIdProvider()

    val allSubjects: Flow<List<SubjectEntity>> = flow {
        emitAll(subjectDao.observeAllSubjects(currentUserId))
    }

    val subjectsWithCount: Flow<List<SubjectWithCount>> = flow {
        emitAll(subjectDao.observeSubjectsWithCount(currentUserId))
    }

    val allSessions: Flow<List<ClassSessionWithSubject>> = flow {
        emitAll(classSessionDao.observeAllSessions(currentUserId))
    }

    fun sessionsForWeekday(weekday: Int): Flow<List<ClassSessionWithSubject>> = flow {
        emitAll(classSessionDao.observeSessionsForWeekday(weekday, currentUserId))
    }

    suspend fun createSubject(
        name: String,
        teacher: String,
        room: String,
        colorIndex: Int,
        notes: String = ""
    ): Long {
        val uid = currentUserId
        val subject = SubjectEntity(
            userId = uid,
            name = name.trim(),
            teacher = teacher.trim(),
            room = room.trim(),
            colorIndex = colorIndex.coerceIn(0, 7),
            notes = notes.trim()
        )
        val id = subjectDao.insertSubject(subject)
        val inserted = subject.copy(id = id)
        syncRepository?.syncUpsert("subjects", id.toString(), inserted.toFirestoreMap())
        onScheduleMutated()
        return id
    }

    suspend fun updateSubject(subject: SubjectEntity) {
        val uid = currentUserId
        val updated = subject.copy(
            userId = if (subject.userId.isNotBlank()) subject.userId else uid,
            name = subject.name.trim(),
            teacher = subject.teacher.trim(),
            room = subject.room.trim(),
            colorIndex = subject.colorIndex.coerceIn(0, 7),
            notes = subject.notes.trim()
        )
        subjectDao.updateSubject(updated)
        syncRepository?.syncUpsert("subjects", updated.id.toString(), updated.toFirestoreMap())
        onScheduleMutated()
    }

    suspend fun deleteSubject(subjectId: Long) {
        val uid = currentUserId
        subjectDao.deleteSubjectById(subjectId, uid)
        syncRepository?.syncDelete("subjects", subjectId.toString())
        onScheduleMutated()
    }

    suspend fun saveClassSession(
        editingSessionId: Long?,
        existingWeekday: Int?,
        subjectId: Long,
        selectedWeekdays: List<Int>,
        startMinutes: Int,
        endMinutes: Int,
        room: String,
        yearLevel: String,
        section: String,
        teacher: String
    ) {
        val uid = currentUserId
        val uniqueDays = selectedWeekdays.distinct().sorted()
        if (uniqueDays.isEmpty()) return

        if (editingSessionId == null) {
            val entities = uniqueDays.map { day ->
                ClassSessionEntity(
                    userId = uid,
                    subjectId = subjectId,
                    weekday = day,
                    startMinutes = startMinutes,
                    endMinutes = endMinutes,
                    room = room.trim(),
                    yearLevel = yearLevel.trim(),
                    section = section.trim(),
                    teacher = teacher.trim()
                )
            }
            val ids = classSessionDao.insertSessions(entities)
            ids.zip(entities).forEach { (id, session) ->
                val inserted = session.copy(id = id)
                syncRepository?.syncUpsert("class_sessions", id.toString(), inserted.toFirestoreMap())
            }
        } else {
            val primaryDay = if (existingWeekday != null && existingWeekday in uniqueDays) {
                existingWeekday
            } else {
                uniqueDays.first()
            }
            val updated = ClassSessionEntity(
                id = editingSessionId,
                userId = uid,
                subjectId = subjectId,
                weekday = primaryDay,
                startMinutes = startMinutes,
                endMinutes = endMinutes,
                room = room.trim(),
                yearLevel = yearLevel.trim(),
                section = section.trim(),
                teacher = teacher.trim()
            )
            classSessionDao.updateSession(updated)
            syncRepository?.syncUpsert("class_sessions", editingSessionId.toString(), updated.toFirestoreMap())

            val extraDays = uniqueDays.filter { it != primaryDay }
            if (extraDays.isNotEmpty()) {
                val extraEntities = extraDays.map { day ->
                    ClassSessionEntity(
                        userId = uid,
                        subjectId = subjectId,
                        weekday = day,
                        startMinutes = startMinutes,
                        endMinutes = endMinutes,
                        room = room.trim(),
                        yearLevel = yearLevel.trim(),
                        section = section.trim(),
                        teacher = teacher.trim()
                    )
                }
                val extraIds = classSessionDao.insertSessions(extraEntities)
                extraIds.zip(extraEntities).forEach { (id, session) ->
                    val inserted = session.copy(id = id)
                    syncRepository?.syncUpsert("class_sessions", id.toString(), inserted.toFirestoreMap())
                }
            }
        }
        onScheduleMutated()
    }

    suspend fun duplicateSessionToWeekday(session: ClassSessionEntity, targetWeekday: Int): Long {
        val uid = currentUserId
        val duplicated = session.copy(
            id = 0,
            userId = uid,
            weekday = targetWeekday
        )
        val id = classSessionDao.insertSession(duplicated)
        val inserted = duplicated.copy(id = id)
        syncRepository?.syncUpsert("class_sessions", id.toString(), inserted.toFirestoreMap())
        onScheduleMutated()
        return id
    }

    suspend fun deleteSession(sessionId: Long) {
        val uid = currentUserId
        classSessionDao.deleteSessionById(sessionId, uid)
        syncRepository?.syncDelete("class_sessions", sessionId.toString())
        onScheduleMutated()
    }

    suspend fun restoreSession(session: ClassSessionEntity): Long {
        val uid = currentUserId
        val restored = session.copy(userId = if (session.userId.isNotBlank()) session.userId else uid)
        val id = classSessionDao.insertSession(restored)
        val targetId = if (restored.id != 0L) restored.id else id
        val inserted = restored.copy(id = targetId)
        syncRepository?.syncUpsert("class_sessions", targetId.toString(), inserted.toFirestoreMap())
        onScheduleMutated()
        return id
    }
}
