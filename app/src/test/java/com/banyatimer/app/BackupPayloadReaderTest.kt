package com.banyatimer.app

import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.StringReader

class BackupPayloadReaderTest {
    @Test fun readsPayloadAtExactCharacterLimit() {
        val payload = "b".repeat(32)
        assertEquals(payload, BackupPayloadReader.read(StringReader(payload), 32))
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsPayloadOneCharacterOverLimit() {
        BackupPayloadReader.read(StringReader("b".repeat(33)), 32)
    }

    @Test fun readsPayloadAcrossMultipleBufferChunks() {
        val payload = "я".repeat(9000)
        assertEquals(payload, BackupPayloadReader.read(StringReader(payload), 9000))
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsNonPositiveCharacterLimit() {
        BackupPayloadReader.read(StringReader(""), 0)
    }
}
