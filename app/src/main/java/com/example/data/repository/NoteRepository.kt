package com.example.data.repository

import com.example.data.local.NoteDao
import com.example.data.local.NoteEntity
import com.example.data.local.NoteTagsCodec
import com.example.data.local.NoteWithSubject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class NoteRepository(
    private val noteDao: NoteDao
) {
    val allNotesWithSubject: Flow<List<NoteWithSubject>> = noteDao.observeAllNotesWithSubject()

    val examNoteCounts: Flow<Map<Long, Int>> = noteDao.observeExamNoteCounts()
        .map { rows -> rows.associate { it.examId to it.noteCount } }

    fun searchNotes(query: String): Flow<List<NoteWithSubject>> {
        val trimmed = query.trim()
        return if (trimmed.isEmpty()) {
            allNotesWithSubject
        } else {
            noteDao.searchNotesWithSubject(trimmed)
        }
    }

    suspend fun getNoteById(id: Long): NoteEntity? = noteDao.getNoteById(id)

    suspend fun getNoteWithSubjectById(id: Long): NoteWithSubject? =
        noteDao.getNoteWithSubjectById(id)

    suspend fun insertNote(note: NoteEntity): Long = noteDao.insertNote(note)

    suspend fun saveOrCreateNote(
        noteId: Long?,
        title: String,
        subjectId: Long?,
        content: String,
        pinned: Boolean,
        tags: List<String>,
        existingCreatedAt: Long? = null
    ): Long {
        val now = System.currentTimeMillis()
        val encodedTags = NoteTagsCodec.encode(tags)
        return if (noteId == null || noteId <= 0L) {
            noteDao.insertNote(
                NoteEntity(
                    title = title.trim(),
                    subjectId = subjectId,
                    content = content,
                    pinned = pinned,
                    createdAt = existingCreatedAt ?: now,
                    updatedAt = now,
                    tagsJson = encodedTags
                )
            )
        } else {
            val existing = noteDao.getNoteById(noteId)
            val createdAt = existing?.createdAt ?: existingCreatedAt ?: now
            noteDao.updateNote(
                NoteEntity(
                    id = noteId,
                    title = title.trim(),
                    subjectId = subjectId,
                    content = content,
                    pinned = pinned,
                    createdAt = createdAt,
                    updatedAt = now,
                    tagsJson = encodedTags
                )
            )
            noteId
        }
    }

    suspend fun setPinned(noteId: Long, pinned: Boolean) {
        noteDao.setPinned(id = noteId, pinned = pinned, updatedAt = System.currentTimeMillis())
    }

    suspend fun moveToSubject(noteId: Long, subjectId: Long?) {
        noteDao.setSubject(id = noteId, subjectId = subjectId, updatedAt = System.currentTimeMillis())
    }

    suspend fun deleteNote(noteId: Long) {
        noteDao.deleteNoteById(noteId)
    }

    fun observeLinkedNotesForExam(examId: Long): Flow<List<NoteWithSubject>> =
        noteDao.observeLinkedNotesForExam(examId)

    suspend fun getLinkedNoteIdsForExamSync(examId: Long): List<Long> =
        noteDao.getLinkedNoteIdsForExamSync(examId)

    suspend fun getLinkedNotesForExamSync(examId: Long): List<NoteWithSubject> =
        noteDao.getLinkedNotesForExamSync(examId)

    suspend fun replaceLinksForExam(examId: Long, noteIds: List<Long>) {
        noteDao.replaceLinksForExam(examId, noteIds)
    }
}
