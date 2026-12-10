package com.banyatimer.app

import org.junit.Assert.assertEquals
import org.junit.Test

class BackupValidationPolicyTest {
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
        val keys = mutableSetOf("duplicate")
        BackupValidationPolicy.acceptCompletionKey("duplicate", keys)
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

    @Test(expected = IllegalArgumentException::class)
    fun rejectsMismatchedRoundEventKey() {
        BackupValidationPolicy.acceptRoundEvent("123:2:rest", 123L, 2, "heat", mutableSetOf())
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsDuplicateRoundEventKey() {
        BackupValidationPolicy.acceptRoundEvent("123:2:heat", 123L, 2, "heat", mutableSetOf("123:2:heat"))
    }
}
