package com.banyatimer.app

import org.junit.Assert.assertNotNull
import org.junit.Test

class SecureKeyAvailabilityPolicyTest {
    @Test fun existingKeyIsAcceptedForEncryptionOrDecryption() {
        SecureKeyAvailabilityPolicy.requireAvailable(keyPresent = true, createIfMissing = false)
        SecureKeyAvailabilityPolicy.requireAvailable(keyPresent = true, createIfMissing = true)
    }

    @Test fun missingKeyMayBeCreatedForNewEncryption() {
        SecureKeyAvailabilityPolicy.requireAvailable(keyPresent = false, createIfMissing = true)
    }

    @Test(expected = IllegalStateException::class)
    fun missingKeyIsNeverRecreatedDuringDecryption() {
        SecureKeyAvailabilityPolicy.requireAvailable(keyPresent = false, createIfMissing = false)
    }

    @Test fun failureMessageExplainsDataPreservation() {
        try {
            SecureKeyAvailabilityPolicy.requireAvailable(keyPresent = false, createIfMissing = false)
        } catch (error: IllegalStateException) {
            assertNotNull(error.message)
            org.junit.Assert.assertTrue(error.message!!.contains("no replacement key was generated"))
        }
    }
}
