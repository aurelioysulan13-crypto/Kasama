package com.example.ui.screens

import com.example.data.local.Task
import com.example.data.local.TaskStatus
import com.example.data.local.TaskWithSubject
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters
import java.util.Locale

enum class TaskQuickFilter(val label: String) {
    ALL("All"),
    TODAY("Today"),
    THIS_WEEK("This week"),
    OVERDUE("Overdue")
}

enum class TaskDateGroup(val label: String, val isOverdueTint: Boolean) {
    OVERDUE("Overdue", true),
    TODAY("Today", false),
    TOMORROW("Tomorrow", false),
    THIS_WEEK("This week", false),
    LATER("Later", false),
    NO_DATE("No date", false)
}

fun isTaskOverdue(task: Task, now: ZonedDateTime): Boolean {
    if (task.isCompleted || task.taskStatus == TaskStatus.DONE) return false
    val dueDate = task.dueLocalDate() ?: return false
    val today = now.toLocalDate()
    if (dueDate.isBefore(today)) return true
    if (dueDate == today && task.dueTimeMinutes != null) {
        val mins = task.dueTimeMinutes.coerceIn(0, 1439)
        val dueDateTime = dueDate.atTime(mins / 60, mins % 60).atZone(now.zone)
        return dueDateTime.isBefore(now)
    }
    return false
}

fun classifyTaskDateGroup(task: Task, now: ZonedDateTime): TaskDateGroup {
    if (isTaskOverdue(task, now)) return TaskDateGroup.OVERDUE
    val dueDate = task.dueLocalDate() ?: return TaskDateGroup.NO_DATE
    val today = now.toLocalDate()
    if (dueDate.isBefore(today)) {
        // Done task with a past date falls under Later/past unless active; keep consistent under Later
        return TaskDateGroup.LATER
    }
    if (dueDate == today) return TaskDateGroup.TODAY
    if (dueDate == today.plusDays(1)) return TaskDateGroup.TOMORROW
    val endOfWeek = today.with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY))
    if (!dueDate.isAfter(endOfWeek)) return TaskDateGroup.THIS_WEEK
    return TaskDateGroup.LATER
}

fun formatTaskDueLabel(task: Task, now: ZonedDateTime): String {
    val dueDate = task.dueLocalDate() ?: return ""
    val today = now.toLocalDate()
    val timeText = task.dueTimeMinutes?.let { formatTimeMinutes(it) }
    val activeOverdue = !task.isCompleted && task.taskStatus != TaskStatus.DONE && isTaskOverdue(task, now)

    if (activeOverdue) {
        val daysLate = ChronoUnit.DAYS.between(dueDate, today).toInt()
        return when {
            daysLate >= 2 -> "Overdue by $daysLate days"
            daysLate == 1 -> "Overdue by 1 day"
            timeText != null -> "Overdue, $timeText"
            else -> "Overdue"
        }
    }

    return when (dueDate) {
        today -> if (timeText != null) "Due today, $timeText" else "Due today"
        today.plusDays(1) -> if (timeText != null) "Due tomorrow, $timeText" else "Due tomorrow"
        today.minusDays(1) -> if (timeText != null) "Yesterday, $timeText" else "Yesterday"
        else -> {
            val dateText = dueDate.format(DateTimeFormatter.ofPattern("EEE, d MMM", Locale.getDefault()))
            if (timeText != null) "Due $dateText, $timeText" else "Due $dateText"
        }
    }
}

fun matchesTaskQuickFilter(
    task: Task,
    filter: TaskQuickFilter,
    now: ZonedDateTime
): Boolean {
    val today = now.toLocalDate()
    val dueDate = task.dueLocalDate()
    return when (filter) {
        TaskQuickFilter.ALL -> true
        TaskQuickFilter.TODAY -> dueDate == today
        TaskQuickFilter.THIS_WEEK -> {
            if (dueDate == null) return false
            val weekStart = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            val weekEnd = today.with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY))
            !dueDate.isBefore(weekStart) && !dueDate.isAfter(weekEnd)
        }
        TaskQuickFilter.OVERDUE -> isTaskOverdue(task, now)
    }
}

fun sortTasksNearestFirst(
    tasks: List<TaskWithSubject>,
    now: ZonedDateTime
): List<TaskWithSubject> {
    return tasks.sortedWith(
        compareBy<TaskWithSubject>(
            { !isTaskOverdue(it.task, now) },
            { it.task.dueLocalDate() ?: LocalDate.MAX },
            { it.task.dueTimeMinutes ?: Int.MAX_VALUE },
            { -it.task.priority },
            { it.task.createdAt }
        )
    )
}

fun sortDueSoonTasks(
    tasks: List<TaskWithSubject>,
    now: ZonedDateTime
): List<TaskWithSubject> {
    val active = tasks.filter { !it.task.isCompleted && it.task.taskStatus != TaskStatus.DONE }
    return sortTasksNearestFirst(active, now)
}

fun countOverdueAndDueToday(
    tasks: List<Task>,
    now: ZonedDateTime
): Int {
    val today = now.toLocalDate()
    return tasks.count { task ->
        if (task.isCompleted || task.taskStatus == TaskStatus.DONE) {
            false
        } else {
            isTaskOverdue(task, now) || task.dueLocalDate() == today
        }
    }
}
