package com.applens.core.model

import java.time.Instant
import java.time.ZoneId
import java.util.Locale

/**
 * 应用列表行显示格式化纯函数（无 Android 依赖，JVM 单测）：
 * ABI 徽章文案、主 ABI 挑选、大小、日期、版本标签。
 * 缺失/无法识别一律返回 `null` 或占位 `—`，由 UI 决定展示，不猜测。
 */
object AppListFormat {

    private const val KB = 1024.0
    private const val MB = 1024.0 * 1024.0
    private const val GB = 1024.0 * 1024.0 * 1024.0
    private const val DASH = "—"

    /** ABI → 徽章文案：arm64-v8a→64位 ARM；armeabi-v7a/armeabi→32位 ARM；x86_64→64位 x86；x86→32位 x86；其余 null。 */
    fun abiLabel(abi: String?): String? = when (abi?.trim()?.lowercase(Locale.US)) {
        "arm64-v8a" -> "64位 ARM"
        "armeabi-v7a", "armeabi" -> "32位 ARM"
        "x86_64" -> "64位 x86"
        "x86" -> "32位 x86"
        else -> null
    }

    /** 多 ABI 时优先 64 位主 ABI：arm64-v8a > x86_64 > armeabi-v7a > armeabi > x86；都不在清单内则取字典序最小以保证确定性。 */
    fun pickPrimaryAbi(abis: Collection<String>): String? {
        val normalized = abis.map { it.trim() }.filter { it.isNotEmpty() }
        if (normalized.isEmpty()) return null
        val priority = listOf("arm64-v8a", "x86_64", "armeabi-v7a", "armeabi", "x86")
        return priority.firstOrNull { p -> normalized.any { it.equals(p, ignoreCase = true) } }
            ?: normalized.minByOrNull { it.lowercase(Locale.US) }
    }

    /** 大小：B（整数）/ KB / MB / GB（1 位小数，Locale.US 固定小数点）；负数返回占位。 */
    fun formatSize(bytes: Long): String {
        if (bytes < 0L) return DASH
        return when {
            bytes < 1024L -> "$bytes B"
            bytes < 1024L * 1024L -> String.format(Locale.US, "%.1f KB", bytes / KB)
            bytes < 1024L * 1024L * 1024L -> String.format(Locale.US, "%.1f MB", bytes / MB)
            else -> String.format(Locale.US, "%.1f GB", bytes / GB)
        }
    }

    /** 日期：当年 `MM-dd`，跨年 `yyyy-MM-dd`；epochMs <= 0 返回 null。 */
    fun formatDate(epochMs: Long, nowMs: Long, zone: ZoneId): String? {
        if (epochMs <= 0L) return null
        val date = Instant.ofEpochMilli(epochMs).atZone(zone).toLocalDate()
        val nowYear = Instant.ofEpochMilli(nowMs).atZone(zone).year
        return if (date.year == nowYear) {
            String.format(Locale.US, "%02d-%02d", date.monthValue, date.dayOfMonth)
        } else {
            String.format(Locale.US, "%04d-%02d-%02d", date.year, date.monthValue, date.dayOfMonth)
        }
    }

    /** 版本标签：`v` + versionName；空白/缺失返回 null。 */
    fun versionLabel(versionName: String?): String? {
        val name = versionName?.trim().orEmpty()
        return if (name.isEmpty()) null else "v$name"
    }
}
