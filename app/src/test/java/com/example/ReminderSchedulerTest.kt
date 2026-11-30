package com.example

import com.example.data.local.ClassSessionEntity
import com.example.data.local.ClassSessionWithSubject
import com.example.data.local.SubjectEntity
import com.example.notifications.ReminderScheduler
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

class ReminderSchedulerTest {

    @Test
    fun classNotificationTextMatchesExpectedFormat() {
        val full = ReminderScheduler.buildClassNotificationText(
            leadMinutes = 15,
            room = "Room 204",
            yearLevel = "Grade 12",
            section = "STEM-A"
        )
        assertEquals("Starts in 15 min, Room 204, Grade 12 STEM-A", full)

        val noSection = ReminderScheduler.buildClassNotificationText(
            leadMinutes = 10,
            room = "Lab 3",
            yearLevel = "",
            section = ""
        )
        assertEquals("Starts in 10 min, Lab 3", noSection)
    }

    @Test
    fun dailySummaryTextFormatsSortedClasses() {
        val math = SubjectEntity(id = 1, name = "Math", teacher = "", room = "Room 204", colorIndex = 0)
        val sci = SubjectEntity(id = 2, name = "Science", teacher = "", room = "Room 3B", colorIndex = 1)
        val sessions = listOf(
            ClassSessionWithSubject(
                session = ClassSessionEntity(
                    id = 2, subjectId = 2, weekday = 1,
                    startMinutes = 10 * 60, endMinutes = 11 * 60,
                    room = "", yearLevel = "", section = "", teacher = ""
                ),
                subject = sci
            ),
            ClassSessionWithSubject(
                session = ClassSessionEntity(
                    id = 1, subjectId = 1, weekday = 1,
                    startMinutes = 8 * 60, endMinutes = 9 * 60,
                    room = "", yearLevel = "", section = "", teacher = ""
                ),
                subject = math
            )
        )

        val summary = ReminderScheduler.buildDailySummaryText(sessions)
        assertEquals("Today: Math 8:00 AM, Room 204; Science 10:00 AM, Room 3B", summary)
    }

    @Test
    fun nextClassTriggerSkipsHolidaysAndQuietDays() {
        val zone = ZoneId.of("UTC")
        // Monday 2026-11-30 07:00 UTC
        val now = ZonedDateTime.of(2026, 11, 30, 7, 0, 0, 0, zone)
        // Holiday on 2026-11-30 (Mon), next Monday class is 2026-12-07
        val trigger = ReminderScheduler.findNextClassTrigger(
            now = now,
            weekday = 1,
            startMinutes = 8 * 60, // 8:00 AM
            leadMinutes = 15,
            quietWeekdays = emptySet(),
            holidayDates = setOf(LocalDate.of(2026, 11, 30))
        )
        assertNotNull(trigger)
        assertEquals(ZonedDateTime.of(2026, 12, 7, 7, 45, 0, 0, zone), trigger)
    }

    @Test
    fun nextDailySummaryTriggerSkipsQuietWeekdays() {
        val zone = ZoneId.of("UTC")
        // Monday 2026-11-30 07:00 UTC -> 6:30 AM passed today; if Tue (2) is quiet, picks Wed 2026-12-02 06:30
        val now = ZonedDateTime.of(2026, 11, 30, 7, 0, 0, 0, zone)
        val trigger = ReminderScheduler.findNextDailySummaryTrigger(
            now = now,
            summaryMinutes = 6 * 60 + 30,
            quietWeekdays = setOf(2),
            holidayDates = emptySet()
        )
        assertNotNull(trigger)
        assertEquals(ZonedDateTime.of(2026, 12, 2, 6, 30, 0, 0, zone), trigger)
    }
}
