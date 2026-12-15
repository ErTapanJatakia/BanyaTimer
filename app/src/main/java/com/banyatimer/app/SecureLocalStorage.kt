package com.banyatimer.app

import android.content.SharedPreferences
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Small encrypted-value store for app-private preferences.
 * AES-256-GCM keys are generated and retained by Android Keystore; plaintext is never
 * written to the backing SharedPreferences file.
 */
internal class SecureLocalStorage(
    private val preferences: SharedPreferences,
    private val keyAlias: String = DEFAULT_ALIAS
) {
    fun readString(key: String): String? =
        preferences.getString(key, null)?.let { decryptValue(it, "preferences:$key") }

    fun writeString(key: String, value: String) {
        check(preferences.edit().putString(key, encryptValue(value, "preferences:$key")).commit()) {
            "Could not persist encrypted local data."
        }
    }

    /** Encrypts a value for storage in another app-private data store, such as SQLite. */
    fun encryptValue(value: String, context: String = DEFAULT_VALUE_CONTEXT): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, secretKey(createIfMissing = true))
        cipher.updateAAD(associatedData(context))
        val encrypted = SecureCiphertextEnvelope.pack(
            cipher.iv,
            cipher.doFinal(value.toByteArray(StandardCharsets.UTF_8))
        )
        return VALUE_PREFIX_V2 + Base64.encodeToString(encrypted, Base64.NO_WRAP)
    }

    /** Decrypts values produced by [encryptValue]; authentication failures are never ignored. */
    fun decryptValue(value: String, context: String = DEFAULT_VALUE_CONTEXT): String {
        val usesV2 = value.startsWith(VALUE_PREFIX_V2)
        require(usesV2 || value.startsWith(VALUE_PREFIX_V1)) { "Value is not encrypted with this storage format." }
        return try {
            val prefix = if (usesV2) VALUE_PREFIX_V2 else VALUE_PREFIX_V1
            val bytes = Base64.decode(value.removePrefix(prefix), Base64.NO_WRAP)
            val (iv, ciphertextAndTag) = SecureCiphertextEnvelope.unpack(bytes)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, secretKey(createIfMissing = false), GCMParameterSpec(TAG_LENGTH_BITS, iv))
            if (usesV2) cipher.updateAAD(associatedData(context))
            cipher.doFinal(ciphertextAndTag).toString(StandardCharsets.UTF_8)
        } catch (error: Exception) {
            throw IllegalStateException("Secure local data could not be decrypted. It has been preserved; no data was overwritten.", error)
        }
    }

    fun isEncryptedValue(value: String): Boolean =
        value.startsWith(VALUE_PREFIX_V1) || value.startsWith(VALUE_PREFIX_V2)

    fun remove(key: String) {
        check(preferences.edit().remove(key).commit()) { "Could not remove encrypted local data." }
    }

    private fun associatedData(context: String): ByteArray =
        SecureCiphertextEnvelope.associatedData(keyAlias, context)

    private fun secretKey(createIfMissing: Boolean): SecretKey {
        val store = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        (store.getKey(keyAlias, null) as? SecretKey)?.let { return it }
        check(createIfMissing) { "The Android Keystore key is unavailable. Encrypted data was preserved and no replacement key was generated." }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        generator.init(KeyGenParameterSpec.Builder(
            keyAlias,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        ).setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .setRandomizedEncryptionRequired(true)
            .build())
        return generator.generateKey()
    }

    companion object {
        private const val DEFAULT_ALIAS = "banyatimer.local.preferences.v1"
        private const val VALUE_PREFIX_V1 = "enc:v1:"
        private const val VALUE_PREFIX_V2 = "enc:v2:"
        private const val DEFAULT_VALUE_CONTEXT = "banyatimer.local.value.v2"
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val TAG_LENGTH_BITS = 128
    }
}
