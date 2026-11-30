package com.example.ui.screens

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.GlassButton
import com.example.ui.components.GlassButtonStyle
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassChip
import com.example.ui.components.GlassDialog
import com.example.ui.components.GlassIconButton
import com.example.ui.components.GlassSheet
import com.example.ui.components.GlassSwitch
import com.example.ui.components.GlassTextField
import com.example.ui.components.GlassTopBar
import com.example.ui.theme.GlassShapes
import com.example.ui.theme.LocalKasamaTheme
import com.example.ui.theme.glassDisc
import com.example.ui.theme.glassRim

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MoreScreen(
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
    onOpenReminders: () -> Unit = {},
    accountEmail: String? = null,
    accountSchool: String? = null,
    onSignOut: (() -> Unit)? = null
) {
    val theme = LocalKasamaTheme.current
    var textInput by remember { mutableStateOf("") }
    var selectedChip by remember { mutableStateOf("Schedule") }
    var switchChecked by remember { mutableStateOf(true) }
    var showSheet by remember { mutableStateOf(false) }
    var showDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(key = "more_settings_header") {
            Text(
                text = "Settings",
                style = MaterialTheme.typography.titleLarge,
                color = theme.textPrimary,
                modifier = Modifier
                    .animateItem()
                    .padding(horizontal = 4.dp)
                    .semantics { heading() }
            )
        }

        item(key = "more_reminders_item") {
            GlassCard(
                onClick = onOpenReminders,
                modifier = Modifier
                    .animateItem()
                    .testTag("more_reminders_button")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .glassDisc(dark = theme.dark),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.NotificationsActive,
                            contentDescription = null,
                            tint = theme.accentColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    androidx.compose.foundation.layout.Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Reminders",
                            style = MaterialTheme.typography.titleMedium,
                            color = theme.textPrimary
                        )
                        Text(
                            text = "Class alerts, daily summary, quiet days & holidays",
                            style = MaterialTheme.typography.bodySmall,
                            color = theme.textSecondary
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                        contentDescription = null,
                        tint = theme.textSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        if (onSignOut != null) {
            item(key = "more_account_item") {
                GlassCard(
                    modifier = Modifier
                        .animateItem()
                        .testTag("more_account_card")
                ) {
                    androidx.compose.foundation.layout.Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .glassDisc(dark = theme.dark),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Person,
                                    contentDescription = null,
                                    tint = theme.accentColor,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            androidx.compose.foundation.layout.Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = accountEmail?.takeIf { it.isNotBlank() } ?: "Signed-in account",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = theme.textPrimary
                                )
                                Text(
                                    text = accountSchool?.takeIf { it.isNotBlank() } ?: "Student",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = theme.textSecondary
                                )
                            }
                            GlassChip(
                                label = "Student",
                                selected = true,
                                onClick = {}
                            )
                        }
                        GlassButton(
                            onClick = onSignOut,
                            style = GlassButtonStyle.Secondary,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("student_sign_out_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.Logout,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Text("Sign out")
                        }
                    }
                }
            }
        }

        item(key = "more_placeholder") {
            GlassCard(
                modifier = Modifier
                    .animateItem()
                    .testTag("more_placeholder_card")
            ) {
                Text(
                    text = stringResource(R.string.coming_next_stage),
                    style = MaterialTheme.typography.titleLarge,
                    color = theme.textPrimary
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Appearance preferences, local backup, and additional settings will appear here.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = theme.textSecondary
                )
            }
        }

        item(key = "design_preview_header") {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.design_preview_header),
                style = MaterialTheme.typography.titleLarge,
                color = theme.textPrimary,
                modifier = Modifier
                    .animateItem()
                    .padding(horizontal = 4.dp)
                    .semantics { heading() }
            )
        }

        // 1. GlassTopBar preview
        item(key = "preview_topbar") {
            Box(
                modifier = Modifier
                    .animateItem()
                    .fillMaxWidth()
                    .clip(GlassShapes.Card)
                    .border(0.75.dp, glassRim(theme.dark), GlassShapes.Card)
            ) {
                GlassTopBar(
                    title = "GlassTopBar",
                    subtitle = "20 dp backdrop blur + hairline rim",
                    includeStatusBarPadding = false
                )
            }
        }

        // 2. GlassCard preview
        item(key = "preview_card") {
            GlassCard(
                modifier = Modifier
                    .animateItem()
                    .testTag("preview_glass_card"),
                onClick = {}
            ) {
                Text(
                    text = stringResource(R.string.preview_card_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = theme.textPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.preview_card_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = theme.textSecondary
                )
            }
        }

        // 3. GlassButton (Primary accent-glass & Secondary glass)
        item(key = "preview_buttons") {
            Row(
                modifier = Modifier
                    .animateItem()
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                GlassButton(
                    onClick = {},
                    style = GlassButtonStyle.Primary,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("preview_primary_button")
                ) {
                    Text(text = stringResource(R.string.preview_button_primary))
                }
                GlassButton(
                    onClick = {},
                    style = GlassButtonStyle.Secondary,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("preview_secondary_button")
                ) {
                    Text(text = stringResource(R.string.preview_button_secondary))
                }
            }
        }

        // 4. GlassIconButton (circular glass disc)
        item(key = "preview_icon_buttons") {
            GlassCard(modifier = Modifier.animateItem()) {
                Text(
                    text = "GlassIconButton",
                    style = MaterialTheme.typography.bodySmall,
                    color = theme.textSecondary
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GlassIconButton(
                        onClick = {},
                        contentDescription = "Add item",
                        accentTinted = true,
                        modifier = Modifier.testTag("preview_icon_button_accent")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    GlassIconButton(
                        onClick = {},
                        contentDescription = "Search",
                        modifier = Modifier.testTag("preview_icon_button_search")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    GlassIconButton(
                        onClick = {},
                        contentDescription = "Filters",
                        modifier = Modifier.testTag("preview_icon_button_tune")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Tune,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        // 5. GlassTextField
        item(key = "preview_text_field") {
            GlassTextField(
                value = textInput,
                onValueChange = { textInput = it },
                placeholder = stringResource(R.string.preview_textfield_placeholder),
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                },
                modifier = Modifier
                    .animateItem()
                    .testTag("preview_text_field")
            )
        }

        // 6. GlassChip (pill)
        item(key = "preview_chips") {
            FlowRow(
                modifier = Modifier
                    .animateItem()
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("Schedule", "Exams", "Review").forEach { chip ->
                    GlassChip(
                        label = chip,
                        selected = selectedChip == chip,
                        onClick = { selectedChip = chip },
                        modifier = Modifier.testTag("preview_chip_${chip.lowercase()}")
                    )
                }
            }
        }

        // 7. GlassSwitch
        item(key = "preview_switch") {
            GlassCard(modifier = Modifier.animateItem()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.preview_switch_label),
                        style = MaterialTheme.typography.bodyLarge,
                        color = theme.textPrimary
                    )
                    GlassSwitch(
                        checked = switchChecked,
                        onCheckedChange = { switchChecked = it },
                        accessibilityLabel = stringResource(R.string.preview_switch_label),
                        modifier = Modifier.testTag("preview_switch")
                    )
                }
            }
        }

        // 8 & 9. GlassSheet & GlassDialog triggers
        item(key = "preview_overlays") {
            Row(
                modifier = Modifier
                    .animateItem()
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                GlassButton(
                    onClick = { showSheet = true },
                    style = GlassButtonStyle.Secondary,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("preview_open_sheet_button")
                ) {
                    Text(text = stringResource(R.string.preview_open_sheet))
                }
                GlassButton(
                    onClick = { showDialog = true },
                    style = GlassButtonStyle.Secondary,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("preview_open_dialog_button")
                ) {
                    Text(text = stringResource(R.string.preview_open_dialog))
                }
            }
        }
    }

    GlassSheet(
        visible = showSheet,
        onDismissRequest = { showSheet = false },
        title = stringResource(R.string.preview_sheet_title)
    ) {
        Text(
            text = stringResource(R.string.preview_sheet_body),
            style = MaterialTheme.typography.bodyLarge,
            color = theme.textSecondary
        )
        Spacer(modifier = Modifier.height(20.dp))
        GlassButton(
            onClick = { showSheet = false },
            style = GlassButtonStyle.Primary,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("preview_sheet_done_button")
        ) {
            Text(text = stringResource(R.string.preview_sheet_done))
        }
    }

    GlassDialog(
        visible = showDialog,
        onDismissRequest = { showDialog = false },
        title = stringResource(R.string.preview_dialog_title)
    ) {
        Text(
            text = stringResource(R.string.preview_dialog_body),
            style = MaterialTheme.typography.bodyLarge,
            color = theme.textSecondary
        )
        Spacer(modifier = Modifier.height(20.dp))
        GlassButton(
            onClick = { showDialog = false },
            style = GlassButtonStyle.Primary,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("preview_dialog_close_button")
        ) {
            Text(text = stringResource(R.string.preview_dialog_close))
        }
    }
}
