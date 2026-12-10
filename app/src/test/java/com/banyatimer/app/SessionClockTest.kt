package com.banyatimer.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SessionClockTest {
    @Test(expected = IllegalArgumentException::class)
    fun createRejectsOutOfRangeHeatDuration() {
        SessionClock.create(0, 5, 3)
    }

    @Test(expected = IllegalArgumentException::class)
    fun createRejectsOutOfRangeRestDuration() {
        SessionClock.create(10, 61, 3)
    }

    @Test(expected = IllegalArgumentException::class)
    fun createRejectsOutOfRangeRoundCount() {
        SessionClock.create(10, 5, 13)
    }

    @Test fun startPersistsDeadlineAndPauseCapturesRemainingTime() {
        val started = SessionClock.start(SessionClock.create(2, 1, 2), 10_000L)
        assertEquals(130_000L, started.deadlineEpochMs)
        val paused = SessionClock.pause(started, 40_000L)
        assertFalse(paused.isRunning)
        assertEquals(90_000L, paused.remainingMs)
        assertEquals(0L, paused.deadlineEpochMs)
    }

    @Test fun reconcileAdvancesHeatToRestAndNextRound() {
        val started = SessionClock.start(SessionClock.create(1, 2, 2), 1_000L)
        val rest = SessionClock.reconcile(started, 61_000L)
        assertTrue(rest.isRunning)
        assertFalse(rest.isHeat)
        assertEquals(1, rest.currentRound)
        assertEquals(181_000L, rest.deadlineEpochMs)

        val secondHeat = SessionClock.reconcile(rest, 181_000L)
        assertTrue(secondHeat.isHeat)
        assertEquals(2, secondHeat.currentRound)
        assertEquals(241_000L, secondHeat.deadlineEpochMs)
    }

    @Test fun reconcileCatchesUpAcrossMultipleElapsedPhases() {
        val started = SessionClock.start(SessionClock.create(1, 1, 2), 0L)
        val recovered = SessionClock.reconcile(started, 125_000L)
        assertTrue(recovered.isRunning)
        assertTrue(recovered.isHeat)
        assertEquals(2, recovered.currentRound)
        assertEquals(180_000L, recovered.deadlineEpochMs)
        assertEquals(55_000L, recovered.remainingMs)
    }

    @Test fun reconcileMarksTheEntireSessionComplete() {
        val started = SessionClock.start(SessionClock.create(1, 1, 1), 0L)
        val finished = SessionClock.reconcile(started, 120_000L)
        assertFalse(finished.isRunning)
        assertEquals(0L, finished.remainingMs)
        assertEquals(0L, finished.deadlineEpochMs)
    }

    @Test fun reconcileSafelyPausesAStoredRunningStateWithoutAValidDeadline() {
        val started = SessionClock.start(SessionClock.create(2, 1, 2), 1_000L)
        val corrupted = started.copy(deadlineEpochMs = 0L)

        val recovered = SessionClock.reconcile(corrupted, 5_000L)

        assertFalse(recovered.isRunning)
        assertEquals(0L, recovered.deadlineEpochMs)
        assertTrue(recovered.isHeat)
        assertEquals(120_000L, recovered.remainingMs)
    }

    @Test fun reconcileSafelyPausesAStoredRunningStateWithANegativeDeadline() {
        val started = SessionClock.start(SessionClock.create(2, 1, 2), 1_000L)
        val corrupted = started.copy(deadlineEpochMs = -1L)

        val recovered = SessionClock.reconcile(corrupted, 5_000L)

        assertFalse(recovered.isRunning)
        assertEquals(120_000L, recovered.remainingMs)
    }

    @Test fun pausedTimerCanResumeWithoutResettingTheSessionStart() {
        val started = SessionClock.start(SessionClock.create(2, 1, 1), 5_000L)
        val paused = SessionClock.pause(started, 35_000L)
        val resumed = SessionClock.start(paused, 50_000L)
        assertEquals(5_000L, resumed.startedAtEpochMs)
        assertEquals(140_000L, resumed.deadlineEpochMs)
    }
    @Test fun reconcileTransitionsAtTheExactHeatDeadline() {
        val started = SessionClock.start(SessionClock.create(1, 1, 1), 10_000L)

        val atBoundary = SessionClock.reconcile(started, 70_000L)

        assertTrue(atBoundary.isRunning)
        assertFalse(atBoundary.isHeat)
        assertEquals(130_000L, atBoundary.deadlineEpochMs)
        assertEquals(60_000L, atBoundary.remainingMs)
    }

    @Test fun reconcileCompletesWhenAllPhasesElapsedEvenAfterLongAbsence() {
        val started = SessionClock.start(SessionClock.create(1, 1, 2), 0L)

        val recovered = SessionClock.reconcile(started, 24 * 60 * 60 * 1000L)

        assertFalse(recovered.isRunning)
        assertEquals(0L, recovered.remainingMs)
        assertEquals(0L, recovered.deadlineEpochMs)
        assertEquals(2, recovered.currentRound)
    }

    @Test fun pausedStateDoesNotAdvanceWhenReconciled() {
        val started = SessionClock.start(SessionClock.create(2, 1, 2), 1_000L)
        val paused = SessionClock.pause(started, 31_000L)

        val reconciled = SessionClock.reconcile(paused, 10_000_000L)

        assertFalse(reconciled.isRunning)
        assertEquals(paused.remainingMs, reconciled.remainingMs)
        assertEquals(paused.currentRound, reconciled.currentRound)
        assertEquals(paused.isHeat, reconciled.isHeat)
    }


    @Test fun skipHeatMovesToRestAndKeepsRunningDeadline() {
        val running = SessionClock.start(SessionClock.create(2, 1, 2), 10_000L)
        val skipped = SessionClock.skipPhase(running, 20_000L)
        assertFalse(skipped.isHeat)
        assertTrue(skipped.isRunning)
        assertEquals(80_000L, skipped.deadlineEpochMs)
        assertEquals(60_000L, skipped.remainingMs)
    }

    @Test fun skipFinalRestCompletesSession() {
        val finalRest = SessionState(2, 1, 1, currentRound = 1, isHeat = false,
            isRunning = true, startedAtEpochMs = 1_000L, deadlineEpochMs = 61_000L, remainingMs = 60_000L)
        val completed = SessionClock.skipPhase(finalRest, 10_000L)
        assertFalse(completed.isRunning)
        assertEquals(0L, completed.remainingMs)
        assertEquals(0L, completed.deadlineEpochMs)
    }

    @Test fun skipPausedPhaseKeepsTimerPaused() {
        val paused = SessionClock.create(2, 1, 2).copy(isHeat = true, isRunning = false, remainingMs = 30_000L)
        val skipped = SessionClock.skipPhase(paused, 99_000L)
        assertFalse(skipped.isRunning)
        assertFalse(skipped.isHeat)
        assertEquals(60_000L, skipped.remainingMs)
    }

    @Test fun customSequenceRunsVariablePhasesAndCompletes() {
        val sequence = CustomSessionSequence("Contrast", listOf(
            CustomSessionPhase(CustomPhaseType.HEAT, 2),
            CustomSessionPhase(CustomPhaseType.REST, 1),
            CustomSessionPhase(CustomPhaseType.HEAT, 3),
            CustomSessionPhase(CustomPhaseType.REST, 2)
        ))
        val started = SessionClock.start(SessionClock.createCustom(sequence), 10_000L)
        assertEquals(130_000L, started.deadlineEpochMs)
        val rest = SessionClock.reconcile(started, 130_000L)
        assertFalse(rest.isHeat)
        assertEquals(2, rest.currentRound)
        assertEquals(190_000L, rest.deadlineEpochMs)
        val finalHeat = SessionClock.reconcile(rest, 190_000L)
        assertTrue(finalHeat.isHeat)
        assertEquals(3, finalHeat.currentRound)
        assertEquals(370_000L, finalHeat.deadlineEpochMs)
        val finalRest = SessionClock.reconcile(finalHeat, 370_000L)
        assertFalse(finalRest.isHeat)
        assertEquals(4, finalRest.currentRound)
        val complete = SessionClock.reconcile(finalRest, 490_000L)
        assertFalse(complete.isRunning)
        assertEquals(0L, complete.remainingMs)
    }

    @Test fun customSequenceSkipAdvancesExactlyOnePhase() {
        val sequence = CustomSessionSequence("Short", listOf(
            CustomSessionPhase(CustomPhaseType.HEAT, 2),
            CustomSessionPhase(CustomPhaseType.REST, 1)
        ))
        val running = SessionClock.start(SessionClock.createCustom(sequence), 1_000L)
        val skipped = SessionClock.skipPhase(running, 5_000L)
        assertFalse(skipped.isHeat)
        assertEquals(2, skipped.currentRound)
        assertEquals(65_000L, skipped.deadlineEpochMs)
    }

    @Test fun customSequenceStateSurvivesTimerCodecRoundTrip() {
        val state = SessionClock.start(SessionClock.createCustom(CustomSessionSequence("Round trip", listOf(
            CustomSessionPhase(CustomPhaseType.HEAT, 2),
            CustomSessionPhase(CustomPhaseType.REST, 1)
        ))), 100L)
        assertEquals(state, TimerStateCodec.decode(TimerStateCodec.encode(state)))
    }

    @Test fun addRoundExtendsConfiguredSession() {
        val state = SessionClock.create(2, 1, 2)
        assertEquals(3, SessionClock.addRound(state).rounds)
    }

    @Test(expected = IllegalArgumentException::class)
    fun addRoundRejectsMoreThanTwelveRounds() {
        SessionClock.addRound(SessionClock.create(2, 1, 12))
    }
}
