package com.example.navigation

import kotlinx.serialization.Serializable

@Serializable
data object TodayRoute

@Serializable
data object ScheduleRoute

@Serializable
data object SubjectsRoute

@Serializable
data object TasksRoute

@Serializable
data object NotesRoute

@Serializable
data object MoreRoute

@Serializable
data object RemindersRoute

@Serializable
data object StudyTimerRoute

@Serializable
data object FlashcardReviewRoute

@Serializable
data object QuizReviewRoute

enum class KasamaTab(
    val route: Any,
    val label: String,
    val contentDescription: String,
    val testTag: String
) {
    TODAY(TodayRoute, "Today", "Today tab", "nav_tab_today"),
    SCHEDULE(ScheduleRoute, "Schedule", "Schedule tab", "nav_tab_schedule"),
    TASKS(TasksRoute, "Tasks", "Tasks tab", "nav_tab_tasks"),
    NOTES(NotesRoute, "Notes", "Notes tab", "nav_tab_notes"),
    MORE(MoreRoute, "More", "More tab", "nav_tab_more")
}
