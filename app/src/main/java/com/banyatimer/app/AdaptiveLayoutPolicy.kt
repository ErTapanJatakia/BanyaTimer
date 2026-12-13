package com.banyatimer.app

/** Pure layout policy so phone/tablet sizing stays deterministic and testable. */
internal object AdaptiveLayoutPolicy {
    fun contentWidthDp(screenWidthDp: Int, largeScreen: Boolean): Int {
        require(screenWidthDp > 0)
        if (!largeScreen && screenWidthDp < 480) return screenWidthDp
        val horizontalGutter = if (largeScreen) 56 else 32
        return (screenWidthDp - horizontalGutter).coerceAtLeast(280).coerceAtMost(760)
    }

    fun actionTargetMinHeightDp(): Int = 52

    fun useCompactNavigation(screenWidthDp: Int, fontScale: Float): Boolean {
        require(screenWidthDp > 0 && fontScale > 0f)
        return screenWidthDp < 480 || fontScale >= 1.5f
    }
}
