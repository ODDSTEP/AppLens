package com.applens.core.model

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * 已安装应用列表刷新门禁单测（D-32-1）：
 * 覆盖「首次请求立即发起」「在途时合并为排队」「结束后补刷一次」「排队只补一次」四条规则。
 */
class InstalledListRefreshGateTest {

    @Test
    fun `first request starts a load immediately`() {
        val gate = InstalledListRefreshGate()
        assertTrue(gate.request())
        assertTrue(gate.inFlight)
    }

    @Test
    fun `request during an in-flight load is merged instead of starting a second load`() {
        val gate = InstalledListRefreshGate()
        assertTrue(gate.request())
        assertFalse(gate.request())
        assertTrue(gate.inFlight)
    }

    @Test
    fun `finish without a queued request reports nothing to redo`() {
        val gate = InstalledListRefreshGate()
        assertTrue(gate.request())
        assertFalse(gate.finish())
        assertFalse(gate.inFlight)
    }

    @Test
    fun `finish reports one extra load when a request arrived during the load`() {
        val gate = InstalledListRefreshGate()
        assertTrue(gate.request())
        assertFalse(gate.request())
        assertTrue(gate.finish())
        assertFalse(gate.inFlight)
    }

    @Test
    fun `queued request is consumed once so the next finish reports nothing`() {
        val gate = InstalledListRefreshGate()
        assertTrue(gate.request())
        assertFalse(gate.request())
        assertTrue(gate.finish())
        assertFalse(gate.finish())
    }

    @Test
    fun `a new load can be started right after the previous one finished`() {
        val gate = InstalledListRefreshGate()
        assertTrue(gate.request())
        assertFalse(gate.finish())
        assertTrue(gate.request())
        assertTrue(gate.inFlight)
    }
}
