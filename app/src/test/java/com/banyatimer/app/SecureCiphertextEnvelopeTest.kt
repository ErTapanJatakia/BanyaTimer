package com.banyatimer.app

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test
import javax.crypto.AEADBadTagException
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.spec.GCMParameterSpec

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

    @Test(expected = IllegalArgumentException::class)
    fun rejectsBlankKeystoreAliasInAuthenticatedContext() {
        SecureCiphertextEnvelope.associatedData("  ", "preferences:theme")
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsBlankStorageContextInAuthenticatedData() {
        SecureCiphertextEnvelope.associatedData("banyatimer-key", "  ")
    }

    @Test fun gcmAuthenticatesTheAssociatedStorageContext() {
        val key = KeyGenerator.getInstance("AES").apply { init(128) }.generateKey()
        val iv = ByteArray(SecureCiphertextEnvelope.IV_LENGTH) { (it + 1).toByte() }
        val aad = SecureCiphertextEnvelope.associatedData("observations-key", "observations:payload:v2")
        val plaintext = "temperature note — баня 🔥".toByteArray(Charsets.UTF_8)
        val encrypt = Cipher.getInstance("AES/GCM/NoPadding")
        encrypt.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(128, iv))
        encrypt.updateAAD(aad)
        val envelope = SecureCiphertextEnvelope.pack(iv, encrypt.doFinal(plaintext))

        val (decodedIv, ciphertext) = SecureCiphertextEnvelope.unpack(envelope)
        val decrypt = Cipher.getInstance("AES/GCM/NoPadding")
        decrypt.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, decodedIv))
        decrypt.updateAAD(aad)
        assertArrayEquals(plaintext, decrypt.doFinal(ciphertext))

        val wrongContext = Cipher.getInstance("AES/GCM/NoPadding")
        wrongContext.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, decodedIv))
        wrongContext.updateAAD(SecureCiphertextEnvelope.associatedData("observations-key", "observations:other:v2"))
        try {
            wrongContext.doFinal(ciphertext)
            throw AssertionError("Ciphertext must not authenticate under a different storage context.")
        } catch (_: AEADBadTagException) {
            // Expected: GCM authenticates the AAD as well as the ciphertext.
        }
    }

    @Test fun gcmDetectsCiphertextAndTagTampering() {
        val key = KeyGenerator.getInstance("AES").apply { init(128) }.generateKey()
        val iv = ByteArray(SecureCiphertextEnvelope.IV_LENGTH) { (it + 2).toByte() }
        val aad = SecureCiphertextEnvelope.associatedData("test-key", "test:field")
        val encrypt = Cipher.getInstance("AES/GCM/NoPadding")
        encrypt.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(128, iv))
        encrypt.updateAAD(aad)
        val ciphertext = encrypt.doFinal("protected".toByteArray(Charsets.UTF_8))
        val tampered = ciphertext.copyOf().also { it[it.lastIndex] = (it.last().toInt() xor 1).toByte() }
        val decrypt = Cipher.getInstance("AES/GCM/NoPadding")
        decrypt.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
        decrypt.updateAAD(aad)
        try {
            decrypt.doFinal(tampered)
            throw AssertionError("Modified authenticated ciphertext must be rejected.")
        } catch (_: AEADBadTagException) {
            // Expected integrity failure.
        }
    }

    @Test fun gcmRoundTripsEmptyAndUnicodePayloads() {
        val key = KeyGenerator.getInstance("AES").apply { init(128) }.generateKey()
        listOf("", "баня 🧖‍♂️ — 温度").forEachIndexed { index, value ->
            val iv = ByteArray(SecureCiphertextEnvelope.IV_LENGTH) { (it + index + 3).toByte() }
            val aad = SecureCiphertextEnvelope.associatedData("test-key", "payload:$index")
            val encrypt = Cipher.getInstance("AES/GCM/NoPadding")
            encrypt.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(128, iv))
            encrypt.updateAAD(aad)
            val encrypted = encrypt.doFinal(value.toByteArray(Charsets.UTF_8))
            val decrypt = Cipher.getInstance("AES/GCM/NoPadding")
            decrypt.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
            decrypt.updateAAD(aad)
            assertEquals(value, String(decrypt.doFinal(encrypted), Charsets.UTF_8))
        }
    }

    @Test fun minimumValidEnvelopeContainsNonceAndFullTag() {
        val envelope = SecureCiphertextEnvelope.pack(ByteArray(12), ByteArray(16))
        assertEquals(28, envelope.size)
        val (iv, ciphertextAndTag) = SecureCiphertextEnvelope.unpack(envelope)
        assertEquals(12, iv.size)
        assertEquals(16, ciphertextAndTag.size)
    }
}
