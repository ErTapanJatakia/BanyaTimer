package com.banyatimer.app

import java.io.Reader

/** Reads backup text without allowing an unbounded document-provider stream into memory. */
internal object BackupPayloadReader {
    fun read(reader: Reader, maximumCharacters: Int): String {
        require(maximumCharacters > 0) { "Maximum backup size must be positive" }
        val result = StringBuilder(minOf(maximumCharacters, 8192))
        val buffer = CharArray(8192)
        while (true) {
            val remaining = maximumCharacters - result.length
            val count = reader.read(buffer, 0, minOf(buffer.size, remaining + 1))
            if (count < 0) break
            require(count <= remaining) { "Backup exceeds the supported size limit" }
            result.append(buffer, 0, count)
        }
        return result.toString()
    }
}
