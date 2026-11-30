package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.HolidayEntity
import com.example.notifications.NotificationChannels
import com.example.ui.components.GlassButton
import com.example.ui.components.GlassButtonStyle
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassChip
import com.example.ui.components.GlassDatePickerSheet
import com.example.ui.components.GlassIconButton
import com.example.ui.components.GlassSegmentOption
import com.example.ui.components.GlassSegmentedControl
import com.example.ui.components.GlassSheet
import com.example.ui.components.GlassSnackbar
import com.example.ui.components.GlassSwitch
import com.example.ui.components.GlassTextField
import com.example.ui.components.GlassTimePickerSheet
import com.example.ui.theme.GlassShapes
import com.example.ui.theme.KasamaMotion
import com.example.ui.theme.LocalKasamaTheme
import com.example.ui.theme.glassDisc
import com.example.ui.theme.glassTile
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RemindersScreen(
    viewModel: RemindersViewModel,
    contentPadding: PaddingValues,
    bottomBarHeightPadding: androidx.compose.ui.unit.Dp,
    modifier: Modifier = Modifier
) {
    val theme = LocalKasamaTheme.current
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val holidays by viewModel.holidays.collectAsStateWithLifecycle()

    var hasNotificationPermission by remember {
        mutableStateOf(NotificationChannels.hasNotificationPermission(context))
    }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasNotificationPermission = NotificationChannels.hasNotificationPermission(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var showRationaleSheet by remember { mutableStateOf(false) }
    var showDailyTimePicker by remember { mutableStateOf(false) }
    var showAddHolidaySheet by remember { mutableStateOf(false) }
    var showHolidayDatePicker by remember { mutableStateOf(false) }
    var holidayNameInput by remember { mutableStateOf("") }
    var holidayDateInput by remember { mutableStateOf(LocalDate.now()) }
    var feedbackMessage by remember { mutableStateOf<String?>(null) }

    androidx.compose.runtime.LaunchedEffect(feedbackMessage) {
        if (feedbackMessage != null) {
            kotlinx.coroutines.delay(3_000)
            feedbackMessage = null
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotificationPermission = granted
        if (granted) {
            viewModel.sendTestNotification()
            feedbackMessage = "Test notification sent"
        } else {
            feedbackMessage = "Notifications are off in system settings"
        }
    }

    val leadOptions = remember {
        listOf(
            GlassSegmentOption(5, "5 min", "lead_option_5"),
            GlassSegmentOption(10, "10 min", "lead_option_10"),
            GlassSegmentOption(15, "15 min", "lead_option_15"),
            GlassSegmentOption(30, "30 min", "lead_option_30")
        )
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = contentPadding,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (!hasNotificationPermission) {
                item(key = "reminders_permission_banner") {
                    GlassCard(
                        modifier = Modifier
                            .animateItem()
                            .testTag("reminders_permission_banner")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .glassDisc(dark = theme.dark),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.NotificationsOff,
                                    contentDescription = null,
                                    tint = theme.accentColor,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "Notifications are off",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = theme.textPrimary
                                )
                                Text(
                                    text = "Enable permission so Kasama can notify you before classes start.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = theme.textSecondary
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        GlassButton(
                            onClick = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !prefs.hasShownPermissionPrompt) {
                                    showRationaleSheet = true
                                } else {
                                    context.startActivity(
                                        NotificationChannels.buildAppNotificationSettingsIntent(context)
                                    )
                                }
                            },
                            style = GlassButtonStyle.Primary,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("reminders_enable_notifications_button")
                        ) {
                            Text(
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !prefs.hasShownPermissionPrompt) {
                                    "Allow notifications"
                                } else {
                                    "Open settings"
                                }
                            )
                        }
                    }
                }
            }

            // Class reminders + Remind me lead time
            item(key = "class_reminders_card") {
                GlassCard(
                    modifier = Modifier
                        .animateItem()
                        .testTag("class_reminders_card")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "Class reminders",
                                style = MaterialTheme.typography.titleMedium,
                                color = theme.textPrimary
                            )
                            Text(
                                text = "Notify before every scheduled class",
                                style = MaterialTheme.typography.bodySmall,
                                color = theme.textSecondary
                            )
                        }
                        GlassSwitch(
                            checked = prefs.classRemindersEnabled,
                            onCheckedChange = viewModel::setClassRemindersEnabled,
                            accessibilityLabel = "Class reminders",
                            modifier = Modifier.testTag("switch_class_reminders")
                        )
                    }

                    AnimatedVisibility(
                        visible = prefs.classRemindersEnabled,
                        enter = expandVertically(KasamaMotion.openTween()) + fadeIn(KasamaMotion.openTween()),
                        exit = shrinkVertically(KasamaMotion.closeTween()) + fadeOut(KasamaMotion.closeTween())
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Remind me",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = theme.textSecondary
                            )
                            GlassSegmentedControl(
                                options = leadOptions,
                                selectedValue = prefs.leadMinutes,
                                onSelect = viewModel::setLeadMinutes,
                                modifier = Modifier.testTag("remind_me_segmented_control")
                            )
                        }
                    }
                }
            }

            // Daily summary toggle + time picker
            item(key = "daily_summary_card") {
                GlassCard(
                    modifier = Modifier
                        .animateItem()
                        .testTag("daily_summary_card")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "Daily summary",
                                style = MaterialTheme.typography.titleMedium,
                                color = theme.textPrimary
                            )
                            Text(
                                text = "One morning notification listing today's classes",
                                style = MaterialTheme.typography.bodySmall,
                                color = theme.textSecondary
                            )
                        }
                        GlassSwitch(
                            checked = prefs.dailySummaryEnabled,
                            onCheckedChange = viewModel::setDailySummaryEnabled,
                            accessibilityLabel = "Daily summary",
                            modifier = Modifier.testTag("switch_daily_summary")
                        )
                    }

                    AnimatedVisibility(
                        visible = prefs.dailySummaryEnabled,
                        enter = expandVertically(KasamaMotion.openTween()) + fadeIn(KasamaMotion.openTween()),
                        exit = shrinkVertically(KasamaMotion.closeTween()) + fadeOut(KasamaMotion.closeTween())
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Summary time",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = theme.textSecondary
                            )
                            GlassButton(
                                onClick = { showDailyTimePicker = true },
                                style = GlassButtonStyle.Secondary,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("daily_summary_time_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Schedule,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(formatTimeMinutes(prefs.dailySummaryMinutes))
                            }
                        }
                    }
                }
            }

            // Exam reminders (3 days before, 1 day before 8 PM Review time, morning of exam 7 AM)
            item(key = "exam_reminders_card") {
                GlassCard(
                    modifier = Modifier
                        .animateItem()
                        .testTag("exam_reminders_card")
                ) {
                    Text(
                        text = "Exam reminders",
                        style = MaterialTheme.typography.titleMedium,
                        color = theme.textPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Choose when Kasama alerts you before each scheduled exam",
                        style = MaterialTheme.typography.bodySmall,
                        color = theme.textSecondary
                    )
                    Spacer(modifier = Modifier.height(14.dp))

                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        ExamReminderSwitchRow(
                            title = "3 days before",
                            subtitle = "Alert at 8:00 AM three days ahead",
                            checked = prefs.examThreeDaysBeforeEnabled,
                            onCheckedChange = viewModel::setExamThreeDaysBeforeEnabled,
                            switchTag = "switch_exam_3_days"
                        )
                        ExamReminderSwitchRow(
                            title = "1 day before · Review time",
                            subtitle = "Evening reminder at 8:00 PM",
                            checked = prefs.examOneDayBeforeEnabled,
                            onCheckedChange = viewModel::setExamOneDayBeforeEnabled,
                            switchTag = "switch_exam_1_day"
                        )
                        ExamReminderSwitchRow(
                            title = "Morning of exam",
                            subtitle = "Day-of alert at 7:00 AM",
                            checked = prefs.examMorningOfEnabled,
                            onCheckedChange = viewModel::setExamMorningOfEnabled,
                            switchTag = "switch_exam_morning"
                        )
                    }
                }
            }

            // Quiet days
            item(key = "quiet_days_card") {
                GlassCard(
                    modifier = Modifier
                        .animateItem()
                        .testTag("quiet_days_card")
                ) {
                    Text(
                        text = "Quiet days",
                        style = MaterialTheme.typography.titleMedium,
                        color = theme.textPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Mute class reminders and daily summaries on selected weekdays",
                        style = MaterialTheme.typography.bodySmall,
                        color = theme.textSecondary
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        (1..7).forEach { weekday ->
                            val isQuiet = weekday in prefs.quietWeekdays
                            GlassChip(
                                label = weekdayShortName(weekday),
                                selected = isQuiet,
                                onClick = { viewModel.toggleQuietWeekday(weekday) },
                                modifier = Modifier.testTag("quiet_day_chip_$weekday")
                            )
                        }
                    }
                }
            }

            // Holidays section
            item(key = "holidays_toggle_card") {
                GlassCard(
                    modifier = Modifier
                        .animateItem()
                        .testTag("holidays_toggle_card")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "Skip reminders on holidays",
                                style = MaterialTheme.typography.titleMedium,
                                color = theme.textPrimary
                            )
                            Text(
                                text = "Pause reminders on dates you mark below",
                                style = MaterialTheme.typography.bodySmall,
                                color = theme.textSecondary
                            )
                        }
                        GlassSwitch(
                            checked = prefs.skipHolidays,
                            onCheckedChange = viewModel::setSkipHolidays,
                            accessibilityLabel = "Skip reminders on holidays",
                            modifier = Modifier.testTag("switch_skip_holidays")
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Holidays",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = theme.textPrimary,
                            modifier = Modifier.semantics { heading() }
                        )
                        GlassButton(
                            onClick = {
                                holidayNameInput = ""
                                holidayDateInput = LocalDate.now()
                                showAddHolidaySheet = true
                            },
                            style = GlassButtonStyle.Secondary,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            modifier = Modifier.testTag("add_holiday_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Add,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Text("Add holiday")
                        }
                    }

                    if (holidays.isEmpty()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .glassTile(dark = theme.dark, pressed = false, shape = GlassShapes.TileSmall)
                                .padding(horizontal = 14.dp, vertical = 12.dp)
                        ) {
                            Text(
                                text = "No holidays added yet.",
                                style = MaterialTheme.typography.bodySmall,
                                color = theme.textSecondary
                            )
                        }
                    }
                }
            }

            if (holidays.isNotEmpty()) {
                items(
                    items = holidays,
                    key = { "holiday_${it.id}" }
                ) { holiday ->
                    HolidayRowCard(
                        holiday = holiday,
                        onDelete = { viewModel.deleteHoliday(holiday.id) },
                        modifier = Modifier.animateItem()
                    )
                }
            }

            // Test notification button
            item(key = "test_notification_card") {
                GlassCard(
                    modifier = Modifier
                        .animateItem()
                        .testTag("test_notification_card")
                ) {
                    Text(
                        text = "Check delivery",
                        style = MaterialTheme.typography.titleMedium,
                        color = theme.textPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Send a sample class alert using your current \"Remind me\" timing.",
                        style = MaterialTheme.typography.bodySmall,
                        color = theme.textSecondary
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    GlassButton(
                        onClick = {
                            if (NotificationChannels.hasNotificationPermission(context)) {
                                viewModel.sendTestNotification()
                                feedbackMessage = "Test notification sent"
                            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                !prefs.hasShownPermissionPrompt
                            ) {
                                showRationaleSheet = true
                            } else {
                                context.startActivity(
                                    NotificationChannels.buildAppNotificationSettingsIntent(context)
                                )
                            }
                        },
                        style = GlassButtonStyle.Primary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("test_notification_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.NotificationsActive,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Text("Test notification")
                    }
                }
            }
        }

        GlassSnackbar(
            visible = feedbackMessage != null,
            message = feedbackMessage.orEmpty(),
            actionLabel = "OK",
            onActionClick = { feedbackMessage = null },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 16.dp)
                .padding(bottom = bottomBarHeightPadding + 14.dp)
        )
    }

    GlassTimePickerSheet(
        visible = showDailyTimePicker,
        title = "Daily summary time",
        initialMinutes = prefs.dailySummaryMinutes,
        onDismissRequest = { showDailyTimePicker = false },
        onConfirm = { minutes ->
            viewModel.setDailySummaryMinutes(minutes)
            showDailyTimePicker = false
        }
    )

    GlassSheet(
        visible = showAddHolidaySheet,
        onDismissRequest = { showAddHolidaySheet = false },
        title = "Add holiday"
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            GlassTextField(
                value = holidayNameInput,
                onValueChange = { holidayNameInput = it },
                placeholder = "Holiday name (e.g. Foundation Day)",
                accessibilityLabel = "Holiday name",
                modifier = Modifier.testTag("holiday_name_input")
            )

            GlassButton(
                onClick = { showHolidayDatePicker = true },
                style = GlassButtonStyle.Secondary,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("holiday_date_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.CalendarMonth,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    holidayDateInput.format(
                        DateTimeFormatter.ofPattern("EEEE, d MMM yyyy", Locale.getDefault())
                    )
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                GlassButton(
                    onClick = { showAddHolidaySheet = false },
                    style = GlassButtonStyle.Secondary,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Cancel")
                }
                GlassButton(
                    onClick = {
                        viewModel.addHoliday(holidayDateInput, holidayNameInput)
                        showAddHolidaySheet = false
                    },
                    enabled = holidayNameInput.trim().isNotEmpty(),
                    style = GlassButtonStyle.Primary,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("holiday_save_button")
                ) {
                    Text("Save")
                }
            }
        }
    }

    GlassDatePickerSheet(
        visible = showHolidayDatePicker,
        title = "Holiday date",
        initialDate = holidayDateInput,
        onDismissRequest = { showHolidayDatePicker = false },
        onConfirm = { chosenDate ->
            holidayDateInput = chosenDate
            showHolidayDatePicker = false
        }
    )

    NotificationPermissionRationaleSheet(
        visible = showRationaleSheet,
        onAllow = {
            showRationaleSheet = false
            viewModel.markPermissionPromptShown()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        },
        onDismiss = {
            showRationaleSheet = false
            viewModel.markPermissionPromptShown()
        }
    )
}

