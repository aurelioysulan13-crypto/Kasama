package com.example.data.repository

import com.example.data.local.ExamDao
import com.example.data.local.ExamEntity
import com.example.data.local.ExamStatus
import com.example.data.local.ExamWithSubject
import com.example.data.repository.SyncRepository.Companion.toFirestoreMap
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow

class ExamRepository(
    private val examDao: ExamDao,
    private val syncRepository: SyncRepository? = null,
    private val userIdProvider: () -> String = { Firebase.auth.currentUser?.uid.orEmpty() },
    private val onExamsMutated: () -> Unit = {}
) {
    private val currentUserId: String get() = userIdProvider()

    val allExamsWithSubject: Flow<List<ExamWithSubject>> = flow {
        emitAll(examDao.observeAllExamsWithSubject(currentUserId))
    }

    val upcomingExamsWithSubject: Flow<List<ExamWithSubject>> = flow {
        emitAll(examDao.observeUpcomingExamsWithSubject(currentUserId))
    }

    suspend fun getExamById(id: Long): ExamEntity? = examDao.getExamById(id, currentUserId)

    suspend fun insertExam(exam: ExamEntity): Long {
        val uid = currentUserId
        val toInsert = exam.copy(
            userId = uid,
            title = exam.title.trim(),
            room = exam.room.trim()
        )
        val id = examDao.insertExam(toInsert)
        val inserted = toInsert.copy(id = id)
        syncRepository?.syncUpsert("exams", id.toString(), inserted.toFirestoreMap())
        onExamsMutated()
        return id
    }

    suspend fun updateExam(exam: ExamEntity) {
        val uid = currentUserId
        val toUpdate = exam.copy(
            userId = if (exam.userId.isNotBlank()) exam.userId else uid,
            title = exam.title.trim(),
            room = exam.room.trim()
        )
        examDao.updateExam(toUpdate)
        syncRepository?.syncUpsert("exams", toUpdate.id.toString(), toUpdate.toFirestoreMap())
        onExamsMutated()
    }

    suspend fun saveExamResult(examId: Long, score: Double, total: Double) {
        val uid = currentUserId
        examDao.setExamResult(
            id = examId,
            userId = uid,
            score = score,
            total = total,
            status = ExamStatus.DONE.storageKey
        )
        val updated = examDao.getExamById(examId, uid)
        if (updated != null) {
            syncRepository?.syncUpsert("exams", examId.toString(), updated.toFirestoreMap())
        }
        onExamsMutated()
    }

    suspend fun deleteExam(examId: Long) {
        val uid = currentUserId
        examDao.deleteExamById(examId, uid)
        syncRepository?.syncDelete("exams", examId.toString())
        onExamsMutated()
    }
}
