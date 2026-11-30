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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Apartment
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.auth.PopularSchools
import com.example.ui.components.GlassBackdrop
import com.example.ui.components.GlassButton
import com.example.ui.components.GlassButtonStyle
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassIconButton
import com.example.ui.components.GlassTextField
import com.example.ui.components.GlassTopBar
import com.example.ui.theme.GlassShapes
import com.example.ui.theme.LocalKasamaTheme
import com.example.ui.theme.glassDisc
import dev.chrisbanes.haze.hazeSource

@Composable
fun SchoolSelectionScreen(
    roleLabel: String,
    isSaving: Boolean,
    errorMessage: String?,
    onConfirmSchool: (school: String, skipped: Boolean) -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val theme = LocalKasamaTheme.current
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedSchool by rememberSaveable { mutableStateOf<String?>(null) }
    var useCustomSchool by rememberSaveable { mutableStateOf(false) }
    var customSchoolName by rememberSaveable { mutableStateOf("") }

    val filteredSchools = remember(searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) {
            PopularSchools.list
        } else {
            PopularSchools.list.filter {
                it.name.contains(q, ignoreCase = true) ||
                    it.subtitle.contains(q, ignoreCase = true)
            }
        }
    }

    val chosenSchool = if (useCustomSchool) customSchoolName.trim() else selectedSchool.orEmpty()
    val canContinue = chosenSchool.isNotBlank() && !isSaving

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
                title = "Select your school",
                subtitle = "$roleLabel setup",
                actions = {
                    GlassIconButton(
                        onClick = onSignOut,
                        contentDescription = "Sign out",
                        modifier = Modifier.testTag("school_sign_out_button")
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
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                GlassTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = "Search popular schools",
                    accessibilityLabel = "Search popular schools",
                    enabled = !isSaving,
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    trailingIcon = if (searchQuery.isNotEmpty()) {
                        {
                            IconButton(
                                onClick = { searchQuery = "" },
                                modifier = Modifier.size(24.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = "Clear search",
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    } else null,
                    modifier = Modifier.testTag("school_search_field")
                )

                GlassCard(
                    onClick = {
                        if (!isSaving) {
                            useCustomSchool = !useCustomSchool
                            if (useCustomSchool && customSchoolName.isBlank() && filteredSchools.isEmpty() && searchQuery.isNotBlank()) {
                                customSchoolName = searchQuery.trim()
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(
                            if (useCustomSchool) {
                                Modifier.border(
                                    width = 1.5.dp,
                                    color = theme.accentColor.copy(alpha = 0.8f),
                                    shape = GlassShapes.Card
                                )
                            } else {
                                Modifier
                            }
                        )
                        .testTag("school_custom_button")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .glassDisc(
                                    dark = theme.dark,
                                    accentTint = if (useCustomSchool) theme.accentColor else null
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Edit,
                                contentDescription = null,
                                tint = if (useCustomSchool) theme.accentColor else theme.textSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Use a custom school",
                                style = MaterialTheme.typography.titleMedium,
                                color = theme.textPrimary
                            )
                            Text(
                                text = "Enter any school, college, or academy name",
                                style = MaterialTheme.typography.bodySmall,
                                color = theme.textSecondary
                            )
                        }
                        if (useCustomSchool) {
                            Icon(
                                imageVector = Icons.Outlined.CheckCircle,
                                contentDescription = "Custom school active",
                                tint = theme.accentColor,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    if (useCustomSchool) {
                        Spacer(modifier = Modifier.height(12.dp))
                        GlassTextField(
                            value = customSchoolName,
                            onValueChange = { customSchoolName = it },
                            placeholder = "Enter your school name",
                            accessibilityLabel = "Custom school name",
                            enabled = !isSaving,
                            modifier = Modifier.testTag("school_custom_field")
                        )
                    }
                }

                Text(
                    text = "Popular schools",
                    style = MaterialTheme.typography.labelLarge,
                    color = theme.textSecondary,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )

                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (filteredSchools.isEmpty()) {
                        item(key = "no_school_matches") {
                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = "No matching schools in the list. Tap \"Use a custom school\" above to add yours.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = theme.textSecondary
                                )
                            }
                        }
                    } else {
                        itemsIndexed(
                            items = filteredSchools,
                            key = { _, item -> item.name }
                        ) { index, school ->
                            val isSelected = !useCustomSchool && selectedSchool == school.name
                            GlassCard(
                                onClick = {
                                    if (!isSaving) {
                                        useCustomSchool = false
                                        selectedSchool = school.name
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .then(
                                        if (isSelected) {
                                            Modifier.border(
                                                width = 1.5.dp,
                                                color = theme.accentColor.copy(alpha = 0.8f),
                                                shape = GlassShapes.Card
                                            )
                                        } else {
                                            Modifier
                                        }
                                    )
                                    .testTag("school_option_$index")
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .glassDisc(
                                                dark = theme.dark,
                                                accentTint = if (isSelected) theme.accentColor else null
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Apartment,
                                            contentDescription = null,
                                            tint = if (isSelected) theme.accentColor else theme.textSecondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = school.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = theme.textPrimary
                                        )
                                        Text(
                                            text = school.subtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = theme.textSecondary
                                        )
                                    }
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Outlined.CheckCircle,
                                            contentDescription = "Selected",
                                            tint = theme.accentColor,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (errorMessage != null) {
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.testTag("school_error_text")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    GlassButton(
                        onClick = { onConfirmSchool("", true) },
                        style = GlassButtonStyle.Secondary,
                        enabled = !isSaving,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("school_skip_button")
                    ) {
                        Text("Set up later")
                    }

                    GlassButton(
                        onClick = { onConfirmSchool(chosenSchool, false) },
                        style = GlassButtonStyle.Primary,
                        enabled = canContinue,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("school_continue_button")
                    ) {
                        if (isSaving) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = theme.accentColor,
                                strokeWidth = 2.dp
                            )
                            Text("Saving...")
                        } else {
                            Text("Continue")
                        }
                    }
                }
            }
        }
    }
}
