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

    @Test fun narrowLargeScreenNeverReturnsLessThanMinimumContentWidth() {
        assertEquals(280, AdaptiveLayoutPolicy.contentWidthDp(200, true))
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

    @Test(expected = IllegalArgumentException::class)
    fun rejectsInvalidScreenWidth() {
        AdaptiveLayoutPolicy.contentWidthDp(0, false)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsNegativeScreenWidth() {
        AdaptiveLayoutPolicy.contentWidthDp(-1, true)
    }
}
