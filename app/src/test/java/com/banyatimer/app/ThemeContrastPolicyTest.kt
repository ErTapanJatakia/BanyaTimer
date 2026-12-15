package com.banyatimer.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeContrastPolicyTest {
    private data class Theme(val name: String, val background: Int, val primary: Int, val secondary: Int, val accent: Int)

    private val themes = listOf(
        Theme("light", 0xFFFFF8F0.toInt(), 0xFF38251F.toInt(), 0xFF755B50.toInt(), 0xFF8A432D.toInt()),
        Theme("dark", 0xFF211B18.toInt(), 0xFFF4E9E0.toInt(), 0xFFD0BFB2.toInt(), 0xFFFFB36B.toInt()),
        Theme("forest", 0xFFF0F6EC.toInt(), 0xFF20372A.toInt(), 0xFF476451.toInt(), 0xFF476451.toInt())
    )

    @Test fun primaryTextMeetsWcagNormalTextContrastInEveryTheme() {
        themes.forEach { theme ->
            assertTrue("${theme.name} primary text contrast", ThemeContrastPolicy.meetsNormalText(theme.primary, theme.background))
        }
    }

    @Test fun secondaryTextMeetsWcagNormalTextContrastInEveryTheme() {
        themes.forEach { theme ->
            assertTrue("${theme.name} secondary text contrast", ThemeContrastPolicy.meetsNormalText(theme.secondary, theme.background))
        }
    }

    @Test fun accentsMeetWcagLargeTextContrastInEveryTheme() {
        themes.forEach { theme ->
            assertTrue("${theme.name} accent contrast", ThemeContrastPolicy.meetsLargeText(theme.accent, theme.background))
        }
    }

    @Test fun accentsMeetWcagNormalTextContrastInEveryTheme() {
        themes.forEach { theme ->
            assertTrue("${theme.name} accent normal-text contrast", ThemeContrastPolicy.meetsNormalText(theme.accent, theme.background))
        }
    }

    @Test fun selectedNavigationAndPrimaryActionForegroundsMeetNormalTextContrast() {
        themes.forEach { theme ->
            val light = 0xFFFFFFFF.toInt()
            val dark = theme.background
            val foreground = ThemeContrastPolicy.bestForeground(theme.accent, light, dark)
            assertTrue("${theme.name} filled-control contrast", ThemeContrastPolicy.meetsNormalText(foreground, theme.accent))
        }
    }

    @Test fun bestForegroundChoosesTheHigherContrastCandidate() {
        val background = 0xFFFFB36B.toInt()
        val light = 0xFFFFFFFF.toInt()
        val dark = 0xFF211B18.toInt()
        assertEquals(dark, ThemeContrastPolicy.bestForeground(background, light, dark))
    }

    @Test fun contrastCalculationIsSymmetric() {
        val foreground = 0xFF476451.toInt()
        val background = 0xFFF0F6EC.toInt()
        assertTrue(kotlin.math.abs(
            ThemeContrastPolicy.contrastRatio(foreground, background) -
                ThemeContrastPolicy.contrastRatio(background, foreground)
        ) < 0.000001)
    }

    @Test fun blackAndWhiteProduceMaximumTwentyOneToOneContrast() {
        assertEquals(21.0, ThemeContrastPolicy.contrastRatio(0xFF000000.toInt(), 0xFFFFFFFF.toInt()), 0.000001)
    }

    @Test fun normalTextThresholdAcceptsWcagAaBoundaryColour() {
        assertTrue(ThemeContrastPolicy.meetsNormalText(0xFF767676.toInt(), 0xFFFFFFFF.toInt()))
    }

    @Test fun normalTextThresholdRejectsColourJustBelowWcagAaBoundary() {
        assertFalse(ThemeContrastPolicy.meetsNormalText(0xFF777777.toInt(), 0xFFFFFFFF.toInt()))
    }

    @Test fun largeTextThresholdAcceptsThreeToOneContrast() {
        assertTrue(ThemeContrastPolicy.meetsLargeText(0xFF949494.toInt(), 0xFFFFFFFF.toInt()))
    }

    @Test fun largeTextThresholdRejectsContrastBelowThreeToOne() {
        assertFalse(ThemeContrastPolicy.meetsLargeText(0xFF959595.toInt(), 0xFFFFFFFF.toInt()))
    }
}
