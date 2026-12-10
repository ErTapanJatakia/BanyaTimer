package com.banyatimer.app

/** Pure formatting rules for compatibility diagnostics; kept separate for deterministic tests. */
internal object DeviceDiagnosticsPolicy {
    fun alertChannelSummary(total: Int, blocked: Int): String {
        require(total >= 0)
        require(blocked in 0..total)
        return when {
            total == 0 -> "none created yet"
            blocked == 0 -> "$total found · none blocked"
            blocked == total -> "$total found · all blocked"
            else -> "$total found · $blocked blocked"
        }
    }

    fun powerSummary(batterySaver: Boolean, deviceIdle: Boolean): String = when {
        batterySaver && deviceIdle -> "Battery saver active; Doze idle active now"
        batterySaver -> "Battery saver active"
        deviceIdle -> "Doze idle active now"
        else -> "No power restriction detected at report time"
    }

    fun backgroundRestrictionSummary(restricted: Boolean?): String = when (restricted) {
        true -> "Restricted by Android; background delivery may be delayed"
        false -> "No Android background restriction detected"
        null -> "Not reported on this Android version"
    }

    fun alarmSchedulingSummary(lastSchedulingFailed: Boolean): String = if (lastSchedulingFailed) {
        "Last alarm scheduling attempt failed; background timer delivery may be delayed"
    } else {
        "No alarm scheduling failure recorded"
    }
}
