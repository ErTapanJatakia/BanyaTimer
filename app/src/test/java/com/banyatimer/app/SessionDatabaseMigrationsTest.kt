package com.banyatimer.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SessionDatabaseMigrationsTest {
    @Test fun versionOneUpgradeAddsOnlyAHistoryIndex() {
        val statements = SessionDatabaseMigrations.statements(1, 2)

        assertEquals(1, statements.size)
        assertEquals(
            "CREATE INDEX IF NOT EXISTS idx_sessions_started_at ON sessions(started_at DESC)",
            statements.single()
        )
        assertTrue(statements.none { it.contains("DROP", ignoreCase = true) })
        assertTrue(statements.none { it.contains("DELETE", ignoreCase = true) })
    }

    @Test fun currentDatabaseRequiresNoMigration() {
        assertTrue(SessionDatabaseMigrations.statements(2, 2).isEmpty())
    }

    @Test(expected = IllegalArgumentException::class)
    fun downgradeIsRejectedInsteadOfDiscardingData() {
        SessionDatabaseMigrations.statements(2, 1)
    }
}
