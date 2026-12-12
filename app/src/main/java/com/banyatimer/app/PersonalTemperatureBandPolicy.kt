package com.banyatimer.app

/** A user-defined comparison range, not a medical or environmental safety threshold. */
internal data class PersonalTemperatureBand(val lowerCelsius: Float, val upperCelsius: Float) {
    fun isValid(): Boolean =
        lowerCelsius.isFinite() && upperCelsius.isFinite() &&
            lowerCelsius in -30f..100f && upperCelsius in -30f..100f &&
            lowerCelsius < upperCelsius
}

internal enum class PersonalTemperaturePosition { BELOW_USER_RANGE, WITHIN_USER_RANGE, ABOVE_USER_RANGE, UNAVAILABLE }

internal object PersonalTemperatureBandPolicy {
    /** Compares a reading only with the user's own saved reference range. */
    fun classify(readingCelsius: Float?, band: PersonalTemperatureBand?): PersonalTemperaturePosition {
        if (readingCelsius == null || !readingCelsius.isFinite() || readingCelsius !in -30f..100f) {
            return PersonalTemperaturePosition.UNAVAILABLE
        }
        if (band == null || !band.isValid()) return PersonalTemperaturePosition.UNAVAILABLE
        return when {
            readingCelsius < band.lowerCelsius -> PersonalTemperaturePosition.BELOW_USER_RANGE
            readingCelsius > band.upperCelsius -> PersonalTemperaturePosition.ABOVE_USER_RANGE
            else -> PersonalTemperaturePosition.WITHIN_USER_RANGE
        }
    }

    fun describe(position: PersonalTemperaturePosition, russian: Boolean = false): String =
        when (position) {
            PersonalTemperaturePosition.BELOW_USER_RANGE -> if (russian) "Ниже вашего диапазона" else "Below your range"
            PersonalTemperaturePosition.WITHIN_USER_RANGE -> if (russian) "В пределах вашего диапазона" else "Within your range"
            PersonalTemperaturePosition.ABOVE_USER_RANGE -> if (russian) "Выше вашего диапазона" else "Above your range"
            PersonalTemperaturePosition.UNAVAILABLE -> if (russian) "Сравнение недоступно" else "Comparison unavailable"
        }
}
