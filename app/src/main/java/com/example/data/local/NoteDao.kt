package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface NoteDao {
    @Transaction
    @Query("SELECT * FROM notes WHERE userId = :userId ORDER BY pinned DESC, updatedAt DESC, id DESC")
    fun observeAllNotesWithSubject(userId: String): Flow<List<NoteWithSubject>>

    @Transaction
    @Query(
        """
        SELECT * FROM notes
        WHERE userId = :userId
          AND (title LIKE '%' || :query || '%'
           OR content LIKE '%' || :query || '%'
           OR tagsJson LIKE '%' || :query || '%')
        ORDER BY pinned DESC, updatedAt DESC, id DESC
        """
    )
    fun searchNotesWithSubject(userId: String, query: String): Flow<List<NoteWithSubject>>

    @Transaction
    @Query("SELECT * FROM notes WHERE id = :id AND userId = :userId LIMIT 1")
    suspend fun getNoteWithSubjectById(id: Long, userId: String): NoteWithSubject?

    @Query("SELECT * FROM notes WHERE id = :id AND userId = :userId LIMIT 1")
    suspend fun getNoteById(id: Long, userId: String): NoteEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNote(note: NoteEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotes(notes: List<NoteEntity>): List<Long>

    @Update
    suspend fun updateNote(note: NoteEntity)

    @Query("DELETE FROM notes WHERE id = :id AND userId = :userId")
    suspend fun deleteNoteById(id: Long, userId: String)

    @Query("UPDATE notes SET pinned = :pinned, updatedAt = :updatedAt WHERE id = :id AND userId = :userId")
    suspend fun setPinned(id: Long, userId: String, pinned: Boolean, updatedAt: Long)

    @Query("UPDATE notes SET subjectId = :subjectId, updatedAt = :updatedAt WHERE id = :id AND userId = :userId")
    suspend fun setSubject(id: Long, userId: String, subjectId: Long?, updatedAt: Long)

    // Exam-Note link queries
    @Query("SELECT examId, COUNT(*) AS noteCount FROM exam_note_links WHERE userId = :userId GROUP BY examId")
    fun observeExamNoteCounts(userId: String): Flow<List<ExamNoteCountRow>>

    @Query("SELECT noteId FROM exam_note_links WHERE examId = :examId AND userId = :userId")
    fun observeLinkedNoteIdsForExam(examId: Long, userId: String): Flow<List<Long>>

    @Query("SELECT noteId FROM exam_note_links WHERE examId = :examId AND userId = :userId")
    suspend fun getLinkedNoteIdsForExamSync(examId: Long, userId: String): List<Long>

    @Transaction
    @Query(
        """
        SELECT notes.* FROM notes
        INNER JOIN exam_note_links ON notes.id = exam_note_links.noteId
        WHERE exam_note_links.examId = :examId AND notes.userId = :userId AND exam_note_links.userId = :userId
        ORDER BY notes.pinned DESC, notes.updatedAt DESC, notes.id DESC
        """
    )
    fun observeLinkedNotesForExam(examId: Long, userId: String): Flow<List<NoteWithSubject>>

    @Transaction
    @Query(
        """
        SELECT notes.* FROM notes
        INNER JOIN exam_note_links ON notes.id = exam_note_links.noteId
        WHERE exam_note_links.examId = :examId AND notes.userId = :userId AND exam_note_links.userId = :userId
        ORDER BY notes.pinned DESC, notes.updatedAt DESC, notes.id DESC
        """
    )
    suspend fun getLinkedNotesForExamSync(examId: Long, userId: String): List<NoteWithSubject>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExamNoteLinks(links: List<ExamNoteCrossRef>)

    @Query("DELETE FROM exam_note_links WHERE examId = :examId AND userId = :userId")
    suspend fun clearExamNoteLinks(examId: Long, userId: String)

    @Query("DELETE FROM exam_note_links WHERE examId = :examId AND noteId = :noteId AND userId = :userId")
    suspend fun deleteExamNoteLink(examId: Long, noteId: Long, userId: String)

    @Transaction
    suspend fun replaceLinksForExam(examId: Long, noteIds: List<Long>, userId: String) {
        clearExamNoteLinks(examId, userId)
        val distinct = noteIds.distinct()
        if (distinct.isNotEmpty()) {
            insertExamNoteLinks(distinct.map { noteId -> ExamNoteCrossRef(userId = userId, examId = examId, noteId = noteId) })
        }
    }

    @Query("DELETE FROM notes WHERE userId = :userId")
    suspend fun clearAllForUser(userId: String)

    @Query("DELETE FROM exam_note_links WHERE userId = :userId")
    suspend fun clearAllLinksForUser(userId: String)
}
