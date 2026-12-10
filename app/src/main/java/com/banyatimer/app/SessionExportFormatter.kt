package com.banyatimer.app

/** Plain, deterministic export formatting; values are supplied by the local database layer. */
internal object SessionExportFormatter {
    fun json(
        sessions: List<List<String>>,
        observations: List<List<String>>,
        roundEvents: List<List<String>>
    ): String {
        val sessionJson = sessions.joinToString(",") { r ->
            """{"started_at":${r[0]},"heat_minutes":${r[1]},"rest_minutes":${r[2]},"rounds":${r[3]},"completed_rounds":${r[4]},"completion_key":${ExportTextEscaper.jsonString(r[5])}}"""
        }
        val observationJson = observations.joinToString(",") { r ->
            """{"session_started_at":${if (r[0].isBlank()) "null" else r[0]},"recorded_at":${r[1]},"kind":${ExportTextEscaper.jsonString(r[2])},"value":${ExportTextEscaper.jsonString(r[3])},"source":${ExportTextEscaper.jsonString(r[4])}}"""
        }
        val eventJson = roundEvents.joinToString(",") { r ->
            """{"event_key":${ExportTextEscaper.jsonString(r[0])},"session_started_at":${r[1]},"round_number":${r[2]},"phase":${ExportTextEscaper.jsonString(r[3])},"outcome":${ExportTextEscaper.jsonString(r[4])},"occurred_at":${r[5]}}"""
        }
        return """{"sessions":[${sessionJson}],"observations":[${observationJson}],"round_events":[${eventJson}]}"""
    }

    fun csv(
        sessions: List<List<String>>,
        observations: List<List<String>>,
        roundEvents: List<List<String>>
    ): String = buildString {
        appendLine("record_type,started_at,heat_minutes,rest_minutes,rounds,completed_rounds,completion_key,session_started_at,recorded_at,kind,value,source,event_key,round_number,phase,outcome,occurred_at")
        sessions.forEach { appendLine(ExportTextEscaper.csvRow(listOf("session") + it + List(10) { "" })) }
        observations.forEach {
            appendLine(ExportTextEscaper.csvRow(listOf("observation") + List(6) { "" } + it + List(5) { "" }))
        }
        roundEvents.forEach { r ->
            val row = listOf("round_event") + List(6) { "" } +
                listOf(r[1], "", "", "", "") + listOf(r[0], r[2], r[3], r[4], r[5])
            appendLine(ExportTextEscaper.csvRow(row))
        }
    }
}
