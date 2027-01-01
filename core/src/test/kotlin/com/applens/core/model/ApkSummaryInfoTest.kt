package com.applens.core.model

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** ApkSummaryInfo 单测：isComplete 组合、签名方案标签、failed() 工厂语义（ARCH §8.1 N4）。 */
class ApkSummaryInfoTest {

    private fun fullSummary(): ApkSummaryInfo = ApkSummaryInfo(
        apkPath = "/storage/emulated/0/Download/demo.apk",
        sourcePath = "/storage/emulated/0/Download/demo.apk",
        sizeBytes = 124_148_736L,
        packageName = "com.example.demo",
        appName = "示例应用",
        versionName = "8.0.42",
        versionCode = 2643L,
        sha256Fingerprint = "3F:2A:91:00:11:22:33:44:55:66:77:88:99:AA:BB:CC:DD:EE:FF:01:02:03:04:05:06:07:08:09:0A:0B:0C:C4",
        md5Fingerprint = "3F:2A:91:00:11:22:33:44:55:66:77:88:99:AA:BB",
        signatureUnavailableReason = null,
        signatureSchemes = listOf("v1 (JAR)", "v2", "v3"),
    )

    // ── isComplete 三类缺失组合（REQ-009「异」） ─────────────────────────────

    @Test
    fun `complete summary isComplete is true`() {
        assertTrue(fullSummary().isComplete)
    }

    @Test
    fun `missing appName is incomplete`() {
        val summary = fullSummary().copy(appName = null)
        assertFalse(summary.isComplete)
    }

    @Test
    fun `missing packageName is incomplete`() {
        val summary = fullSummary().copy(packageName = null)
        assertFalse(summary.isComplete)
    }

    @Test
    fun `missing fingerprint without unavailable reason is treated as unsigned but complete`() {
        // ARCH §3.1 公式：指纹为空且无失败原因 = 「无签名」（未签名 APK 的完整如实快照）
        val summary = fullSummary().copy(sha256Fingerprint = null, signatureUnavailableReason = null)
        assertTrue(summary.isComplete)
    }

    @Test
    fun `fingerprint read failure is marked incomplete per REQ-009 but fields stay honest`() {
        // REQ-009「异」：签名解析失败 → 标注「该安装包信息不完整」，仍可继续；指纹显示「读取失败」不空白
        val summary = fullSummary().copy(
            sha256Fingerprint = null,
            md5Fingerprint = null,
            signatureUnavailableReason = "无法读取 APK 签名块",
        )
        assertFalse(summary.isComplete)
        assertNull(summary.sha256Fingerprint)
        assertEquals("无法读取 APK 签名块", summary.signatureUnavailableReason)
    }

    // ── signatureSchemeLabels ───────────────────────────────────────────────

    @Test
    fun `labels cover all four schemes in canonical order`() {
        val labels = signatureSchemeLabels(
            setOf(SignatureScheme.V3_1, SignatureScheme.V1, SignatureScheme.V3, SignatureScheme.V2),
        )
        assertEquals(listOf("v1 (JAR)", "v2", "v3", "v3.1"), labels)
    }

    @Test
    fun `labels for subset only contain detected schemes`() {
        assertEquals(listOf("v2", "v3"), signatureSchemeLabels(setOf(SignatureScheme.V2, SignatureScheme.V3)))
    }

    @Test
    fun `labels for empty set is empty list`() {
        assertTrue(signatureSchemeLabels(emptySet()).isEmpty())
    }

    // ── failed() 工厂语义 ───────────────────────────────────────────────────

    @Test
    fun `failed factory keeps path and records reason`() {
        val summary = ApkSummaryInfo.failed("/tmp/broken.apk", "无法读取 APK 签名块")
        assertEquals("/tmp/broken.apk", summary.apkPath)
        assertEquals("/tmp/broken.apk", summary.sourcePath)
        assertEquals("无法读取 APK 签名块", summary.parseFailure)
        assertEquals(0L, summary.sizeBytes)
        assertNull(summary.packageName)
        assertNull(summary.appName)
        assertNull(summary.sha256Fingerprint)
        assertFalse(summary.isComplete)
    }

    @Test
    fun `parseFailure present means other fields invalid by convention`() {
        // 诚实边界：parseFailure 非 null 时 UI 只展示失败原因，不做任何字段猜测
        val summary = fullSummary().copy(parseFailure = "读取失败")
        assertTrue(summary.parseFailure != null)
        // 构造层面允许残留字段，但 UI 契约要求忽略；此处断言工厂路径不产生该情况
        assertNull(ApkSummaryInfo.failed("/tmp/x.apk", "读取失败").versionCode)
    }
}
