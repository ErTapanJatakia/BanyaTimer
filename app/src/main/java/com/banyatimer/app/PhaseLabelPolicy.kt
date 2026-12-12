package com.banyatimer.app

/** Validation for optional user-defined heat/rest phase labels. */
internal object PhaseLabelPolicy {
    const val MAX_CODE_POINTS = 32

    /** Returns the trimmed label (empty resets to the built-in label), or null if invalid. */
    fun validate(value: String): String? {
        val normalized = value.trim()
        if (normalized.any { it.isISOControl() }) return null
        if (normalized.codePointCount(0, normalized.length) > MAX_CODE_POINTS) return null
        return normalized
    }
}
