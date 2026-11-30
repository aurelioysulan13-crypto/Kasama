package com.example.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.core.content.ContextCompat
import com.example.MainActivity

object NotificationChannels {
    const val CHANNEL_CLASS_REMINDERS = "kasama_class_reminders"
    const val CHANNEL_DAILY_SUMMARY = "kasama_daily_summary"
    const val CHANNEL_STUDY_TIMER = "kasama_study_timer"
    const val CHANNEL_TASK_REMINDERS = "kasama_task_reminders"
    const val CHANNEL_EXAM_REMINDERS = "kasama_exam_reminders"

    const val EXTRA_OPEN_TAB = "kasama_open_tab"
    const val TAB_TODAY = "today"
    const val TAB_TASKS = "tasks"
    const val TAB_EXAMS = "exams"
    const val TAB_STUDY_TIMER = "study_timer"

    fun ensureChannels(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return

        val classChannel = NotificationChannel(
            CHANNEL_CLASS_REMINDERS,
            "Class reminders",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Alerts before your scheduled classes start"
        }

        val summaryChannel = NotificationChannel(
            CHANNEL_DAILY_SUMMARY,
            "Daily summary",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Morning summary of today's classes"
        }

        val timerChannel = NotificationChannel(
            CHANNEL_STUDY_TIMER,
            "Study timer",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Alerts when a Pomodoro focus or break interval finishes"
        }

        val taskChannel = NotificationChannel(
            CHANNEL_TASK_REMINDERS,
            "Task reminders",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Alerts before your school work and tasks are due"
        }

        val examChannel = NotificationChannel(
            CHANNEL_EXAM_REMINDERS,
            "Exam reminders",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Alerts 3 days before, 1 day before at 8 PM, and on the morning of your exams"
        }

        manager.createNotificationChannel(classChannel)
        manager.createNotificationChannel(summaryChannel)
        manager.createNotificationChannel(timerChannel)
        manager.createNotificationChannel(taskChannel)
        manager.createNotificationChannel(examChannel)
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun canScheduleExactAlarmsSafely(alarmManager: AlarmManager): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
    }

    fun buildTodayContentIntent(context: Context, requestCode: Int): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_TAB, TAB_TODAY)
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun buildStudyTimerContentIntent(context: Context, requestCode: Int): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_TAB, TAB_STUDY_TIMER)
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun buildTasksContentIntent(context: Context, requestCode: Int): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_TAB, TAB_TASKS)
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun buildExamsContentIntent(context: Context, requestCode: Int): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_TAB, TAB_EXAMS)
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun showStudyTimerNotification(
        context: Context,
        title: String,
        body: String
    ) {
        if (!hasNotificationPermission(context)) return
        ensureChannels(context)
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return
        val notification = androidx.core.app.NotificationCompat.Builder(context, CHANNEL_STUDY_TIMER)
            .setSmallIcon(com.example.R.drawable.ic_stat_kasama)
            .setContentTitle(title)
            .setContentText(body)
            .setPriority(androidx.core.app.NotificationCompat.PRIORITY_HIGH)
            .setCategory(androidx.core.app.NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(true)
            .setContentIntent(buildStudyTimerContentIntent(context, 7_700))
            .build()
        manager.notify(7_700, notification)
    }

    fun buildAppNotificationSettingsIntent(context: Context): Intent {
        return Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }
}
