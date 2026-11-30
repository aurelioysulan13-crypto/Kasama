package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.google.firebase.FirebaseApp
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.tasks.await
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class KasamaShellRobolectricTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        runCatching { FirebaseApp.initializeApp(context) }
        runBlocking {
            val auth = Firebase.auth
            try {
                auth.signInAnonymously().await()
            } catch (_: Exception) {}
            val user = auth.currentUser
            if (user != null) {
                val databaseId = context.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                runCatching {
                    db.collection("users").document(user.uid).set(
                        mapOf(
                            "userId" to user.uid,
                            "email" to "test@kasama.edu",
                            "displayName" to "Test Student",
                            "role" to "student",
                            "school" to "Test University",
                            "schoolSetupSkipped" to false,
                            "onboardingCompleted" to true,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
        }
    }

    @Test
    fun tabsNavigateAndMoreShowsDesignPreview() {
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("today_greeting").assertIsDisplayed()
        composeTestRule.onNodeWithTag("today_hero_card").assertIsDisplayed()

        composeTestRule.onNodeWithTag("nav_tab_schedule").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("schedule_empty_card").assertIsDisplayed()

        composeTestRule.onNodeWithTag("nav_tab_tasks").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("tasks_placeholder_card").assertIsDisplayed()

        composeTestRule.onNodeWithTag("nav_tab_notes").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("notes_placeholder_card").assertIsDisplayed()

        composeTestRule.onNodeWithTag("nav_tab_more").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("more_placeholder_card").assertIsDisplayed()
        composeTestRule.onNodeWithText("Design preview").assertIsDisplayed()

        // Scroll to and open GlassSheet
        composeTestRule.onNodeWithTag("preview_open_sheet_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("preview_sheet_done_button").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()

        // Open GlassDialog
        composeTestRule.onNodeWithTag("preview_open_dialog_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("preview_dialog_close_button").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
    }
}
