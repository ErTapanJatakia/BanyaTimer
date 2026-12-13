package com.banyatimer.app

import org.junit.Assert.assertEquals
import org.junit.Test

class AdaptiveLayoutPolicyTest {
    @Test fun compactPhoneUsesAvailableWidthWithoutTabletGutter() {
        assertEquals(393, AdaptiveLayoutPolicy.contentWidthDp(393, false))
    }

    @Test fun widePhoneUsesConsistentGutters() {
        assertEquals(448, AdaptiveLayoutPolicy.contentWidthDp(480, false))
    }

    @Test fun tabletContentIsCappedForReadableLineLength() {
        assertEquals(760, AdaptiveLayoutPolicy.contentWidthDp(1280, true))
    }

    @Test fun smallTabletRetainsItsActualUsableWidthAfterGutters() {
        assertEquals(544, AdaptiveLayoutPolicy.contentWidthDp(600, true))
    }

    @Test fun mediumTabletUsesGuttersWithoutUnnecessaryMinimumClamp() {
        assertEquals(344, AdaptiveLayoutPolicy.contentWidthDp(400, true))
    }

    @Test fun actionTargetsMeetAccessibleMinimumHeight() {
        assertEquals(52, AdaptiveLayoutPolicy.actionTargetMinHeightDp())
    }

    @Test fun compactPhonesUseTwoRowNavigation() {
        assertEquals(true, AdaptiveLayoutPolicy.useCompactNavigation(393, 1.0f))
    }

    @Test fun largeFontScaleUsesTwoRowNavigationOnWideScreens() {
        assertEquals(true, AdaptiveLayoutPolicy.useCompactNavigation(600, 1.5f))
    }

    @Test fun widePhonesAtBreakpointKeepSingleRowNavigationAtDefaultFontScale() {
        assertEquals(false, AdaptiveLayoutPolicy.useCompactNavigation(480, 1.0f))
    }

    @Test fun wideScreensKeepSingleRowNavigationAtDefaultFontScale() {
        assertEquals(false, AdaptiveLayoutPolicy.useCompactNavigation(600, 1.0f))
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsInvalidNavigationMetrics() {
        AdaptiveLayoutPolicy.useCompactNavigation(0, 1.0f)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsInvalidScreenWidth() {
        AdaptiveLayoutPolicy.contentWidthDp(0, false)
    }
}
