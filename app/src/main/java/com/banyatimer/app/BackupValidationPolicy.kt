package com.banyatimer.app

/** Pure validation rules shared by backup import and JVM regression tests. */
internal object BackupValidationPolicy {
    fun acceptCompletionKey(key: String?, seen: MutableSet<String>) {
        if (key == null) return
        require(key.isNotBlank()) { "Completion keys cannot be blank" }
        require(seen.add(key)) { "Duplicate completion key in backup" }
    }

    fun validateObservationSessionTimestamp(sessionStartedAt: Long?) {
        require(sessionStartedAt == null || sessionStartedAt > 0L) {
            "Observation session timestamp must be positive when present"
        }
    }

    fun acceptRoundEvent(
        key: String,
        sessionStartedAt: Long,
        round: Int,
        phase: String,
        seen: MutableSet<String>
    ) {
        require(sessionStartedAt > 0L && round in 1..12 && phase in setOf("heat", "rest")) {
            "Invalid round event identity"
        }
        require(key == "$sessionStartedAt:$round:$phase") {
            "Round event key does not match its session, round and phase"
        }
        require(seen.add(key)) { "Duplicate round event key in backup" }
    }
}
