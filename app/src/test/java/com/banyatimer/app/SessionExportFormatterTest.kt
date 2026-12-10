package com.banyatimer.app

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
        assertTrue(csv.lineSequence().first().contains("event_key,round_number,phase,outcome,occurred_at"))
        assertTrue(csv.contains("session,1000,10,5,3,2,key"))
        assertTrue(csv.contains("observation,,,,,,,1000,1100,notes,\"'=1+1\",manual"))
        assertTrue(csv.contains("round_event,,,,,,,1000,,,,1000:1:heat,1,heat,completed,1600"))
    }
}
