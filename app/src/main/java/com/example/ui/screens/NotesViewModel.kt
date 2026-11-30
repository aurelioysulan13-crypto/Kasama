package com.example.ui.screens

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.KasamaDatabase
import com.example.data.local.NoteEntity
import com.example.data.local.NoteWithSubject
import com.example.data.local.SubjectEntity
import com.example.data.repository.NoteRepository
import com.example.data.repository.ScheduleRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class NoteDisplayItem(
    val item: NoteWithSubject,
    val previewText: String,
    val editedDateLabel: String
)

data class NotesUiState(
    val isLoading: Boolean = true,
    val searchQuery: String = "",
    val selectedSubjectId: Long? = null,
    val subjects: List<SubjectEntity> = emptyList(),
    val notes: List<NoteDisplayItem> = emptyList(),
    val allNotes: List<NoteWithSubject> = emptyList()
)

@OptIn(ExperimentalCoroutinesApi::class)
class NotesViewModel(
    private val noteRepository: NoteRepository,
    scheduleRepository: ScheduleRepository
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedSubjectId = MutableStateFlow<Long?>(null)
    val selectedSubjectId: StateFlow<Long?> = _selectedSubjectId.asStateFlow()

    private val _undoDeletedNote = MutableStateFlow<NoteEntity?>(null)
    val undoDeletedNote: StateFlow<NoteEntity?> = _undoDeletedNote.asStateFlow()

    private val searchedNotesFlow = _searchQuery.flatMapLatest { query ->
        noteRepository.searchNotes(query)
    }

    val uiState: StateFlow<NotesUiState> = combine(
        noteRepository.allNotesWithSubject,
        searchedNotesFlow,
        scheduleRepository.allSubjects,
        _searchQuery,
        _selectedSubjectId
    ) { allNotes, searchedNotes, subjects, query, subjectId ->
        val filtered = searchedNotes.filter { entry ->
            subjectId == null || entry.note.subjectId == subjectId
        }
        val displayItems = filtered.map { entry ->
            NoteDisplayItem(
                item = entry,
                previewText = buildNoteMarkdownPreview(entry.note.content),
                editedDateLabel = formatNoteEditedDate(entry.note.updatedAt)
            )
        }
        NotesUiState(
            isLoading = false,
            searchQuery = query,
            selectedSubjectId = subjectId,
            subjects = subjects,
            notes = displayItems,
            allNotes = allNotes
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = NotesUiState(isLoading = true)
    )

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectSubjectFilter(subjectId: Long?) {
        _selectedSubjectId.value = if (_selectedSubjectId.value == subjectId) null else subjectId
    }

    fun clearFilters() {
        _searchQuery.value = ""
        _selectedSubjectId.value = null
    }

    fun togglePin(note: NoteEntity) {
        viewModelScope.launch {
            noteRepository.setPinned(note.id, !note.pinned)
        }
    }

    fun moveNoteToSubject(noteId: Long, subjectId: Long?) {
        viewModelScope.launch {
            noteRepository.moveToSubject(noteId, subjectId)
        }
    }

    fun deleteNote(note: NoteEntity) {
        viewModelScope.launch {
            _undoDeletedNote.value = note
            noteRepository.deleteNote(note.id)
        }
    }

    fun undoDeleteNote() {
        val deleted = _undoDeletedNote.value ?: return
        _undoDeletedNote.value = null
        viewModelScope.launch {
            noteRepository.insertNote(deleted)
        }
    }

    fun dismissUndoSnackbar() {
        _undoDeletedNote.value = null
    }

    suspend fun getNoteWithSubject(noteId: Long): NoteWithSubject? =
        noteRepository.getNoteWithSubjectById(noteId)

    suspend fun saveNoteSuspend(
        noteId: Long?,
        title: String,
        subjectId: Long?,
        content: String,
        pinned: Boolean,
        tags: List<String>,
        existingCreatedAt: Long? = null
    ): Long {
        return noteRepository.saveOrCreateNote(
            noteId = noteId,
            title = title,
            subjectId = subjectId,
            content = content,
            pinned = pinned,
            tags = tags,
            existingCreatedAt = existingCreatedAt
        )
    }

    companion object {
        fun factory(context: Context): ViewModelProvider.Factory {
            val appContext = context.applicationContext
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    val db = KasamaDatabase.getInstance(appContext)
                    val syncRepo = com.example.data.repository.SyncRepository.getInstance(appContext)
                    return NotesViewModel(
                        noteRepository = NoteRepository(
                            noteDao = db.noteDao(),
                            syncRepository = syncRepo
                        ),
                        scheduleRepository = ScheduleRepository(
                            subjectDao = db.subjectDao(),
                            classSessionDao = db.classSessionDao(),
                            syncRepository = syncRepo
                        )
                    ) as T
                }
            }
        }
    }
}
