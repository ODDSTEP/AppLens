package com.applens.core.model

/**
 * 已安装应用列表刷新门禁（1.2.7 修复 D-32-1）。
 *
 * 背景：卸载应用 / 安装本机 APK 后回到列表页时，「已安装应用」列表必须重新加载，
 * 否则被卸载的应用仍留在列表里、新装的应用不出现（违反 REQ-013 / QA-U-07 / QA-U-11 / QA-I-16）。
 *
 * 规则（纯逻辑，无 Android 依赖，可 JVM 单测）：
 * 1. 同一时刻只允许一次加载在途：ON_RESUME 自动重载与手动「重试」不会并发扫描同一份数据；
 * 2. 在途期间到达的刷新请求被记为「排队」，本次加载结束后补一次静默重载，
 *    保证「状态变化之后」拿到的仍是最新快照，不漏刷；
 * 3. 门禁只管并发与排队，是否需要刷新由调用方判定（加载本身在 IO 线程执行，UI 不阻塞）。
 */
class InstalledListRefreshGate {

    /** 是否已有加载在途。 */
    private var loading: Boolean = false

    /** 在途期间到达的刷新请求（结束后补一次）。 */
    private var pending: Boolean = false

    /**
     * 请求一次刷新。
     *
     * @return true = 调用方应立即发起一次加载；false = 已有加载在途，本次请求已排队。
     */
    fun request(): Boolean {
        if (loading) {
            pending = true
            return false
        }
        loading = true
        return true
    }

    /**
     * 一次加载结束。
     *
     * @return true = 期间有新的刷新请求排队，调用方应再发起一次加载；false = 无需补刷。
     */
    fun finish(): Boolean {
        loading = false
        val queued = pending
        pending = false
        return queued
    }

    /** 当前是否有加载在途（供日志与单测观察）。 */
    val inFlight: Boolean
        get() = loading
}
