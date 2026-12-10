package com.banyatimer.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CustomSessionBuilderTest {
    @Test fun acceptsAlternatingMultiPhaseSequence() {
        val sequence = CustomSessionSequence("Evening", listOf(
            CustomSessionPhase(CustomPhaseType.HEAT, 8),
            CustomSessionPhase(CustomPhaseType.REST, 5),
            CustomSessionPhase(CustomPhaseType.HEAT, 6)
        ))
        sequence.validate()
        assertTrue(sequence.preview().contains("3. Heat · 6 min"))
    }
    @Test(expected = IllegalArgumentException::class)
    fun rejectsSequenceThatStartsWithRest() {
        CustomSessionSequence("Invalid", listOf(
            CustomSessionPhase(CustomPhaseType.REST, 5), CustomSessionPhase(CustomPhaseType.HEAT, 8)
        )).validate()
    }
    @Test(expected = IllegalArgumentException::class)
    fun rejectsAdjacentPhasesOfSameType() {
        CustomSessionSequence("Invalid", listOf(
            CustomSessionPhase(CustomPhaseType.HEAT, 8), CustomSessionPhase(CustomPhaseType.HEAT, 6)
        )).validate()
    }
    @Test(expected = IllegalArgumentException::class)
    fun rejectsPhaseOutsideSupportedDuration() {
        CustomSessionSequence("Invalid", listOf(
            CustomSessionPhase(CustomPhaseType.HEAT, 61), CustomSessionPhase(CustomPhaseType.REST, 5)
        )).validate()
    }
    @Test(expected = IllegalArgumentException::class)
    fun rejectsMoreThanTwelvePhases() {
        val phases = (0 until 13).map { CustomSessionPhase(if (it % 2 == 0) CustomPhaseType.HEAT else CustomPhaseType.REST, 5) }
        CustomSessionSequence("Too long", phases).validate()
    }
    @Test fun previewPreservesUserDefinedOrder() {
        val sequence = CustomSessionSequence("Custom", listOf(
            CustomSessionPhase(CustomPhaseType.HEAT, 10),
            CustomSessionPhase(CustomPhaseType.REST, 4),
            CustomSessionPhase(CustomPhaseType.HEAT, 7),
            CustomSessionPhase(CustomPhaseType.REST, 6)
        ))
        assertEquals("1. Heat · 10 min\n2. Rest · 4 min\n3. Heat · 7 min\n4. Rest · 6 min", sequence.preview())
    }
}
