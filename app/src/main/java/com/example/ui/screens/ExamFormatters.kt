package com.example.ui.screens

import com.example.data.local.ExamEntity
import com.example.data.local.ExamStatus
import java.time.LocalDate
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.roundToInt

fun hasExamDatePassed(exam: ExamEntity, now: ZonedDateTime): Boolean {
    val examDate = exam.examLocalDate() ?: return false
    val today = now.toLocalDate()
    if (examDate.isBefore(today)) return true
    if (examDate == today && exam.timeMinutes != null) {
        val mins = exam.timeMinutes.coerceIn(0, 1439)
        val examDateTime = examDate.atTime(mins / 60, mins % 60).atZone(now.zone)
        return examDateTime.isBefore(now)
    }
    return false
}

fun isExamPastSection(exam: ExamEntity, now: ZonedDateTime): Boolean {
    return exam.examStatus == ExamStatus.DONE || hasExamDatePassed(exam, now)
}

fun daysUntilExam(exam: ExamEntity, now: ZonedDateTime): Long {
    val examDate = exam.examLocalDate() ?: return 999L
    return ChronoUnit.DAYS.between(now.toLocalDate(), examDate)
}

fun isExamWarmTinted(daysUntil: Long): Boolean = daysUntil in 0L..2L

fun examCountdownRingProgress(daysUntil: Long): Float {
    if (daysUntil <= 0L) return 1f
    if (daysUntil >= 30L) return 0.08f
    return ((30f - daysUntil.toFloat()) / 30f).coerceIn(0.08f, 1f)
}

fun formatExamCountdownLabel(exam: ExamEntity, now: ZonedDateTime): String {
    val days = daysUntilExam(exam, now)
    return when {
        days == 0L -> exam.timeMinutes?.let { "Today at ${formatTimeMinutes(it)}" } ?: "Today"
        days == 1L -> "Tomorrow"
        days >= 2L -> "$days days"
        days == -1L -> "Yesterday"
        else -> "${-days} days ago"
    }
}

fun formatExamDateTimeLine(exam: ExamEntity): String {
    val date = exam.examLocalDate()
    val dateLabel = date?.format(DateTimeFormatter.ofPattern("EEE, d MMM", Locale.getDefault()))
        ?: exam.dateIso
    val timeLabel = exam.timeMinutes?.let { formatTimeMinutes(it) }
    return if (timeLabel != null) "$dateLabel · $timeLabel" else dateLabel
}

fun formatExamPercentageChip(score: Double?, total: Double?): String? {
    if (score == null || total == null || total <= 0.0) return null
    val pct = ((score / total) * 100.0).roundToInt().coerceIn(0, 999)
    return "$pct%"
}

fun formatExamScoreDetail(score: Double?, total: Double?): String? {
    if (score == null || total == null || total <= 0.0) return null
    return "${formatCleanNumber(score)} / ${formatCleanNumber(total)}"
}

fun formatExamWeightLabel(weightPercent: Double?): String? {
    val w = weightPercent ?: return null
    if (w <= 0.0) return null
    return "${formatCleanNumber(w)}% weight"
}

private fun formatCleanNumber(value: Double): String {
    val asLong = value.toLong()
    return if (value == asLong.toDouble()) {
        asLong.toString()
    } else {
        String.format(Locale.getDefault(), "%.1f", value)
    }
}
