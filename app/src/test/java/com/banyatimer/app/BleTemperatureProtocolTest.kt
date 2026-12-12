package com.banyatimer.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BleTemperatureProtocolTest {
    @Test fun decodesPositiveHundredthsCelsius() {
        assertEquals(23.45f, BleTemperatureProtocol.decodeHundredthsCelsius(byteArrayOf(0x29, 0x09)) ?: Float.NaN, 0.001f)
    }

    @Test fun decodesNegativeSignedTemperature() {
        assertEquals(-5.25f, BleTemperatureProtocol.decodeHundredthsCelsius(byteArrayOf(0xf3.toByte(), 0xfd.toByte())) ?: Float.NaN, 0.001f)
    }

    @Test fun rejectsMissingOrTruncatedPayload() {
        assertNull(BleTemperatureProtocol.decodeHundredthsCelsius(null))
        assertNull(BleTemperatureProtocol.decodeHundredthsCelsius(byteArrayOf(0x01)))
    }

    @Test fun ignoresAdditionalFlagsBytes() {
        assertEquals(20f, BleTemperatureProtocol.decodeHundredthsCelsius(byteArrayOf(0xd0.toByte(), 0x07, 0x00)) ?: Float.NaN, 0.001f)
    }
}
