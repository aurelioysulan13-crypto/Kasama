package com.example.data.local

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.LocalDate
import java.time.format.DateTimeFormatter

enum class ExamType(val storageKey: String, val label: String) {
    QUIZ("QUIZ", "Quiz"),
    PERIODICAL("PERIODICAL", "Periodical"),
    MIDTERM("MIDTERM", "Midterm"),
    FINAL("FINAL", "Final"),
    ENTRANCE("ENTRANCE", "Entrance"),
    OTHER("OTHER", "Other");

    companion object {
        fun fromKey(key: String): ExamType =
            entries.firstOrNull { it.storageKey == key } ?: MIDTERM
    }
}

enum class ExamStatus(val storageKey: String, val label: String) {
    UPCOMING("UPCOMING", "Upcoming"),
    DONE("DONE", "Done");

    companion object {
        fun fromKey(key: String): ExamStatus =
            entries.firstOrNull { it.storageKey == key } ?: UPCOMING
    }
}

object ExamCoverageCodec {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun decode(raw: String): List<String> {
        if (raw.isBlank() || raw == "[]") return emptyList()
        return runCatching { json.decodeFromString<List<String>>(raw) }
            .getOrDefault(emptyList())
    }

    fun encode(topics: List<String>): String {
        val cleaned = topics.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        if (cleaned.isEmpty()) return "[]"
        return json.encodeToString(cleaned)
    }
}

@Entity(
    tableName = "exams",
    foreignKeys = [
        ForeignKey(
            entity = SubjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["subjectId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["userId"]),
        Index(value = ["subjectId"]),
        Index(value = ["dateIso"]),
        Index(value = ["status"])
    ]
)
data class ExamEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: String = "",
    val title: String,
    val subjectId: Long? = null,
    val dateIso: String, // YYYY-MM-DD
    val timeMinutes: Int? = null, // optional minutes since midnight
    val room: String = "",
    val type: String = ExamType.MIDTERM.storageKey,
    val coverageJson: String = "[]",
    val weightPercent: Double? = null,
    val status: String = ExamStatus.UPCOMING.storageKey,
    val score: Double? = null,
    val total: Double? = null,
    val readinessPercent: Int? = null,
    val createdAt: Long = System.currentTimeMillis()
) {
    val examType: ExamType get() = ExamType.fromKey(type)
    val examStatus: ExamStatus get() = ExamStatus.fromKey(status)
    val coverage: List<String> get() = ExamCoverageCodec.decode(coverageJson)

    fun examLocalDate(): LocalDate? {
        val raw = dateIso.trim()
        if (raw.isEmpty()) return null
        return runCatching {
            LocalDate.parse(raw, DateTimeFormatter.ISO_LOCAL_DATE)
        }.getOrNull()
    }

    fun percentageOrNull(): Double? {
        val s = score ?: return null
        val t = total ?: return null
        if (t <= 0.0) return null
        return (s / t) * 100.0
    }
}

data class ExamWithSubject(
    @Embedded val exam: ExamEntity,
    @Relation(
        parentColumn = "subjectId",
        entityColumn = "id"
    )
    val subject: SubjectEntity?
)
