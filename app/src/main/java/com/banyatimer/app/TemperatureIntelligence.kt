package com.banyatimer.app

import java.util.Locale

internal data class TemperatureSample(val recordedAtEpochMs: Long, val celsius: Float)

internal object TemperatureIntelligence {
    private const val TREND_THRESHOLD_C = 0.5f
    private const val MAX_SAMPLES = 100

    /** Describes saved values only; it deliberately does not classify safety or recommend exposure. */
    fun summarize(input: List<TemperatureSample>, russian: Boolean = false): String {
        val samples = input.asSequence()
            .filter { it.recordedAtEpochMs >= 0L && it.celsius.isFinite() && it.celsius in -30f..100f }
            .sortedBy { it.recordedAtEpochMs }
            .toList()
            .takeLast(MAX_SAMPLES)
        if (samples.isEmpty()) return if (russian)
            "Анализ температуры\nПока нет корректных сохранённых показаний. Добавьте измерения вручную или с совместимого датчика."
        else
            "Temperature insights\nNo valid saved readings yet. Add readings manually or from a compatible sensor."

        val latest = samples.last().celsius
        if (samples.size == 1) return if (russian)
            "Анализ температуры\nПоказаний: 1\nПоследнее: ${format(latest)} °C\nДля анализа динамики сохраните ещё несколько измерений."
        else
            "Temperature insights\nReadings: 1\nLatest: ${format(latest)} °C\nSave a few more readings to see a trend."

        val values = samples.map { it.celsius }
        val minimum = values.minOrNull() ?: latest
        val maximum = values.maxOrNull() ?: latest
        val change = latest - values.first()
        val average = values.average().toFloat()
        val elapsedMinutes = ((samples.last().recordedAtEpochMs - samples.first().recordedAtEpochMs).coerceAtLeast(0L) / 60_000L)
        val trend = when {
            change > TREND_THRESHOLD_C -> if (russian) "рост" else "rising"
            change < -TREND_THRESHOLD_C -> if (russian) "снижение" else "falling"
            else -> if (russian) "без существенных изменений" else "broadly stable"
        }
        val durationLine = if (russian) "Период записей: $elapsedMinutes мин" else "Observation span: $elapsedMinutes min"
        val trendLine = if (russian)
            "Изменение от первого к последнему: ${formatSigned(change)} °C ($trend)"
        else
            "Change from first to latest: ${formatSigned(change)} °C ($trend)"

        return if (russian)
            "Анализ температуры\nПоказаний: ${samples.size}\nПоследнее: ${format(latest)} °C\nСреднее: ${format(average)} °C\nДиапазон записей: ${format(minimum)}–${format(maximum)} °C\n$durationLine\n$trendLine\nЭто описательная сводка ваших записей, а не оценка безопасности или медицинская рекомендация."
        else
            "Temperature insights\nReadings: ${samples.size}\nLatest: ${format(latest)} °C\nAverage: ${format(average)} °C\nRecorded range: ${format(minimum)}–${format(maximum)} °C\n$durationLine\n$trendLine\nThis describes your log; it is not a safety assessment or medical advice."
    }

    private fun format(value: Float): String = String.format(Locale.US, "%.1f", value)
    private fun formatSigned(value: Float): String = String.format(Locale.US, "%+.1f", value)
}
