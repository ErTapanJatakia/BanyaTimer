package com.banyatimer.app

import org.junit.Assert.assertTrue
import org.junit.Test

class SessionComparisonFormatterTest {
    private val latest = SessionComparisonSnapshot(1_700_000_000_000L, 3, 3, 12, 6)
    private val previous = SessionComparisonSnapshot(1_699_000_000_000L, 2, 2, 10, 5)

    @Test fun reportsPositiveRoundAndTimeDeltas() {
        val report = SessionComparisonFormatter.format(latest, previous, false)
        assertTrue(report.contains("Completed rounds: 3 vs 2 (change +1)"))
        assertTrue(report.contains("Planned time: 54 vs 30 min (change +24 min)"))
        assertTrue(report.contains("Planned rounds: 3 vs 2"))
        assertTrue(report.contains("Heat / rest: 12/6 vs 10/5 min"))
    }

    @Test fun reportsNegativeDeltasAndRussianLabels() {
        val report = SessionComparisonFormatter.format(previous, latest, true)
        assertTrue(report.contains("Завершённые заходы: 2 против 3 (изменение -1)"))
        assertTrue(report.contains("Плановое время: 30 против 54 мин (изменение -24 мин)"))
    }

    @Test fun selectedComparisonUsesSelectedLabelsAndSignedDeltas() {
        val report = SessionComparisonFormatter.formatSelected(previous, latest, false)
        assertTrue(report.startsWith("Selected sessions comparison"))
        assertTrue(report.contains("First:"))
        assertTrue(report.contains("Second:"))
        assertTrue(report.contains("Completed rounds: 2 vs 3 (change -1)"))
    }

    @Test fun selectedComparisonIsLocalised() {
        val report = SessionComparisonFormatter.formatSelected(latest, previous, true)
        assertTrue(report.startsWith("Сравнение выбранных сеансов"))
        assertTrue(report.contains("Первый:"))
        assertTrue(report.contains("Второй:"))
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsInvalidSessionTimestamp() {
        SessionComparisonSnapshot(0L, 1, 1, 10, 5)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsCompletedRoundsAboveConfiguredPlan() {
        SessionComparisonSnapshot(1_700_000_000_000L, 4, 3, 10, 5)
    }

    @Test fun identicalMetricsProduceExplicitZeroDeltas() {
        val same = SessionComparisonSnapshot(1_701_000_000_000L, 2, 2, 10, 5)
        val report = SessionComparisonFormatter.formatSelected(same, same.copy(startedAtEpochMs = 1_702_000_000_000L), false)
        assertTrue(report.contains("change 0"))
        assertTrue(report.contains("change 0 min"))
    }

    @Test fun maximumConfiguredRoundsStayWithinSupportedRange() {
        val maximum = SessionComparisonSnapshot(1_700_000_000_000L, 12, 12, 60, 60)
        assertTrue(maximum.plannedMinutes == 1_440)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsConfiguredRoundsAboveSupportedMaximum() {
        SessionComparisonSnapshot(1_700_000_000_000L, 12, 13, 60, 60)
    }

    @Test fun plannedMinutesUseConfiguredRoundsWhenSessionEndsEarly() {
        val partial = SessionComparisonSnapshot(1_700_000_000_000L, 1, 4, 10, 5)
        assertTrue(partial.plannedMinutes == 60)
    }
}
