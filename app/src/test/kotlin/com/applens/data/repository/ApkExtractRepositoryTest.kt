package com.applens.data.repository

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.file.Files
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream

/** 1.2.5 / 1.2.6 提取 APK：文件名清理、源校验、写盘策略、重名避让与流式复制/打包回归。 */
class ApkExtractRepositoryTest {

    @Test
    fun sanitizeSegmentFiltersIllegalPathCharactersAndLimitsLength() {
        val raw = "a/b\\c?d%e*f:g|h\"i<j>k\u0001"
        val cleaned = ApkExtractFiles.sanitizeSegment(raw, 40)
        assertFalse(cleaned.any { it in "/\\?%*:|\"<>" || it.isISOControl() })
        assertTrue(cleaned.startsWith("a_b_c"))
        assertEquals(40, ApkExtractFiles.sanitizeSegment("x".repeat(80), 40).length)
        assertEquals("", ApkExtractFiles.sanitizeSegment(null, 40))
    }

    @Test
    fun baseNameUsesAppNamePackageAndVersion() {
        assertEquals(
            "应用洞察-com.applens-1.2.5",
            ApkExtractFiles.baseName("应用洞察", "com.applens", "1.2.5"),
        )
        assertEquals(
            "com.example-app",
            ApkExtractFiles.baseName(" /?*:|<> ", "com.example", "app"),
        )
        assertTrue(ApkExtractFiles.baseName(null, null, null).length <= 120)
    }

    @Test
    fun splitEntryNamesAreUniqueAndIncludeBase() {
        assertEquals(listOf("base.apk"), ApkExtractFiles.splitEntryNames(1))
        assertEquals(
            listOf("base.apk", "split-1.apk", "split-2.apk", "split-3.apk"),
            ApkExtractFiles.splitEntryNames(4),
        )
    }

    @Test
    fun splitCountExcludesBaseApk() {
        assertEquals(0, ApkExtractResult("a.apk", "", 1L, entryCount = 1, isZip = false).splitCount)
        assertEquals(2, ApkExtractResult("a.zip", "", 3L, entryCount = 3, isZip = true).splitCount)
    }

    @Test
    fun savedLocationReflectsActualStrategyAndDirectory() {
        assertEquals(
            "Download/AppLens/",
            ApkExtractFiles.savedLocationFor(ApkWriteStrategy.MEDIASTORE.label, "content://media/external/downloads/1"),
        )
        assertEquals(
            "Download/AppLens/",
            ApkExtractFiles.savedLocationFor(
                ApkWriteStrategy.PUBLIC_DOWNLOAD.label,
                "file:///storage/emulated/0/Download/AppLens/demo.apk",
            ),
        )
        assertEquals(
            "应用专属目录 Android/data/com.applens/files/Download/AppLens/",
            ApkExtractFiles.savedLocationFor(
                ApkWriteStrategy.APP_EXTERNAL.label,
                "file:///storage/emulated/0/Android/data/com.applens/files/Download/AppLens/demo-1.2.6.zip",
            ),
        )
        assertEquals(
            "应用专属目录 /data/user/0/com.applens/files/Download/AppLens/",
            ApkExtractFiles.savedLocationFor(
                ApkWriteStrategy.APP_EXTERNAL.label,
                "file:///data/user/0/com.applens/files/Download/AppLens/demo.apk",
            ),
        )
        // 结果数据类保留 splitCount 语义，savedLocation 默认为空以兼容旧构造方式。
        val single = ApkExtractResult("demo.apk", "file:///x/demo.apk", 10L, entryCount = 1, isZip = false)
        assertEquals("", single.savedLocation)
        val zip = ApkExtractResult(
            "demo.zip", "file:///x/demo.zip", 20L, entryCount = 4, isZip = true,
            strategy = ApkWriteStrategy.MEDIASTORE.label, savedLocation = "Download/AppLens/",
        )
        assertEquals(3, zip.splitCount)
        assertEquals("Download/AppLens/", zip.savedLocation)
    }

    @Test
    fun uniqueFileAvoidsCollisionsAndCopyStreamWritesZipEntries() {
        val dir = Files.createTempDirectory("applens-apk-extract-test").toFile()
        try {
            val first = ApkExtractFiles.uniqueFile(dir, "demo-1.2.5", "apk")
            assertTrue(first.createNewFile())
            val second = ApkExtractFiles.uniqueFile(dir, "demo-1.2.5", "apk")
            assertEquals("demo-1.2.5-1.apk", second.name)

            // 超过 64KB 缓冲区的数据，验证流式复制与 ZIP 打包字节完整。
            val payload = ByteArray(ApkExtractFiles.BUFFER_SIZE * 2 + 17) { (it % 251).toByte() }
            val zipFile = File(dir, "bundle.zip")
            val names = ApkExtractFiles.splitEntryNames(2)
            ByteArrayOutputStream().use { buffer ->
                val zip = ZipOutputStream(buffer)
                for (name in names) {
                    zip.putNextEntry(ZipEntry(name))
                    assertEquals(
                        payload.size.toLong(),
                        ApkExtractFiles.copyStream(ByteArrayInputStream(payload), zip),
                    )
                    zip.closeEntry()
                }
                zip.finish()
                zipFile.writeBytes(buffer.toByteArray())
            }
            ZipFile(zipFile).use { zip ->
                assertEquals(names, zip.entries().asSequence().map { it.name }.toList())
                for (name in names) {
                    val content = zip.getInputStream(zip.getEntry(name)).use { it.readBytes() }
                    assertEquals(payload.size, content.size)
                    assertTrue(content.contentEquals(payload))
                }
            }
        } finally {
            dir.listFiles()?.forEach { it.delete() }
            dir.delete()
        }
    }

