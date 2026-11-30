package com.example.data.remote

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class UserRole(
    val firestoreValue: String,
    val label: String
) {
    STUDENT("student", "Student"),
    TEACHER("teacher", "Teacher");

    companion object {
        fun fromFirestore(raw: String?): UserRole? =
            entries.firstOrNull { it.firestoreValue.equals(raw?.trim(), ignoreCase = true) }
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String? = null,
    val displayName: String? = null,
    val role: String = "",
    val school: String = "",
    val schoolSetupSkipped: Boolean = false,
    val onboardingCompleted: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedRole: UserRole?
        get() = UserRole.fromFirestore(role)
}
