package com.applens.core.model

/**
 * 语义化版本解析与比较（R7-B 在线更新用；纯 JVM，无 Android 依赖，可单测）。
 * - 接受可选 `v` 前缀、三段数字 `major.minor.patch`、可选 `-preRelease` 与 `+build`；
 * - 非法 tag（分支名、乱写）解析为 null，绝不参与比较；
 * - 比较顺序：major → minor → patch → 预发布标识（正式版 > 预发布）。
 */
data class UpdateVersion(
    val major: Int,
    val minor: Int,
    val patch: Int,
    val preRelease: List<String> = emptyList(),
) : Comparable<UpdateVersion> {

    val isPreRelease: Boolean get() = preRelease.isNotEmpty()

    override fun compareTo(other: UpdateVersion): Int {
        val core = compareValuesBy(this, other, { it.major }, { it.minor }, { it.patch })
        if (core != 0) return core
        if (!isPreRelease && !other.isPreRelease) return 0
        if (!isPreRelease) return 1
        if (!other.isPreRelease) return -1
        val n = minOf(preRelease.size, other.preRelease.size)
        for (i in 0 until n) {
            val c = compareIdentifier(preRelease[i], other.preRelease[i])
            if (c != 0) return c
        }
        return preRelease.size.compareTo(other.preRelease.size)
    }

    override fun toString(): String =
        "$major.$minor.$patch" + if (isPreRelease) "-${preRelease.joinToString(".")}" else ""

    companion object {
        private val TAG_REGEX = Regex("""^v?(\d+)\.(\d+)\.(\d+)(?:-([0-9A-Za-z.-]+))?(?:\+[0-9A-Za-z.-]+)?$""")

        /** 解析 tag；非法返回 null。 */
        fun parse(raw: String): UpdateVersion? {
            val m = TAG_REGEX.matchEntire(raw.trim()) ?: return null
            val pre = m.groupValues[4]
            val parts = if (pre.isEmpty()) emptyList() else pre.split(".")
            if (parts.any { it.isEmpty() || !it.all { c -> c.isLetterOrDigit() || c == '-' } }) return null
            return UpdateVersion(
                major = m.groupValues[1].toInt(),
                minor = m.groupValues[2].toInt(),
                patch = m.groupValues[3].toInt(),
                preRelease = parts,
            )
        }

        private fun compareIdentifier(a: String, b: String): Int {
            val aNum = a.toLongOrNull()
            val bNum = b.toLongOrNull()
            return when {
                aNum != null && bNum != null -> aNum.compareTo(bNum)
                aNum != null -> -1
                bNum != null -> 1
                else -> a.compareTo(b)
            }
        }
    }
}
