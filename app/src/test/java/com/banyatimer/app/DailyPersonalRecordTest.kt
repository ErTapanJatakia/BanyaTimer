package com.banyatimer.app

import org.junit.Assert.assertEquals
import org.junit.Test

class DailyPersonalRecordTest {
    private val record = DailyPersonalRecord(
        completedRounds = 14L,
        sessions = 3L,
        dayStartEpochMs = 1_797_000_000_000L
    )

    @Test fun formatsEnglishDailyRecord() {
        assertEquals(
            "14 rounds · 15 Dec 2026 · 3 sessions",
            DailyPersonalRecordFormatter.format(record, "15 Dec 2026")
        )
    }

    @Test fun formatsRussianDailyRecord() {
        assertEquals(
            "14 заходов · 15 дек. 2026 г. · 3 сеансов",
            DailyPersonalRecordFormatter.format(record, "15 дек. 2026 г.", russian = true)
        )
    }

    @Test fun emptyHistoryHasNoFabricatedRecord() {
        assertEquals("—", DailyPersonalRecordFormatter.format(null, "—"))
    }
}
