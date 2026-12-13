package com.banyatimer.app

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test

class SecureCiphertextEnvelopeTest {
    @Test fun packsAndUnpacksNonceAndAuthenticatedCiphertext() {
        val iv = ByteArray(SecureCiphertextEnvelope.IV_LENGTH) { it.toByte() }
        val ciphertextAndTag = ByteArray(SecureCiphertextEnvelope.TAG_LENGTH_BYTES + 5) { (it + 10).toByte() }

        val (decodedIv, decodedCiphertext) =
            SecureCiphertextEnvelope.unpack(SecureCiphertextEnvelope.pack(iv, ciphertextAndTag))

        assertArrayEquals(iv, decodedIv)
        assertArrayEquals(ciphertextAndTag, decodedCiphertext)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsNonceWithWrongLength() {
        SecureCiphertextEnvelope.pack(ByteArray(11), ByteArray(16))
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsCiphertextWithoutCompleteAuthenticationTag() {
        SecureCiphertextEnvelope.pack(ByteArray(12), ByteArray(15))
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsTruncatedEnvelope() {
        SecureCiphertextEnvelope.unpack(ByteArray(27))
    }

    @Test fun associatedDataSeparatesAliasesAndStorageContexts() {
        val preferences = SecureCiphertextEnvelope.associatedData("key-v1", "preferences:session")
        val anotherPreference = SecureCiphertextEnvelope.associatedData("key-v1", "preferences:other")
        val anotherAlias = SecureCiphertextEnvelope.associatedData("key-v2", "preferences:session")

        org.junit.Assert.assertFalse(preferences.contentEquals(anotherPreference))
        org.junit.Assert.assertFalse(preferences.contentEquals(anotherAlias))
        assertEquals("banyatimer|key-v1|preferences:session", String(preferences, Charsets.UTF_8))
    }

    @Test fun minimumValidEnvelopeContainsNonceAndFullTag() {
        val envelope = SecureCiphertextEnvelope.pack(ByteArray(12), ByteArray(16))
        assertEquals(28, envelope.size)
        val (iv, ciphertextAndTag) = SecureCiphertextEnvelope.unpack(envelope)
        assertEquals(12, iv.size)
        assertEquals(16, ciphertextAndTag.size)
    }
}
