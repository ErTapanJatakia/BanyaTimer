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

    @Test(expected = IllegalArgumentException::class)
    fun rejectsInvalidDurations() {
        TimerStateCodec.decode("""{"heat_minutes":0,"rest_minutes":5,"rounds":2,"current_round":1,"is_heat":true,"is_running":false,"started_at":0,"deadline":0,"remaining_ms":60000}""")
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsRunningStateWithoutDeadline() {
        TimerStateCodec.decode("""{"heat_minutes":10,"rest_minutes":5,"rounds":2,"current_round":1,"is_heat":true,"is_running":true,"started_at":1,"deadline":0,"remaining_ms":60000}""")
    }
}
