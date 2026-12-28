package com.applens.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** 1.2.6 实时运行日志：格式化、滚动、开关、统计、尾部读取与清空。 */
class AppLoggerTest {

    private fun tempDir(): File = Files.createTempDirectory("applens-log-test").toFile()

    private fun cleanup(dir: File) {
        dir.listFiles()?.forEach { it.delete() }
        dir.delete()
    }

    @Test
    fun formatEntryContainsTimestampLevelThreadTagMessageAndStack() {
        val store = AppLogStore(tempDir())
        val time = 1704164645006L
        val expectedTime = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.US).format(Date(time))
        val line = store.formatEntry(
            timeMillis = time,
            level = AppLogger.Level.E,
            thread = "main",
            tag = "APK_EXTRACT",
            message = "主 APK 不可读\n换行归一",
            throwable = IllegalStateException("boom"),
        )
        assertTrue(line.startsWith("$expectedTime | E | [main] | APK_EXTRACT | "))
        assertTrue(line.contains("主 APK 不可读 换行归一"))
        assertTrue(line.contains("java.lang.IllegalStateException: boom"))
        assertTrue(line.endsWith("\n"))
        assertFalse(line.substringBefore('\n').contains('\n'))
    }

    @Test
    fun appendWritesSynchronouslyAndUpdatesStats() {
        val dir = tempDir()
        try {
            val store = AppLogStore(dir)
            assertTrue(store.append(AppLogger.Level.I, "APP", "onCreate 1.2.6", null, "main", 1L))
            assertTrue(store.append(AppLogger.Level.W, "NAV", "路由变化", null, "main", 2L))
            assertEquals(2, store.entryCount())
            assertEquals(store.mainFile().length(), store.sizeBytes())
            assertTrue(store.sizeBytes() > 0L)
            assertTrue(store.lastWriteTimeMillis() > 0L)
            val text = store.readAll()
            assertTrue(text.contains("| I | [main] | APP | onCreate 1.2.6"))
            assertTrue(text.contains("| W | [main] | NAV | 路由变化"))
        } finally {
            cleanup(dir)
        }
    }

    @Test
    fun rolloverKeepsAtMostTwoFilesAndPreservesChronologicalOrder() {
        val dir = tempDir()
        try {
            // 小阈值便于快速触发滚动：每条约 60 字节，7 条即超过 300 字节
            val store = AppLogStore(dir, maxFileBytes = 300L, maxFiles = 2)
            for (i in 1..7) {
                store.append(AppLogger.Level.I, "SEQ", "entry-$i", null, "main", i.toLong())
            }
            assertTrue(store.mainFile().isFile)
            assertTrue(store.rotatedFile(1).isFile)
            assertFalse(store.rotatedFile(2).exists())
            assertEquals(2, dir.listFiles()?.count { it.isFile })
            assertEquals(7, store.entryCount())
            val all = store.readAll()
            assertEquals(
                (1..7).map { "entry-$it" },
                Regex("entry-\\d+").findAll(all).map { it.value }.toList(),
            )
        } finally {
            cleanup(dir)
        }
    }

    @Test
    fun toggleDisablesNewWritesAndReenables() {
        val dir = tempDir()
        try {
            val store = AppLogStore(dir)
            store.setEnabled(false)
            assertFalse(store.isEnabled())
            assertFalse(store.append(AppLogger.Level.I, "LOG", "disabled", null, "main", 1L))
            assertEquals(0, store.entryCount())
            assertEquals(0L, store.sizeBytes())
            store.setEnabled(true)
            assertTrue(store.append(AppLogger.Level.I, "LOG", "enabled", null, "main", 2L))
            assertEquals(1, store.entryCount())
        } finally {
            cleanup(dir)
        }
    }

    @Test
    fun readTailReturnsLastEntriesAndclearResetsEverything() {
        val dir = tempDir()
        try {
            val store = AppLogStore(dir)
            store.writeStartupHeader("AppLens 1.2.6 (16) | SDK 35")
            for (i in 1..5) {
                store.append(AppLogger.Level.I, "ITEM", "中文条目-$i", null, "main", i.toLong())
            }
            val tail = store.readTail(120)
            assertTrue(tail.contains("中文条目-5"))
            assertFalse(tail.contains("中文条目-1"))
            assertFalse(tail.startsWith("\uFFFD"))
            assertTrue(store.entryCount() >= 6)
            store.clear()
            assertEquals(0, store.entryCount())
            assertEquals(0L, store.sizeBytes())
            assertEquals("", store.readAll())
        } finally {
            cleanup(dir)
        }
    }

    @Test
    fun startupHeaderHonorsEnabledFlag() {
        val dir = tempDir()
        try {
            val store = AppLogStore(dir)
            store.setEnabled(false)
            store.writeStartupHeader("AppLens 1.2.6 (16) startup")
            assertEquals(0, store.entryCount())
            assertEquals(0L, store.sizeBytes())
        } finally {
            cleanup(dir)
        }
    }

    @Test
    fun appendExceptionStoresStackTraceWithoutExtraEntryCount() {
        val dir = tempDir()
        try {
            val store = AppLogStore(dir)
            assertTrue(
                store.append(
                    level = AppLogger.Level.E,
                    tag = AppLogger.TAG_CRASH,
                    message = "未捕获异常",
                    throwable = IllegalArgumentException("bad state"),
                    thread = "main",
                    timeMillis = 1L,
                ),
            )
            assertEquals(1, store.entryCount())
            assertTrue(store.readAll().contains("java.lang.IllegalArgumentException: bad state"))
        } finally {
            cleanup(dir)
        }
    }

    @Test
    fun invalidMaxTailReturnsEmpty() {
        val store = AppLogStore(tempDir())
        assertEquals("", store.readTail(0))
        assertEquals("", store.readTail(-10))
    }
}
