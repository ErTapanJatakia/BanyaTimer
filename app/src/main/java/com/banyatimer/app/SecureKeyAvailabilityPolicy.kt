package com.banyatimer.app

/** Pure decision policy for missing Android Keystore aliases. */
internal object SecureKeyAvailabilityPolicy {
    fun requireAvailable(keyPresent: Boolean, createIfMissing: Boolean) {
        check(keyPresent || createIfMissing) {
            "The Android Keystore key is unavailable. Encrypted data was preserved and no replacement key was generated."
        }
    }
}
