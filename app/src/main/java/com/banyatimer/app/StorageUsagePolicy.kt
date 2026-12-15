package com.banyatimer.app

import java.util.Locale

/** Pure, overflow-safe calculations for the local SQLite storage diagnostic. */
internal object StorageUsagePolicy {
    fun totalBytes(databaseBytes: Long, walBytes: Long, sharedMemoryBytes: Long): Long {
        require(databaseBytes >= 0L && walBytes >= 0L && sharedMemoryBytes >= 0L)
        return listOf(databaseBytes, walBytes, sharedMemoryBytes).fold(0L) { total, value ->
            if (Long.MAX_VALUE - total < value) Long.MAX_VALUE else total + value
        }
    }

    fun totalAppDataBytes(databaseBytes: Long, walBytes: Long, sharedMemoryBytes: Long,
                          preferencesBytes: Long, filesBytes: Long, cacheBytes: Long): Long {
        val components = listOf(databaseBytes, walBytes, sharedMemoryBytes, preferencesBytes, filesBytes, cacheBytes)
        require(components.all { it >= 0L })
        return components.fold(0L) { total, value ->
            if (Long.MAX_VALUE - total < value) Long.MAX_VALUE else total + value
        }
    }

    fun formatBytes(bytes: Long): String {
        require(bytes >= 0L)
        val kib = 1024.0
        val mib = kib * kib
        val gib = mib * kib
        val tib = gib * kib
        return when {
            bytes >= tib -> String.format(Locale.ROOT, "%.2f TB", bytes / tib)
            bytes >= gib -> String.format(Locale.ROOT, "%.2f GB", bytes / gib)
            bytes >= mib -> String.format(Locale.ROOT, "%.2f MB", bytes / mib)
            bytes >= kib -> String.format(Locale.ROOT, "%.1f KB", bytes / kib)
            else -> "$bytes B"
        }
    }
}
