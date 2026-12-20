package com.banyatimer.app

/** Pure layout policy so phone, tablet and resizable-window sizing stays deterministic and testable. */
internal object AdaptiveLayoutPolicy {
    private const val TABLET_SMALLEST_WIDTH_DP = 600
    private const val MAX_CONTENT_WIDTH_DP = 760

    fun isTabletWindow(smallestScreenWidthDp: Int): Boolean {
        require(smallestScreenWidthDp > 0)
        return smallestScreenWidthDp >= TABLET_SMALLEST_WIDTH_DP
    }

    fun contentWidthDp(screenWidthDp: Int, largeScreen: Boolean): Int {
        require(screenWidthDp > 0)
        if (!largeScreen && screenWidthDp < 480) return screenWidthDp
        val horizontalGutter = if (largeScreen) 56 else 32
        // Never force a minimum wider than the actual app window: this matters in
        // landscape split-screen, freeform windows and narrow tablet multi-window.
        val usableWidth = (screenWidthDp - horizontalGutter).coerceAtLeast(1)
        return usableWidth.coerceAtMost(MAX_CONTENT_WIDTH_DP)
    }

    fun actionTargetMinHeightDp(): Int = 52

    fun useCompactNavigation(screenWidthDp: Int, fontScale: Float): Boolean {
        require(screenWidthDp > 0 && fontScale > 0f)
        return screenWidthDp < 480 || fontScale >= 1.5f
    }
}
