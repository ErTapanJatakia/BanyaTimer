package com.banyatimer.app

/** API-level-aware gate for posting timer notifications. */
internal object NotificationDeliveryPolicy {
    fun shouldPost(
        apiLevel: Int,
        runtimePermissionGranted: Boolean,
        appNotificationsEnabled: Boolean
    ): Boolean {
        if (apiLevel >= 33 && !runtimePermissionGranted) return false
        return appNotificationsEnabled
    }
}
