package com.example.notifications

import android.app.AlarmManager
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.example.R
import com.example.data.local.ClassSessionWithSubject
import com.example.data.local.ExamWithSubject
import com.example.data.local.KasamaDatabase
import com.example.data.local.ReminderPreferencesRepository
import com.example.data.local.TaskReminderTiming
import com.example.data.local.TaskWithSubject
import com.example.ui.screens.formatTimeMinutes
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

enum class ExamReminderStage(val storageKey: String, val requestOffset: Int) {
    THREE_DAYS_BEFORE("3_DAYS", 70_000),
    ONE_DAY_BEFORE("1_DAY", 80_000),
    MORNING_OF("MORNING_OF", 90_000);

    companion object {
        fun fromKey(key: String?): ExamReminderStage? =
            entries.firstOrNull { it.storageKey == key }
    }
}

object ReminderScheduler {
    const val EXTRA_TYPE = "reminder_type"
    const val EXTRA_SESSION_ID = "session_id"
    const val EXTRA_LEAD_MINUTES = "lead_minutes"
    const val EXTRA_TASK_ID = "task_id"
    const val EXTRA_EXAM_ID = "exam_id"
    const val EXTRA_EXAM_STAGE = "exam_stage"

    const val TYPE_CLASS = "class"
    const val TYPE_DAILY_SUMMARY = "daily_summary"
    const val TYPE_TASK = "task"
    const val TYPE_EXAM = "exam"

    private const val PREFS_NAME = "kasama_alarm_ids"
    private const val KEY_REQUEST_CODES = "scheduled_request_codes"
    private const val CLASS_CODE_OFFSET = 10_000
    private const val TASK_CODE_OFFSET = 50_000
    private const val DAILY_SUMMARY_REQUEST_CODE = 2_000
    private const val TEST_NOTIFICATION_ID = 9_999
    private const val DAILY_SUMMARY_NOTIFICATION_ID = 2_000
    private const val LOOKAHEAD_DAYS = 28

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val scheduleMutex = Mutex()

    fun rescheduleAllAsync(context: Context) {
        val appContext = context.applicationContext
        scope.launch {
            rescheduleAll(appContext)
        }
    }

