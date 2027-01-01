package com.applens.core.model

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * 卸载结果判定矩阵单测（ARCH §3.2 / §8.1）：
 * 逐格断言「存在性 > 返回码」判定矩阵与 UninstallReasons 常量与 strings.xml 中文值逐字一致（防双源漂移）。
 */
class UninstallOutcomeTest {

    private val ok = ACTIVITY_RESULT_OK
    private val canceled = ACTIVITY_RESULT_CANCELED
    private val firstUser = 1

    // ── §3.2 判定矩阵（7 格） ──────────────────────────────────────────────

    @Test
    fun `resultOk and package gone is Confirmed`() {
        assertEquals(UninstallOutcome.Confirmed, resolveUninstallOutcome(ok, packageStillExists = false))
    }

    @Test
    fun `resultOk but package still exists is system denied`() {
        val outcome = resolveUninstallOutcome(ok, packageStillExists = true)
        assertTrue(outcome is UninstallOutcome.Failed)
        assertEquals(UninstallReasons.SYSTEM_DENIED, (outcome as UninstallOutcome.Failed).reason)
    }

    @Test
    fun `canceled and package still exists is Cancelled`() {
        assertEquals(UninstallOutcome.Cancelled, resolveUninstallOutcome(canceled, packageStillExists = true))
    }

    @Test
    fun `canceled but package gone is Confirmed - recheck wins over result code`() {
        assertEquals(UninstallOutcome.Confirmed, resolveUninstallOutcome(canceled, packageStillExists = false))
    }

    @Test
    fun `firstUser and package gone is Confirmed`() {
        assertEquals(UninstallOutcome.Confirmed, resolveUninstallOutcome(firstUser, packageStillExists = false))
    }

    @Test
    fun `unknown result code and package still exists is unknown failure`() {
        val outcome = resolveUninstallOutcome(firstUser, packageStillExists = true)
        assertTrue(outcome is UninstallOutcome.Failed)
        assertEquals(UninstallReasons.UNKNOWN, (outcome as UninstallOutcome.Failed).reason)
    }

    @Test
    fun `selfUninstall defensive branch is always Confirmed`() {
        // 理论不可达（进程被杀收不到回调），防御性确认不判失败（REQ-006）
        assertEquals(UninstallOutcome.Confirmed, resolveUninstallOutcome(canceled, true, selfUninstall = true))
        assertEquals(UninstallOutcome.Confirmed, resolveUninstallOutcome(firstUser, true, selfUninstall = true))
    }

    // ── UninstallReasons 与 strings.xml 中文值逐字一致（防双源漂移） ────────

    @Test
    fun `reason constants match strings xml values verbatim`() {
        // 期望串 = app/src/main/res/values/strings.xml 的 uninstall_failed_not_found / _system / _unknown
        assertEquals("应用不存在或已卸载", UninstallReasons.NOT_FOUND)
        assertEquals("系统拒绝卸载：目标为系统应用或被设备管理策略限制", UninstallReasons.SYSTEM_DENIED)
        assertEquals("卸载未完成，原因未知", UninstallReasons.UNKNOWN)
    }

    @Test
    fun `result code constants match android app values`() {
        assertEquals(-1, ACTIVITY_RESULT_OK)
        assertEquals(0, ACTIVITY_RESULT_CANCELED)
    }
}
