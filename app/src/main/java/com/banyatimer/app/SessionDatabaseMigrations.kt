package com.banyatimer.app

/**
 * Versioned, additive SQLite schema migrations. SQLiteOpenHelper runs onUpgrade inside
 * a transaction; statements intentionally preserve every existing session row.
 */
object SessionDatabaseMigrations {
    const val VERSION = 3

    fun statements(fromVersion: Int, toVersion: Int): List<String> {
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
        return statements
    }
}
