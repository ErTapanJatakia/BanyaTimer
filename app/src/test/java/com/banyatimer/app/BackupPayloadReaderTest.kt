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

    @Test fun rejectsOversizedPayloadWithoutReadingTheRemainingTail() {
        val reader = CountingReader("x".repeat(10_000))
        try {
            BackupPayloadReader.read(reader, 16)
            throw AssertionError("Expected oversized payload rejection")
        } catch (_: IllegalArgumentException) {
            assertEquals(17, reader.charactersRead)
        }
    }

    @Test(expected = java.io.IOException::class)
    fun propagatesUnderlyingReaderFailure() {
        BackupPayloadReader.read(object : java.io.Reader() {
            override fun read(buffer: CharArray, offset: Int, length: Int): Int {
                throw java.io.IOException("simulated provider failure")
            }
            override fun close() = Unit
        }, 32)
    }

    private class CountingReader(private val content: String) : java.io.Reader() {
        var charactersRead: Int = 0
            private set

        override fun read(buffer: CharArray, offset: Int, length: Int): Int {
            if (charactersRead >= content.length) return -1
            val count = minOf(length, content.length - charactersRead)
            content.toCharArray(charactersRead, charactersRead + count).copyInto(buffer, offset)
            charactersRead += count
            return count
        }

        override fun close() = Unit
    }
}
