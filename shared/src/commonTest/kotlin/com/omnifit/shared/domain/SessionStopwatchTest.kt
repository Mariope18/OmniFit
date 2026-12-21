package com.omnifit.shared.domain

import com.omnifit.shared.model.ActiveSessionDraft
import com.omnifit.shared.model.ActiveWorkoutKind
import com.omnifit.shared.model.ActiveWorkoutRef
import com.omnifit.shared.model.WorkoutSource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SessionStopwatchTest {
    private fun sampleDraft() = ActiveSessionDraft(
        ref = ActiveWorkoutRef(kind = ActiveWorkoutKind.SINGLE, singleTemplateId = "s1"),
        title = "Upper A",
        source = WorkoutSource.PERSONAL,
        startedAtEpochMs = 1_000L
    )

    @Test
    fun startsIdleAtZeroWithoutTicking() {
        val draft = sampleDraft()
        assertFalse(SessionStopwatch.isRunning(draft))
        assertFalse(SessionStopwatch.hasStarted(draft))
        assertEquals(0, SessionStopwatch.currentElapsedSec(draft, nowEpochMs = 60_000L))
    }

    @Test
    fun tracksElapsedAcrossStartPauseAndResume() {
        val draft = sampleDraft()

        // Start at t = 10s
        val running = SessionStopwatch.startOrResume(draft, nowEpochMs = 10_000L)
        assertTrue(SessionStopwatch.isRunning(running))
        assertTrue(SessionStopwatch.hasStarted(running))
        assertEquals(10_000L, running.startedAtEpochMs)
        assertEquals(45, SessionStopwatch.currentElapsedSec(running, nowEpochMs = 55_000L))

        // Pause at t = 55s -> frozen at 45s even when time advances to t = 120s
        val paused = SessionStopwatch.pause(running, nowEpochMs = 55_000L)
        assertFalse(SessionStopwatch.isRunning(paused))
        assertTrue(SessionStopwatch.hasStarted(paused))
        assertEquals(45, paused.accumulatedElapsedSec)
        assertEquals(45, SessionStopwatch.currentElapsedSec(paused, nowEpochMs = 120_000L))

        // Resume at t = 120s -> after 15 more seconds, elapsed = 60s, startedAtEpochMs preserved
        val resumed = SessionStopwatch.startOrResume(paused, nowEpochMs = 120_000L)
        assertTrue(SessionStopwatch.isRunning(resumed))
        assertEquals(10_000L, resumed.startedAtEpochMs)
        assertEquals(60, SessionStopwatch.currentElapsedSec(resumed, nowEpochMs = 135_000L))
    }

    @Test
    fun resetClearsElapsedAndStopsTimer() {
        val running = SessionStopwatch.startOrResume(sampleDraft(), nowEpochMs = 10_000L)
        val paused = SessionStopwatch.pause(running, nowEpochMs = 90_000L)
        assertEquals(80, paused.accumulatedElapsedSec)

        val reset = SessionStopwatch.reset(paused, nowEpochMs = 200_000L)
        assertFalse(SessionStopwatch.isRunning(reset))
        assertFalse(SessionStopwatch.hasStarted(reset))
        assertEquals(0, SessionStopwatch.currentElapsedSec(reset, nowEpochMs = 250_000L))
        assertEquals(200_000L, reset.startedAtEpochMs)
    }
}
