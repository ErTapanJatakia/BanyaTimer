package com.banyatimer.app

import org.junit.Assert.assertTrue
import org.junit.Test

class DatabaseIntegrityPolicyTest {
    @Test fun reportsCleanDatabase() {
        val report = DatabaseIntegrityPolicy.format(DatabaseIntegritySnapshot("ok", 0, 0, 0, 0, 0, 0), false)
        assertTrue(report.contains("Result: all checks passed"))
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
}
