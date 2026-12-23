package com.applens.data.source

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import com.applens.core.model.AppInfo
import com.applens.core.model.BasicInfo
import com.applens.core.model.ComponentBundle
import com.applens.core.model.DataInfo
import com.applens.core.model.FieldReasons
import com.applens.core.model.FieldValue
import com.applens.core.model.InstallInfo
import com.applens.core.model.PermissionEntry
import com.applens.core.model.SplitApkInfo

/** PackageManager 读取：§3 第 1/2/3/5 组字段，缺失一律 FieldValue.Unavailable。 */
class PackageDataSource(private val context: Context) {

    private val pm: PackageManager = context.packageManager

    fun isAppListVisible(): Boolean = runCatching {
        pm.getInstalledPackages(0).isNotEmpty()
    }.getOrDefault(false)

    /**
     * 列表页摘要（R6：补主 ABI / 更新时间 / APK 大小，供徽章与按字段排序/主指标显示）：
     * 其余字段留待详情按需加载，读取失败一律 `Unavailable`。
     */
    fun queryInstalledApps(): List<AppInfo> = runCatching {
        pm.getInstalledPackages(0).mapNotNull { info ->
            val app = info.applicationInfo ?: return@mapNotNull null
            val name = runCatching { app.loadLabel(pm).toString() }.getOrNull()
                ?: info.packageName
            val abi = ComponentMapper.primaryAbiOf(app)
            val sourceDir = app.sourceDir?.takeIf { it.isNotBlank() }
            val apkSize = sourceDir
                ?.let { path -> runCatching { java.io.File(path).length() }.getOrNull() }
                ?.takeIf { it > 0L }
            val basic = BasicInfo(
                appName = FieldValue.Available(name),
                versionName = info.versionName?.let { FieldValue.Available(it) }
                    ?: FieldValue.Unavailable(FieldReasons.SYSTEM_NOT_PROVIDED),
                versionCode = FieldValue.Available(ComponentMapper.longVersionCode(info)),
                minSdk = FieldValue.Unavailable(FieldReasons.DETAIL_ON_DEMAND),
                targetSdk = FieldValue.Unavailable(FieldReasons.DETAIL_ON_DEMAND),
                uid = FieldValue.Available(app.uid),
                isSystemApp = ComponentMapper.isSystem(app),
                mainActivity = FieldValue.Unavailable(FieldReasons.DETAIL_ON_DEMAND),
                applicationClassName = FieldValue.Unavailable(FieldReasons.DETAIL_ON_DEMAND),
                primaryAbi = abi?.let { FieldValue.Available(it) }
                    ?: FieldValue.Unavailable(FieldReasons.SYSTEM_NOT_PROVIDED),
                installSource = FieldValue.Unavailable(FieldReasons.DETAIL_ON_DEMAND),
                compileSdk = FieldValue.Unavailable(FieldReasons.DETAIL_ON_DEMAND),
            )
            val data = FieldValue.Available(
                DataInfo(
                    sourceDir = sourceDir?.let { FieldValue.Available(it) }
                        ?: FieldValue.Unavailable(FieldReasons.SYSTEM_NOT_PROVIDED),
                    apkSize = apkSize?.let { FieldValue.Available(it) }
                        ?: FieldValue.Unavailable(FieldReasons.SYSTEM_NOT_PROVIDED),
                    nativeLibraryDir = app.nativeLibraryDir?.let { FieldValue.Available(it) }
                        ?: FieldValue.Unavailable(FieldReasons.SYSTEM_NOT_PROVIDED),
                    dataDir = app.dataDir?.let { FieldValue.Available(it) }
                        ?: FieldValue.Unavailable(FieldReasons.SYSTEM_NOT_PROVIDED),
                    splits = emptyList(),
                    apkSha256 = FieldValue.Unavailable(FieldReasons.DETAIL_ON_DEMAND),
                )
            )
            val install = FieldValue.Available(
                InstallInfo(
                    firstInstallTime = info.firstInstallTime.takeIf { it > 0L }
                        ?.let { FieldValue.Available(it) }
                        ?: FieldValue.Unavailable(FieldReasons.SYSTEM_NOT_PROVIDED),
                    lastUpdateTime = info.lastUpdateTime.takeIf { it > 0L }
                        ?.let { FieldValue.Available(it) }
                        ?: FieldValue.Unavailable(FieldReasons.SYSTEM_NOT_PROVIDED),
                )
            )
            AppInfo(
                packageName = info.packageName,
                basic = FieldValue.Available(basic),
                data = data,
                install = install,
                signature = FieldValue.Unavailable(FieldReasons.DETAIL_ON_DEMAND),
                permissions = FieldValue.Unavailable(FieldReasons.DETAIL_ON_DEMAND),
                components = FieldValue.Unavailable(FieldReasons.DETAIL_ON_DEMAND),
                icon = FieldValue.Unavailable(FieldReasons.DETAIL_ON_DEMAND),
            )
        }.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.packageName })
    }.getOrDefault(emptyList())

    fun queryBasic(packageName: String): FieldValue<BasicInfo> = runCatching {
        val flags = PackageManager.GET_ACTIVITIES or
            PackageManager.GET_SERVICES or
            PackageManager.GET_RECEIVERS or
            PackageManager.GET_PROVIDERS or
            PackageManager.GET_PERMISSIONS
        val info = pm.getPackageInfo(packageName, flags)
        val app = requireNotNull(info.applicationInfo)
        val launcher = runCatching { pm.getLaunchIntentForPackage(packageName)?.component?.className }.getOrNull()
        val installSource = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                pm.getInstallSourceInfo(packageName).installingPackageName
            } else {
                @Suppress("DEPRECATION")
                pm.getInstallerPackageName(packageName)
            }
        }.getOrNull()
        val compileSdk = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            runCatching { app.compileSdkVersion.takeIf { it > 0 } }.getOrNull()
        } else null
        // primaryCpuAbi 为非公开字段，反射读取 + nativeLibraryDir 回退，不可达时诚实标记 Unavailable。
        val abi = ComponentMapper.primaryAbiOf(app)

        FieldValue.Available(
            BasicInfo(
                appName = runCatching { app.loadLabel(pm).toString() }.getOrNull()
                    ?.let { FieldValue.Available(it) }
                    ?: FieldValue.Unavailable(FieldReasons.SYSTEM_NOT_PROVIDED),
                versionName = info.versionName?.let { FieldValue.Available(it) }
                    ?: FieldValue.Unavailable(FieldReasons.SYSTEM_NOT_PROVIDED),
                versionCode = FieldValue.Available(ComponentMapper.longVersionCode(info)),
                minSdk = FieldValue.Available(app.minSdkVersion),
                targetSdk = FieldValue.Available(app.targetSdkVersion),
                uid = FieldValue.Available(app.uid),
                isSystemApp = ComponentMapper.isSystem(app),
                // PRD Q5：无主入口 Activity 显示「无」，不使用 0 或空串
                mainActivity = FieldValue.Available(launcher ?: "无"),
                applicationClassName = app.className?.let { FieldValue.Available(it) }
                    ?: FieldValue.Unavailable(FieldReasons.SYSTEM_NOT_PROVIDED),
                primaryAbi = abi?.let { FieldValue.Available(it) }
                    ?: FieldValue.Unavailable(FieldReasons.SYSTEM_NOT_PROVIDED),
                installSource = installSource?.takeIf { it.isNotBlank() && !it.equals("unknown", true) }
                    ?.let { FieldValue.Available(it) }
                    ?: FieldValue.Unavailable(FieldReasons.SYSTEM_NOT_PROVIDED),
                compileSdk = compileSdk?.let { FieldValue.Available(it) }
                    ?: FieldValue.Unavailable(FieldReasons.SYSTEM_NOT_PROVIDED),
            )
        )
    }.getOrElse { FieldValue.Unavailable(FieldReasons.READ_FAILED) }

    fun queryDataPaths(packageName: String): FieldValue<DataInfo> = runCatching {
        val app = pm.getApplicationInfo(packageName, 0)
        val splits = (app.splitSourceDirs ?: emptyArray()).map { path ->
            SplitApkInfo(
                path = path,
                size = FieldValue.Unavailable(FieldReasons.DETAIL_ON_DEMAND),
                sha256 = FieldValue.Unavailable(FieldReasons.DETAIL_ON_DEMAND),
            )
        }
        FieldValue.Available(
            DataInfo(
                sourceDir = app.sourceDir?.let { FieldValue.Available(it) }
                    ?: FieldValue.Unavailable(FieldReasons.SYSTEM_NOT_PROVIDED),
                apkSize = FieldValue.Unavailable(FieldReasons.DETAIL_ON_DEMAND),
                nativeLibraryDir = app.nativeLibraryDir?.let { FieldValue.Available(it) }
                    ?: FieldValue.Unavailable(FieldReasons.SYSTEM_NOT_PROVIDED),
                dataDir = app.dataDir?.let { FieldValue.Available(it) }
                    ?: FieldValue.Unavailable(FieldReasons.SYSTEM_NOT_PROVIDED),
                splits = splits,
                apkSha256 = FieldValue.Unavailable(FieldReasons.DETAIL_ON_DEMAND),
            )
        )
    }.getOrElse { FieldValue.Unavailable(FieldReasons.READ_FAILED) }

    fun queryInstall(packageName: String): FieldValue<InstallInfo> = runCatching {
        val info = pm.getPackageInfo(packageName, 0)
        FieldValue.Available(
            InstallInfo(
                firstInstallTime = info.firstInstallTime.takeIf { it > 0 }
                    ?.let { FieldValue.Available(it) }
                    ?: FieldValue.Unavailable(FieldReasons.SYSTEM_NOT_PROVIDED),
                lastUpdateTime = info.lastUpdateTime.takeIf { it > 0 }
                    ?.let { FieldValue.Available(it) }
                    ?: FieldValue.Unavailable(FieldReasons.SYSTEM_NOT_PROVIDED),
            )
        )
    }.getOrElse { FieldValue.Unavailable(FieldReasons.READ_FAILED) }

    fun queryPermissionsAndComponents(
        packageName: String,
    ): Pair<FieldValue<List<PermissionEntry>>, FieldValue<ComponentBundle>> = runCatching {
        val flags = PackageManager.GET_ACTIVITIES or
            PackageManager.GET_SERVICES or
            PackageManager.GET_RECEIVERS or
            PackageManager.GET_PROVIDERS or
            PackageManager.GET_PERMISSIONS
        val info = pm.getPackageInfo(packageName, flags)
        val permissions = (info.requestedPermissions ?: emptyArray()).map { name ->
            val level = ComponentMapper.permissionLevel(pm, name)
            val granted = runCatching {
                FieldValue.Available(pm.checkPermission(name, packageName) == PackageManager.PERMISSION_GRANTED)
            }.getOrDefault(FieldValue.Unavailable(FieldReasons.PROTECTION_UNKNOWN))
            PermissionEntry(name, level, granted)
        }
        FieldValue.Available(permissions) to FieldValue.Available(ComponentMapper.toBundle(info))
    }.getOrDefault(
        FieldValue.Unavailable(FieldReasons.READ_FAILED) to FieldValue.Unavailable(FieldReasons.READ_FAILED)
    )
}
