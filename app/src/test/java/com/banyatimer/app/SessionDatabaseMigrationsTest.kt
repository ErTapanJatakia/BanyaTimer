package com.banyatimer.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SessionDatabaseMigrationsTest {
    @Test fun versionOneUpgradeAppliesBothAdditiveMigrationsInOrder() {
        val statements = SessionDatabaseMigrations.statements(1, 5)

        assertEquals(7, statements.size)
        assertEquals(
            "CREATE INDEX IF NOT EXISTS idx_sessions_started_at ON sessions(started_at DESC)",
            statements[0]
        )
        assertEquals("ALTER TABLE sessions ADD COLUMN completion_key TEXT", statements[1])
        assertEquals(
            "CREATE UNIQUE INDEX IF NOT EXISTS idx_sessions_completion_key ON sessions(completion_key)",
            statements[2]
        )
        assertTrue(statements[3].startsWith("CREATE TABLE IF NOT EXISTS session_observations"))
        assertTrue(statements[4].startsWith("CREATE INDEX IF NOT EXISTS idx_observations_session_time"))
        assertTrue(statements[5].startsWith("CREATE TABLE IF NOT EXISTS session_round_events"))
        assertTrue(statements[6].startsWith("CREATE INDEX IF NOT EXISTS idx_round_events_session_time"))
        assertTrue(statements.none { it.contains("DROP", ignoreCase = true) })
        assertTrue(statements.none { it.contains("DELETE", ignoreCase = true) })
    }

    @Test fun versionTwoUpgradeAddsOnlyIdempotencySupport() {
        assertEquals(
            listOf(
                "ALTER TABLE sessions ADD COLUMN completion_key TEXT",
                "CREATE UNIQUE INDEX IF NOT EXISTS idx_sessions_completion_key ON sessions(completion_key)"
            ),
            SessionDatabaseMigrations.statements(2, 3)
        )
    }

    @Test fun currentDatabaseRequiresNoMigration() {
        assertTrue(SessionDatabaseMigrations.statements(5, 5).isEmpty())
    }

    @Test fun versionThreeUpgradeAddsObservationJournalAndRoundEvents() {
        val statements = SessionDatabaseMigrations.statements(3, 5)
        assertEquals(4, statements.size)
        assertTrue(statements[0].contains("session_observations"))
        assertTrue(statements[1].contains("idx_observations_session_time"))
        assertTrue(statements[2].contains("session_round_events"))
        assertTrue(statements[3].contains("idx_round_events_session_time"))
    }

    @Test fun versionFourUpgradeAddsOnlyRoundEventStorage() {
        val statements = SessionDatabaseMigrations.statements(4, 5)
        assertEquals(2, statements.size)
        assertTrue(statements[0].contains("session_round_events"))
        assertTrue(statements[1].contains("idx_round_events_session_time"))
    }

    @Test(expected = IllegalArgumentException::class)
    fun negativeSourceVersionIsRejected() {
        SessionDatabaseMigrations.statements(-1, 5)
    }

    @Test(expected = IllegalArgumentException::class)
    fun negativeTargetVersionIsRejected() {
        SessionDatabaseMigrations.statements(0, -1)
    }

    @Test(expected = IllegalArgumentException::class)
    fun downgradeIsRejectedInsteadOfDiscardingData() {
        SessionDatabaseMigrations.statements(5, 4)
    }

    @Test(expected = IllegalArgumentException::class)
    fun unknownFutureSchemaIsRejected() {
        SessionDatabaseMigrations.statements(2, 6)
    }
}
