package com.applens.data.source

import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ActivityInfo
import android.content.pm.ApplicationInfo
import android.content.pm.ComponentInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.content.pm.ProviderInfo
import android.os.Build
import com.applens.core.model.ComponentBundle
import com.applens.core.model.ComponentEntry
import com.applens.core.model.ComponentType
import com.applens.core.model.FieldReasons
import com.applens.core.model.FieldValue
import com.applens.core.model.IntentFilterInfo

/**
 * 已安装应用（PackageManager）与本地安装包（getPackageArchiveInfo）共用的
 * 权限 / 组件 / 系统标记映射，避免两份重复实现。
 */
internal object ComponentMapper {

    fun toBundle(info: PackageInfo): ComponentBundle = ComponentBundle(
        activities = info.activities.orEmpty().map { toEntry(it, ComponentType.ACTIVITY) },
        services = info.services.orEmpty().map { toEntry(it, ComponentType.SERVICE) },
        receivers = info.receivers.orEmpty().map { toEntry(it, ComponentType.RECEIVER) },
        providers = info.providers.orEmpty().map { toEntry(it, ComponentType.PROVIDER) },
    )

    fun toEntry(info: ComponentInfo, type: ComponentType): ComponentEntry {
        val launchMode = if (info is ActivityInfo && type == ComponentType.ACTIVITY) {
            FieldValue.Available(launchModeName(info.launchMode))
        } else {
            FieldValue.Unavailable(FieldReasons.SYSTEM_NOT_PROVIDED)
        }
        return ComponentEntry(
            name = info.name.orEmpty(),
            type = type,
            exported = FieldValue.Available(info.exported),
            enabled = FieldValue.Available(info.enabled),
            permission = readPermission(info),
            launchMode = launchMode,
            intentFilters = readIntentFilters(info),
        )
    }

    /** 组件权限在公开 SDK 中仅部分子类提供，通过反射兼容读取。 */
    fun readPermission(info: ComponentInfo): FieldValue<String> {
        val value = runCatching {
            info.javaClass.getField("permission").get(info) as? String
        }.getOrNull() ?: runCatching {
            if (info is ProviderInfo) info.readPermission ?: info.writePermission else null
        }.getOrNull()
        return value?.let { FieldValue.Available(it) }
            ?: FieldValue.Unavailable(FieldReasons.SYSTEM_NOT_PROVIDED)
    }

    /** intentFilters 为非公开字段；反射取出后使用 IntentFilter 公开迭代器展开 action/category/data。 */
    fun readIntentFilters(info: ComponentInfo): List<IntentFilterInfo> {
        val filters = runCatching {
            @Suppress("UNCHECKED_CAST")
            info.javaClass.getField("intentFilters").get(info) as? Array<IntentFilter>
        }.getOrNull() ?: return emptyList()
        return filters.map { filter ->
            IntentFilterInfo(
                actions = runCatching { filter.actionsIterator().asSequence().toList() }.getOrDefault(emptyList()),
                categories = runCatching { filter.categoriesIterator().asSequence().toList() }.getOrDefault(emptyList()),
                data = buildList {
                    runCatching { filter.schemesIterator().asSequence().forEach { add("scheme:$it") } }
                    runCatching { filter.typesIterator().asSequence().forEach { add("type:$it") } }
                    runCatching {
                        filter.authoritiesIterator().asSequence().forEach { add("authority:${it.host}") }
                    }
                    runCatching { filter.pathsIterator().asSequence().forEach { add("path:${it.path}") } }
                },
            )
        }
    }

    fun launchModeName(mode: Int): String = when (mode) {
        ActivityInfo.LAUNCH_MULTIPLE -> "standard"
        ActivityInfo.LAUNCH_SINGLE_TOP -> "singleTop"
        ActivityInfo.LAUNCH_SINGLE_TASK -> "singleTask"
        ActivityInfo.LAUNCH_SINGLE_INSTANCE -> "singleInstance"
        ActivityInfo.LAUNCH_SINGLE_INSTANCE_PER_TASK -> "singleInstancePerTask"
        else -> "unknown($mode)"
    }

    fun isSystem(app: ApplicationInfo): Boolean =
        (app.flags and ApplicationInfo.FLAG_SYSTEM) != 0 ||
            (app.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0

    /**
     * 主 CPU ABI：优先反射 `primaryCpuAbi`（非公开字段，不可达时回退）；
     * 回退按 `nativeLibraryDir` 末段系统库目录名精确映射（arm64→arm64-v8a / arm→armeabi-v7a / x86_64 / x86）；
     * 都不成立返回 null —— 由调用方标 `FieldValue.Unavailable`，绝不猜测。
     */
    fun primaryAbiOf(app: ApplicationInfo): String? {
        val reflective = runCatching {
            app.javaClass.getField("primaryCpuAbi").get(app) as? String
        }.getOrNull()?.takeIf { it.isNotBlank() }
        if (reflective != null) return reflective
        val dir = app.nativeLibraryDir?.takeIf { it.isNotBlank() } ?: return null
        return when (dir.trimEnd('/').substringAfterLast('/').lowercase()) {
            "arm64" -> "arm64-v8a"
            "arm" -> "armeabi-v7a"
            "x86_64" -> "x86_64"
            "x86" -> "x86"
            else -> null
        }
    }

    fun longVersionCode(info: PackageInfo): Long =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) info.longVersionCode
        else @Suppress("DEPRECATION") info.versionCode.toLong()

    /** 主入口 Activity：intent-filter 同时包含 ACTION_MAIN 与 CATEGORY_LAUNCHER。 */
    fun findLauncherActivity(info: PackageInfo): String? {
        val activities = info.activities.orEmpty()
        for (activity in activities) {
            val isLauncher = readIntentFilters(activity).any { filter ->
                filter.actions.any { it == Intent.ACTION_MAIN } &&
                    filter.categories.any { it == Intent.CATEGORY_LAUNCHER }
            }
            if (isLauncher) return activity.name
        }
        return null
    }

    fun permissionLevel(pm: PackageManager, permissionName: String): FieldValue<String> =
        runCatching {
            @Suppress("DEPRECATION")
            pm.getPermissionInfo(permissionName, 0)?.protectionLevel?.toString()
        }.getOrNull()?.let { FieldValue.Available(it) }
            ?: FieldValue.Unavailable(FieldReasons.PROTECTION_UNKNOWN)
}
