package com.banyatimer.app

import java.text.Normalizer

/** Validation for optional user-defined heat/rest phase labels. */
internal object PhaseLabelPolicy {
    const val MAX_CODE_POINTS = 32

    /** Returns an NFC-normalized, trimmed label (empty resets to the built-in label), or null if invalid. */
    fun validate(value: String): String? {
        val normalized = Normalizer.normalize(value.trim(), Normalizer.Form.NFC)
        if (normalized.any { it.isISOControl() || it.isBidiFormattingControl() }) return null
        if (normalized.codePointCount(0, normalized.length) > MAX_CODE_POINTS) return null
        return normalized
    }

    private fun Char.isBidiFormattingControl(): Boolean =
        this == '\u061C' || this == '\u200E' || this == '\u200F' ||
            this in '\u202A'..'\u202E' || this in '\u2066'..'\u2069'
}
