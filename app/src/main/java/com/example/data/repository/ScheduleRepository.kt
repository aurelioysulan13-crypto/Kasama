package com.example.data.repository

import com.example.data.local.ClassSessionDao
import com.example.data.local.ClassSessionEntity
import com.example.data.local.ClassSessionWithSubject
import com.example.data.local.SubjectDao
import com.example.data.local.SubjectEntity
import com.example.data.local.SubjectWithCount
import kotlinx.coroutines.flow.Flow

class ScheduleRepository(
    private val subjectDao: SubjectDao,
    private val classSessionDao: ClassSessionDao,
    private val onScheduleMutated: () -> Unit = {}
) {
    val allSubjects: Flow<List<SubjectEntity>> = subjectDao.observeAllSubjects()

    val subjectsWithCount: Flow<List<SubjectWithCount>> = subjectDao.observeSubjectsWithCount()

    val allSessions: Flow<List<ClassSessionWithSubject>> = classSessionDao.observeAllSessions()

    fun sessionsForWeekday(weekday: Int): Flow<List<ClassSessionWithSubject>> {
        return classSessionDao.observeSessionsForWeekday(weekday)
    }

    suspend fun createSubject(
        name: String,
        teacher: String,
        room: String,
        colorIndex: Int,
        notes: String = ""
    ): Long {
        val id = subjectDao.insertSubject(
            SubjectEntity(
                name = name.trim(),
                teacher = teacher.trim(),
                room = room.trim(),
                colorIndex = colorIndex.coerceIn(0, 7),
                notes = notes.trim()
            )
        )
        onScheduleMutated()
        return id
    }

    suspend fun updateSubject(subject: SubjectEntity) {
        subjectDao.updateSubject(
            subject.copy(
                name = subject.name.trim(),
                teacher = subject.teacher.trim(),
                room = subject.room.trim(),
                colorIndex = subject.colorIndex.coerceIn(0, 7),
                notes = subject.notes.trim()
            )
        )
        onScheduleMutated()
    }

    suspend fun deleteSubject(subjectId: Long) {
        subjectDao.deleteSubjectById(subjectId)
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
        val uniqueDays = selectedWeekdays.distinct().sorted()
        if (uniqueDays.isEmpty()) return

        if (editingSessionId == null) {
            val entities = uniqueDays.map { day ->
                ClassSessionEntity(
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
            classSessionDao.insertSessions(entities)
        } else {
            val primaryDay = if (existingWeekday != null && existingWeekday in uniqueDays) {
                existingWeekday
            } else {
                uniqueDays.first()
            }
            classSessionDao.updateSession(
                ClassSessionEntity(
                    id = editingSessionId,
                    subjectId = subjectId,
                    weekday = primaryDay,
                    startMinutes = startMinutes,
                    endMinutes = endMinutes,
                    room = room.trim(),
                    yearLevel = yearLevel.trim(),
                    section = section.trim(),
                    teacher = teacher.trim()
                )
            )
            val extraDays = uniqueDays.filter { it != primaryDay }
            if (extraDays.isNotEmpty()) {
                classSessionDao.insertSessions(
                    extraDays.map { day ->
                        ClassSessionEntity(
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
                )
            }
        }
        onScheduleMutated()
    }

    suspend fun duplicateSessionToWeekday(session: ClassSessionEntity, targetWeekday: Int): Long {
        val id = classSessionDao.insertSession(
            session.copy(
                id = 0,
                weekday = targetWeekday
            )
        )
        onScheduleMutated()
        return id
    }

    suspend fun deleteSession(sessionId: Long) {
        classSessionDao.deleteSessionById(sessionId)
        onScheduleMutated()
    }

    suspend fun restoreSession(session: ClassSessionEntity): Long {
        val id = classSessionDao.insertSession(session)
        onScheduleMutated()
        return id
    }
}
