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
    @Query("SELECT * FROM notes ORDER BY pinned DESC, updatedAt DESC, id DESC")
    fun observeAllNotesWithSubject(): Flow<List<NoteWithSubject>>

    @Transaction
    @Query(
        """
        SELECT * FROM notes
        WHERE title LIKE '%' || :query || '%'
           OR content LIKE '%' || :query || '%'
           OR tagsJson LIKE '%' || :query || '%'
        ORDER BY pinned DESC, updatedAt DESC, id DESC
        """
    )
    fun searchNotesWithSubject(query: String): Flow<List<NoteWithSubject>>

    @Transaction
    @Query("SELECT * FROM notes WHERE id = :id LIMIT 1")
    suspend fun getNoteWithSubjectById(id: Long): NoteWithSubject?

    @Query("SELECT * FROM notes WHERE id = :id LIMIT 1")
    suspend fun getNoteById(id: Long): NoteEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNote(note: NoteEntity): Long

    @Update
    suspend fun updateNote(note: NoteEntity)

    @Query("DELETE FROM notes WHERE id = :id")
    suspend fun deleteNoteById(id: Long)

    @Query("UPDATE notes SET pinned = :pinned, updatedAt = :updatedAt WHERE id = :id")
    suspend fun setPinned(id: Long, pinned: Boolean, updatedAt: Long)

    @Query("UPDATE notes SET subjectId = :subjectId, updatedAt = :updatedAt WHERE id = :id")
    suspend fun setSubject(id: Long, subjectId: Long?, updatedAt: Long)

    // Exam-Note link queries
    @Query("SELECT examId, COUNT(*) AS noteCount FROM exam_note_links GROUP BY examId")
    fun observeExamNoteCounts(): Flow<List<ExamNoteCountRow>>

    @Query("SELECT noteId FROM exam_note_links WHERE examId = :examId")
    fun observeLinkedNoteIdsForExam(examId: Long): Flow<List<Long>>

    @Query("SELECT noteId FROM exam_note_links WHERE examId = :examId")
    suspend fun getLinkedNoteIdsForExamSync(examId: Long): List<Long>

    @Transaction
    @Query(
        """
        SELECT notes.* FROM notes
        INNER JOIN exam_note_links ON notes.id = exam_note_links.noteId
        WHERE exam_note_links.examId = :examId
        ORDER BY notes.pinned DESC, notes.updatedAt DESC, notes.id DESC
        """
    )
    fun observeLinkedNotesForExam(examId: Long): Flow<List<NoteWithSubject>>

    @Transaction
    @Query(
        """
        SELECT notes.* FROM notes
        INNER JOIN exam_note_links ON notes.id = exam_note_links.noteId
        WHERE exam_note_links.examId = :examId
        ORDER BY notes.pinned DESC, notes.updatedAt DESC, notes.id DESC
        """
    )
    suspend fun getLinkedNotesForExamSync(examId: Long): List<NoteWithSubject>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertExamNoteLinks(links: List<ExamNoteCrossRef>)

    @Query("DELETE FROM exam_note_links WHERE examId = :examId")
    suspend fun clearExamNoteLinks(examId: Long)

    @Transaction
    suspend fun replaceLinksForExam(examId: Long, noteIds: List<Long>) {
        clearExamNoteLinks(examId)
        val distinct = noteIds.distinct()
        if (distinct.isNotEmpty()) {
            insertExamNoteLinks(distinct.map { noteId -> ExamNoteCrossRef(examId = examId, noteId = noteId) })
        }
    }
}
