package com.banyatimer.app

import org.junit.Assert.assertEquals
import org.junit.Test

class ExportTextEscaperTest {
    @Test fun jsonEscapesQuotesBackslashesAndCommonControls() {
        assertEquals(
            "\"quote: \\\" slash: \\\\ backspace: \\b formfeed: \\f newline: \\n return: \\r tab: \\t\"",
            ExportTextEscaper.jsonString("quote: \" slash: \\ backspace: \b formfeed: \u000C newline: \n return: \r tab: \t")
        )
    }

    @Test fun jsonEscapesRemainingControlCharactersAsUnicode() {
        assertEquals("\"\\u0000\\u0001\\u001fok\"", ExportTextEscaper.jsonString("\u0000\u0001\u001fok"))
    }

    @Test fun jsonPreservesUnicodeAndValidEmojiSurrogatePairs() {
        assertEquals("\"Баня 🔥 café\"", ExportTextEscaper.jsonString("Баня 🔥 café"))
    }

    @Test fun jsonEscapesUnpairedSurrogatesInsteadOfEmittingInvalidUnicode() {
        assertEquals("\"\\ud800ok\\udfff\"", ExportTextEscaper.jsonString("\ud800ok\udfff"))
    }

    @Test fun csvQuotesCommasAndDoublesEmbeddedQuotes() {
        assertEquals("\"a,b\"", ExportTextEscaper.csvCell("a,b"))
        assertEquals("\"say \"\"hello\"\"\"", ExportTextEscaper.csvCell("say \"hello\""))
    }

    @Test fun csvNeutralisesFormulaPrefixesAfterWhitespaceAndControls() {
        listOf("=1+1", "+SUM(A1:A2)", "-1+2", "@SUM(A1)", "  =1+1", "\\t=1+1", "\\n=1+1").forEach { value ->
            assertEquals("\"'$value\"", ExportTextEscaper.csvCell(value))
        }
    }

    @Test fun csvNeutralisesFormulaPrefixesAfterInvisibleUnicodeMarks() {
        listOf("\\uFEFF=1+1", "\\u200B=1+1", "\\u2060+SUM(A1)", "\\u200F@SUM(A1)").forEach { value ->
            assertEquals("\"'$value\"", ExportTextEscaper.csvCell(value))
        }
    }

    @Test fun csvLeavesOrdinaryTextAndNumericValuesUnchanged() {
        assertEquals("\"Banya session\"", ExportTextEscaper.csvCell("Banya session"))
        assertEquals("\"123456789\"", ExportTextEscaper.csvCell("123456789"))
    }
}
