package com.example.navigation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.auth.AuthSessionState
import com.example.auth.AuthViewModel
import com.example.data.remote.UserRole
import com.example.ui.components.GlassBackdrop
import com.example.ui.components.GlassButton
import com.example.ui.components.GlassButtonStyle
import com.example.ui.components.GlassCard
import com.example.ui.screens.onboarding.AuthMode
import com.example.ui.screens.onboarding.AuthScreen
import com.example.ui.screens.onboarding.RoleSelectionScreen
import com.example.ui.screens.onboarding.SchoolSelectionScreen
import com.example.ui.screens.onboarding.WelcomeScreen
import com.example.ui.screens.teacher.TeacherPlaceholderShell
import com.example.ui.theme.LocalKasamaTheme
import dev.chrisbanes.haze.hazeSource

private enum class UnauthenticatedStep {
    WELCOME,
    AUTH
}

@Composable
fun KasamaRoot(
    modifier: Modifier = Modifier,
    openTodaySignal: Int = 0,
    openTasksSignal: Int = 0,
    openExamsSignal: Int = 0,
    openStudyTimerSignal: Int = 0
) {
    val context = LocalContext.current
    val authViewModel: AuthViewModel = viewModel(
        factory = remember(context) { AuthViewModel.factory(context) }
    )
    val sessionState by authViewModel.sessionState.collectAsStateWithLifecycle()
    val formState by authViewModel.formState.collectAsStateWithLifecycle()

    var unauthStep by rememberSaveable { mutableStateOf(UnauthenticatedStep.WELCOME) }
    var authInitialMode by rememberSaveable { mutableStateOf(AuthMode.SIGN_UP) }

    when (val state = sessionState) {
        AuthSessionState.Loading -> {
            AuthSessionStatusScreen(
                title = "Checking your account",
                message = "Restoring your Kasama session…",
                isLoading = true,
                modifier = modifier
            )
        }

        AuthSessionState.Unauthenticated -> {
            when (unauthStep) {
                UnauthenticatedStep.WELCOME -> {
                    WelcomeScreen(
                        onGetStarted = {
                            authViewModel.clearAuthError()
                            authInitialMode = AuthMode.SIGN_UP
                            unauthStep = UnauthenticatedStep.AUTH
                        },
                        onAlreadyHaveAccount = {
                            authViewModel.clearAuthError()
                            authInitialMode = AuthMode.SIGN_IN
                            unauthStep = UnauthenticatedStep.AUTH
                        },
                        modifier = modifier
                    )
                }

                UnauthenticatedStep.AUTH -> {
                    AuthScreen(
                        initialMode = authInitialMode,
                        formState = formState,
                        onGoogleSignIn = { authViewModel.signInWithGoogle(context) },
                        onEmailSignUp = authViewModel::signUpWithEmail,
                        onEmailSignIn = authViewModel::signInWithEmail,
                        onClearError = authViewModel::clearAuthError,
                        onBack = {
                            authViewModel.clearAuthError()
                            unauthStep = UnauthenticatedStep.WELCOME
                        },
                        modifier = modifier
                    )
                }
            }
        }

        is AuthSessionState.NeedsRole -> {
            key(state.uid) {
                RoleSelectionScreen(
                    displayName = state.displayName,
                    email = state.email,
                    isSaving = formState.isProfileSaving,
                    errorMessage = formState.profileErrorMessage,
                    onConfirmRole = authViewModel::selectRole,
                    onSignOut = {
                        unauthStep = UnauthenticatedStep.WELCOME
                        authViewModel.signOut(context)
                    },
                    modifier = modifier
                )
            }
        }

        is AuthSessionState.NeedsSchool -> {
            key(state.uid) {
                val roleLabel = state.profile.parsedRole?.label ?: "Account"
                SchoolSelectionScreen(
                    roleLabel = roleLabel,
                    isSaving = formState.isProfileSaving,
                    errorMessage = formState.profileErrorMessage,
                    onConfirmSchool = authViewModel::selectSchool,
                    onSignOut = {
                        unauthStep = UnauthenticatedStep.WELCOME
                        authViewModel.signOut(context)
                    },
                    modifier = modifier
                )
            }
        }

        is AuthSessionState.Error -> {
            AuthSessionStatusScreen(
                title = "Couldn't load profile",
                message = state.message,
                isLoading = false,
                onRetry = authViewModel::retryProfileLoad,
                onSignOut = {
                    unauthStep = UnauthenticatedStep.WELCOME
                    authViewModel.signOut(context)
                },
                modifier = modifier
            )
        }

        is AuthSessionState.Ready -> {
            key(state.uid) {
                when (state.profile.parsedRole) {
                    UserRole.TEACHER -> {
                        TeacherPlaceholderShell(
                            profile = state.profile,
                            onSignOut = {
                                unauthStep = UnauthenticatedStep.WELCOME
                                authViewModel.signOut(context)
                            },
                            modifier = modifier
                        )
                    }

                    UserRole.STUDENT, null -> {
                        KasamaAppShell(
                            modifier = modifier,
                            openTodaySignal = openTodaySignal,
                            openTasksSignal = openTasksSignal,
                            openExamsSignal = openExamsSignal,
                            openStudyTimerSignal = openStudyTimerSignal,
                            accountEmail = state.profile.email,
                            accountSchool = state.profile.school.takeIf { it.isNotBlank() },
                            onSignOut = {
                                unauthStep = UnauthenticatedStep.WELCOME
                                authViewModel.signOut(context)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AuthSessionStatusScreen(
    title: String,
    message: String,
    isLoading: Boolean,
    modifier: Modifier = Modifier,
    onRetry: (() -> Unit)? = null,
    onSignOut: (() -> Unit)? = null
) {
    val theme = LocalKasamaTheme.current

    Box(modifier = modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .hazeSource(state = theme.hazeState)
        ) {
            GlassBackdrop()
        }

        GlassCard(
            modifier = Modifier
                .align(Alignment.Center)
                .widthIn(max = 460.dp)
                .padding(horizontal = 24.dp)
                .testTag(if (isLoading) "auth_loading_card" else "auth_error_card")
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(28.dp),
                        color = theme.accentColor,
                        strokeWidth = 2.5.dp
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = theme.textPrimary
                )
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = theme.textSecondary
                )
                if (!isLoading && (onRetry != null || onSignOut != null)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (onSignOut != null) {
                            GlassButton(
                                onClick = onSignOut,
                                style = GlassButtonStyle.Secondary,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("auth_error_sign_out_button")
                            ) {
                                Text("Sign out")
                            }
                        }
                        if (onRetry != null) {
                            GlassButton(
                                onClick = onRetry,
                                style = GlassButtonStyle.Primary,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("auth_retry_button")
                            ) {
                                Text("Retry")
                            }
                        }
                    }
                }
            }
        }
    }
}
