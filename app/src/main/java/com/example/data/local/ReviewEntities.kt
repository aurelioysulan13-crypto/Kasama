package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

enum class ReviewMode(val storageKey: String, val label: String) {
    FLASHCARDS("FLASHCARDS", "Flashcards"),
    QUIZ("QUIZ", "Quiz"),
    EXAM_MODE("EXAM_MODE", "Exam mode");

    companion object {
        fun fromKey(key: String): ReviewMode =
            entries.firstOrNull { it.storageKey == key } ?: FLASHCARDS
    }
}

object WrongOptionsCodec {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun decode(raw: String): List<String> {
        if (raw.isBlank() || raw == "[]") return emptyList()
        return runCatching { json.decodeFromString<List<String>>(raw) }
            .getOrDefault(emptyList())
    }

    fun encode(options: List<String>): String {
        val cleaned = options.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        if (cleaned.isEmpty()) return "[]"
        return json.encodeToString(cleaned)
    }
}

@Entity(
    tableName = "study_cards",
    foreignKeys = [
        ForeignKey(
            entity = NoteEntity::class,
            parentColumns = ["id"],
            childColumns = ["noteId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = SubjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["subjectId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["userId"]),
        Index(value = ["noteId"]),
        Index(value = ["subjectId"]),
        Index(value = ["strength"])
    ]
)
data class StudyCardEntity(
    @PrimaryKey val cardKey: String,
    val userId: String = "",
    val noteId: Long? = null,
    val subjectId: Long? = null,
    val question: String,
    val answer: String,
    val strength: Int = 0, // 0..5
    val isCustom: Boolean = false,
    val wrongOptionsJson: String = "[]",
    val updatedAt: Long = System.currentTimeMillis()
) {
    val wrongOptions: List<String> get() = WrongOptionsCodec.decode(wrongOptionsJson)
}

@Entity(
    tableName = "review_sessions",
    foreignKeys = [
        ForeignKey(
            entity = ExamEntity::class,
            parentColumns = ["id"],
            childColumns = ["examId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["userId"]),
        Index(value = ["dateIso"]),
        Index(value = ["examId"]),
        Index(value = ["completedAtMillis"])
    ]
)
data class ReviewSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: String = "",
    val dateIso: String,
    val completedAtMillis: Long = System.currentTimeMillis(),
    val setTitle: String,
    val mode: String,
    val score: Int,
    val total: Int,
    val durationSeconds: Int,
    val examId: Long? = null
) {
    val reviewMode: ReviewMode get() = ReviewMode.fromKey(mode)
}
