package com.banyatimer.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TimerStateCodecTest {
    @Test fun roundTripsRunningTimerState() {
        val state = SessionState(10, 5, 3, 2, false, true, 1234L, 98765L, 97531L)
        val decoded = TimerStateCodec.decode(TimerStateCodec.encode(state))
        assertEquals(state, decoded)
    }

    @Test fun roundTripsPausedTimerState() {
        val state = SessionState(8, 4, 2, 1, true, false, 1234L, 0L, 240000L)
        assertEquals(state, TimerStateCodec.decode(TimerStateCodec.encode(state)))
    }

    @Test fun acceptsLegacyTimerPayloadWithoutCustomPhases() {
        val payload = """{"heat_minutes":10,"rest_minutes":5,"rounds":2,"current_round":1,"is_heat":true,"is_running":false,"started_at":0,"deadline":0,"remaining_ms":600000}"""
        val decoded = TimerStateCodec.decode(payload)
        assertTrue(decoded.customPhases.isEmpty())
        assertEquals(2, decoded.rounds)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsInvalidDurations() {
        TimerStateCodec.decode("""{"heat_minutes":0,"rest_minutes":5,"rounds":2,"current_round":1,"is_heat":true,"is_running":false,"started_at":0,"deadline":0,"remaining_ms":60000}""")
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsRunningStateWithoutDeadline() {
        TimerStateCodec.decode("""{"heat_minutes":10,"rest_minutes":5,"rounds":2,"current_round":1,"is_heat":true,"is_running":true,"started_at":1,"deadline":0,"remaining_ms":60000}""")
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsCustomSequenceThatDoesNotBeginWithHeat() {
        val state = SessionClock.createCustom(CustomSessionSequence("Invalid", listOf(
            CustomSessionPhase(CustomPhaseType.HEAT, 1),
            CustomSessionPhase(CustomPhaseType.REST, 1)
        )))
        val payload = TimerStateCodec.encode(state).replace("HEAT:1,REST:1", "REST:1,HEAT:1")
        TimerStateCodec.decode(payload)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsAdjacentCustomPhasesOfTheSameType() {
        val state = SessionState(1, 1, 2, remainingMs = 60_000L,
            customPhases = listOf(
                CustomSessionPhase(CustomPhaseType.HEAT, 1),
                CustomSessionPhase(CustomPhaseType.HEAT, 2)
            ))
        TimerStateCodec.decode(TimerStateCodec.encode(state))
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsCustomPhaseCountThatDiffersFromRoundCount() {
        val state = SessionState(1, 1, 2, remainingMs = 60_000L,
            customPhases = listOf(CustomSessionPhase(CustomPhaseType.HEAT, 1)))
        TimerStateCodec.decode(TimerStateCodec.encode(state))
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsCustomPhaseThatDisagreesWithCurrentPhaseFlag() {
        val state = SessionState(1, 1, 2, currentRound = 2, isHeat = true,
            remainingMs = 60_000L,
            customPhases = listOf(
                CustomSessionPhase(CustomPhaseType.HEAT, 1),
                CustomSessionPhase(CustomPhaseType.REST, 1)
            ))
        TimerStateCodec.decode(TimerStateCodec.encode(state))
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsCustomPhaseOutsideSupportedDurationRange() {
        val state = SessionState(1, 1, 2, remainingMs = 60_000L,
            customPhases = listOf(
                CustomSessionPhase(CustomPhaseType.HEAT, 0),
                CustomSessionPhase(CustomPhaseType.REST, 1)
            ))
        TimerStateCodec.decode(TimerStateCodec.encode(state))
    }
}
