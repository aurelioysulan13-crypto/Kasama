package com.example

import com.example.data.local.SubjectEntity
import com.example.data.local.Task
import com.example.data.local.TaskChecklistCodec
import com.example.data.local.TaskChecklistItem
import com.example.data.local.TaskPriority
import com.example.data.local.TaskReminderTiming
import com.example.data.local.TaskStatus
import com.example.data.local.TaskWithSubject
import com.example.notifications.ReminderScheduler
import com.example.ui.screens.TaskDateGroup
import com.example.ui.screens.TaskQuickFilter
import com.example.ui.screens.classifyTaskDateGroup
import com.example.ui.screens.countOverdueAndDueToday
import com.example.ui.screens.formatTaskDueLabel
import com.example.ui.screens.isTaskOverdue
import com.example.ui.screens.matchesTaskQuickFilter
import com.example.ui.screens.sortDueSoonTasks
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class TasksLogicTest {

    private val zone = ZoneId.of("UTC")
    // Wednesday 2026-12-02 14:00 UTC (Monday=2026-11-30 .. Sunday=2026-12-06)
    private val now = ZonedDateTime.of(2026, 12, 2, 14, 0, 0, 0, zone)

    @Test
    fun dateGroupingClassifiesOverdueTodayTomorrowThisWeekLaterAndNoDate() {
        val overdueYesterday = Task(id = 1, title = "Old", dueDateIso = "2026-11-30")
        val overdueEarlierToday = Task(id = 2, title = "Morning", dueDateIso = "2026-12-02", dueTimeMinutes = 10 * 60)
        val todayLater = Task(id = 3, title = "Evening", dueDateIso = "2026-12-02", dueTimeMinutes = 17 * 60)
        val tomorrow = Task(id = 4, title = "Thu", dueDateIso = "2026-12-03")
        val sundayThisWeek = Task(id = 5, title = "Sun", dueDateIso = "2026-12-06")
        val nextMondayLater = Task(id = 6, title = "Next Mon", dueDateIso = "2026-12-07")
        val noDate = Task(id = 7, title = "Anytime")

        assertTrue(isTaskOverdue(overdueYesterday, now))
        assertTrue(isTaskOverdue(overdueEarlierToday, now))
        assertFalse(isTaskOverdue(todayLater, now))

        assertEquals(TaskDateGroup.OVERDUE, classifyTaskDateGroup(overdueYesterday, now))
        assertEquals(TaskDateGroup.OVERDUE, classifyTaskDateGroup(overdueEarlierToday, now))
        assertEquals(TaskDateGroup.TODAY, classifyTaskDateGroup(todayLater, now))
        assertEquals(TaskDateGroup.TOMORROW, classifyTaskDateGroup(tomorrow, now))
        assertEquals(TaskDateGroup.THIS_WEEK, classifyTaskDateGroup(sundayThisWeek, now))
        assertEquals(TaskDateGroup.LATER, classifyTaskDateGroup(nextMondayLater, now))
        assertEquals(TaskDateGroup.NO_DATE, classifyTaskDateGroup(noDate, now))
    }

    @Test
    fun dueLabelsFormatOverdueDaysAndDueTodayTime() {
        val twoDaysLate = Task(id = 1, title = "Essay", dueDateIso = "2026-11-30")
        val oneDayLate = Task(id = 2, title = "Lab", dueDateIso = "2026-12-01")
        val todayFivePm = Task(id = 3, title = "Quiz", dueDateIso = "2026-12-02", dueTimeMinutes = 17 * 60)
        val tomorrowNoTime = Task(id = 4, title = "Reading", dueDateIso = "2026-12-03")

        assertEquals("Overdue by 2 days", formatTaskDueLabel(twoDaysLate, now))
        assertEquals("Overdue by 1 day", formatTaskDueLabel(oneDayLate, now))
        assertEquals("Due today, 5:00 PM", formatTaskDueLabel(todayFivePm, now))
        assertEquals("Due tomorrow", formatTaskDueLabel(tomorrowNoTime, now))
    }

    @Test
    fun sortDueSoonPutsOverdueFirstThenNearestAndExcludesDone() {
        val math = SubjectEntity(id = 1, name = "Math", colorIndex = 0)
        val doneOverdue = TaskWithSubject(
            Task(id = 1, title = "Done", dueDateIso = "2026-11-29", status = TaskStatus.DONE.storageKey, isCompleted = true),
            math
        )
        val later = TaskWithSubject(
            Task(id = 2, title = "Later", dueDateIso = "2026-12-05", priority = TaskPriority.HIGH.value),
            math
        )
        val today = TaskWithSubject(
            Task(id = 3, title = "Today", dueDateIso = "2026-12-02", dueTimeMinutes = 18 * 60),
            math
        )
        val overdue = TaskWithSubject(
            Task(id = 4, title = "Overdue", dueDateIso = "2026-12-01", priority = TaskPriority.LOW.value),
            math
        )

        val sorted = sortDueSoonTasks(listOf(doneOverdue, later, today, overdue), now)
        assertEquals(listOf(4L, 3L, 2L), sorted.map { it.task.id })
    }

    @Test
    fun badgeCountsActiveOverdueAndDueTodayOnly() {
        val tasks = listOf(
            Task(id = 1, title = "Overdue", dueDateIso = "2026-12-01"),
            Task(id = 2, title = "Today", dueDateIso = "2026-12-02", dueTimeMinutes = 18 * 60),
            Task(id = 3, title = "Tomorrow", dueDateIso = "2026-12-03"),
            Task(id = 4, title = "Done overdue", dueDateIso = "2026-12-01", status = TaskStatus.DONE.storageKey, isCompleted = true),
            Task(id = 5, title = "No date")
        )
        assertEquals(2, countOverdueAndDueToday(tasks, now))
        assertTrue(matchesTaskQuickFilter(tasks[0], TaskQuickFilter.OVERDUE, now))
        assertTrue(matchesTaskQuickFilter(tasks[1], TaskQuickFilter.TODAY, now))
        assertTrue(matchesTaskQuickFilter(tasks[2], TaskQuickFilter.THIS_WEEK, now))
    }

    @Test
    fun checklistCodecRoundTripPreservesOrderAndDoneFlags() {
        val items = listOf(
            TaskChecklistItem(id = "a", text = "Outline thesis", done = true),
            TaskChecklistItem(id = "b", text = "Draft body", done = false),
            TaskChecklistItem(id = "c", text = "Proofread", done = true)
        )
        val encoded = TaskChecklistCodec.encode(items)
        val decoded = TaskChecklistCodec.decode(encoded)
        assertEquals(items, decoded)
    }

    @Test
    fun taskReminderTriggerComputesCorrectOffsetsAndSkipsPast() {
        val dueIso = "2026-12-05"
        val dueMins = 14 * 60 // 2:00 PM

        val atDue = ReminderScheduler.findTaskReminderTrigger(now, dueIso, dueMins, TaskReminderTiming.AT_DUE_TIME)
        val hourBefore = ReminderScheduler.findTaskReminderTrigger(now, dueIso, dueMins, TaskReminderTiming.ONE_HOUR_BEFORE)
        val dayBefore = ReminderScheduler.findTaskReminderTrigger(now, dueIso, dueMins, TaskReminderTiming.ONE_DAY_BEFORE)
        val none = ReminderScheduler.findTaskReminderTrigger(now, dueIso, dueMins, TaskReminderTiming.NONE)
        val past = ReminderScheduler.findTaskReminderTrigger(now, "2026-12-01", dueMins, TaskReminderTiming.AT_DUE_TIME)

        assertEquals(ZonedDateTime.of(2026, 12, 5, 14, 0, 0, 0, zone), atDue)
        assertEquals(ZonedDateTime.of(2026, 12, 5, 13, 0, 0, 0, zone), hourBefore)
        assertEquals(ZonedDateTime.of(2026, 12, 4, 14, 0, 0, 0, zone), dayBefore)
        assertNull(none)
        assertNull(past)
    }
}
