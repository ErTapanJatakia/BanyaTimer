package com.banyatimer.app

/** Pure validation rules shared by backup import and JVM regression tests. */
internal object BackupValidationPolicy {
    fun validateEnvelope(schemaVersion: Int, appVersion: String) {
        require(schemaVersion == 1) { "Unsupported backup schema" }
        require(appVersion.matches(Regex("[0-9]+\\.[0-9]+\\.[0-9]+"))) {
            "Backup app version metadata is missing or malformed"
        }
        require(appVersion.substringBefore('.').toIntOrNull() == 1) {
            "Backup was created by an unsupported major app version"
        }
    }

    fun acceptSessionStart(startedAt: Long, seen: MutableSet<Long>) {
        require(startedAt > 0L) { "Session start timestamp must be positive" }
        require(seen.add(startedAt)) { "Duplicate session start timestamp in backup" }
    }

    fun validateFieldLength(value: String, maximum: Int, field: String) {
        require(maximum > 0 && value.length <= maximum) { "$field exceeds the supported length" }
    }

    fun acceptCompletionKey(key: String?, seen: MutableSet<String>) {
        if (key == null) return
        require(key.isNotBlank()) { "Completion keys cannot be blank" }
        validateFieldLength(key, 128, "Completion key")
        require(seen.add(key)) { "Duplicate completion key in backup" }
    }

    fun validateObservationRecord(recordedAt: Long, kind: String, value: String, source: String) {
        require(recordedAt > 0L && kind.isNotBlank() && value.isNotBlank() && source.isNotBlank()) {
            "Invalid observation record"
        }
        validateFieldLength(kind, 32, "Observation kind")
        validateFieldLength(value, 2000, "Observation value")
        validateFieldLength(source, 64, "Observation source")
    }

    fun validateRoundEventOutcome(outcome: String, occurredAt: Long) {
        require(outcome in setOf("completed", "skipped") && occurredAt > 0L) {
            "Invalid round event outcome"
        }
    }

    fun validateObservationSessionTimestamp(sessionStartedAt: Long?) {
        require(sessionStartedAt == null || sessionStartedAt > 0L) {
            "Observation session timestamp must be positive when present"
        }
    }

    fun validateObservationSessionReference(
        sessionStartedAt: Long?,
        knownSessionStarts: Set<Long>
    ) {
        validateObservationSessionTimestamp(sessionStartedAt)
        require(sessionStartedAt == null || sessionStartedAt in knownSessionStarts) {
            "Observation references a session that is missing from the backup"
        }
    }

    fun acceptRoundEvent(
        key: String,
        sessionStartedAt: Long,
        round: Int,
        phase: String,
        seen: MutableSet<String>,
        knownSessionStarts: Set<Long>? = null
    ) {
        require(sessionStartedAt > 0L && round in 1..12 && phase in setOf("heat", "rest")) {
            "Invalid round event identity"
        }
        validateFieldLength(key, 128, "Round event key")
        require(knownSessionStarts == null || sessionStartedAt in knownSessionStarts) {
            "Round event references a session that is missing from the backup"
        }
        require(key == "$sessionStartedAt:$round:$phase") {
            "Round event key does not match its session, round and phase"
        }
        require(seen.add(key)) { "Duplicate round event key in backup" }
    }
}
