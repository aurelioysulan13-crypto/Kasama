package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.local.ExamStatus
import com.example.data.local.KasamaDatabase
import com.example.data.local.ReminderPreferencesRepository
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

class ClassReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        val type = intent.getStringExtra(ReminderScheduler.EXTRA_TYPE)
        val sessionId = intent.getLongExtra(ReminderScheduler.EXTRA_SESSION_ID, -1L)
        val taskId = intent.getLongExtra(ReminderScheduler.EXTRA_TASK_ID, -1L)
        val examId = intent.getLongExtra(ReminderScheduler.EXTRA_EXAM_ID, -1L)
        val examStage = ExamReminderStage.fromKey(intent.getStringExtra(ReminderScheduler.EXTRA_EXAM_STAGE))

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val uid = com.google.firebase.Firebase.auth.currentUser?.uid.orEmpty()
                if (uid.isEmpty()) return@launch

                val prefs = ReminderPreferencesRepository(appContext).getPreferencesSync()
                val db = KasamaDatabase.getInstance(appContext)
                val today = LocalDate.now(ZoneId.systemDefault())
                val todayWeekday = today.dayOfWeek.value

                val holidays = if (prefs.skipHolidays) {
                    db.holidayDao().getAllHolidaysSync(uid).mapNotNull {
                        runCatching { LocalDate.parse(it.dateIso, DateTimeFormatter.ISO_LOCAL_DATE) }
                            .getOrNull()
                    }.toSet()
                } else {
                    emptySet()
                }

                when (type) {
                    ReminderScheduler.TYPE_CLASS -> {
                        if (prefs.classRemindersEnabled && sessionId > 0L) {
                            val item = db.classSessionDao().getSessionWithSubjectById(sessionId, uid)
                            if (item != null) {
                                val isQuiet = item.session.weekday in prefs.quietWeekdays
                                val isHolidayToday = today in holidays && item.session.weekday == todayWeekday
                                if (!isQuiet && !isHolidayToday) {
                                    ReminderScheduler.showClassNotification(
                                        context = appContext,
                                        item = item,
                                        leadMinutes = prefs.leadMinutes
                                    )
                                }
                            }
                        }
                    }

                    ReminderScheduler.TYPE_DAILY_SUMMARY -> {
                        val isQuiet = todayWeekday in prefs.quietWeekdays
                        val isHoliday = today in holidays
                        if (prefs.dailySummaryEnabled && !isQuiet && !isHoliday) {
                            val todaysSessions = db.classSessionDao()
                                .getAllSessionsSync(uid)
                                .filter { it.session.weekday == todayWeekday }
                            ReminderScheduler.showDailySummaryNotification(
                                context = appContext,
                                todaysSessions = todaysSessions
                            )
                        }
                    }

                    ReminderScheduler.TYPE_TASK -> {
                        if (taskId > 0L) {
                            val item = db.taskDao().getTaskWithSubjectById(taskId, uid)
                            if (item != null && !item.task.isCompleted) {
                                ReminderScheduler.showTaskReminderNotification(
                                    context = appContext,
                                    item = item
                                )
                            }
                        }
                    }

                    ReminderScheduler.TYPE_EXAM -> {
                        if (examId > 0L && examStage != null) {
                            val stageEnabled = when (examStage) {
                                ExamReminderStage.THREE_DAYS_BEFORE -> prefs.examThreeDaysBeforeEnabled
                                ExamReminderStage.ONE_DAY_BEFORE -> prefs.examOneDayBeforeEnabled
                                ExamReminderStage.MORNING_OF -> prefs.examMorningOfEnabled
                            }
                            if (stageEnabled) {
                                val item = db.examDao().getExamWithSubjectById(examId, uid)
                                if (item != null && item.exam.examStatus == ExamStatus.UPCOMING) {
                                    ReminderScheduler.showExamReminderNotification(
                                        context = appContext,
                                        item = item,
                                        stage = examStage
                                    )
                                }
                            }
                        }
                    }
                }

                ReminderScheduler.rescheduleAll(appContext)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
