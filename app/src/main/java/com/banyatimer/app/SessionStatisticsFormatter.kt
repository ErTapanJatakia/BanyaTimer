package com.banyatimer.app

import java.text.NumberFormat
import java.util.Locale

/** Formats arithmetic averages without truncating fractional session metrics. */
internal object SessionStatisticsFormatter {
    fun average(total: Long, count: Long, locale: Locale): String {
        require(total >= 0L && count >= 0L)
        val value = if (count == 0L) 0.0 else total.toDouble() / count.toDouble()
        return NumberFormat.getNumberInstance(locale).apply {
            minimumFractionDigits = 1
            maximumFractionDigits = 1
        }.format(value)
    }
}
