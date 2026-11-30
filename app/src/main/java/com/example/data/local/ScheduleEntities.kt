package com.example.data.local

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

@Entity(
    tableName = "subjects",
    indices = [
        Index(value = ["userId"])
    ]
)
data class SubjectEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: String = "",
    val name: String,
    val teacher: String = "",
    val room: String = "",
    val colorIndex: Int = 0,
    val notes: String = ""
)

@Entity(
    tableName = "class_sessions",
    foreignKeys = [
        ForeignKey(
            entity = SubjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["subjectId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["userId"]),
        Index(value = ["subjectId"]),
        Index(value = ["weekday"])
    ]
)
data class ClassSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: String = "",
    val subjectId: Long,
    val weekday: Int, // 1 = Monday .. 7 = Sunday
    val startMinutes: Int,
    val endMinutes: Int,
    val room: String = "",
    val yearLevel: String = "",
    val section: String = "",
    val teacher: String = ""
)

data class ClassSessionWithSubject(
    @Embedded val session: ClassSessionEntity,
    @Relation(
        parentColumn = "subjectId",
        entityColumn = "id"
    )
    val subject: SubjectEntity
) {
    val effectiveRoom: String
        get() = session.room.ifBlank { subject.room }

    val effectiveTeacher: String
        get() = session.teacher.ifBlank { subject.teacher }
}

data class SubjectWithCount(
    @Embedded val subject: SubjectEntity,
    val classCount: Int
)
