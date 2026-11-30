package com.example.data.repository

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.util.Log
import com.example.R
import com.example.data.local.ClassSessionEntity
import com.example.data.local.ExamEntity
import com.example.data.local.ExamNoteCrossRef
import com.example.data.local.ExamStatus
import com.example.data.local.ExamType
import com.example.data.local.HolidayEntity
import com.example.data.local.KasamaDatabase
import com.example.data.local.NoteEntity
import com.example.data.local.PomodoroPhase
import com.example.data.local.ReviewMode
import com.example.data.local.ReviewSessionEntity
import com.example.data.local.StudyCardEntity
import com.example.data.local.StudySessionEntity
import com.example.data.local.SubjectEntity
import com.example.data.local.Task
import com.example.data.local.TaskPriority
import com.example.data.local.TaskReminderTiming
import com.example.data.local.TaskStatus
import com.example.data.local.TaskType
import com.example.data.remote.OperationType
import com.example.data.remote.handleFirestoreError
import com.example.notifications.ReminderScheduler
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.PersistentCacheSettings
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

sealed interface SyncState {
    data object Idle : SyncState
    data object Syncing : SyncState
    data object Success : SyncState
    data class Error(val message: String) : SyncState
}

class SyncRepository private constructor(
    private val context: Context,
    private val db: FirebaseFirestore,
    private val kasamaDb: KasamaDatabase,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _syncState = MutableStateFlow<SyncState>(SyncState.Idle)
    val syncState: StateFlow<SyncState> = _syncState.asStateFlow()

    private var lastSyncedUid: String? = null

    init {
        registerConnectivityMonitor()
    }

    private fun registerConnectivityMonitor() {
        val connectivityManager =
            context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return
        val request = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()
        try {
            connectivityManager.registerNetworkCallback(
                request,
                object : ConnectivityManager.NetworkCallback() {
                    override fun onAvailable(network: Network) {
                        val uid = auth.currentUser?.uid
                        if (!uid.isNullOrBlank()) {
                            scope.launch {
                                Log.d(TAG, "Network restored, synchronizing cloud storage for uid=$uid")
                                performInitialSync(uid)
                            }
                        }
                    }
                }
            )
        } catch (e: Exception) {
            Log.w(TAG, "Unable to register connectivity callback: ${e.message}")
        }
    }

    fun resetState() {
        _syncState.value = SyncState.Idle
        lastSyncedUid = null
    }

    suspend fun performInitialSync(userId: String): Result<Unit> = withContext(Dispatchers.IO) {
        if (userId.isBlank()) {
            return@withContext Result.failure(IllegalStateException("Cannot sync without a valid user ID"))
        }

        _syncState.value = SyncState.Syncing
        val basePath = "users/$userId"

        try {
            val userDocRef = db.collection("users").document(userId)

            // Fetch collections in parallel
            val subjectsTask = userDocRef.collection("subjects").get()
            val notesTask = userDocRef.collection("notes").get()
            val examsTask = userDocRef.collection("exams").get()
            val tasksTask = userDocRef.collection("tasks").get()
            val holidaysTask = userDocRef.collection("holidays").get()
            val classSessionsTask = userDocRef.collection("class_sessions").get()
            val studySessionsTask = userDocRef.collection("study_sessions").get()
            val examNoteLinksTask = userDocRef.collection("exam_note_links").get()
            val studyCardsTask = userDocRef.collection("study_cards").get()
            val reviewSessionsTask = userDocRef.collection("review_sessions").get()

            val subjectsSnap = subjectsTask.await()
            val notesSnap = notesTask.await()
            val examsSnap = examsTask.await()
            val tasksSnap = tasksTask.await()
            val holidaysSnap = holidaysTask.await()
            val classSessionsSnap = classSessionsTask.await()
            val studySessionsSnap = studySessionsTask.await()
            val examNoteLinksSnap = examNoteLinksTask.await()
            val studyCardsSnap = studyCardsTask.await()
            val reviewSessionsSnap = reviewSessionsTask.await()

            val subjects = subjectsSnap.documents.map { doc ->
                parseSubject(doc.data.orEmpty(), doc.id.toLongOrNull() ?: 0L, userId)
            }
            val notes = notesSnap.documents.map { doc ->
                parseNote(doc.data.orEmpty(), doc.id.toLongOrNull() ?: 0L, userId)
            }
            val exams = examsSnap.documents.map { doc ->
                parseExam(doc.data.orEmpty(), doc.id.toLongOrNull() ?: 0L, userId)
            }
            val tasks = tasksSnap.documents.map { doc ->
                parseTask(doc.data.orEmpty(), doc.id.toLongOrNull() ?: 0L, userId)
            }
            val holidays = holidaysSnap.documents.map { doc ->
                parseHoliday(doc.data.orEmpty(), doc.id.toLongOrNull() ?: 0L, userId)
            }
            val classSessions = classSessionsSnap.documents.map { doc ->
                parseClassSession(doc.data.orEmpty(), doc.id.toLongOrNull() ?: 0L, userId)
            }
            val studySessions = studySessionsSnap.documents.map { doc ->
                parseStudySession(doc.data.orEmpty(), doc.id.toLongOrNull() ?: 0L, userId)
            }
            val examNoteLinks = examNoteLinksSnap.documents.map { doc ->
                parseExamNoteLink(doc.data.orEmpty(), userId)
            }
            val studyCards = studyCardsSnap.documents.map { doc ->
                parseStudyCard(doc.data.orEmpty(), doc.id, userId)
            }
            val reviewSessions = reviewSessionsSnap.documents.map { doc ->
                parseReviewSession(doc.data.orEmpty(), doc.id.toLongOrNull() ?: 0L, userId)
            }

            // Insert into Room in topological dependency order
            if (subjects.isNotEmpty()) kasamaDb.subjectDao().insertSubjects(subjects)
            if (notes.isNotEmpty()) kasamaDb.noteDao().insertNotes(notes)
            if (exams.isNotEmpty()) kasamaDb.examDao().insertExams(exams)
            if (tasks.isNotEmpty()) kasamaDb.taskDao().insertTasks(tasks)
            if (holidays.isNotEmpty()) kasamaDb.holidayDao().insertHolidays(holidays)
            if (classSessions.isNotEmpty()) kasamaDb.classSessionDao().insertSessions(classSessions)
            if (studySessions.isNotEmpty()) kasamaDb.studySessionDao().insertSessions(studySessions)
            if (examNoteLinks.isNotEmpty()) kasamaDb.noteDao().insertExamNoteLinks(examNoteLinks)
            if (studyCards.isNotEmpty()) kasamaDb.reviewDao().upsertCards(studyCards)
            if (reviewSessions.isNotEmpty()) kasamaDb.reviewDao().insertReviewSessions(reviewSessions)

            ReminderScheduler.rescheduleAllAsync(context)
            lastSyncedUid = userId
            _syncState.value = SyncState.Success
            Log.d(TAG, "Initial sync complete for user: $userId")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, basePath)
            val msg = e.localizedMessage ?: "Failed to sync data with cloud storage."
            _syncState.value = SyncState.Error(msg)
            Result.failure(e)
        }
    }

    fun syncUpsert(collection: String, documentId: String, data: Map<String, Any?>) {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            Log.w(TAG, "Skipping Firestore upsert; no signed-in user.")
            return
        }
        val cleanData = data.filterValues { it != null }
        scope.launch {
            try {
                db.collection("users")
                    .document(uid)
                    .collection(collection)
                    .document(documentId)
                    .set(cleanData)
                    .await()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                handleFirestoreError(e, OperationType.WRITE, "users/$uid/$collection/$documentId")
            }
        }
    }

    fun syncDelete(collection: String, documentId: String) {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            Log.w(TAG, "Skipping Firestore delete; no signed-in user.")
            return
        }
        scope.launch {
            try {
                db.collection("users")
                    .document(uid)
                    .collection(collection)
                    .document(documentId)
                    .delete()
                    .await()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                handleFirestoreError(e, OperationType.DELETE, "users/$uid/$collection/$documentId")
            }
        }
    }

    companion object {
        private const val TAG = "SyncRepository"

        @Volatile
        private var INSTANCE: SyncRepository? = null

        fun getInstance(context: Context): SyncRepository {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: run {
                    val appContext = context.applicationContext
                    val databaseId = appContext.getString(R.string.firestore_database_id)
                    val firestore = FirebaseFirestore.getInstance(databaseId)
                    try {
                        firestore.firestoreSettings = FirebaseFirestoreSettings.Builder()
                            .setLocalCacheSettings(PersistentCacheSettings.newBuilder().build())
                            .build()
                    } catch (_: Exception) {
                        // Settings can only be set once
                    }
                    val roomDb = KasamaDatabase.getInstance(appContext)
                    SyncRepository(appContext, firestore, roomDb).also { INSTANCE = it }
                }
            }
        }

        // Entity mappers
        fun SubjectEntity.toFirestoreMap(): Map<String, Any?> = mapOf(
            "id" to id,
            "userId" to userId,
            "name" to name,
            "teacher" to teacher,
            "room" to room,
            "colorIndex" to colorIndex,
            "notes" to notes
        )

        fun parseSubject(data: Map<String, Any?>, fallbackId: Long, fallbackUserId: String): SubjectEntity =
            SubjectEntity(
                id = (data["id"] as? Number)?.toLong() ?: fallbackId,
                userId = (data["userId"] as? String) ?: fallbackUserId,
                name = (data["name"] as? String).orEmpty(),
                teacher = (data["teacher"] as? String).orEmpty(),
                room = (data["room"] as? String).orEmpty(),
                colorIndex = (data["colorIndex"] as? Number)?.toInt() ?: 0,
                notes = (data["notes"] as? String).orEmpty()
            )

        fun ClassSessionEntity.toFirestoreMap(): Map<String, Any?> = mapOf(
            "id" to id,
            "userId" to userId,
            "subjectId" to subjectId,
            "weekday" to weekday,
            "startMinutes" to startMinutes,
            "endMinutes" to endMinutes,
            "room" to room,
            "yearLevel" to yearLevel,
            "section" to section,
            "teacher" to teacher
        )

        fun parseClassSession(data: Map<String, Any?>, fallbackId: Long, fallbackUserId: String): ClassSessionEntity =
            ClassSessionEntity(
                id = (data["id"] as? Number)?.toLong() ?: fallbackId,
                userId = (data["userId"] as? String) ?: fallbackUserId,
                subjectId = (data["subjectId"] as? Number)?.toLong() ?: 0L,
                weekday = (data["weekday"] as? Number)?.toInt() ?: 1,
                startMinutes = (data["startMinutes"] as? Number)?.toInt() ?: 0,
                endMinutes = (data["endMinutes"] as? Number)?.toInt() ?: 0,
                room = (data["room"] as? String).orEmpty(),
                yearLevel = (data["yearLevel"] as? String).orEmpty(),
                section = (data["section"] as? String).orEmpty(),
                teacher = (data["teacher"] as? String).orEmpty()
            )

        fun Task.toFirestoreMap(): Map<String, Any?> = mapOf(
            "id" to id,
            "userId" to userId,
            "title" to title,
            "subjectId" to subjectId,
            "type" to type,
            "dueDateIso" to dueDateIso,
            "dueTimeMinutes" to dueTimeMinutes,
            "deadline" to deadline,
            "priority" to priority,
            "status" to status,
            "isCompleted" to isCompleted,
            "description" to description,
            "checklistJson" to checklistJson,
            "reminderTiming" to reminderTiming,
            "createdAt" to createdAt,
            "completedAt" to completedAt
        )

        fun parseTask(data: Map<String, Any?>, fallbackId: Long, fallbackUserId: String): Task =
            Task(
                id = (data["id"] as? Number)?.toLong() ?: fallbackId,
                userId = (data["userId"] as? String) ?: fallbackUserId,
                title = (data["title"] as? String).orEmpty(),
                subjectId = (data["subjectId"] as? Number)?.toLong(),
                type = (data["type"] as? String) ?: TaskType.ASSIGNMENT.storageKey,
                dueDateIso = data["dueDateIso"] as? String,
                dueTimeMinutes = (data["dueTimeMinutes"] as? Number)?.toInt(),
                deadline = (data["deadline"] as? Number)?.toLong(),
                priority = (data["priority"] as? Number)?.toInt() ?: TaskPriority.MEDIUM.value,
                status = (data["status"] as? String) ?: TaskStatus.TO_DO.storageKey,
                isCompleted = (data["isCompleted"] as? Boolean) ?: false,
                description = (data["description"] as? String).orEmpty(),
                checklistJson = (data["checklistJson"] as? String) ?: "[]",
                reminderTiming = (data["reminderTiming"] as? String) ?: TaskReminderTiming.NONE.storageKey,
                createdAt = (data["createdAt"] as? Number)?.toLong() ?: System.currentTimeMillis(),
                completedAt = (data["completedAt"] as? Number)?.toLong()
            )

        fun HolidayEntity.toFirestoreMap(): Map<String, Any?> = mapOf(
            "id" to id,
            "userId" to userId,
            "dateIso" to dateIso,
            "name" to name
        )

        fun parseHoliday(data: Map<String, Any?>, fallbackId: Long, fallbackUserId: String): HolidayEntity =
            HolidayEntity(
                id = (data["id"] as? Number)?.toLong() ?: fallbackId,
                userId = (data["userId"] as? String) ?: fallbackUserId,
                dateIso = (data["dateIso"] as? String).orEmpty(),
                name = (data["name"] as? String).orEmpty()
            )

        fun StudySessionEntity.toFirestoreMap(): Map<String, Any?> = mapOf(
            "id" to id,
            "userId" to userId,
            "taskId" to taskId,
            "taskTitleSnapshot" to taskTitleSnapshot,
            "phase" to phase,
            "durationMinutes" to durationMinutes,
            "completedAtMillis" to completedAtMillis
        )

        fun parseStudySession(data: Map<String, Any?>, fallbackId: Long, fallbackUserId: String): StudySessionEntity =
            StudySessionEntity(
                id = (data["id"] as? Number)?.toLong() ?: fallbackId,
                userId = (data["userId"] as? String) ?: fallbackUserId,
                taskId = (data["taskId"] as? Number)?.toLong(),
                taskTitleSnapshot = (data["taskTitleSnapshot"] as? String).orEmpty(),
                phase = (data["phase"] as? String) ?: PomodoroPhase.FOCUS.storageKey,
                durationMinutes = (data["durationMinutes"] as? Number)?.toInt() ?: 0,
                completedAtMillis = (data["completedAtMillis"] as? Number)?.toLong() ?: System.currentTimeMillis()
            )

        fun ExamEntity.toFirestoreMap(): Map<String, Any?> = mapOf(
            "id" to id,
            "userId" to userId,
            "title" to title,
            "subjectId" to subjectId,
            "dateIso" to dateIso,
            "timeMinutes" to timeMinutes,
            "room" to room,
            "type" to type,
            "coverageJson" to coverageJson,
            "weightPercent" to weightPercent,
            "status" to status,
            "score" to score,
            "total" to total,
            "readinessPercent" to readinessPercent,
            "createdAt" to createdAt
        )

        fun parseExam(data: Map<String, Any?>, fallbackId: Long, fallbackUserId: String): ExamEntity =
            ExamEntity(
                id = (data["id"] as? Number)?.toLong() ?: fallbackId,
                userId = (data["userId"] as? String) ?: fallbackUserId,
                title = (data["title"] as? String).orEmpty(),
                subjectId = (data["subjectId"] as? Number)?.toLong(),
                dateIso = (data["dateIso"] as? String).orEmpty(),
                timeMinutes = (data["timeMinutes"] as? Number)?.toInt(),
                room = (data["room"] as? String).orEmpty(),
                type = (data["type"] as? String) ?: ExamType.MIDTERM.storageKey,
                coverageJson = (data["coverageJson"] as? String) ?: "[]",
                weightPercent = (data["weightPercent"] as? Number)?.toDouble(),
                status = (data["status"] as? String) ?: ExamStatus.UPCOMING.storageKey,
                score = (data["score"] as? Number)?.toDouble(),
                total = (data["total"] as? Number)?.toDouble(),
                readinessPercent = (data["readinessPercent"] as? Number)?.toInt(),
                createdAt = (data["createdAt"] as? Number)?.toLong() ?: System.currentTimeMillis()
            )

        fun NoteEntity.toFirestoreMap(): Map<String, Any?> = mapOf(
            "id" to id,
            "userId" to userId,
            "title" to title,
            "subjectId" to subjectId,
            "content" to content,
            "pinned" to pinned,
            "createdAt" to createdAt,
            "updatedAt" to updatedAt,
            "tagsJson" to tagsJson
        )

        fun parseNote(data: Map<String, Any?>, fallbackId: Long, fallbackUserId: String): NoteEntity =
            NoteEntity(
                id = (data["id"] as? Number)?.toLong() ?: fallbackId,
                userId = (data["userId"] as? String) ?: fallbackUserId,
                title = (data["title"] as? String).orEmpty(),
                subjectId = (data["subjectId"] as? Number)?.toLong(),
                content = (data["content"] as? String).orEmpty(),
                pinned = (data["pinned"] as? Boolean) ?: false,
                createdAt = (data["createdAt"] as? Number)?.toLong() ?: System.currentTimeMillis(),
                updatedAt = (data["updatedAt"] as? Number)?.toLong() ?: System.currentTimeMillis(),
                tagsJson = (data["tagsJson"] as? String) ?: "[]"
            )

        fun ExamNoteCrossRef.toFirestoreMap(): Map<String, Any?> = mapOf(
            "userId" to userId,
            "examId" to examId,
            "noteId" to noteId
        )

        fun parseExamNoteLink(data: Map<String, Any?>, fallbackUserId: String): ExamNoteCrossRef =
            ExamNoteCrossRef(
                userId = (data["userId"] as? String) ?: fallbackUserId,
                examId = (data["examId"] as? Number)?.toLong() ?: 0L,
                noteId = (data["noteId"] as? Number)?.toLong() ?: 0L
            )

        fun StudyCardEntity.toFirestoreMap(): Map<String, Any?> = mapOf(
            "cardKey" to cardKey,
            "userId" to userId,
            "noteId" to noteId,
            "subjectId" to subjectId,
            "question" to question,
            "answer" to answer,
            "strength" to strength,
            "isCustom" to isCustom,
            "wrongOptionsJson" to wrongOptionsJson,
            "updatedAt" to updatedAt
        )

        fun parseStudyCard(data: Map<String, Any?>, fallbackKey: String, fallbackUserId: String): StudyCardEntity =
            StudyCardEntity(
                cardKey = (data["cardKey"] as? String) ?: fallbackKey,
                userId = (data["userId"] as? String) ?: fallbackUserId,
                noteId = (data["noteId"] as? Number)?.toLong(),
                subjectId = (data["subjectId"] as? Number)?.toLong(),
                question = (data["question"] as? String).orEmpty(),
                answer = (data["answer"] as? String).orEmpty(),
                strength = (data["strength"] as? Number)?.toInt() ?: 0,
                isCustom = (data["isCustom"] as? Boolean) ?: false,
                wrongOptionsJson = (data["wrongOptionsJson"] as? String) ?: "[]",
                updatedAt = (data["updatedAt"] as? Number)?.toLong() ?: System.currentTimeMillis()
            )

        fun ReviewSessionEntity.toFirestoreMap(): Map<String, Any?> = mapOf(
            "id" to id,
            "userId" to userId,
            "dateIso" to dateIso,
            "completedAtMillis" to completedAtMillis,
            "setTitle" to setTitle,
            "mode" to mode,
            "score" to score,
            "total" to total,
            "durationSeconds" to durationSeconds,
            "examId" to examId
        )

        fun parseReviewSession(data: Map<String, Any?>, fallbackId: Long, fallbackUserId: String): ReviewSessionEntity =
            ReviewSessionEntity(
                id = (data["id"] as? Number)?.toLong() ?: fallbackId,
                userId = (data["userId"] as? String) ?: fallbackUserId,
                dateIso = (data["dateIso"] as? String).orEmpty(),
                completedAtMillis = (data["completedAtMillis"] as? Number)?.toLong() ?: System.currentTimeMillis(),
                setTitle = (data["setTitle"] as? String).orEmpty(),
                mode = (data["mode"] as? String) ?: ReviewMode.FLASHCARDS.storageKey,
                score = (data["score"] as? Number)?.toInt() ?: 0,
                total = (data["total"] as? Number)?.toInt() ?: 0,
                durationSeconds = (data["durationSeconds"] as? Number)?.toInt() ?: 0,
                examId = (data["examId"] as? Number)?.toLong()
            )
    }
}
