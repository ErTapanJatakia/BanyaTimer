package com.banyatimer.app

import org.junit.Assert.assertEquals
import org.junit.Test

class DeviceDiagnosticsPolicyTest {
    @Test fun reportsNoNotificationChannelsBeforeFirstAlert() {
        assertEquals("none created yet", DeviceDiagnosticsPolicy.alertChannelSummary(0, 0))
    }

    @Test fun reportsHealthyNotificationChannels() {
        assertEquals("3 found · none blocked", DeviceDiagnosticsPolicy.alertChannelSummary(3, 0))
    }

    @Test fun reportsPartiallyBlockedNotificationChannels() {
        assertEquals("4 found · 2 blocked", DeviceDiagnosticsPolicy.alertChannelSummary(4, 2))
    }

    @Test fun reportsAllNotificationChannelsBlocked() {
        assertEquals("2 found · all blocked", DeviceDiagnosticsPolicy.alertChannelSummary(2, 2))
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsImpossibleBlockedChannelCount() {
        DeviceDiagnosticsPolicy.alertChannelSummary(1, 2)
    }

    @Test fun reportsCombinedPowerRestrictions() {
        assertEquals("Battery saver active; Doze idle active now", DeviceDiagnosticsPolicy.powerSummary(true, true))
    }

    @Test fun reportsNoPowerRestrictionAtSnapshotTime() {
        assertEquals("No power restriction detected at report time", DeviceDiagnosticsPolicy.powerSummary(false, false))
    }

    @Test fun reportsAndroidBackgroundRestriction() {
        assertEquals("Restricted by Android; background delivery may be delayed", DeviceDiagnosticsPolicy.backgroundRestrictionSummary(true))
    }

    @Test fun reportsNoAndroidBackgroundRestriction() {
        assertEquals("No Android background restriction detected", DeviceDiagnosticsPolicy.backgroundRestrictionSummary(false))
    }

    @Test fun handlesBackgroundRestrictionUnavailableOnOlderAndroid() {
        assertEquals("Not reported on this Android version", DeviceDiagnosticsPolicy.backgroundRestrictionSummary(null))
    }

    @Test fun reportsNoRecordedAlarmSchedulingFailure() {
        assertEquals("No alarm scheduling failure recorded", DeviceDiagnosticsPolicy.alarmSchedulingSummary(false))
    }

    @Test fun reportsMostRecentAlarmSchedulingFailure() {
        assertEquals(
            "Last alarm scheduling attempt failed; background timer delivery may be delayed",
            DeviceDiagnosticsPolicy.alarmSchedulingSummary(true)
        )
    }
}
