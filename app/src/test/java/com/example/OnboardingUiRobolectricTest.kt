package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.example.auth.AuthFormUiState
import com.example.data.remote.UserProfile
import com.example.data.remote.UserRole
import com.example.ui.screens.onboarding.AuthMode
import com.example.ui.screens.onboarding.AuthScreen
import com.example.ui.screens.onboarding.RoleSelectionScreen
import com.example.ui.screens.onboarding.SchoolSelectionScreen
import com.example.ui.screens.onboarding.WelcomeScreen
import com.example.ui.screens.teacher.TeacherPlaceholderShell
import com.example.ui.theme.KasamaTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class OnboardingUiRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun userRoleParsingHandlesStudentTeacherAndUnknown() {
        assertEquals(UserRole.STUDENT, UserRole.fromFirestore("student"))
        assertEquals(UserRole.TEACHER, UserRole.fromFirestore("TEACHER"))
        assertNull(UserRole.fromFirestore(""))
        assertNull(UserRole.fromFirestore("admin"))
    }

    @Test
    fun welcomeScreenTriggersGetStartedAndSignInCallbacks() {
        var started = false
        var signIn = false
        composeTestRule.setContent {
            KasamaTheme(darkTheme = false) {
                WelcomeScreen(
                    onGetStarted = { started = true },
                    onAlreadyHaveAccount = { signIn = true }
                )
            }
        }

        composeTestRule.onNodeWithTag("welcome_get_started_button")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()
        composeTestRule.onNodeWithTag("welcome_sign_in_button")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()
        assertEquals(true, started)
        assertEquals(true, signIn)
    }

    @Test
    fun authScreenSupportsSwitchingBetweenSignUpAndSignIn() {
        var submittedSignUpEmail: String? = null
        var submittedSignInEmail: String? = null
        composeTestRule.setContent {
            KasamaTheme(darkTheme = false) {
                AuthScreen(
                    initialMode = AuthMode.SIGN_UP,
                    formState = AuthFormUiState(),
                    onGoogleSignIn = {},
                    onEmailSignUp = { _, email, _, _ -> submittedSignUpEmail = email },
                    onEmailSignIn = { email, _ -> submittedSignInEmail = email },
                    onClearError = {},
                    onBack = {}
                )
            }
        }

        composeTestRule.onNodeWithTag("auth_google_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("auth_confirm_password_field").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("auth_email_field").performScrollTo().performTextInput("student@kasama.edu")
        composeTestRule.onNodeWithTag("auth_password_field").performScrollTo().performTextInput("secret123")
        composeTestRule.onNodeWithTag("auth_confirm_password_field").performScrollTo().performTextInput("secret123")
        composeTestRule.onNodeWithTag("auth_submit_button").performScrollTo().performClick()
        assertEquals("student@kasama.edu", submittedSignUpEmail)

        composeTestRule.onNodeWithTag("auth_segment_sign_in").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("auth_submit_button").performScrollTo().performClick()
        assertEquals("student@kasama.edu", submittedSignInEmail)
    }

    @Test
    fun roleSelectionRequiresSelectionBeforeContinue() {
        var confirmedRole: UserRole? = null
        composeTestRule.setContent {
            KasamaTheme(darkTheme = false) {
                RoleSelectionScreen(
                    displayName = "Alex",
                    email = "alex@kasama.edu",
                    isSaving = false,
                    errorMessage = null,
                    onConfirmRole = { confirmedRole = it },
                    onSignOut = {}
                )
            }
        }

        composeTestRule.onNodeWithTag("role_continue_button").assertIsNotEnabled()
        composeTestRule.onNodeWithTag("role_card_teacher").performClick()
        composeTestRule.onNodeWithTag("role_continue_button").assertIsEnabled().performClick()
        assertEquals(UserRole.TEACHER, confirmedRole)
    }

    @Test
    fun schoolSelectionSupportsSearchCustomAndSkip() {
        var savedSchool: String? = null
        var wasSkipped: Boolean? = null
        composeTestRule.setContent {
            KasamaTheme(darkTheme = false) {
                SchoolSelectionScreen(
                    roleLabel = "Student",
                    isSaving = false,
                    errorMessage = null,
                    onConfirmSchool = { school, skipped ->
                        savedSchool = school
                        wasSkipped = skipped
                    },
                    onSignOut = {}
                )
            }
        }

        composeTestRule.onNodeWithTag("school_continue_button").assertIsNotEnabled()
        composeTestRule.onNodeWithTag("school_search_field").performTextInput("Ateneo")
        composeTestRule.onNodeWithText("Ateneo de Manila University").assertIsDisplayed().performClick()
        composeTestRule.onNodeWithTag("school_continue_button").assertIsEnabled().performClick()
        assertEquals("Ateneo de Manila University", savedSchool)
        assertEquals(false, wasSkipped)

        composeTestRule.onNodeWithTag("school_custom_button").performClick()
        composeTestRule.onNodeWithTag("school_custom_field").performTextInput("Kasama Science High")
        composeTestRule.onNodeWithTag("school_continue_button").performClick()
        assertEquals("Kasama Science High", savedSchool)
        assertEquals(false, wasSkipped)

        composeTestRule.onNodeWithTag("school_skip_button").performClick()
        assertEquals("", savedSchool)
        assertEquals(true, wasSkipped)
    }

    @Test
    fun teacherPlaceholderShellShowsComingSoonOnEachTab() {
        var signedOut = false
        composeTestRule.setContent {
            KasamaTheme(darkTheme = false) {
                TeacherPlaceholderShell(
                    profile = UserProfile(
                        userId = "t1",
                        email = "teacher@kasama.edu",
                        displayName = "Prof. Santos",
                        role = "teacher",
                        school = "Ateneo de Manila University",
                        onboardingCompleted = true
                    ),
                    onSignOut = { signedOut = true }
                )
            }
        }

        composeTestRule.onNodeWithTag("teacher_coming_soon_card").assertIsDisplayed()
        composeTestRule.onNodeWithText("Coming soon").assertIsDisplayed()

        composeTestRule.onNodeWithTag("teacher_tab_attendance").performClick()
        composeTestRule.onNodeWithText("Coming soon").assertIsDisplayed()

        composeTestRule.onNodeWithTag("teacher_tab_work").performClick()
        composeTestRule.onNodeWithText("Coming soon").assertIsDisplayed()

        composeTestRule.onNodeWithTag("teacher_tab_grades").performClick()
        composeTestRule.onNodeWithText("Coming soon").assertIsDisplayed()

        composeTestRule.onNodeWithTag("teacher_tab_more").performClick()
        composeTestRule.onNodeWithText("Coming soon").assertIsDisplayed()
        composeTestRule.onNodeWithTag("teacher_sign_out_button").performClick()
        assertEquals(true, signedOut)
    }
}
