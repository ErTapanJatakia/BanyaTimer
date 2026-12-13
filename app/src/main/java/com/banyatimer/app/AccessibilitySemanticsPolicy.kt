package com.banyatimer.app

/** Localized navigation semantics kept pure so selected-state announcements remain regression-testable. */
internal object AccessibilitySemanticsPolicy {
    fun navigationContentDescription(label: String, selected: Boolean, selectedPrefix: String): String {
        require(label.isNotBlank())
        return (if (selected) selectedPrefix else "") + label
    }

    fun navigationStateDescription(selected: Boolean, selectedStateLabel: String): String =
        if (selected) selectedStateLabel else ""

    /** Current timer value is available on focus, but is not announced on every tick. */
    fun countdownContentDescription(time: String, isRussian: Boolean): String {
        require(time.isNotBlank())
        return if (isRussian) "Осталось времени: $time" else "Time remaining: $time"
    }
}
