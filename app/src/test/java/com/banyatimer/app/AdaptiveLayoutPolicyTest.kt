package com.banyatimer.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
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
    @Test fun narrowLargeScreenNeverOverflowsItsActualWindow() {
        assertEquals(144, AdaptiveLayoutPolicy.contentWidthDp(200, true))
    }
    @Test fun veryNarrowLargeScreenWindowRemainsUsableInSplitScreen() {
        assertEquals(184, AdaptiveLayoutPolicy.contentWidthDp(240, true))
    }
    @Test fun compactPhoneAtBreakpointKeepsFullWidth() {
        assertEquals(479, AdaptiveLayoutPolicy.contentWidthDp(479, false))
    }
    @Test fun nonLargeScreenAtBreakpointSwitchesToGutterLayout() {
        assertEquals(448, AdaptiveLayoutPolicy.contentWidthDp(480, false))
    }
    @Test fun largeScreenAtMaximumBoundaryUsesGutterWidth() {
        assertEquals(704, AdaptiveLayoutPolicy.contentWidthDp(760, true))
    }
    @Test fun veryWideScreenDoesNotExceedReadableMaximum() {
        assertEquals(760, AdaptiveLayoutPolicy.contentWidthDp(2000, true))
    }
    @Test fun actionTargetsMeetAccessibleMinimumHeight() {
        assertEquals(52, AdaptiveLayoutPolicy.actionTargetMinHeightDp())
    }
    @Test fun commonTabletSmallestWidthBreakpointsAreRecognised() {
        listOf(600, 640, 720, 800, 960).forEach {
            assertTrue("Expected tablet at smallest width $it dp", AdaptiveLayoutPolicy.isTabletWindow(it))
        }
    }
    @Test fun phoneAndFoldedCompactWidthsAreNotMisclassifiedAsTablets() {
        listOf(320, 360, 393, 480, 540, 599).forEach {
            assertFalse("Expected non-tablet at smallest width $it dp", AdaptiveLayoutPolicy.isTabletWindow(it))
        }
    }
    @Test fun compactPhonesUseTwoRowNavigation() {
        assertTrue(AdaptiveLayoutPolicy.useCompactNavigation(393, 1.0f))
    }
    @Test fun largeFontScaleUsesTwoRowNavigationOnWideScreens() {
        assertTrue(AdaptiveLayoutPolicy.useCompactNavigation(600, 1.5f))
    }
    @Test fun widePhonesAtBreakpointKeepSingleRowNavigationAtDefaultFontScale() {
        assertFalse(AdaptiveLayoutPolicy.useCompactNavigation(480, 1.0f))
    }
    @Test fun wideScreensKeepSingleRowNavigationAtDefaultFontScale() {
        assertFalse(AdaptiveLayoutPolicy.useCompactNavigation(600, 1.0f))
    }
    @Test(expected = IllegalArgumentException::class)
    fun rejectsInvalidNavigationMetrics() {
        AdaptiveLayoutPolicy.useCompactNavigation(0, 1.0f)
    }
    @Test(expected = IllegalArgumentException::class)
    fun rejectsInvalidScreenWidth() {
        AdaptiveLayoutPolicy.contentWidthDp(0, false)
    }
    @Test(expected = IllegalArgumentException::class)
    fun rejectsNegativeScreenWidth() {
        AdaptiveLayoutPolicy.contentWidthDp(-1, true)
    }
    @Test(expected = IllegalArgumentException::class)
    fun rejectsInvalidTabletMetrics() {
        AdaptiveLayoutPolicy.isTabletWindow(0)
    }
}
