package com.banyatimer.app

/** Safe, deterministic escaping for user-controlled values in portable exports. */
internal object ExportTextEscaper {
    private const val HEX = "0123456789abcdef"

    fun jsonString(value: String): String = buildString(value.length + 2) {
        append('"')
        value.forEach { character ->
            when (character) {
                '"' -> append("\\\"")
                '\\' -> append("\\\\")
                '\b' -> append("\\b")
                '\u000C' -> append("\\f")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> if (character.code < 0x20) {
                    append("\\u00")
                    append(HEX[(character.code shr 4) and 0x0f])
                    append(HEX[character.code and 0x0f])
                } else append(character)
            }
        }
        append('"')
    }

    /**
     * Quotes an RFC-4180 CSV cell and neutralises spreadsheet formula prefixes.
     * A leading apostrophe is added only when the first meaningful character can
     * make spreadsheet software evaluate the cell as a formula.
     */
    fun csvCell(value: String): String {
        val firstMeaningful = value.indexOfFirst { !it.isWhitespace() }
        val startsWithControl = value.firstOrNull()?.let { it == '\t' || it == '\r' || it == '\n' } == true
        val formulaPrefix = firstMeaningful >= 0 && value[firstMeaningful] in listOf('=', '+', '-', '@')
        val safe = if (startsWithControl || formulaPrefix) "'$value" else value
        return "\"" + safe.replace("\"", "\"\"") + "\""
    }

    fun csvRow(values: List<String>): String = values.joinToString(",") { csvCell(it) }
}
