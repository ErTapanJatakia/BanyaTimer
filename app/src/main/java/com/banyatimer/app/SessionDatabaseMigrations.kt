package com.banyatimer.app

/**
 * Versioned, additive SQLite schema migrations. SQLiteOpenHelper runs onUpgrade inside
 * a transaction; statements intentionally preserve every existing session row.
 */
object SessionDatabaseMigrations {
    const val VERSION = 2

    fun statements(fromVersion: Int, toVersion: Int): List<String> {
        require(fromVersion <= toVersion) { "Database downgrade is not a migration" }
        val statements = mutableListOf<String>()
        if (fromVersion < 2 && toVersion >= 2) {
            statements += "CREATE INDEX IF NOT EXISTS idx_sessions_started_at ON sessions(started_at DESC)"
        }
        return statements
    }
}
