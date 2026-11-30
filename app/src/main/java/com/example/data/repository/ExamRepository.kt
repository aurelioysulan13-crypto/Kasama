package com.example.data.repository

import com.example.data.local.ExamDao
import com.example.data.local.ExamEntity
import com.example.data.local.ExamStatus
import com.example.data.local.ExamWithSubject
import kotlinx.coroutines.flow.Flow

class ExamRepository(
    private val examDao: ExamDao,
    private val onExamsMutated: () -> Unit = {}
) {
    val allExamsWithSubject: Flow<List<ExamWithSubject>> = examDao.observeAllExamsWithSubject()

    val upcomingExamsWithSubject: Flow<List<ExamWithSubject>> = examDao.observeUpcomingExamsWithSubject()

    suspend fun getExamById(id: Long): ExamEntity? = examDao.getExamById(id)

    suspend fun insertExam(exam: ExamEntity): Long {
        val id = examDao.insertExam(
            exam.copy(
                title = exam.title.trim(),
                room = exam.room.trim()
            )
        )
        onExamsMutated()
        return id
    }

    suspend fun updateExam(exam: ExamEntity) {
        examDao.updateExam(
            exam.copy(
                title = exam.title.trim(),
                room = exam.room.trim()
            )
        )
        onExamsMutated()
    }

    suspend fun saveExamResult(examId: Long, score: Double, total: Double) {
        examDao.setExamResult(
            id = examId,
            score = score,
            total = total,
            status = ExamStatus.DONE.storageKey
        )
        onExamsMutated()
    }

    suspend fun deleteExam(examId: Long) {
        examDao.deleteExamById(examId)
        onExamsMutated()
    }
}
