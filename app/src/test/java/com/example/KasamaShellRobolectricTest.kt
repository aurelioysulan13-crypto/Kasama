package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.ReminderPreferencesRepository
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.rules.TestRule
import org.junit.runner.RunWith
import org.junit.runners.model.Statement
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class KasamaShellRobolectricTest {

    private val preparePreferencesRule = TestRule { base, _ ->
        object : Statement() {
            override fun evaluate() {
                val context = ApplicationProvider.getApplicationContext<Context>()
                runBlocking {
                    ReminderPreferencesRepository(context).markPermissionPromptShown()
                }
                base.evaluate()
            }
        }
    }

    private val composeTestRule = createAndroidComposeRule<MainActivity>()

    @get:Rule
    val ruleChain: RuleChain = RuleChain.outerRule(preparePreferencesRule).around(composeTestRule)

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
