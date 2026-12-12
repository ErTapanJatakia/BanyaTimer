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

    @Test fun acceptsObservationRecordAtAllFieldLengthBoundaries() {
        BackupValidationPolicy.validateObservationRecord(
            1L, "k".repeat(32), "v".repeat(2000), "s".repeat(64)
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsZeroObservationRecordTimestamp() {
        BackupValidationPolicy.validateObservationRecord(0L, "temperature", "80", "manual")
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsBlankObservationRecordFields() {
        BackupValidationPolicy.validateObservationRecord(1L, " ", "80", "manual")
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsOverlongObservationKind() {
        BackupValidationPolicy.validateObservationRecord(1L, "k".repeat(33), "80", "manual")
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsOverlongObservationValue() {
        BackupValidationPolicy.validateObservationRecord(1L, "temperature", "v".repeat(2001), "manual")
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsOverlongObservationSource() {
        BackupValidationPolicy.validateObservationRecord(1L, "temperature", "80", "s".repeat(65))
    }

    @Test fun acceptsSupportedRoundEventOutcomes() {
        BackupValidationPolicy.validateRoundEventOutcome("completed", 1L)
        BackupValidationPolicy.validateRoundEventOutcome("skipped", Long.MAX_VALUE)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsUnknownRoundEventOutcome() {
        BackupValidationPolicy.validateRoundEventOutcome("pending", 1L)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsNonPositiveRoundEventOccurrenceTime() {
        BackupValidationPolicy.validateRoundEventOutcome("completed", 0L)
    }

    @Test fun acceptsNullOrPositiveObservationSessionTimestamp() {
        BackupValidationPolicy.validateObservationSessionTimestamp(null)
        BackupValidationPolicy.validateObservationSessionTimestamp(1L)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsNonPositiveObservationSessionTimestamp() {
        BackupValidationPolicy.validateObservationSessionTimestamp(0L)
    }

    @Test fun acceptsLegacyUnlinkedAndKnownSessionObservations() {
        val known = setOf(100L, 200L)
        BackupValidationPolicy.validateObservationSessionReference(null, known)
        BackupValidationPolicy.validateObservationSessionReference(100L, known)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsObservationReferencingMissingSession() {
        BackupValidationPolicy.validateObservationSessionReference(300L, setOf(100L, 200L))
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

    @Test fun acceptsRoundEventLinkedToKnownSession() {
        BackupValidationPolicy.acceptRoundEvent(
            "123:2:heat", 123L, 2, "heat", mutableSetOf(), setOf(123L)
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsRoundEventReferencingMissingSession() {
        BackupValidationPolicy.acceptRoundEvent(
            "123:2:heat", 123L, 2, "heat", mutableSetOf(), setOf(456L)
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsZeroBackupSchemaVersion() {
        BackupValidationPolicy.validateEnvelope(0, "1.0.0")
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsNegativeBackupSchemaVersion() {
        BackupValidationPolicy.validateEnvelope(-1, "1.0.0")
    }

    @Test fun acceptsSemanticVersionWithPatchAndMinorUpdates() {
        BackupValidationPolicy.validateEnvelope(1, "1.12.345")
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsVersionWithSuffixOrWhitespace() {
        BackupValidationPolicy.validateEnvelope(1, "1.0.0-beta")
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsVersionWithMissingComponent() {
        BackupValidationPolicy.validateEnvelope(1, "1.0")
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsNegativeSessionStartTimestamp() {
        BackupValidationPolicy.acceptSessionStart(-1L, mutableSetOf())
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsNonPositiveMaximumFieldLength() {
        BackupValidationPolicy.validateFieldLength("", 0, "Observation value")
    }

    @Test fun acceptsCompletionKeyAtMaximumLength() {
        BackupValidationPolicy.acceptCompletionKey("c".repeat(128), mutableSetOf())
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsCompletionKeyBeyondMaximumLength() {
        BackupValidationPolicy.acceptCompletionKey("c".repeat(129), mutableSetOf())
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsNegativeObservationSessionTimestamp() {
        BackupValidationPolicy.validateObservationSessionTimestamp(-1L)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsRoundEventKeyWithWrongTimestamp() {
        BackupValidationPolicy.acceptRoundEvent("124:2:heat", 123L, 2, "heat", mutableSetOf())
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsRoundEventKeyWithWrongRound() {
        BackupValidationPolicy.acceptRoundEvent("123:3:heat", 123L, 2, "heat", mutableSetOf())
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsRoundEventKeyWithWrongPhase() {
        BackupValidationPolicy.acceptRoundEvent("123:2:rest", 123L, 2, "heat", mutableSetOf())
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsNegativeRoundEventTimestamp() {
        BackupValidationPolicy.acceptRoundEvent("-1:2:heat", -1L, 2, "heat", mutableSetOf())
    }

    @Test fun failedRoundEventValidationDoesNotReserveItsIdentity() {
        val keys = mutableSetOf<String>()
        try {
            BackupValidationPolicy.acceptRoundEvent("123:2:heat", 123L, 2, "rest", keys)
        } catch (_: IllegalArgumentException) {
            // Expected: a rejected record must not mutate the duplicate-detection set.
        }
        assertEquals(emptySet<String>(), keys)
        BackupValidationPolicy.acceptRoundEvent("123:2:heat", 123L, 2, "heat", keys)
        assertEquals(setOf("123:2:heat"), keys)
    }

    @Test fun duplicateSessionRejectionDoesNotChangeExistingStarts() {
        val starts = mutableSetOf(100L, 200L)
        try {
            BackupValidationPolicy.acceptSessionStart(100L, starts)
        } catch (_: IllegalArgumentException) {
            // Expected duplicate.
        }
        assertEquals(setOf(100L, 200L), starts)
    }

    @Test fun acceptsObservationReferenceToNullForLegacyBackupRows() {
        BackupValidationPolicy.validateObservationSessionReference(null, emptySet())
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsAppVersionWithLeadingWhitespace() {
        BackupValidationPolicy.validateEnvelope(1, " 1.0.0")
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsAppVersionWithTrailingWhitespace() {
        BackupValidationPolicy.validateEnvelope(1, "1.0.0 ")
    }

}
