package com.example

import com.example.data.local.ExamCoverageCodec
import com.example.data.local.ExamEntity
import com.example.data.local.ExamStatus
import com.example.data.local.ExamWithSubject
import com.example.data.local.SubjectEntity
import com.example.notifications.ExamReminderStage
import com.example.notifications.ReminderScheduler
import com.example.ui.screens.daysUntilExam
import com.example.ui.screens.examCountdownRingProgress
import com.example.ui.screens.formatExamCountdownLabel
import com.example.ui.screens.formatExamPercentageChip
import com.example.ui.screens.hasExamDatePassed
import com.example.ui.screens.isExamPastSection
import com.example.ui.screens.isExamWarmTinted
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class ExamsLogicTest {

    private val zone = ZoneId.of("UTC")
    // Wednesday 2026-12-02 10:00 UTC
    private val now = ZonedDateTime.of(2026, 12, 2, 10, 0, 0, 0, zone)

    @Test
    fun passedAndPastSectionHandlePastDateTodayTimeAndDoneStatus() {
        val yesterday = ExamEntity(id = 1, title = "Chem Quiz", dateIso = "2026-12-01", timeMinutes = 15 * 60)
        val todayEarlier = ExamEntity(id = 2, title = "Math Quiz", dateIso = "2026-12-02", timeMinutes = 9 * 60)
        val todayLater = ExamEntity(id = 3, title = "Bio Lab", dateIso = "2026-12-02", timeMinutes = 14 * 60)
        val todayNoTime = ExamEntity(id = 4, title = "Art Oral", dateIso = "2026-12-02", timeMinutes = null)
        val futureDone = ExamEntity(
            id = 5,
            title = "Physics",
            dateIso = "2026-12-10",
            status = ExamStatus.DONE.storageKey
        )

        assertTrue(hasExamDatePassed(yesterday, now))
        assertTrue(hasExamDatePassed(todayEarlier, now))
        assertFalse(hasExamDatePassed(todayLater, now))
        assertFalse(hasExamDatePassed(todayNoTime, now))
        assertFalse(hasExamDatePassed(futureDone, now))

        assertTrue(isExamPastSection(yesterday, now))
        assertTrue(isExamPastSection(todayEarlier, now))
        assertFalse(isExamPastSection(todayLater, now))
        assertTrue(isExamPastSection(futureDone, now))
    }

    @Test
    fun countdownDaysWarmTintRingAndLabelsMatchSpec() {
        val todayExam = ExamEntity(id = 1, title = "Calculus", dateIso = "2026-12-02", timeMinutes = 9 * 60)
        val tomorrowExam = ExamEntity(id = 2, title = "Physics", dateIso = "2026-12-03")
        val twoDaysExam = ExamEntity(id = 3, title = "Chem", dateIso = "2026-12-04")
        val threeDaysExam = ExamEntity(id = 4, title = "History", dateIso = "2026-12-05")
        val twelveDaysExam = ExamEntity(id = 5, title = "Finals", dateIso = "2026-12-14")

        assertEquals(0L, daysUntilExam(todayExam, now))
        assertEquals(1L, daysUntilExam(tomorrowExam, now))
        assertEquals(2L, daysUntilExam(twoDaysExam, now))
        assertEquals(3L, daysUntilExam(threeDaysExam, now))
        assertEquals(12L, daysUntilExam(twelveDaysExam, now))

        assertTrue(isExamWarmTinted(0L))
        assertTrue(isExamWarmTinted(1L))
        assertTrue(isExamWarmTinted(2L))
        assertFalse(isExamWarmTinted(3L))
        assertFalse(isExamWarmTinted(-1L))

        assertTrue(examCountdownRingProgress(1L) > examCountdownRingProgress(12L))
        assertTrue(examCountdownRingProgress(12L) > examCountdownRingProgress(25L))
        assertEquals(1f, examCountdownRingProgress(0L), 0.001f)

        assertEquals("Today at 9:00 AM", formatExamCountdownLabel(todayExam, now))
        assertEquals("Tomorrow", formatExamCountdownLabel(tomorrowExam, now))
        assertEquals("12 days", formatExamCountdownLabel(twelveDaysExam, now))
    }

    @Test
    fun percentageFormattingAndCoverageCodecRoundTripWork() {
        assertEquals("84%", formatExamPercentageChip(42.0, 50.0))
        assertEquals("90%", formatExamPercentageChip(18.0, 20.0))
        assertNull(formatExamPercentageChip(null, 50.0))
        assertNull(formatExamPercentageChip(10.0, 0.0))

        val topics = listOf("Derivatives", "Chain rule", "Related rates")
        val encoded = ExamCoverageCodec.encode(topics + listOf("  ", "Derivatives"))
        val decoded = ExamCoverageCodec.decode(encoded)
        assertEquals(topics, decoded)
    }

    @Test
    fun examReminderTriggersScheduleThreeStagesAtExpectedTimesAndRespectFlags() {
        // Exam on 2026-12-10; now is 2026-12-02 10:00
        val allThree = ReminderScheduler.findExamReminderTriggers(
            now = now,
            dateIso = "2026-12-10",
            threeDaysEnabled = true,
            oneDayEnabled = true,
            morningEnabled = true
        )
        assertEquals(3, allThree.size)
        assertEquals(
            ExamReminderStage.THREE_DAYS_BEFORE to ZonedDateTime.of(2026, 12, 7, 8, 0, 0, 0, zone),
            allThree[0]
        )
        assertEquals(
            ExamReminderStage.ONE_DAY_BEFORE to ZonedDateTime.of(2026, 12, 9, 20, 0, 0, 0, zone),
            allThree[1]
        )
        assertEquals(
            ExamReminderStage.MORNING_OF to ZonedDateTime.of(2026, 12, 10, 7, 0, 0, 0, zone),
            allThree[2]
        )

        // Disable 3-day reminder and use an exam tomorrow (2026-12-03) so 3-day is past anyway,
        // 1-day before (2026-12-02 20:00) and morning-of (2026-12-03 07:00) remain.
        val partial = ReminderScheduler.findExamReminderTriggers(
            now = now,
            dateIso = "2026-12-03",
            threeDaysEnabled = true,
            oneDayEnabled = false,
            morningEnabled = true
        )
        assertEquals(1, partial.size)
        assertEquals(
            ExamReminderStage.MORNING_OF to ZonedDateTime.of(2026, 12, 3, 7, 0, 0, 0, zone),
            partial[0]
        )

        val item = ExamWithSubject(
            exam = ExamEntity(
                id = 9,
                title = "Midterm Exam",
                dateIso = "2026-12-10",
                timeMinutes = 9 * 60,
                room = "Room 204",
                coverageJson = ExamCoverageCodec.encode(listOf("Limits", "Continuity"))
            ),
            subject = SubjectEntity(id = 1, name = "Calculus", colorIndex = 0)
        )
        assertTrue(
            ReminderScheduler.buildExamReminderTitle(item, ExamReminderStage.ONE_DAY_BEFORE)
                .startsWith("Review time")
        )
        assertTrue(
            ReminderScheduler.buildExamReminderBody(item, ExamReminderStage.ONE_DAY_BEFORE)
                .contains("Topics: Limits, Continuity")
        )
    }
}
