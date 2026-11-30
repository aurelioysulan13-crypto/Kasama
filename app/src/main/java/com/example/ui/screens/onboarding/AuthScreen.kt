package com.example.ui.screens.onboarding

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.auth.AuthFormUiState
import com.example.ui.components.GlassBackdrop
import com.example.ui.components.GlassButton
import com.example.ui.components.GlassButtonStyle
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassIconButton
import com.example.ui.components.GlassSegmentOption
import com.example.ui.components.GlassSegmentedControl
import com.example.ui.components.GlassTextField
import com.example.ui.components.GlassTopBar
import com.example.ui.theme.LocalKasamaTheme
import dev.chrisbanes.haze.hazeSource

enum class AuthMode {
    SIGN_UP,
    SIGN_IN
}

@Composable
fun AuthScreen(
    initialMode: AuthMode,
    formState: AuthFormUiState,
    onGoogleSignIn: () -> Unit,
    onEmailSignUp: (name: String, email: String, password: String, confirmPassword: String) -> Unit,
    onEmailSignIn: (email: String, password: String) -> Unit,
    onClearError: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val theme = LocalKasamaTheme.current
    LocalContext.current

    var mode by rememberSaveable(initialMode) { mutableStateOf(initialMode) }
    var name by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var confirmPassword by rememberSaveable { mutableStateOf("") }
    var passwordVisible by rememberSaveable { mutableStateOf(false) }

    val segmentOptions = remember {
        listOf(
            GlassSegmentOption(AuthMode.SIGN_UP, "Create account", "auth_segment_sign_up"),
            GlassSegmentOption(AuthMode.SIGN_IN, "Sign in", "auth_segment_sign_in")
        )
    }

    Box(modifier = modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .hazeSource(state = theme.hazeState)
        ) {
            GlassBackdrop()
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .align(Alignment.TopCenter)
        ) {
            GlassTopBar(
                title = if (mode == AuthMode.SIGN_UP) "Create account" else "Sign in",
                navigationIcon = {
                    GlassIconButton(
                        onClick = onBack,
                        contentDescription = "Back to welcome",
                        modifier = Modifier.testTag("auth_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                GlassSegmentedControl(
                    options = segmentOptions,
                    selectedValue = mode,
                    enabled = !formState.isAuthSubmitting,
                    onSelect = { selected ->
                        mode = selected
                        onClearError()
                    }
                )

                GlassButton(
                    onClick = onGoogleSignIn,
                    style = GlassButtonStyle.Secondary,
                    enabled = !formState.isAuthSubmitting,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("auth_google_button")
                ) {
                    if (formState.isAuthSubmitting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = theme.accentColor,
                            strokeWidth = 2.dp
                        )
                        Text("Connecting...")
                    } else {
                        Icon(
                            imageVector = Icons.Outlined.AccountCircle,
                            contentDescription = null,
                            tint = theme.accentColor,
                            modifier = Modifier.size(20.dp)
                        )
                        Text("Continue with Google")
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    HorizontalDivider(
                        modifier = Modifier.weight(1f),
                        color = theme.textSecondary.copy(alpha = 0.2f)
                    )
                    Text(
                        text = "or with email",
                        style = MaterialTheme.typography.bodySmall,
                        color = theme.textSecondary
                    )
                    HorizontalDivider(
                        modifier = Modifier.weight(1f),
                        color = theme.textSecondary.copy(alpha = 0.2f)
                    )
                }

                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        if (mode == AuthMode.SIGN_UP) {
                            GlassTextField(
                                value = name,
                                onValueChange = {
                                    name = it
                                    onClearError()
                                },
                                placeholder = "Full name (optional)",
                                accessibilityLabel = "Full name",
                                enabled = !formState.isAuthSubmitting,
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Text,
                                    imeAction = ImeAction.Next
                                ),
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Outlined.Person,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                modifier = Modifier.testTag("auth_name_field")
                            )
                        }

                        GlassTextField(
                            value = email,
                            onValueChange = {
                                email = it
                                onClearError()
                            },
                            placeholder = "Email address",
                            accessibilityLabel = "Email address",
                            enabled = !formState.isAuthSubmitting,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Email,
                                imeAction = ImeAction.Next
                            ),
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.Email,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            modifier = Modifier.testTag("auth_email_field")
                        )

                        GlassTextField(
                            value = password,
                            onValueChange = {
                                password = it
                                onClearError()
                            },
                            placeholder = if (mode == AuthMode.SIGN_UP) {
                                "Password (min. 6 characters)"
                            } else {
                                "Password"
                            },
                            accessibilityLabel = "Password",
                            enabled = !formState.isAuthSubmitting,
                            visualTransformation = if (passwordVisible) {
                                VisualTransformation.None
                            } else {
                                PasswordVisualTransformation()
                            },
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Password,
                                imeAction = if (mode == AuthMode.SIGN_UP) ImeAction.Next else ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    if (mode == AuthMode.SIGN_IN && !formState.isAuthSubmitting) {
                                        onEmailSignIn(email, password)
                                    }
                                }
                            ),
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.Lock,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            trailingIcon = {
                                IconButton(
                                    onClick = { passwordVisible = !passwordVisible },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        imageVector = if (passwordVisible) {
                                            Icons.Outlined.VisibilityOff
                                        } else {
                                            Icons.Outlined.Visibility
                                        },
                                        contentDescription = if (passwordVisible) {
                                            "Hide password"
                                        } else {
                                            "Show password"
                                        },
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            },
                            modifier = Modifier.testTag("auth_password_field")
                        )

                        if (mode == AuthMode.SIGN_UP) {
                            GlassTextField(
                                value = confirmPassword,
                                onValueChange = {
                                    confirmPassword = it
                                    onClearError()
                                },
                                placeholder = "Confirm password",
                                accessibilityLabel = "Confirm password",
                                enabled = !formState.isAuthSubmitting,
                                visualTransformation = if (passwordVisible) {
                                    VisualTransformation.None
                                } else {
                                    PasswordVisualTransformation()
                                },
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Password,
                                    imeAction = ImeAction.Done
                                ),
                                keyboardActions = KeyboardActions(
                                    onDone = {
                                        if (!formState.isAuthSubmitting) {
                                            onEmailSignUp(name, email, password, confirmPassword)
                                        }
                                    }
                                ),
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Outlined.Lock,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                modifier = Modifier.testTag("auth_confirm_password_field")
                            )
                        }

                        if (formState.authErrorMessage != null) {
                            Text(
                                text = formState.authErrorMessage,
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.testTag("auth_error_text")
                            )
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        GlassButton(
                            onClick = {
                                if (mode == AuthMode.SIGN_UP) {
                                    onEmailSignUp(name, email, password, confirmPassword)
                                } else {
                                    onEmailSignIn(email, password)
                                }
                            },
                            style = GlassButtonStyle.Primary,
                            enabled = !formState.isAuthSubmitting,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("auth_submit_button")
                        ) {
                            if (formState.isAuthSubmitting) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = theme.accentColor,
                                    strokeWidth = 2.dp
                                )
                            }
                            Text(
                                if (mode == AuthMode.SIGN_UP) "Create account" else "Sign in"
                            )
                        }
                    }
                }
            }
        }
    }
}