    @Test
    fun writeStrategyOrderDependsOnSdk() {
        assertEquals(
            listOf(ApkWriteStrategy.PUBLIC_DOWNLOAD, ApkWriteStrategy.APP_EXTERNAL),
            ApkExtractFiles.writeStrategyOrder(26),
        )
        assertEquals(
            listOf(ApkWriteStrategy.PUBLIC_DOWNLOAD, ApkWriteStrategy.APP_EXTERNAL),
            ApkExtractFiles.writeStrategyOrder(28),
        )
        assertEquals(
            listOf(ApkWriteStrategy.MEDIASTORE, ApkWriteStrategy.PUBLIC_DOWNLOAD, ApkWriteStrategy.APP_EXTERNAL),
            ApkExtractFiles.writeStrategyOrder(29),
        )
        assertEquals(
            listOf(ApkWriteStrategy.MEDIASTORE, ApkWriteStrategy.PUBLIC_DOWNLOAD, ApkWriteStrategy.APP_EXTERNAL),
            ApkExtractFiles.writeStrategyOrder(35),
        )
    }

    @Test
    fun isPrivateApkPathRejectsOnlyPrivateDataDirs() {
        assertTrue(ApkExtractFiles.isPrivateApkPath("/data/data/com.example/base.apk"))
        assertTrue(ApkExtractFiles.isPrivateApkPath("/data/user/0/com.example/split-1.apk"))
        assertTrue(ApkExtractFiles.isPrivateApkPath("/data/user_de/0/com.example/base.apk"))
        assertFalse(ApkExtractFiles.isPrivateApkPath("/data/app/~~abc/com.example-1/base.apk"))
        assertFalse(ApkExtractFiles.isPrivateApkPath("/system/app/SystemUI/SystemUI.apk"))
        assertFalse(ApkExtractFiles.isPrivateApkPath("/storage/emulated/0/Download/demo.apk"))
    }

    @Test
    fun validateSourceGivesDetailedReasonAndAcceptsPublicApk() {
        val reasons = mutableListOf<String>()
        listOf(
            "/data/data/com.example/base.apk",
            "/data/user/0/com.example/base.apk",
            "/data/user_de/0/com.example/base.apk",
            "/storage/emulated/0/Download/readme.txt",
            null,
        ).forEach { path ->
            try {
                ApkExtractFiles.validateSource(path, isBase = true)
                org.junit.Assert.fail("应拒绝无效路径 $path")
            } catch (error: IllegalStateException) {
                reasons += error.message.orEmpty()
            }
        }
        assertTrue(reasons[0].contains("主 APK") && reasons[0].contains("应用私有目录"))
        assertTrue(reasons[3].contains("不是 .apk 文件"))
        assertTrue(reasons[4].contains("路径为空"))

        val dir = Files.createTempDirectory("applens-validate-test").toFile()
        try {
            val missing = File(dir, "missing.apk")
            val missingReason = runCatching { ApkExtractFiles.validateSource(missing.absolutePath, isBase = true) }
                .exceptionOrNull()?.message.orEmpty()
            assertTrue(missingReason.contains("主 APK 不可读"))
            assertTrue(missingReason.contains("exists=false"))
            assertTrue(missingReason.contains("canRead=false"))
            assertTrue(missingReason.contains("length=-1"))

            val valid = File(dir, "base.apk")
            valid.writeText("PK\u0003\u0004")
            assertEquals(valid, ApkExtractFiles.validateSource(valid.absolutePath, isBase = true))
            assertTrue(valid.length() > 0L)
        } finally {
            dir.listFiles()?.forEach { it.delete() }
            dir.delete()
        }
    }

    @Test
    fun uniqueDisplayNameAvoidsExistingNames() {
        val existing = setOf("app.apk", "app-1.apk")
        assertEquals("app-2.apk", ApkExtractFiles.uniqueDisplayName(existing, "app", "apk"))
        assertEquals("other.zip", ApkExtractFiles.uniqueDisplayName(existing, "other", "zip"))
    }
}
