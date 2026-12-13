package com.banyatimer.app

/** App-level alert gain, independent of the device's notification-volume setting. */
internal object AlertVolumePolicy {
    const val DEFAULT_PERCENT = 70
    fun normalize(percent: Int): Int = percent.coerceIn(0, 100)
    fun gain(percent: Int): Float = normalize(percent) / 100f
}
