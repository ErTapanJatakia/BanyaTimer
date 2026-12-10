package com.banyatimer.app

/** Snapshot of independent local-database consistency checks. */
internal data class DatabaseIntegritySnapshot(
    val sqliteResult: String,
    val invalidSessions: Long,
    val invalidObservations: Long,
    val invalidRoundEvents: Long,
    val orphanRoundEvents: Long,
    val plaintextObservations: Long,
    val unreadableEncryptedObservations: Long
)

internal object DatabaseIntegrityPolicy {
    fun format(snapshot: DatabaseIntegritySnapshot, russian: Boolean): String {
        val sqliteOk = snapshot.sqliteResult.equals("ok", ignoreCase = true)
        val checks = listOf(
            (if (russian) "SQLite" else "SQLite") to if (sqliteOk) "OK" else snapshot.sqliteResult,
            (if (russian) "Некорректные сеансы" else "Invalid sessions") to snapshot.invalidSessions.toString(),
            (if (russian) "Некорректные записи журнала" else "Invalid journal entries") to snapshot.invalidObservations.toString(),
            (if (russian) "Некорректные события этапов" else "Invalid phase events") to snapshot.invalidRoundEvents.toString(),
            (if (russian) "События без сеанса" else "Events without a session") to snapshot.orphanRoundEvents.toString(),
            (if (russian) "Незашифрованные записи" else "Unencrypted journal values") to snapshot.plaintextObservations.toString(),
            (if (russian) "Ошибки расшифровки" else "Unreadable encrypted values") to snapshot.unreadableEncryptedObservations.toString()
        )
        val heading = if (russian) "Проверка целостности базы" else "Database integrity check"
        val status = if (sqliteOk && snapshot.invalidSessions == 0L &&
            snapshot.invalidObservations == 0L && snapshot.invalidRoundEvents == 0L &&
            snapshot.orphanRoundEvents == 0L && snapshot.plaintextObservations == 0L &&
            snapshot.unreadableEncryptedObservations == 0L
        ) {
            if (russian) "Результат: проверка пройдена" else "Result: all checks passed"
        } else {
            if (russian) "Результат: требуется проверка" else "Result: review required"
        }
        return buildString {
            appendLine(heading)
            checks.forEach { (label, value) -> appendLine("$label: $value") }
            append(status)
        }
    }
}
