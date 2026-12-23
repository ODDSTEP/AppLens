package com.applens.core.model

/**
 * 列表排序纯函数（无 Android 依赖，可 JVM 单测）。
 *
 * 排序键：0 名称 / 1 更新时间 / 2 大小。
 * 缺失字段（Unavailable）始终排在末尾，且不受升/降序影响；
 * 同值时以包名升序作为稳定 tie-break，保证结果确定。
 */
object AppSorting {
    const val KEY_NAME = 0
    const val KEY_UPDATE = 1
    const val KEY_SIZE = 2

    fun isValidKey(key: Int): Boolean = key in KEY_NAME..KEY_SIZE

    fun sanitizeKey(key: Int): Int = if (isValidKey(key)) key else KEY_NAME

    /** 名称默认升序；更新时间、大小默认降序。 */
    fun defaultAscending(key: Int): Boolean = sanitizeKey(key) == KEY_NAME

    fun nameKey(app: AppInfo): String =
        app.basic.valueOrNull()?.appName?.valueOrNull()?.takeIf { it.isNotBlank() } ?: app.packageName

    fun updateKey(app: AppInfo): Long? = app.install.valueOrNull()?.lastUpdateTime?.valueOrNull()

    fun sizeKey(app: AppInfo): Long? = app.data.valueOrNull()?.apkSize?.valueOrNull()

    fun sorted(apps: List<AppInfo>, key: Int, ascending: Boolean): List<AppInfo> =
        apps.sortedWith(comparator(key, ascending))

    fun comparator(key: Int, ascending: Boolean): Comparator<AppInfo> = when (sanitizeKey(key)) {
        KEY_UPDATE -> numericComparator(ascending) { updateKey(it) }
        KEY_SIZE -> numericComparator(ascending) { sizeKey(it) }
        else -> nameComparator(ascending)
    }

    private fun nameComparator(ascending: Boolean): Comparator<AppInfo> = Comparator { a, b ->
        val diff = String.CASE_INSENSITIVE_ORDER.compare(nameKey(a), nameKey(b))
        val primary = if (ascending) diff else -diff
        if (primary != 0) primary else String.CASE_INSENSITIVE_ORDER.compare(a.packageName, b.packageName)
    }

    private fun numericComparator(ascending: Boolean, selector: (AppInfo) -> Long?): Comparator<AppInfo> =
        Comparator { a, b ->
            val va = selector(a)
            val vb = selector(b)
            when {
                va == null && vb == null -> String.CASE_INSENSITIVE_ORDER.compare(a.packageName, b.packageName)
                va == null -> 1
                vb == null -> -1
                else -> {
                    val primary = if (ascending) va.compareTo(vb) else vb.compareTo(va)
                    if (primary != 0) primary else String.CASE_INSENSITIVE_ORDER.compare(a.packageName, b.packageName)
                }
            }
        }
}
