package com.example.ui.screens

import java.time.LocalDate

fun todayWeekdayNumber(): Int = LocalDate.now().dayOfWeek.value // 1 (Mon) .. 7 (Sun)

fun weekdayShortName(weekday: Int): String = when (weekday) {
    1 -> "Mon"
    2 -> "Tue"
    3 -> "Wed"
    4 -> "Thu"
    5 -> "Fri"
    6 -> "Sat"
    7 -> "Sun"
    else -> ""
}

fun weekdayFullName(weekday: Int): String = when (weekday) {
    1 -> "Monday"
    2 -> "Tuesday"
    3 -> "Wednesday"
    4 -> "Thursday"
    5 -> "Friday"
    6 -> "Saturday"
    7 -> "Sunday"
    else -> ""
}

fun formatTimeMinutes(totalMinutes: Int): String {
    val clamped = totalMinutes.coerceIn(0, 1439)
    val hour24 = clamped / 60
    val minute = clamped % 60
    val amPm = if (hour24 < 12) "AM" else "PM"
    val hour12 = when (val h = hour24 % 12) {
        0 -> 12
        else -> h
    }
    return "$hour12:${minute.toString().padStart(2, '0')} $amPm"
}

fun formatTimeRange(startMinutes: Int, endMinutes: Int): String {
    return "${formatTimeMinutes(startMinutes)} to ${formatTimeMinutes(endMinutes)}"
}

fun formatDuration(startMinutes: Int, endMinutes: Int): String {
    val diff = (endMinutes - startMinutes).coerceAtLeast(0)
    val hours = diff / 60
    val mins = diff % 60
    return when {
        hours > 0 && mins > 0 -> "$hours h $mins min"
        hours > 0 -> "$hours h"
        else -> "$mins min"
    }
}
