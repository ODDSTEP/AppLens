package com.applens.core.qa

import com.applens.core.model.AppListFormat
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.Locale

/** 列表行格式化：ABI 文案/主 ABI 选取/大小/日期/版本标签。 */
class AppListFormatTest {

    @Test
    fun abiLabelMapsKnownAbis() {
        assertEquals("64位 ARM", AppListFormat.abiLabel("arm64-v8a"))
        assertEquals("32位 ARM", AppListFormat.abiLabel("armeabi-v7a"))
        assertEquals("32位 ARM", AppListFormat.abiLabel("armeabi"))
        assertEquals("64位 x86", AppListFormat.abiLabel("x86_64"))
        assertEquals("32位 x86", AppListFormat.abiLabel("x86"))
        assertNull(AppListFormat.abiLabel(null))
        assertNull(AppListFormat.abiLabel("mips"))
    }

    @Test
    fun pickPrimaryAbiPrefers64Bit() {
        assertEquals("arm64-v8a", AppListFormat.pickPrimaryAbi(listOf("armeabi-v7a", "arm64-v8a")))
        assertEquals("x86_64", AppListFormat.pickPrimaryAbi(listOf("x86", "x86_64")))
        assertEquals("arm64-v8a", AppListFormat.pickPrimaryAbi(listOf("arm64-v8a", "x86_64")))
        assertEquals("armeabi-v7a", AppListFormat.pickPrimaryAbi(listOf("armeabi-v7a", "x86")))
        assertNull(AppListFormat.pickPrimaryAbi(emptyList()))
        assertEquals("mips", AppListFormat.pickPrimaryAbi(listOf("mips", "mips")))
    }

    @Test
    fun formatSizeUsesOneDecimalAndUnits() {
        assertEquals("0 B", AppListFormat.formatSize(0))
        assertEquals("1023 B", AppListFormat.formatSize(1023))
        assertEquals("1.0 KB", AppListFormat.formatSize(1024))
        assertEquals(String.format(Locale.US, "%.1f MB", 23.4), AppListFormat.formatSize((23.4 * 1024 * 1024).toLong()))
        assertEquals(String.format(Locale.US, "%.1f GB", 2.5), AppListFormat.formatSize((2.5 * 1024 * 1024 * 1024).toLong()))
        assertEquals("—", AppListFormat.formatSize(-1))
    }

    @Test
    fun formatDateUsesShortFormForCurrentYear() {
        val zone = ZoneId.of("Asia/Shanghai")
        val now = ZonedDateTime.of(2026, 12, 23, 10, 0, 0, 0, zone).toInstant().toEpochMilli()
        val sameYear = ZonedDateTime.of(2026, 3, 5, 8, 0, 0, 0, zone).toInstant().toEpochMilli()
        val otherYear = ZonedDateTime.of(2024, 11, 2, 8, 0, 0, 0, zone).toInstant().toEpochMilli()
        assertEquals("03-05", AppListFormat.formatDate(sameYear, now, zone))
        assertEquals("2024-11-02", AppListFormat.formatDate(otherYear, now, zone))
        assertNull(AppListFormat.formatDate(0L, now, zone))
    }

    @Test
    fun versionLabelPrefixesV() {
        assertEquals("v1.2.3", AppListFormat.versionLabel("1.2.3"))
        assertEquals("v1.0", AppListFormat.versionLabel(" 1.0 "))
        assertNull(AppListFormat.versionLabel(null))
        assertNull(AppListFormat.versionLabel("   "))
    }
}
