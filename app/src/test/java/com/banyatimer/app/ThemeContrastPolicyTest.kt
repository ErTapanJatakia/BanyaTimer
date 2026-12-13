package com.banyatimer.app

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

    @Test fun contrastCalculationIsSymmetric() {
        val foreground = 0xFF476451.toInt()
        val background = 0xFFF0F6EC.toInt()
        assertTrue(kotlin.math.abs(
            ThemeContrastPolicy.contrastRatio(foreground, background) -
                ThemeContrastPolicy.contrastRatio(background, foreground)
        ) < 0.000001)
    }
}
