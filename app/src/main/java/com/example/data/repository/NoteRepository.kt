package com.example.data.repository

import com.example.data.local.ExamNoteCrossRef
import com.example.data.local.NoteDao
import com.example.data.local.NoteEntity
import com.example.data.local.NoteTagsCodec
import com.example.data.local.NoteWithSubject
import com.example.data.repository.SyncRepository.Companion.toFirestoreMap
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map

class NoteRepository(
    private val noteDao: NoteDao,
    private val syncRepository: SyncRepository? = null,
    private val userIdProvider: () -> String = { Firebase.auth.currentUser?.uid.orEmpty() }
) {
    private val currentUserId: String get() = userIdProvider()

    val allNotesWithSubject: Flow<List<NoteWithSubject>> = flow {
        emitAll(noteDao.observeAllNotesWithSubject(currentUserId))
    }

    val examNoteCounts: Flow<Map<Long, Int>> = flow {
        emitAll(
            noteDao.observeExamNoteCounts(currentUserId)
                .map { rows -> rows.associate { it.examId to it.noteCount } }
        )
    }

    fun searchNotes(query: String): Flow<List<NoteWithSubject>> {
        val trimmed = query.trim()
        val uid = currentUserId
        return if (trimmed.isEmpty()) {
            noteDao.observeAllNotesWithSubject(uid)
        } else {
            noteDao.searchNotesWithSubject(uid, trimmed)
        }
    }

    suspend fun getNoteById(id: Long): NoteEntity? = noteDao.getNoteById(id, currentUserId)

    suspend fun getNoteWithSubjectById(id: Long): NoteWithSubject? =
        noteDao.getNoteWithSubjectById(id, currentUserId)

    suspend fun insertNote(note: NoteEntity): Long {
        val uid = currentUserId
        val toInsert = note.copy(userId = uid)
        val id = noteDao.insertNote(toInsert)
        val inserted = toInsert.copy(id = id)
        syncRepository?.syncUpsert("notes", id.toString(), inserted.toFirestoreMap())
        return id
    }

    suspend fun saveOrCreateNote(
        noteId: Long?,
        title: String,
        subjectId: Long?,
        content: String,
        pinned: Boolean,
        tags: List<String>,
        existingCreatedAt: Long? = null
    ): Long {
        val uid = currentUserId
        val now = System.currentTimeMillis()
        val encodedTags = NoteTagsCodec.encode(tags)
        return if (noteId == null || noteId <= 0L) {
            val toInsert = NoteEntity(
                userId = uid,
                title = title.trim(),
                subjectId = subjectId,
                content = content,
                pinned = pinned,
                createdAt = existingCreatedAt ?: now,
                updatedAt = now,
                tagsJson = encodedTags
            )
            val id = noteDao.insertNote(toInsert)
            val inserted = toInsert.copy(id = id)
            syncRepository?.syncUpsert("notes", id.toString(), inserted.toFirestoreMap())
            id
        } else {
            val existing = noteDao.getNoteById(noteId, uid)
            val createdAt = existing?.createdAt ?: existingCreatedAt ?: now
            val toUpdate = NoteEntity(
                id = noteId,
                userId = uid,
                title = title.trim(),
                subjectId = subjectId,
                content = content,
                pinned = pinned,
                createdAt = createdAt,
                updatedAt = now,
                tagsJson = encodedTags
            )
            noteDao.updateNote(toUpdate)
            syncRepository?.syncUpsert("notes", noteId.toString(), toUpdate.toFirestoreMap())
            noteId
        }
    }

    suspend fun setPinned(noteId: Long, pinned: Boolean) {
        val uid = currentUserId
        val now = System.currentTimeMillis()
        noteDao.setPinned(id = noteId, userId = uid, pinned = pinned, updatedAt = now)
        val updated = noteDao.getNoteById(noteId, uid)
        if (updated != null) {
            syncRepository?.syncUpsert("notes", noteId.toString(), updated.toFirestoreMap())
        }
    }

    suspend fun moveToSubject(noteId: Long, subjectId: Long?) {
        val uid = currentUserId
        val now = System.currentTimeMillis()
        noteDao.setSubject(id = noteId, userId = uid, subjectId = subjectId, updatedAt = now)
        val updated = noteDao.getNoteById(noteId, uid)
        if (updated != null) {
            syncRepository?.syncUpsert("notes", noteId.toString(), updated.toFirestoreMap())
        }
    }

    suspend fun deleteNote(noteId: Long) {
        val uid = currentUserId
        noteDao.deleteNoteById(noteId, uid)
        syncRepository?.syncDelete("notes", noteId.toString())
    }

    fun observeLinkedNotesForExam(examId: Long): Flow<List<NoteWithSubject>> = flow {
        emitAll(noteDao.observeLinkedNotesForExam(examId, currentUserId))
    }

    suspend fun getLinkedNoteIdsForExamSync(examId: Long): List<Long> =
        noteDao.getLinkedNoteIdsForExamSync(examId, currentUserId)

    suspend fun getLinkedNotesForExamSync(examId: Long): List<NoteWithSubject> =
        noteDao.getLinkedNotesForExamSync(examId, currentUserId)

    suspend fun replaceLinksForExam(examId: Long, noteIds: List<Long>) {
        val uid = currentUserId
        val prevIds = noteDao.getLinkedNoteIdsForExamSync(examId, uid)
        noteDao.replaceLinksForExam(examId, noteIds, uid)
        prevIds.forEach { oldNoteId ->
            syncRepository?.syncDelete("exam_note_links", "${examId}_${oldNoteId}")
        }
        noteIds.distinct().forEach { newNoteId ->
            val link = ExamNoteCrossRef(userId = uid, examId = examId, noteId = newNoteId)
            syncRepository?.syncUpsert("exam_note_links", "${examId}_${newNoteId}", link.toFirestoreMap())
        }
    }
}
