package com.applens.core.qa

import com.applens.core.model.AppFilter
import com.applens.core.model.AppInfo
import com.applens.core.model.AppSorting
import com.applens.core.model.BasicInfo
import com.applens.core.model.DataInfo
import com.applens.core.model.FieldReasons
import com.applens.core.model.FieldValue
import com.applens.core.model.InstallInfo
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** AppSorting：升/降序、缺失字段排序稳定性、默认方向。 */
class AppSortingTest {

    private fun app(
        pkg: String,
        name: String? = pkg,
        update: Long? = null,
        size: Long? = null,
    ): AppInfo = AppInfo(
        packageName = pkg,
        basic = FieldValue.Available(
            BasicInfo(
                appName = name?.let { FieldValue.Available(it) }
                    ?: FieldValue.Unavailable(FieldReasons.SYSTEM_NOT_PROVIDED),
                versionName = FieldValue.Unavailable(FieldReasons.SYSTEM_NOT_PROVIDED),
                versionCode = FieldValue.Available(1L),
                minSdk = FieldValue.Unavailable(FieldReasons.SYSTEM_NOT_PROVIDED),
                targetSdk = FieldValue.Unavailable(FieldReasons.SYSTEM_NOT_PROVIDED),
                uid = FieldValue.Unavailable(FieldReasons.SYSTEM_NOT_PROVIDED),
                isSystemApp = false,
                mainActivity = FieldValue.Unavailable(FieldReasons.SYSTEM_NOT_PROVIDED),
                applicationClassName = FieldValue.Unavailable(FieldReasons.SYSTEM_NOT_PROVIDED),
                primaryAbi = FieldValue.Unavailable(FieldReasons.SYSTEM_NOT_PROVIDED),
                installSource = FieldValue.Unavailable(FieldReasons.SYSTEM_NOT_PROVIDED),
                compileSdk = FieldValue.Unavailable(FieldReasons.SYSTEM_NOT_PROVIDED),
            )
        ),
        data = if (size == null) {
            FieldValue.Unavailable(FieldReasons.READ_FAILED)
        } else {
            FieldValue.Available(
                DataInfo(
                    sourceDir = FieldValue.Unavailable(FieldReasons.SYSTEM_NOT_PROVIDED),
                    apkSize = FieldValue.Available(size),
                    nativeLibraryDir = FieldValue.Unavailable(FieldReasons.SYSTEM_NOT_PROVIDED),
                    dataDir = FieldValue.Unavailable(FieldReasons.SYSTEM_NOT_PROVIDED),
                    splits = emptyList(),
                    apkSha256 = FieldValue.Unavailable(FieldReasons.SYSTEM_NOT_PROVIDED),
                )
            )
        },
        install = if (update == null) {
            FieldValue.Unavailable(FieldReasons.READ_FAILED)
        } else {
            FieldValue.Available(
                InstallInfo(
                    firstInstallTime = FieldValue.Unavailable(FieldReasons.SYSTEM_NOT_PROVIDED),
                    lastUpdateTime = FieldValue.Available(update),
                )
            )
        },
        signature = FieldValue.Unavailable(FieldReasons.READ_FAILED),
        permissions = FieldValue.Unavailable(FieldReasons.READ_FAILED),
        components = FieldValue.Unavailable(FieldReasons.READ_FAILED),
        icon = FieldValue.Unavailable(FieldReasons.READ_FAILED),
    )

    @Test
    fun `name sorting asc and desc is case insensitive`() {
        val apps = listOf(app("com.zeta"), app("com.alpha"), app("com.Beta"))
        val asc = AppSorting.sorted(apps, AppSorting.KEY_NAME, ascending = true).map { it.packageName }
        val desc = AppSorting.sorted(apps, AppSorting.KEY_NAME, ascending = false).map { it.packageName }
        assertEquals(listOf("com.alpha", "com.Beta", "com.zeta"), asc)
        assertEquals(listOf("com.zeta", "com.Beta", "com.alpha"), desc)
    }

    @Test
    fun `update time default is descending and missing times stay last`() {
        val apps = listOf(
            app("pkg.a", update = 100L),
            app("pkg.missing", update = null),
            app("pkg.b", update = 300L),
        )
        val desc = AppSorting.sorted(apps, AppSorting.KEY_UPDATE, AppSorting.defaultAscending(AppSorting.KEY_UPDATE))
        assertEquals(listOf("pkg.b", "pkg.a", "pkg.missing"), desc.map { it.packageName })

        val asc = AppSorting.sorted(apps, AppSorting.KEY_UPDATE, ascending = true)
        assertEquals(listOf("pkg.a", "pkg.b", "pkg.missing"), asc.map { it.packageName })
    }

    @Test
    fun `size sorting keeps missing sizes last in both directions`() {
        val apps = listOf(
            app("pkg.small", size = 50L),
            app("pkg.unknown", size = null),
            app("pkg.big", size = 900L),
        )
        assertEquals(
            listOf("pkg.big", "pkg.small", "pkg.unknown"),
            AppSorting.sorted(apps, AppSorting.KEY_SIZE, ascending = false).map { it.packageName },
        )
        assertEquals(
            listOf("pkg.small", "pkg.big", "pkg.unknown"),
            AppSorting.sorted(apps, AppSorting.KEY_SIZE, ascending = true).map { it.packageName },
        )
    }

    @Test
    fun `equal keys fall back to package name for deterministic order`() {
        val apps = listOf(
            app("pkg.c", name = "Same"),
            app("pkg.a", name = "Same"),
            app("pkg.b", name = "same"),
        )
        val sorted = AppSorting.sorted(apps, AppSorting.KEY_NAME, ascending = true)
        assertEquals(listOf("pkg.a", "pkg.b", "pkg.c"), sorted.map { it.packageName })
    }

    @Test
    fun `missing app name falls back to package name and keys are sanitized`() {
        val apps = listOf(app("pkg.zzz", name = null), app("pkg.aaa", name = "A"))
        assertEquals(
            listOf("pkg.aaa", "pkg.zzz"),
            AppSorting.sorted(apps, 99, ascending = true).map { it.packageName },
        )
        assertTrue(AppSorting.isValidKey(AppSorting.KEY_NAME))
        assertTrue(!AppSorting.isValidKey(99))
        assertEquals(AppSorting.KEY_NAME, AppSorting.sanitizeKey(-5))
        assertEquals(AppFilter.ARCHIVE, AppFilter.valueOf("ARCHIVE"))
    }
}
