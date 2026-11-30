package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

data class StudentProfile(
    val studentName: String = "",
    val schoolName: String = "",
    val defaultYearLevel: String = "",
    val defaultSection: String = "",
    val termName: String = "",
    val termStartDate: String = "",
    val termEndDate: String = ""
)

private val Context.kasamaProfileDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "kasama_profile"
)

class ProfilePreferencesRepository(private val context: Context) {
    private object Keys {
        val STUDENT_NAME = stringPreferencesKey("student_name")
        val SCHOOL_NAME = stringPreferencesKey("school_name")
        val DEFAULT_YEAR_LEVEL = stringPreferencesKey("default_year_level")
        val DEFAULT_SECTION = stringPreferencesKey("default_section")
        val TERM_NAME = stringPreferencesKey("term_name")
        val TERM_START_DATE = stringPreferencesKey("term_start_date")
        val TERM_END_DATE = stringPreferencesKey("term_end_date")
    }

    val profile: Flow<StudentProfile> = context.kasamaProfileDataStore.data.map { prefs ->
        StudentProfile(
            studentName = prefs[Keys.STUDENT_NAME].orEmpty(),
            schoolName = prefs[Keys.SCHOOL_NAME].orEmpty(),
            defaultYearLevel = prefs[Keys.DEFAULT_YEAR_LEVEL].orEmpty(),
            defaultSection = prefs[Keys.DEFAULT_SECTION].orEmpty(),
            termName = prefs[Keys.TERM_NAME].orEmpty(),
            termStartDate = prefs[Keys.TERM_START_DATE].orEmpty(),
            termEndDate = prefs[Keys.TERM_END_DATE].orEmpty()
        )
    }

    suspend fun updateProfile(profile: StudentProfile) {
        context.kasamaProfileDataStore.edit { prefs ->
            prefs[Keys.STUDENT_NAME] = profile.studentName
            prefs[Keys.SCHOOL_NAME] = profile.schoolName
            prefs[Keys.DEFAULT_YEAR_LEVEL] = profile.defaultYearLevel
            prefs[Keys.DEFAULT_SECTION] = profile.defaultSection
            prefs[Keys.TERM_NAME] = profile.termName
            prefs[Keys.TERM_START_DATE] = profile.termStartDate
            prefs[Keys.TERM_END_DATE] = profile.termEndDate
        }
    }
}
