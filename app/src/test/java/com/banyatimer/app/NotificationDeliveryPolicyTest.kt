package com.banyatimer.app

import org.junit.Assert.assertEquals
import org.junit.Test

class NotificationDeliveryPolicyTest {
    @Test fun timerNotificationsRemainEligibleForCompanionDeviceForwarding() {
        assertEquals(true, NotificationDeliveryPolicy.shouldForwardToCompanionDevices(localOnly = false))
        assertEquals(false, NotificationDeliveryPolicy.shouldForwardToCompanionDevices(localOnly = true))
    }

    @Test fun api32DoesNotRequireRuntimeNotificationPermission() {
        assertEquals(true, NotificationDeliveryPolicy.shouldPost(32, false, true))
    }

    @Test fun api33RequiresRuntimeNotificationPermission() {
        assertEquals(false, NotificationDeliveryPolicy.shouldPost(33, false, true))
        assertEquals(true, NotificationDeliveryPolicy.shouldPost(33, true, true))
    }

    @Test fun disabledAppNotificationsAlwaysBlockPosting() {
        assertEquals(false, NotificationDeliveryPolicy.shouldPost(23, true, false))
        assertEquals(false, NotificationDeliveryPolicy.shouldPost(35, true, false))
    }

    @Test fun enabledNotificationsAllowPostingWhenPermissionIsNotRequired() {
        assertEquals(true, NotificationDeliveryPolicy.shouldPost(23, true, true))
        assertEquals(true, NotificationDeliveryPolicy.shouldPost(32, true, true))
    }
}
