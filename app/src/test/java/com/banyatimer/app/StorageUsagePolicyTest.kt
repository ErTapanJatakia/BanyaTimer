package com.banyatimer.app

import org.junit.Assert.assertEquals
import org.junit.Test

class StorageUsagePolicyTest {
    @Test fun sumsDatabaseWalAndSharedMemoryFiles() {
        assertEquals(175L, StorageUsagePolicy.totalBytes(100L, 50L, 25L))
    }

    @Test fun appFootprintIncludesDatabasePreferencesFilesAndCache() {
        assertEquals(225L, StorageUsagePolicy.totalAppDataBytes(100L, 50L, 25L, 20L, 15L, 15L))
    }

    @Test fun appFootprintSaturatesOnOverflow() {
        assertEquals(Long.MAX_VALUE, StorageUsagePolicy.totalAppDataBytes(Long.MAX_VALUE, 0L, 0L, 1L, 0L, 0L))
    }

    @Test(expected = IllegalArgumentException::class)
    fun appFootprintRejectsNegativePreferenceOrFileComponents() {
        StorageUsagePolicy.totalAppDataBytes(0L, 0L, 0L, -1L, 0L, 0L)
    }

    @Test fun emptyFilesHaveZeroFootprint() {
        assertEquals(0L, StorageUsagePolicy.totalBytes(0L, 0L, 0L))
        assertEquals("0 B", StorageUsagePolicy.formatBytes(0L))
    }

    @Test fun totalSaturatesInsteadOfOverflowing() {
        assertEquals(Long.MAX_VALUE, StorageUsagePolicy.totalBytes(Long.MAX_VALUE, 1L, 1L))
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsNegativeFileSize() {
        StorageUsagePolicy.totalBytes(10L, -1L, 0L)
    }

    @Test fun formatsBytesAndKilobytesDeterministically() {
        assertEquals("1023 B", StorageUsagePolicy.formatBytes(1023L))
        assertEquals("1.0 KB", StorageUsagePolicy.formatBytes(1024L))
        assertEquals("1.5 KB", StorageUsagePolicy.formatBytes(1536L))
    }

    @Test fun formatsMegabytesWithTwoDecimalPlaces() {
        assertEquals("1.00 MB", StorageUsagePolicy.formatBytes(1024L * 1024L))
        assertEquals("1.50 MB", StorageUsagePolicy.formatBytes(1536L * 1024L))
    }

    @Test fun formatsLargeStorageFootprintsAsGigabytesAndTerabytes() {
        assertEquals("1.00 GB", StorageUsagePolicy.formatBytes(1024L * 1024L * 1024L))
        assertEquals("1.50 GB", StorageUsagePolicy.formatBytes(1536L * 1024L * 1024L))
        assertEquals("1.00 TB", StorageUsagePolicy.formatBytes(1024L * 1024L * 1024L * 1024L))
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsNegativeFormattingInput() {
        StorageUsagePolicy.formatBytes(-1L)
    }
}
