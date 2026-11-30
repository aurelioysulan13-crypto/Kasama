package com.example.ui.screens.onboarding

import androidx.compose.foundation.border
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.School
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.remote.UserRole
import com.example.ui.components.GlassBackdrop
import com.example.ui.components.GlassButton
import com.example.ui.components.GlassButtonStyle
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassIconButton
import com.example.ui.components.GlassTopBar
import com.example.ui.theme.GlassShapes
import com.example.ui.theme.LocalKasamaTheme
import com.example.ui.theme.glassDisc
import dev.chrisbanes.haze.hazeSource

@Composable
fun RoleSelectionScreen(
    displayName: String?,
    email: String?,
    isSaving: Boolean,
    errorMessage: String?,
    onConfirmRole: (UserRole) -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val theme = LocalKasamaTheme.current
    var selectedRole by rememberSaveable { mutableStateOf<UserRole?>(null) }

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
                title = "Choose your role",
                subtitle = displayName?.takeIf { it.isNotBlank() } ?: email,
                actions = {
                    GlassIconButton(
                        onClick = onSignOut,
                        contentDescription = "Sign out",
                        modifier = Modifier.testTag("role_sign_out_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.Logout,
                            contentDescription = null,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = "How will you use Kasama?",
                        style = MaterialTheme.typography.headlineMedium,
                        color = theme.textPrimary
                    )
                    Text(
                        text = "Select Student or Teacher before continuing. This determines your workspace.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = theme.textSecondary
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    RoleOptionCard(
                        title = "Student",
                        description = "Manage your class schedule, tasks, exams, notes, and study reviews.",
                        icon = Icons.Outlined.School,
                        selected = selectedRole == UserRole.STUDENT,
                        enabled = !isSaving,
                        onClick = { selectedRole = UserRole.STUDENT },
                        modifier = Modifier.testTag("role_card_student")
                    )

                    RoleOptionCard(
                        title = "Teacher",
                        description = "Prepare your teaching workspace for classes, attendance, work, and grades.",
                        icon = Icons.Outlined.MenuBook,
                        selected = selectedRole == UserRole.TEACHER,
                        enabled = !isSaving,
                        onClick = { selectedRole = UserRole.TEACHER },
                        modifier = Modifier.testTag("role_card_teacher")
                    )

                    if (errorMessage != null) {
                        Text(
                            text = errorMessage,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.testTag("role_error_text")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                GlassButton(
                    onClick = { selectedRole?.let(onConfirmRole) },
                    style = GlassButtonStyle.Primary,
                    enabled = selectedRole != null && !isSaving,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("role_continue_button")
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = theme.accentColor,
                            strokeWidth = 2.dp
                        )
                        Text("Saving role...")
                    } else {
                        Text("Continue")
                    }
                }
            }
        }
    }
}

@Composable
private fun RoleOptionCard(
    title: String,
    description: String,
    icon: ImageVector,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val theme = LocalKasamaTheme.current
    GlassCard(
        onClick = { if (enabled) onClick() },
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (selected) {
                    Modifier.border(
                        width = 1.5.dp,
                        color = theme.accentColor.copy(alpha = 0.8f),
                        shape = GlassShapes.Card
                    )
                } else {
                    Modifier
                }
            )
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .glassDisc(
                        dark = theme.dark,
                        accentTint = if (selected) theme.accentColor else null
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) theme.accentColor else theme.textSecondary,
                    modifier = Modifier.size(24.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = theme.textPrimary
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = theme.textSecondary
                )
            }
            if (selected) {
                Icon(
                    imageVector = Icons.Outlined.CheckCircle,
                    contentDescription = "Selected",
                    tint = theme.accentColor,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}
