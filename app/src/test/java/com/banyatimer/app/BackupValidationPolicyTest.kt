package com.banyatimer.app

import org.junit.Assert.assertEquals
import org.junit.Test

class BackupValidationPolicyTest {
    @Test fun acceptsCurrentBackupEnvelope() {
        BackupValidationPolicy.validateEnvelope(1, "1.0.0")
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsUnknownBackupSchema() {
        BackupValidationPolicy.validateEnvelope(2, "1.0.0")
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsMissingOrMalformedAppVersion() {
        BackupValidationPolicy.validateEnvelope(1, "")
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsUnsupportedMajorAppVersion() {
        BackupValidationPolicy.validateEnvelope(1, "2.0.0")
    }

    @Test fun acceptsUniquePositiveSessionStartTimes() {
        val starts = mutableSetOf<Long>()
        BackupValidationPolicy.acceptSessionStart(100L, starts)
        BackupValidationPolicy.acceptSessionStart(200L, starts)
        assertEquals(setOf(100L, 200L), starts)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsDuplicateSessionStartTimes() {
        BackupValidationPolicy.acceptSessionStart(100L, mutableSetOf(100L))
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsNonPositiveSessionStartTimes() {
        BackupValidationPolicy.acceptSessionStart(0L, mutableSetOf())
    }

    @Test fun acceptsTextAtSupportedLength() {
        BackupValidationPolicy.validateFieldLength("x".repeat(2000), 2000, "Observation value")
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsTextBeyondSupportedLength() {
        BackupValidationPolicy.validateFieldLength("x".repeat(2001), 2000, "Observation value")
    }

    @Test fun acceptsUniqueNonBlankCompletionKeys() {
        val keys = mutableSetOf<String>()
        BackupValidationPolicy.acceptCompletionKey("completion-1", keys)
        BackupValidationPolicy.acceptCompletionKey("completion-2", keys)
        assertEquals(setOf("completion-1", "completion-2"), keys)
    }

    @Test fun allowsLegacySessionsWithoutCompletionKeys() {
        BackupValidationPolicy.acceptCompletionKey(null, mutableSetOf())
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsBlankCompletionKey() {
        BackupValidationPolicy.acceptCompletionKey(" ", mutableSetOf())
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsDuplicateCompletionKey() {
        BackupValidationPolicy.acceptCompletionKey("duplicate", mutableSetOf("duplicate"))
    }

    @Test fun acceptsNullOrPositiveObservationSessionTimestamp() {
        BackupValidationPolicy.validateObservationSessionTimestamp(null)
        BackupValidationPolicy.validateObservationSessionTimestamp(1L)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsNonPositiveObservationSessionTimestamp() {
        BackupValidationPolicy.validateObservationSessionTimestamp(0L)
    }

    @Test fun acceptsConsistentUniqueRoundEventIdentity() {
        val keys = mutableSetOf<String>()
        BackupValidationPolicy.acceptRoundEvent("123:2:heat", 123L, 2, "heat", keys)
        assertEquals(setOf("123:2:heat"), keys)
    }

    @Test fun acceptsRoundEventBoundaryRoundsAndBothPhases() {
        BackupValidationPolicy.acceptRoundEvent("123:1:heat", 123L, 1, "heat", mutableSetOf())
        BackupValidationPolicy.acceptRoundEvent("123:12:rest", 123L, 12, "rest", mutableSetOf())
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsRoundEventBelowMinimumRound() {
        BackupValidationPolicy.acceptRoundEvent("123:0:heat", 123L, 0, "heat", mutableSetOf())
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsRoundEventAboveMaximumRound() {
        BackupValidationPolicy.acceptRoundEvent("123:13:rest", 123L, 13, "rest", mutableSetOf())
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsUnknownRoundEventPhase() {
        BackupValidationPolicy.acceptRoundEvent("123:2:cooldown", 123L, 2, "cooldown", mutableSetOf())
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsNonPositiveRoundEventTimestamp() {
        BackupValidationPolicy.acceptRoundEvent("0:2:heat", 0L, 2, "heat", mutableSetOf())
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsMismatchedRoundEventKey() {
        BackupValidationPolicy.acceptRoundEvent("123:2:rest", 123L, 2, "heat", mutableSetOf())
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsDuplicateRoundEventKey() {
        BackupValidationPolicy.acceptRoundEvent("123:2:heat", 123L, 2, "heat", mutableSetOf("123:2:heat"))
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsOverlongRoundEventKey() {
        BackupValidationPolicy.acceptRoundEvent("x".repeat(129), 123L, 2, "heat", mutableSetOf())
    }
}
