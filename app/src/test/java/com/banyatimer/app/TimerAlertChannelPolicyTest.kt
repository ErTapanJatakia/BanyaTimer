package com.banyatimer.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TimerAlertChannelPolicyTest {
    @Test fun createsStableChannelIdsForSameSettings() {
        assertEquals(
            TimerAlertChannelPolicy.channelId("content://sounds/one", true, true),
            TimerAlertChannelPolicy.channelId("content://sounds/one", true, true)
        )
    }

    @Test fun distinguishesDifferentCustomSoundUris() {
        assertNotEquals(
            TimerAlertChannelPolicy.channelId("content://sounds/one", true, true),
            TimerAlertChannelPolicy.channelId("content://sounds/two", true, true)
        )
    }

    @Test fun ignoresSoundUriWhenAudioIsDisabled() {
        assertEquals(
            TimerAlertChannelPolicy.channelId("content://sounds/one", false, true),
            TimerAlertChannelPolicy.channelId("content://sounds/two", false, true)
        )
    }

    @Test fun distinguishesVibrationSettings() {
        assertNotEquals(
            TimerAlertChannelPolicy.channelId("content://sounds/one", true, true),
            TimerAlertChannelPolicy.channelId("content://sounds/one", true, false)
        )
    }

    @Test fun channelIdUsesSafeBoundedCharactersAndLength() {
        val id = TimerAlertChannelPolicy.channelId("content://sounds/one", true, true)
        assertTrue(id.matches(Regex("[a-z0-9_]+")))
        assertTrue(id.length <= 64)
    }

    @Test fun treatsMissingSoundAsDefaultSound() {
        assertEquals(
            TimerAlertChannelPolicy.channelId(null, true, true),
            TimerAlertChannelPolicy.channelId("default", true, true)
        )
    }

    @Test fun distinguishesSilentFromEnabledDefaultSound() {
        assertNotEquals(
            TimerAlertChannelPolicy.channelId(null, true, true),
            TimerAlertChannelPolicy.channelId(null, false, true)
        )
    }

    @Test fun keepsSilentChannelIdentityIndependentOfCustomSound() {
        assertEquals(
            TimerAlertChannelPolicy.channelId("content://sounds/one", false, false),
            TimerAlertChannelPolicy.channelId("content://sounds/two", false, false)
        )
    }

    @Test fun preservesUnicodeSoundIdentityDeterministically() {
        val first = TimerAlertChannelPolicy.channelId("content://звуки/баня 🔔", true, true)
        val second = TimerAlertChannelPolicy.channelId("content://звуки/баня 🔔", true, true)
        assertEquals(first, second)
        assertTrue(first.matches(Regex("[a-z0-9_]+")))
        assertTrue(first.length <= 64)
    }
}
