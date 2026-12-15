package com.banyatimer.app

import kotlin.math.max
import kotlin.math.min

/** WCAG relative-luminance contrast calculations for opaque sRGB theme colours. */
internal object ThemeContrastPolicy {
    fun contrastRatio(foreground: Int, background: Int): Double {
        val foregroundLuminance = relativeLuminance(foreground)
        val backgroundLuminance = relativeLuminance(background)
        return (max(foregroundLuminance, backgroundLuminance) + 0.05) /
            (min(foregroundLuminance, backgroundLuminance) + 0.05)
    }

    fun meetsNormalText(foreground: Int, background: Int): Boolean =
        contrastRatio(foreground, background) >= 4.5

    fun meetsLargeText(foreground: Int, background: Int): Boolean =
        contrastRatio(foreground, background) >= 3.0

    /** Chooses the stronger of two theme-aware foreground candidates for a filled control. */
    fun bestForeground(background: Int, lightForeground: Int, darkForeground: Int): Int =
        if (contrastRatio(lightForeground, background) >= contrastRatio(darkForeground, background)) {
            lightForeground
        } else {
            darkForeground
        }

    private fun relativeLuminance(color: Int): Double {
        fun channel(shift: Int): Double {
            val encoded = ((color ushr shift) and 0xFF) / 255.0
            return if (encoded <= 0.04045) encoded / 12.92
            else Math.pow((encoded + 0.055) / 1.055, 2.4)
        }
        return 0.2126 * channel(16) + 0.7152 * channel(8) + 0.0722 * channel(0)
    }
}
