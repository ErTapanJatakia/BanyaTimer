package com.banyatimer.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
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

    @Test fun acceptsInclusiveSupportedRecordingBoundaries() {
        val minimum = BleTemperatureProtocol.decodeHundredthsCelsius(byteArrayOf(0x48, 0xf4.toByte()))
        val maximum = BleTemperatureProtocol.decodeHundredthsCelsius(byteArrayOf(0x10, 0x27))
        assertEquals(-30f, minimum ?: Float.NaN, 0.001f)
        assertEquals(100f, maximum ?: Float.NaN, 0.001f)
        assertTrue(TemperatureReadingPolicy.isValidCelsius(minimum!!))
        assertTrue(TemperatureReadingPolicy.isValidCelsius(maximum!!))
    }

    @Test fun decodedValuesOutsideSupportedRecordingRangeAreRejectedBySharedPolicy() {
        val belowMinimum = BleTemperatureProtocol.decodeHundredthsCelsius(byteArrayOf(0x47, 0xf4.toByte()))
        val aboveMaximum = BleTemperatureProtocol.decodeHundredthsCelsius(byteArrayOf(0x11, 0x27))
        assertEquals(-30.01f, belowMinimum ?: Float.NaN, 0.001f)
        assertEquals(100.01f, aboveMaximum ?: Float.NaN, 0.001f)
        assertFalse(TemperatureReadingPolicy.isValidCelsius(belowMinimum!!))
        assertFalse(TemperatureReadingPolicy.isValidCelsius(aboveMaximum!!))
    }
}
