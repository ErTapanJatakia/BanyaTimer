package com.banyatimer.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SessionExportFormatterTest {
    @Test fun jsonIncludesSessionsObservationsAndRoundEvents() {
        val json = SessionExportFormatter.json(
            listOf(listOf("1000", "10", "5", "3", "2", "key")),
            listOf(listOf("1000", "1100", "notes", "hot, humid", "manual")),
            listOf(listOf("1000:1:heat", "1000", "1", "heat", "completed", "1600"))
        )
        assertTrue(json.contains("\"sessions\":["))
        assertTrue(json.contains("\"observations\":["))
        assertTrue(json.contains("\"round_events\":["))
        assertTrue(json.contains("\"event_key\":\"1000:1:heat\""))
        assertTrue(json.contains("\"session_started_at\":1000"))
    }

    @Test fun jsonKeepsNullObservationSessionAssociation() {
        val json = SessionExportFormatter.json(emptyList(), listOf(listOf("", "1100", "notes", "standalone", "manual")), emptyList())
        assertTrue(json.contains("\"session_started_at\":null"))
    }

    @Test fun csvIncludesAllRecordTypesAndEscapesUserValues() {
        val csv = SessionExportFormatter.csv(
            listOf(listOf("1000", "10", "5", "3", "2", "key")),
            listOf(listOf("1000", "1100", "notes", "=1+1", "manual")),
            listOf(listOf("1000:1:heat", "1000", "1", "heat", "completed", "1600"))
        )
        val rows = csv.lineSequence().toList()
        assertTrue(rows.first().contains("event_key,round_number,phase,outcome,occurred_at"))
        val session = rows.first { it.startsWith("\"session\"") }.split(",")
        assertEquals("\"1000\"", session[1])
        assertEquals("\"key\"", session[6])

        val observation = rows.first { it.startsWith("\"observation\"") }.split(",")
        assertEquals("\"1000\"", observation[7])
        assertEquals("\"'=1+1\"", observation[10])
        assertEquals("\"manual\"", observation[11])

        val event = rows.first { it.startsWith("\"round_event\"") }.split(",")
        assertEquals("\"1000\"", event[7])
        assertEquals("\"1000:1:heat\"", event[12])
        assertEquals("\"1\"", event[13])
        assertEquals("\"completed\"", event[15])
        assertEquals("\"1600\"", event[16])
    }
}
