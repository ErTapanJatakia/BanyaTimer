package com.banyatimer.app

import org.junit.Assert.assertTrue
import org.junit.Test

class DatabaseIntegrityPolicyTest {
    @Test fun reportsCleanDatabase() {
        val report = DatabaseIntegrityPolicy.format(DatabaseIntegritySnapshot("ok", 0, 0, 0, 0, 0, 0), false)
        assertTrue(report.contains("Result: all checks passed"))
    }

    @Test fun acceptsCaseInsensitiveSqliteSuccess() {
        val report = DatabaseIntegrityPolicy.format(DatabaseIntegritySnapshot("OK", 0, 0, 0, 0, 0, 0), false)
        assertTrue(report.contains("SQLite: OK"))
        assertTrue(report.contains("Result: all checks passed"))
    }

    @Test fun flagsEachIntegrityCounterIndependently() {
        val snapshots = listOf(
            DatabaseIntegritySnapshot("ok", 1, 0, 0, 0, 0, 0),
            DatabaseIntegritySnapshot("ok", 0, 1, 0, 0, 0, 0),
            DatabaseIntegritySnapshot("ok", 0, 0, 1, 0, 0, 0),
            DatabaseIntegritySnapshot("ok", 0, 0, 0, 1, 0, 0),
            DatabaseIntegritySnapshot("ok", 0, 0, 0, 0, 1, 0),
            DatabaseIntegritySnapshot("ok", 0, 0, 0, 0, 0, 1)
        )
        snapshots.forEach { snapshot ->
            val report = DatabaseIntegrityPolicy.format(snapshot, false)
            assertTrue(report.contains("Result: review required"))
        }
    }

    @Test fun negativeIntegrityCountersCannotBeReportedAsClean() {
        val report = DatabaseIntegrityPolicy.format(DatabaseIntegritySnapshot("ok", -1, 0, 0, 0, 0, 0), false)
        assertTrue(report.contains("Invalid sessions: -1"))
        assertTrue(report.contains("Result: review required"))
    }

    @Test fun preservesSqliteDiagnosticForFailedCheck() {
        val report = DatabaseIntegrityPolicy.format(DatabaseIntegritySnapshot("database malformed", 0, 0, 0, 0, 0, 0), false)
        assertTrue(report.contains("SQLite: database malformed"))
        assertTrue(report.contains("Result: review required"))
    }

    @Test fun flagsOrphansAndUnencryptedOrUnreadableJournalValues() {
        val report = DatabaseIntegrityPolicy.format(DatabaseIntegritySnapshot("ok", 0, 0, 0, 2, 1, 1), false)
        assertTrue(report.contains("Events without a session: 2"))
        assertTrue(report.contains("Unencrypted journal values: 1"))
        assertTrue(report.contains("Unreadable encrypted values: 1"))
        assertTrue(report.contains("Result: review required"))
    }

    @Test fun localisesReportHeadingAndStatus() {
        val report = DatabaseIntegrityPolicy.format(DatabaseIntegritySnapshot("database malformed", 0, 0, 0, 0, 0, 0), true)
        assertTrue(report.contains("Проверка целостности базы"))
        assertTrue(report.contains("Результат: требуется проверка"))
    }

    @Test fun localisesAllIntegrityCounterLabels() {
        val report = DatabaseIntegrityPolicy.format(DatabaseIntegritySnapshot("ok", 1, 2, 3, 4, 5, 6), true)
        assertTrue(report.contains("Некорректные сеансы: 1"))
        assertTrue(report.contains("Некорректные записи журнала: 2"))
        assertTrue(report.contains("Некорректные события этапов: 3"))
        assertTrue(report.contains("События без сеанса: 4"))
        assertTrue(report.contains("Незашифрованные записи: 5"))
        assertTrue(report.contains("Ошибки расшифровки: 6"))
    }
}
