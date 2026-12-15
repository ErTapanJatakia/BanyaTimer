package com.banyatimer.app

/** Safe, deterministic escaping for user-controlled values in portable exports. */
internal object ExportTextEscaper {
    private const val HEX = "0123456789abcdef"

    fun jsonString(value: String): String = buildString(value.length + 2) {
        append('"')
        var index = 0
        while (index < value.length) {
            val character = value[index]
            when {
                character == '"' -> append("\\\"")
                character == '\\\\' -> append("\\\\\\\\")
                character == '\\b' -> append("\\\\b")
                character == '\\u000C' -> append("\\\\f")
                character == '\\n' -> append("\\\\n")
                character == '\\r' -> append("\\\\r")
                character == '\\t' -> append("\\\\t")
                character.code < 0x20 -> appendUnicodeEscape(this, character)
                character.isHighSurrogate() -> {
                    if (index + 1 < value.length && value[index + 1].isLowSurrogate()) {
                        append(character)
                        append(value[index + 1])
                        index++
                    } else {
                        appendUnicodeEscape(this, character)
                    }
                }
                character.isLowSurrogate() -> appendUnicodeEscape(this, character)
                else -> append(character)
            }
            index++
        }
        append('"')
    }

    private fun appendUnicodeEscape(builder: StringBuilder, character: Char) {
        builder.append("\\\\u")
        builder.append(HEX[(character.code shr 12) and 0x0f])
        builder.append(HEX[(character.code shr 8) and 0x0f])
        builder.append(HEX[(character.code shr 4) and 0x0f])
        builder.append(HEX[character.code and 0x0f])
    }

    private fun Char.isSpreadsheetIgnorablePrefix(): Boolean =
        isWhitespace() || isISOControl() || this == '\\uFEFF' || this == '\\u200B' ||
            this == '\\u2060' || this == '\\u200E' || this == '\\u200F'

    /**
     * Quotes an RFC-4180 CSV cell and neutralises formula prefixes even when
     * spreadsheet software skips leading whitespace or invisible format marks.
     */
    fun csvCell(value: String): String {
        val firstMeaningful = value.indexOfFirst { !it.isSpreadsheetIgnorablePrefix() }
        val startsWithControl = value.firstOrNull()?.let { it == '\\t' || it == '\\r' || it == '\\n' } == true
        val formulaPrefix = firstMeaningful >= 0 && value[firstMeaningful] in listOf('=', '+', '-', '@')
        val safe = if (startsWithControl || formulaPrefix) "'$value" else value
        return "\"" + safe.replace("\"", "\"\"") + "\""
    }

    fun csvRow(values: List<String>): String = values.joinToString(",") { csvCell(it) }
}
