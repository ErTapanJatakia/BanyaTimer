package com.banyatimer.app

/** API-level-aware gate for posting timer notifications. */
internal object NotificationDeliveryPolicy {
    /** Companion devices may mirror notifications unless the app marks them local-only. */
    fun shouldForwardToCompanionDevices(localOnly: Boolean): Boolean = !localOnly

    fun shouldPost(
        apiLevel: Int,
        runtimePermissionGranted: Boolean,
        appNotificationsEnabled: Boolean
    ): Boolean {
        if (apiLevel >= 33 && !runtimePermissionGranted) return false
        return appNotificationsEnabled
    }
}
