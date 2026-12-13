package com.banyatimer.app

import org.junit.Assert.assertEquals
import org.junit.Test

class AlertVolumePolicyTest {
    @Test fun defaultVolumeIsComfortableAndConfigurable() {
        assertEquals(70, AlertVolumePolicy.DEFAULT_PERCENT)
        assertEquals(0.7f, AlertVolumePolicy.gain(AlertVolumePolicy.DEFAULT_PERCENT), 0.0001f)
    }

    @Test fun volumeIsClampedToSupportedRange() {
        assertEquals(0, AlertVolumePolicy.normalize(-10))
        assertEquals(100, AlertVolumePolicy.normalize(140))
        assertEquals(0.0f, AlertVolumePolicy.gain(-1), 0.0001f)
        assertEquals(1.0f, AlertVolumePolicy.gain(101), 0.0001f)
    }

    @Test fun sliderEndpointsMapToMuteAndFullAppGain() {
        assertEquals(0.0f, AlertVolumePolicy.gain(0), 0.0001f)
        assertEquals(1.0f, AlertVolumePolicy.gain(100), 0.0001f)
    }
}
