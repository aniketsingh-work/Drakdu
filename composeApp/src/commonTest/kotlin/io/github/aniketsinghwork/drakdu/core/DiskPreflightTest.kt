package io.github.aniketsinghwork.drakdu.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class DiskPreflightTest {
    private val mb = 1024L * 1024L

    @Test
    fun enforcesTwoPointFiveTimesPlus200Mb() {
        val required = DiskPreflight.requiredBytes(listOf(40 * mb, 60 * mb))
        assertEquals(250 * mb + 200 * mb, required)
    }

    @Test
    fun allowsExactBoundaryAndRejectsShortfall() {
        val required = DiskPreflight.requiredBytes(listOf(10 * mb))
        assertIs<PreflightResult.Allowed>(DiskPreflight.check(listOf(10 * mb), required))

        val denied = DiskPreflight.check(listOf(10 * mb), required - mb)
        assertIs<PreflightResult.InsufficientSpace>(denied)
        assertEquals(mb, denied.shortfallBytes)
    }

    @Test
    fun guardsAgainstOverflow() {
        val required = DiskPreflight.requiredBytes(listOf(Long.MAX_VALUE - 10, 100L))
        assertEquals(Long.MAX_VALUE, required)
    }

    @Test
    fun formatsBytesHumanReadably() {
        assertEquals("512 B", DiskPreflight.formatBytes(512L))
        assertEquals("1.5 KB", DiskPreflight.formatBytes(1536L))
        assertEquals("200 MB", DiskPreflight.formatBytes(200 * mb))
        assertEquals("2 GB", DiskPreflight.formatBytes(2L * 1024L * mb))
    }
}
