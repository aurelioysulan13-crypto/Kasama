package com.example.data.local

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

enum class TaskPriority(val value: Int, val label: String) {
    LOW(0, "Low"),
    MEDIUM(1, "Medium"),
    HIGH(2, "High");

    companion object {
        fun fromValue(value: Int): TaskPriority =
            entries.firstOrNull { it.value == value } ?: MEDIUM
    }
}

enum class TaskType(val storageKey: String, val label: String) {
    ASSIGNMENT("ASSIGNMENT", "Assignment"),
    PROJECT("PROJECT", "Project"),
    QUIZ("QUIZ", "Quiz"),
    EXAM_PREP("EXAM_PREP", "Exam prep"),
    READING("READING", "Reading"),
    OTHER("OTHER", "Other");

    companion object {
        fun fromKey(key: String): TaskType =
            entries.firstOrNull { it.storageKey == key } ?: ASSIGNMENT
    }
}

enum class TaskStatus(val storageKey: String, val label: String) {
    TO_DO("TO_DO", "To do"),
    DOING("DOING", "Doing"),
    DONE("DONE", "Done");

    companion object {
        fun fromKey(key: String): TaskStatus =
            entries.firstOrNull { it.storageKey == key } ?: TO_DO
    }
}

enum class TaskReminderTiming(val storageKey: String, val label: String) {
    NONE("NONE", "None"),
    AT_DUE_TIME("AT_DUE_TIME", "At due time"),
    ONE_HOUR_BEFORE("ONE_HOUR_BEFORE", "1 hour before"),
    ONE_DAY_BEFORE("ONE_DAY_BEFORE", "1 day before");

    companion object {
        fun fromKey(key: String): TaskReminderTiming =
            entries.firstOrNull { it.storageKey == key } ?: NONE
    }
}

@Serializable
data class TaskChecklistItem(
    val id: String,
    val text: String,
    val done: Boolean = false
)

object TaskChecklistCodec {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun decode(raw: String): List<TaskChecklistItem> {
        if (raw.isBlank() || raw == "[]") return emptyList()
        return runCatching { json.decodeFromString<List<TaskChecklistItem>>(raw) }
            .getOrDefault(emptyList())
    }

    fun encode(items: List<TaskChecklistItem>): String {
        if (items.isEmpty()) return "[]"
        return json.encodeToString(items)
    }
}

@Entity(
    tableName = "tasks",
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
        Index(value = ["isCompleted"]),
        Index(value = ["deadline"]),
        Index(value = ["subjectId"]),
        Index(value = ["status"])
    ]
)
data class Task(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: String = "",
    val title: String,
    val subjectId: Long? = null,
    val type: String = TaskType.ASSIGNMENT.storageKey,
    val dueDateIso: String? = null, // YYYY-MM-DD
    val dueTimeMinutes: Int? = null, // optional minutes since midnight
    val deadline: Long? = null,
    val priority: Int = TaskPriority.MEDIUM.value,
    val status: String = TaskStatus.TO_DO.storageKey,
    val isCompleted: Boolean = false,
    val description: String = "",
    val checklistJson: String = "[]",
    val reminderTiming: String = TaskReminderTiming.NONE.storageKey,
    val createdAt: Long = System.currentTimeMillis(),
    val completedAt: Long? = null
) {
    val taskType: TaskType get() = TaskType.fromKey(type)
    val taskStatus: TaskStatus
        get() = if (isCompleted) TaskStatus.DONE else TaskStatus.fromKey(status)
    val taskPriority: TaskPriority get() = TaskPriority.fromValue(priority)
    val taskReminderTiming: TaskReminderTiming get() = TaskReminderTiming.fromKey(reminderTiming)
    val checklist: List<TaskChecklistItem> get() = TaskChecklistCodec.decode(checklistJson)

    fun dueLocalDate(): LocalDate? {
        val raw = dueDateIso?.trim().orEmpty()
        if (raw.isNotEmpty()) {
            val parsed = runCatching {
                LocalDate.parse(raw, DateTimeFormatter.ISO_LOCAL_DATE)
            }.getOrNull()
            if (parsed != null) return parsed
        }
        return deadline?.let {
            java.time.Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).toLocalDate()
        }
    }

    companion object {
        fun computeDeadlineMillis(
            dueDateIso: String?,
            dueTimeMinutes: Int?,
            zone: ZoneId = ZoneId.systemDefault()
        ): Long? {
            val raw = dueDateIso?.trim().orEmpty()
            if (raw.isEmpty()) return null
            val date = runCatching {
                LocalDate.parse(raw, DateTimeFormatter.ISO_LOCAL_DATE)
            }.getOrNull() ?: return null
            val totalMin = (dueTimeMinutes ?: (23 * 60 + 59)).coerceIn(0, 1439)
            return date.atTime(totalMin / 60, totalMin % 60)
                .atZone(zone)
                .toInstant()
                .toEpochMilli()
        }
    }
}

data class TaskWithSubject(
    @Embedded val task: Task,
    @Relation(
        parentColumn = "subjectId",
        entityColumn = "id"
    )
    val subject: SubjectEntity?
)
