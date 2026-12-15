package com.banyatimer.app

import org.junit.Assert.assertTrue
import org.junit.Test

class TemperatureIntelligenceTest {
    @Test fun emptyHistoryIsExplainedInEnglishAndRussian() {
        assertTrue(TemperatureIntelligence.summarize(emptyList()).contains("No valid saved readings"))
        assertTrue(TemperatureIntelligence.summarize(emptyList(), true).contains("Пока нет"))
    }
    @Test fun oneReadingDoesNotInventTrend() {
        val result = TemperatureIntelligence.summarize(listOf(TemperatureSample(1L, 22.5f)))
        assertTrue(result.contains("Readings: 1"))
        assertTrue(result.contains("Save a few more"))
        assertTrue(!result.contains("rising"))
    }
    @Test fun reportsRangeAndRisingTrend() {
        val result = TemperatureIntelligence.summarize(listOf(TemperatureSample(1L, 20f), TemperatureSample(2L, 21f), TemperatureSample(3L, 22f)))
        assertTrue(result.contains("Recorded range: 20.0–22.0 °C"))
        assertTrue(result.contains("(rising)"))
    }
    @Test fun reportsAverageAndObservationSpan() {
        val result = TemperatureIntelligence.summarize(listOf(
            TemperatureSample(0L, 20f),
            TemperatureSample(30L * 60_000L, 22f),
            TemperatureSample(90L * 60_000L, 24f)
        ))
        assertTrue(result.contains("Average: 22.0 °C"))
        assertTrue(result.contains("Observation span: 90 min"))
    }
    @Test fun russianSummaryIncludesAverageAndObservationSpan() {
        val result = TemperatureIntelligence.summarize(listOf(
            TemperatureSample(0L, 20f), TemperatureSample(60L * 60_000L, 22f)
        ), true)
        assertTrue(result.contains("Среднее: 21.0 °C"))
        assertTrue(result.contains("Период записей: 60 мин"))
    }
    @Test fun identicalTimestampsReportZeroObservationSpan() {
        val result = TemperatureIntelligence.summarize(listOf(
            TemperatureSample(42L, 20f),
            TemperatureSample(42L, 22f)
        ))
        assertTrue(result.contains("Observation span: 0 min"))
        assertTrue(result.contains("Average: 21.0 °C"))
    }
    @Test fun reportsFallingTrend() {
        val result = TemperatureIntelligence.summarize(listOf(TemperatureSample(1L, 25f), TemperatureSample(2L, 24f), TemperatureSample(3L, 23f)))
        assertTrue(result.contains("(falling)"))
    }
    @Test fun smallChangeIsReportedAsStable() {
        val result = TemperatureIntelligence.summarize(listOf(TemperatureSample(1L, 22f), TemperatureSample(2L, 22.2f)))
        assertTrue(result.contains("broadly stable"))
    }
    @Test fun filtersInvalidAndOutOfRangeSamples() {
        val result = TemperatureIntelligence.summarize(listOf(TemperatureSample(1L, Float.NaN), TemperatureSample(2L, 101f), TemperatureSample(3L, 21f)))
        assertTrue(result.contains("Readings: 1"))
        assertTrue(!result.contains("101.0"))
    }
    @Test fun sortsChronologicallyBeforeTrendCalculation() {
        val result = TemperatureIntelligence.summarize(listOf(TemperatureSample(3L, 23f), TemperatureSample(1L, 20f), TemperatureSample(2L, 21f)))
        assertTrue(result.contains("(rising)"))
        assertTrue(result.contains("Change from first to latest: +3.0 °C"))
    }
    @Test fun limitsSummaryToLatestHundredSamples() {
        val values = (1L..105L).map { TemperatureSample(it, if (it == 105L) 25f else 20f) }
        val result = TemperatureIntelligence.summarize(values)
        assertTrue(result.contains("Readings: 100"))
        assertTrue(result.contains("Latest: 25.0 °C"))
        assertTrue(!result.contains("Readings: 105"))
    }
    @Test fun russianSummaryContainsLocalizedInsightLabelsAndDisclaimer() {
        val result = TemperatureIntelligence.summarize(listOf(TemperatureSample(1L, 20f), TemperatureSample(2L, 22f)), true)
        assertTrue(result.contains("Диапазон записей"))
        assertTrue(result.contains("не оценка безопасности"))
    }
}
