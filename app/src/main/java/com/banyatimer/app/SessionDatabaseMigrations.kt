package com.banyatimer.app

/**
 * Versioned, additive SQLite schema migrations. SQLiteOpenHelper runs onUpgrade inside
 * a transaction; statements intentionally preserve every existing session row.
 */
object SessionDatabaseMigrations {
    const val VERSION = 5

    fun statements(fromVersion: Int, toVersion: Int): List<String> {
        require(fromVersion >= 0 && toVersion >= 0) { "Database versions cannot be negative" }
        require(fromVersion <= toVersion) { "Database downgrade is not a migration" }
        require(toVersion <= VERSION) { "Database version $toVersion is newer than this application" }
        val statements = mutableListOf<String>()
        if (fromVersion < 2 && toVersion >= 2) {
            statements += "CREATE INDEX IF NOT EXISTS idx_sessions_started_at ON sessions(started_at DESC)"
        }
        if (fromVersion < 3 && toVersion >= 3) {
            statements += "ALTER TABLE sessions ADD COLUMN completion_key TEXT"
            statements += "CREATE UNIQUE INDEX IF NOT EXISTS idx_sessions_completion_key ON sessions(completion_key)"
        }
        if (fromVersion < 4 && toVersion >= 4) {
            statements += "CREATE TABLE IF NOT EXISTS session_observations (id INTEGER PRIMARY KEY AUTOINCREMENT, session_started_at INTEGER, recorded_at INTEGER NOT NULL, kind TEXT NOT NULL, value_text TEXT NOT NULL, source TEXT NOT NULL)"
            statements += "CREATE INDEX IF NOT EXISTS idx_observations_session_time ON session_observations(session_started_at, recorded_at DESC)"
        }
        if (fromVersion < 5 && toVersion >= 5) {
            statements += "CREATE TABLE IF NOT EXISTS session_round_events (id INTEGER PRIMARY KEY AUTOINCREMENT, event_key TEXT NOT NULL UNIQUE, session_started_at INTEGER NOT NULL, round_number INTEGER NOT NULL, phase TEXT NOT NULL, outcome TEXT NOT NULL, occurred_at INTEGER NOT NULL)"
            statements += "CREATE INDEX IF NOT EXISTS idx_round_events_session_time ON session_round_events(session_started_at, occurred_at)"
        }
        return statements
    }
}
