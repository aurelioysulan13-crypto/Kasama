package com.example

import com.example.data.local.PomodoroPhase
import com.example.ui.screens.formatCountdownMillis
import org.junit.Assert.assertEquals
import org.junit.Test

class StudyTimerTest {

    @Test
    fun countdownFormattingPadsMinutesAndSeconds() {
        assertEquals("25:00", formatCountdownMillis(25 * 60_000L))
        assertEquals("05:00", formatCountdownMillis(5 * 60_000L))
        assertEquals("00:09", formatCountdownMillis(8_200L))
        assertEquals("00:00", formatCountdownMillis(0L))
    }

    @Test
    fun pomodoroPhaseRoundTripFromStorageKey() {
        assertEquals(PomodoroPhase.FOCUS, PomodoroPhase.fromKey("FOCUS"))
        assertEquals(PomodoroPhase.SHORT_BREAK, PomodoroPhase.fromKey("SHORT_BREAK"))
        assertEquals(PomodoroPhase.LONG_BREAK, PomodoroPhase.fromKey("LONG_BREAK"))
        assertEquals(PomodoroPhase.FOCUS, PomodoroPhase.fromKey("UNKNOWN"))
    }
}