@Composable
private fun HolidayRowCard(
    holiday: HolidayEntity,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val theme = LocalKasamaTheme.current
    val formattedDate = remember(holiday.dateIso) {
        runCatching {
            LocalDate.parse(holiday.dateIso, DateTimeFormatter.ISO_LOCAL_DATE)
                .format(DateTimeFormatter.ofPattern("EEE, d MMM yyyy", Locale.getDefault()))
        }.getOrDefault(holiday.dateIso)
    }

    GlassCard(
        modifier = modifier.testTag("holiday_card_${holiday.id}"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 12.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = holiday.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = theme.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = formattedDate,
                    style = MaterialTheme.typography.bodySmall,
                    color = theme.textSecondary
                )
            }
            GlassIconButton(
                onClick = onDelete,
                contentDescription = "Remove holiday ${holiday.name}",
                modifier = Modifier.testTag("delete_holiday_${holiday.id}")
            ) {
                Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
fun NotificationPermissionRationaleSheet(
    visible: Boolean,
    onAllow: () -> Unit,
    onDismiss: () -> Unit
) {
    val theme = LocalKasamaTheme.current
    GlassSheet(
        visible = visible,
        onDismissRequest = onDismiss,
        title = "Class reminders"
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .glassDisc(dark = theme.dark),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.NotificationsActive,
                    contentDescription = null,
                    tint = theme.accentColor,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "Kasama can remind you before each class",
                    style = MaterialTheme.typography.titleMedium,
                    color = theme.textPrimary
                )
                Text(
                    text = "Receive timely alerts before class starts and an optional morning overview of your schedule.",
                    style = MaterialTheme.typography.bodySmall,
                    color = theme.textSecondary
                )
            }
        }
        Spacer(modifier = Modifier.height(20.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            GlassButton(
                onClick = onDismiss,
                style = GlassButtonStyle.Secondary,
                modifier = Modifier
                    .weight(1f)
                    .testTag("notification_rationale_later")
            ) {
                Text("Not now")
            }
            GlassButton(
                onClick = onAllow,
                style = GlassButtonStyle.Primary,
                modifier = Modifier
                    .weight(1f)
                    .testTag("notification_rationale_allow")
            ) {
                Text("Continue")
            }
        }
    }
}

@Composable
private fun ExamReminderSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    switchTag: String
) {
    val theme = LocalKasamaTheme.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                color = theme.textPrimary
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = theme.textSecondary
            )
        }
        GlassSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            accessibilityLabel = title,
            modifier = Modifier.testTag(switchTag)
        )
    }
}

