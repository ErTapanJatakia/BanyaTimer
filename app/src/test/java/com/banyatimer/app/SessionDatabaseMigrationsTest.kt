package com.banyatimer.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SessionDatabaseMigrationsTest {
    @Test fun versionOneUpgradeAppliesBothAdditiveMigrationsInOrder() {
        val statements = SessionDatabaseMigrations.statements(1, 3)

        assertEquals(3, statements.size)
        assertEquals(
            "CREATE INDEX IF NOT EXISTS idx_sessions_started_at ON sessions(started_at DESC)",
            statements[0]
        )
        assertEquals("ALTER TABLE sessions ADD COLUMN completion_key TEXT", statements[1])
        assertEquals(
            "CREATE UNIQUE INDEX IF NOT EXISTS idx_sessions_completion_key ON sessions(completion_key)",
            statements[2]
        )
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
        assertTrue(SessionDatabaseMigrations.statements(3, 3).isEmpty())
    }

    @Test(expected = IllegalArgumentException::class)
    fun downgradeIsRejectedInsteadOfDiscardingData() {
        SessionDatabaseMigrations.statements(3, 2)
    }

    @Test(expected = IllegalArgumentException::class)
    fun unknownFutureSchemaIsRejected() {
        SessionDatabaseMigrations.statements(2, 4)
    }
}
