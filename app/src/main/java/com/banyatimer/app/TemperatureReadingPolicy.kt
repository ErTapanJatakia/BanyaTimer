package com.banyatimer.app

/** Provenance and freshness metadata for a locally saved temperature observation. */
internal data class TemperatureReading(
    val recordedAtEpochMs: Long,
    val celsius: Float,
    val source: String
)

internal enum class TemperatureReadingFreshness { FRESH, STALE, FUTURE_DATED, INVALID }

/**
 * Describes recency only. Freshness is not a measure of environmental accuracy or safety.
 * A reading older than 30 minutes is marked stale; small clock skew is tolerated.
 */
internal object TemperatureReadingPolicy {
    const val STALE_AFTER_MS = 30L * 60L * 1000L
    private const val FUTURE_TOLERANCE_MS = 5L * 60L * 1000L

    /** Shared input guard for manual, sensor and BLE Celsius samples. */
    fun isValidCelsius(value: Float): Boolean = value.isFinite() && value in -30f..100f

    fun freshness(reading: TemperatureReading?, nowEpochMs: Long): TemperatureReadingFreshness {
        if (reading == null || reading.recordedAtEpochMs <= 0L ||
            !isValidCelsius(reading.celsius) || reading.source.isBlank() || nowEpochMs <= 0L
        ) return TemperatureReadingFreshness.INVALID

        val age = nowEpochMs - reading.recordedAtEpochMs
        if (age < -FUTURE_TOLERANCE_MS) return TemperatureReadingFreshness.FUTURE_DATED
        if (age > STALE_AFTER_MS) return TemperatureReadingFreshness.STALE
        return TemperatureReadingFreshness.FRESH
    }

    fun sourceLabel(source: String, russian: Boolean = false): String {
        val normalized = source.trim().lowercase()
        return when {
            normalized.contains("bluetooth") -> if (russian) "Bluetooth-термометр" else "Bluetooth thermometer"
            normalized.contains("ambient") -> if (russian) "Встроенный датчик температуры" else "Built-in ambient sensor"
            normalized == "manual" || normalized == "user" -> if (russian) "Ручной ввод" else "Manual entry"
            source.isBlank() -> if (russian) "Источник неизвестен" else "Unknown source"
            else -> source.trim().take(48)
        }
    }

    fun freshnessLabel(freshness: TemperatureReadingFreshness, russian: Boolean = false): String =
        when (freshness) {
            TemperatureReadingFreshness.FRESH -> if (russian) "Недавнее показание" else "Recent reading"
            TemperatureReadingFreshness.STALE -> if (russian) "Устаревшее показание" else "Stale reading"
            TemperatureReadingFreshness.FUTURE_DATED -> if (russian) "Время показания находится в будущем" else "Reading timestamp is in the future"
            TemperatureReadingFreshness.INVALID -> if (russian) "Данные о показании недоступны" else "Reading details unavailable"
        }
}