    suspend fun rescheduleAll(context: Context) {
        val appContext = context.applicationContext
        scheduleMutex.withLock {
            NotificationChannels.ensureChannels(appContext)

            val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
                ?: return@withLock

            cancelAllTrackedAlarms(appContext, alarmManager)

            val uid = com.google.firebase.Firebase.auth.currentUser?.uid.orEmpty()
            if (uid.isEmpty()) return@withLock

            val prefs = ReminderPreferencesRepository(appContext).getPreferencesSync()
            val db = KasamaDatabase.getInstance(appContext)
            val sessions = db.classSessionDao().getAllSessionsSync(uid)
            val holidays = db.holidayDao().getAllHolidaysSync(uid)

            val holidayDates: Set<LocalDate> = if (prefs.skipHolidays) {
                holidays.mapNotNull { holiday ->
                    runCatching { LocalDate.parse(holiday.dateIso, DateTimeFormatter.ISO_LOCAL_DATE) }
                        .getOrNull()
                }.toSet()
            } else {
                emptySet()
            }

            val zone = ZoneId.systemDefault()
            val now = ZonedDateTime.now(zone)
            val scheduledCodes = mutableSetOf<String>()

            if (prefs.classRemindersEnabled) {
                sessions.forEach { item ->
                    val triggerAt = findNextClassTrigger(
                        now = now,
                        weekday = item.session.weekday,
                        startMinutes = item.session.startMinutes,
                        leadMinutes = prefs.leadMinutes,
                        quietWeekdays = prefs.quietWeekdays,
                        holidayDates = holidayDates
                    )
                    if (triggerAt != null) {
                        val requestCode = CLASS_CODE_OFFSET + item.session.id.toInt()
                        val intent = Intent(appContext, ClassReminderReceiver::class.java).apply {
                            putExtra(EXTRA_TYPE, TYPE_CLASS)
                            putExtra(EXTRA_SESSION_ID, item.session.id)
                            putExtra(EXTRA_LEAD_MINUTES, prefs.leadMinutes)
                        }
                        val pendingIntent = PendingIntent.getBroadcast(
                            appContext,
                            requestCode,
                            intent,
                            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                        )
                        scheduleAlarmSafely(
                            alarmManager = alarmManager,
                            triggerAtMillis = triggerAt.toInstant().toEpochMilli(),
                            pendingIntent = pendingIntent
                        )
                        scheduledCodes.add(requestCode.toString())
                    }
                }
            }

            if (prefs.dailySummaryEnabled) {
                val triggerAt = findNextDailySummaryTrigger(
                    now = now,
                    summaryMinutes = prefs.dailySummaryMinutes,
                    quietWeekdays = prefs.quietWeekdays,
                    holidayDates = holidayDates
                )
                if (triggerAt != null) {
                    val intent = Intent(appContext, ClassReminderReceiver::class.java).apply {
                        putExtra(EXTRA_TYPE, TYPE_DAILY_SUMMARY)
                    }
                    val pendingIntent = PendingIntent.getBroadcast(
                        appContext,
                        DAILY_SUMMARY_REQUEST_CODE,
                        intent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    scheduleAlarmSafely(
                        alarmManager = alarmManager,
                        triggerAtMillis = triggerAt.toInstant().toEpochMilli(),
                        pendingIntent = pendingIntent
                    )
                    scheduledCodes.add(DAILY_SUMMARY_REQUEST_CODE.toString())
                }
            }

            // Task reminders
            val tasksWithReminders = db.taskDao().getTasksWithRemindersSync(uid)
            tasksWithReminders.forEach { task ->
                val triggerAt = findTaskReminderTrigger(
                    now = now,
                    dueDateIso = task.dueDateIso,
                    dueTimeMinutes = task.dueTimeMinutes,
                    timing = task.taskReminderTiming
                )
                if (triggerAt != null) {
                    val requestCode = TASK_CODE_OFFSET + task.id.toInt()
                    val intent = Intent(appContext, ClassReminderReceiver::class.java).apply {
                        putExtra(EXTRA_TYPE, TYPE_TASK)
                        putExtra(EXTRA_TASK_ID, task.id)
                    }
                    val pendingIntent = PendingIntent.getBroadcast(
                        appContext,
                        requestCode,
                        intent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    scheduleAlarmSafely(
                        alarmManager = alarmManager,
                        triggerAtMillis = triggerAt.toInstant().toEpochMilli(),
                        pendingIntent = pendingIntent
                    )
                    scheduledCodes.add(requestCode.toString())
                }
            }

            // Exam reminders (3 days before, 1 day before at 8:00 PM "Review time", morning of exam at 7:00 AM)
            if (prefs.examThreeDaysBeforeEnabled || prefs.examOneDayBeforeEnabled || prefs.examMorningOfEnabled) {
                val upcomingExams = db.examDao().getAllUpcomingExamsSync(uid)
                upcomingExams.forEach { item ->
                    val triggers = findExamReminderTriggers(
                        now = now,
                        dateIso = item.exam.dateIso,
                        threeDaysEnabled = prefs.examThreeDaysBeforeEnabled,
                        oneDayEnabled = prefs.examOneDayBeforeEnabled,
                        morningEnabled = prefs.examMorningOfEnabled
                    )
                    triggers.forEach { (stage, triggerAt) ->
                        val requestCode = stage.requestOffset + item.exam.id.toInt()
                        val intent = Intent(appContext, ClassReminderReceiver::class.java).apply {
                            putExtra(EXTRA_TYPE, TYPE_EXAM)
                            putExtra(EXTRA_EXAM_ID, item.exam.id)
                            putExtra(EXTRA_EXAM_STAGE, stage.storageKey)
                        }
                        val pendingIntent = PendingIntent.getBroadcast(
                            appContext,
                            requestCode,
                            intent,
                            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                        )
                        scheduleAlarmSafely(
                            alarmManager = alarmManager,
                            triggerAtMillis = triggerAt.toInstant().toEpochMilli(),
                            pendingIntent = pendingIntent
                        )
                        scheduledCodes.add(requestCode.toString())
                    }
                }
            }

            appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putStringSet(KEY_REQUEST_CODES, scheduledCodes)
                .apply()
        }
    }

    fun showClassNotification(
        context: Context,
        item: ClassSessionWithSubject,
        leadMinutes: Int
    ) {
        if (!NotificationChannels.hasNotificationPermission(context)) return
        NotificationChannels.ensureChannels(context)

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return

        val body = buildClassNotificationText(
            leadMinutes = leadMinutes,
            room = item.effectiveRoom,
            yearLevel = item.session.yearLevel,
            section = item.session.section
        )
        val notificationId = CLASS_CODE_OFFSET + item.session.id.toInt()
        val contentIntent = NotificationChannels.buildTodayContentIntent(context, notificationId)

        val notification = NotificationCompat.Builder(context, NotificationChannels.CHANNEL_CLASS_REMINDERS)
            .setSmallIcon(R.drawable.ic_stat_kasama)
            .setContentTitle(item.subject.name)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .build()

        manager.notify(notificationId, notification)
    }

    fun showDailySummaryNotification(
        context: Context,
        todaysSessions: List<ClassSessionWithSubject>
    ) {
        if (!NotificationChannels.hasNotificationPermission(context)) return
        NotificationChannels.ensureChannels(context)

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return

        val body = buildDailySummaryText(todaysSessions)
        val contentIntent = NotificationChannels.buildTodayContentIntent(context, DAILY_SUMMARY_REQUEST_CODE)

        val notification = NotificationCompat.Builder(context, NotificationChannels.CHANNEL_DAILY_SUMMARY)
            .setSmallIcon(R.drawable.ic_stat_kasama)
            .setContentTitle("Today's classes")
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(NotificationCompat.CATEGORY_EVENT)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .build()

        manager.notify(DAILY_SUMMARY_NOTIFICATION_ID, notification)
    }

    fun showTestNotification(
        context: Context,
        leadMinutes: Int
    ) {
        if (!NotificationChannels.hasNotificationPermission(context)) return
        NotificationChannels.ensureChannels(context)

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return

        val body = buildClassNotificationText(
            leadMinutes = leadMinutes,
            room = "Room 204",
            yearLevel = "Grade 12",
            section = "STEM-A"
        )
        val contentIntent = NotificationChannels.buildTodayContentIntent(context, TEST_NOTIFICATION_ID)

        val notification = NotificationCompat.Builder(context, NotificationChannels.CHANNEL_CLASS_REMINDERS)
            .setSmallIcon(R.drawable.ic_stat_kasama)
            .setContentTitle("Kasama Reminder Test")
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .build()

        manager.notify(TEST_NOTIFICATION_ID, notification)
    }

    fun showTaskReminderNotification(
        context: Context,
        item: TaskWithSubject
    ) {
        if (!NotificationChannels.hasNotificationPermission(context)) return
        NotificationChannels.ensureChannels(context)

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return

        val task = item.task
        val dueDescription = buildTaskReminderText(item)
        val notificationId = TASK_CODE_OFFSET + task.id.toInt()
        val contentIntent = NotificationChannels.buildTasksContentIntent(context, notificationId)

        val notification = NotificationCompat.Builder(context, NotificationChannels.CHANNEL_TASK_REMINDERS)
            .setSmallIcon(R.drawable.ic_stat_kasama)
            .setContentTitle(task.title)
            .setContentText(dueDescription)
            .setStyle(NotificationCompat.BigTextStyle().bigText(dueDescription))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .build()

        manager.notify(notificationId, notification)
    }

    internal fun buildTaskReminderText(item: TaskWithSubject): String {
        val task = item.task
        val timingLabel = when (task.taskReminderTiming) {
            TaskReminderTiming.AT_DUE_TIME -> "Due now"
            TaskReminderTiming.ONE_HOUR_BEFORE -> "Due in 1 hour"
            TaskReminderTiming.ONE_DAY_BEFORE -> "Due tomorrow"
            TaskReminderTiming.NONE -> "Task due"
        }
        val parts = buildList {
            add(timingLabel)
            item.subject?.name?.takeIf { it.isNotBlank() }?.let { add(it) }
            task.dueTimeMinutes?.let { add(formatTimeMinutes(it)) }
        }
        return parts.joinToString(" · ")
    }

    internal fun findTaskReminderTrigger(
        now: ZonedDateTime,
        dueDateIso: String?,
        dueTimeMinutes: Int?,
        timing: TaskReminderTiming
    ): ZonedDateTime? {
        if (timing == TaskReminderTiming.NONE) return null
        val rawDate = dueDateIso?.trim().orEmpty()
        if (rawDate.isEmpty()) return null
        val date = runCatching {
            LocalDate.parse(rawDate, DateTimeFormatter.ISO_LOCAL_DATE)
        }.getOrNull() ?: return null

        val minutes = (dueTimeMinutes ?: (9 * 60)).coerceIn(0, 1439)
        val dueDateTime = date.atTime(minutes / 60, minutes % 60).atZone(now.zone)
        val trigger = when (timing) {
            TaskReminderTiming.NONE -> return null
            TaskReminderTiming.AT_DUE_TIME -> dueDateTime
            TaskReminderTiming.ONE_HOUR_BEFORE -> dueDateTime.minusHours(1)
            TaskReminderTiming.ONE_DAY_BEFORE -> dueDateTime.minusDays(1)
        }
        return if (trigger.isAfter(now)) trigger else null
    }

    fun showExamReminderNotification(
        context: Context,
        item: ExamWithSubject,
        stage: ExamReminderStage
    ) {
        if (!NotificationChannels.hasNotificationPermission(context)) return
        NotificationChannels.ensureChannels(context)

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return

        val exam = item.exam
        val title = buildExamReminderTitle(item, stage)
        val body = buildExamReminderBody(item, stage)
        val notificationId = stage.requestOffset + exam.id.toInt()
        val contentIntent = NotificationChannels.buildExamsContentIntent(context, notificationId)

        val notification = NotificationCompat.Builder(context, NotificationChannels.CHANNEL_EXAM_REMINDERS)
            .setSmallIcon(R.drawable.ic_stat_kasama)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .build()

        manager.notify(notificationId, notification)
    }

    internal fun buildExamReminderTitle(item: ExamWithSubject, stage: ExamReminderStage): String {
        return when (stage) {
            ExamReminderStage.THREE_DAYS_BEFORE -> "${item.exam.title} in 3 days"
            ExamReminderStage.ONE_DAY_BEFORE -> "Review time · ${item.exam.title}"
            ExamReminderStage.MORNING_OF -> "Exam today · ${item.exam.title}"
        }
    }

    internal fun buildExamReminderBody(item: ExamWithSubject, stage: ExamReminderStage): String {
        val exam = item.exam
        val whenLabel = when (stage) {
            ExamReminderStage.THREE_DAYS_BEFORE -> "3 days left"
            ExamReminderStage.ONE_DAY_BEFORE -> "Tomorrow"
            ExamReminderStage.MORNING_OF -> exam.timeMinutes?.let { "Today at ${formatTimeMinutes(it)}" } ?: "Today"
        }
        val parts = buildList {
            add(whenLabel)
            item.subject?.name?.takeIf { it.isNotBlank() }?.let { add(it) }
            exam.room.trim().takeIf { it.isNotEmpty() }?.let { add(it) }
            if (stage == ExamReminderStage.ONE_DAY_BEFORE) {
                val topics = exam.coverage.take(3)
                if (topics.isNotEmpty()) {
                    add("Topics: ${topics.joinToString(", ")}")
                }
            }
        }
        return parts.joinToString(" · ")
    }

    internal fun findExamReminderTriggers(
        now: ZonedDateTime,
        dateIso: String,
        threeDaysEnabled: Boolean,
        oneDayEnabled: Boolean,
        morningEnabled: Boolean
    ): List<Pair<ExamReminderStage, ZonedDateTime>> {
        val examDate = runCatching {
            LocalDate.parse(dateIso.trim(), DateTimeFormatter.ISO_LOCAL_DATE)
        }.getOrNull() ?: return emptyList()

        val triggers = mutableListOf<Pair<ExamReminderStage, ZonedDateTime>>()
        if (threeDaysEnabled) {
            val at = examDate.minusDays(3).atTime(8, 0).atZone(now.zone)
            if (at.isAfter(now)) triggers.add(ExamReminderStage.THREE_DAYS_BEFORE to at)
        }
        if (oneDayEnabled) {
            val at = examDate.minusDays(1).atTime(20, 0).atZone(now.zone)
            if (at.isAfter(now)) triggers.add(ExamReminderStage.ONE_DAY_BEFORE to at)
        }
        if (morningEnabled) {
            val at = examDate.atTime(7, 0).atZone(now.zone)
            if (at.isAfter(now)) triggers.add(ExamReminderStage.MORNING_OF to at)
        }
        return triggers
    }

    internal fun buildClassNotificationText(
        leadMinutes: Int,
        room: String,
        yearLevel: String,
        section: String
    ): String {
        val yearSection = listOfNotNull(
            yearLevel.trim().takeIf { it.isNotEmpty() },
            section.trim().takeIf { it.isNotEmpty() }
        ).joinToString(" ")

        return buildList {
            add("Starts in $leadMinutes min")
            room.trim().takeIf { it.isNotEmpty() }?.let { add(it) }
            yearSection.takeIf { it.isNotEmpty() }?.let { add(it) }
        }.joinToString(", ")
    }

    internal fun buildDailySummaryText(
        todaysSessions: List<ClassSessionWithSubject>
    ): String {
        if (todaysSessions.isEmpty()) {
            return "Today: No classes scheduled."
        }
        val sorted = todaysSessions.sortedWith(
            compareBy({ it.session.startMinutes }, { it.session.endMinutes })
        )
        val entries = sorted.map { item ->
            val time = formatTimeMinutes(item.session.startMinutes)
            val room = item.effectiveRoom.trim()
            if (room.isNotEmpty()) {
                "${item.subject.name} $time, $room"
            } else {
                "${item.subject.name} $time"
            }
        }
        return "Today: ${entries.joinToString("; ")}"
    }

    internal fun findNextClassTrigger(
        now: ZonedDateTime,
        weekday: Int,
        startMinutes: Int,
        leadMinutes: Int,
        quietWeekdays: Set<Int>,
        holidayDates: Set<LocalDate>
    ): ZonedDateTime? {
        val baseDate = now.toLocalDate()
        val hour = (startMinutes / 60).coerceIn(0, 23)
        val minute = (startMinutes % 60).coerceIn(0, 59)

        for (offset in 0..LOOKAHEAD_DAYS) {
            val candidateDate = baseDate.plusDays(offset.toLong())
            if (candidateDate.dayOfWeek.value != weekday) continue
            if (candidateDate.dayOfWeek.value in quietWeekdays) continue
            if (candidateDate in holidayDates) continue

            val classStart = candidateDate.atTime(hour, minute).atZone(now.zone)
            val trigger = classStart.minusMinutes(leadMinutes.toLong())
            if (trigger.isAfter(now)) {
                return trigger
            }
        }
        return null
    }

    internal fun findNextDailySummaryTrigger(
        now: ZonedDateTime,
        summaryMinutes: Int,
        quietWeekdays: Set<Int>,
        holidayDates: Set<LocalDate>
    ): ZonedDateTime? {
        val baseDate = now.toLocalDate()
        val hour = (summaryMinutes / 60).coerceIn(0, 23)
        val minute = (summaryMinutes % 60).coerceIn(0, 59)

        for (offset in 0..LOOKAHEAD_DAYS) {
            val candidateDate = baseDate.plusDays(offset.toLong())
            if (candidateDate.dayOfWeek.value in quietWeekdays) continue
            if (candidateDate in holidayDates) continue

            val trigger = candidateDate.atTime(hour, minute).atZone(now.zone)
            if (trigger.isAfter(now)) {
                return trigger
            }
        }
        return null
    }

    private fun cancelAllTrackedAlarms(context: Context, alarmManager: AlarmManager) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val existingCodes = prefs.getStringSet(KEY_REQUEST_CODES, emptySet()).orEmpty()
        existingCodes.forEach { codeStr ->
            val requestCode = codeStr.toIntOrNull() ?: return@forEach
            val intent = Intent(context, ClassReminderReceiver::class.java)
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            if (pendingIntent != null) {
                alarmManager.cancel(pendingIntent)
                pendingIntent.cancel()
            }
        }
    }

    private fun scheduleAlarmSafely(
        alarmManager: AlarmManager,
        triggerAtMillis: Long,
        pendingIntent: PendingIntent
    ) {
        if (NotificationChannels.canScheduleExactAlarmsSafely(alarmManager)) {
            try {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
                return
            } catch (_: SecurityException) {
                // Fall back to inexact allow-while-idle alarm
            }
        }
        alarmManager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            triggerAtMillis,
            pendingIntent
        )
    }
}
