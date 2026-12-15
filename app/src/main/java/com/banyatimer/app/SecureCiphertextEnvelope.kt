package com.banyatimer.app

/**
 * AES-GCM byte framing: 12-byte nonce followed by ciphertext and 128-bit tag.
 * This deliberately contains no key or platform APIs so framing rules can be regression-tested.
 */
internal object SecureCiphertextEnvelope {
    const val IV_LENGTH = 12
    const val TAG_LENGTH_BYTES = 16

    /** Stable, domain-separated AES-GCM associated data; never contains plaintext. */
    fun associatedData(keyAlias: String, context: String): ByteArray {
        require(keyAlias.isNotBlank()) { "Keystore alias must not be blank." }
        require(context.isNotBlank()) { "Encrypted storage context must not be blank." }
        return "banyatimer|$keyAlias|$context".toByteArray(Charsets.UTF_8)
    }

    fun pack(iv: ByteArray, ciphertextAndTag: ByteArray): ByteArray {
        require(iv.size == IV_LENGTH) { "Invalid AES-GCM nonce length." }
        require(ciphertextAndTag.size >= TAG_LENGTH_BYTES) { "AES-GCM authentication tag is missing." }
        return iv + ciphertextAndTag
    }

    fun unpack(envelope: ByteArray): Pair<ByteArray, ByteArray> {
        require(envelope.size >= IV_LENGTH + TAG_LENGTH_BYTES) { "Encrypted value is truncated." }
        return envelope.copyOfRange(0, IV_LENGTH) to
            envelope.copyOfRange(IV_LENGTH, envelope.size)
    }
}
