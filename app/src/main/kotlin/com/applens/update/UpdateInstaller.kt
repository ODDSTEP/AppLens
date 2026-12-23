package com.applens.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.core.content.FileProvider
import java.io.File

/**
 * [检查更新] 应用内安装 APK（R7-B）：
 * - 复用应用唯一 FileProvider（authority = `<packageName>.fileprovider`，file_paths 已有 `cache-path "."`，
 *   覆盖 `cacheDir/update/`）；
 * - Android 8+ 需 REQUEST_INSTALL_PACKAGES（Manifest 已声明）；`canRequestPackageInstalls()` 为 false 时
 *   打开系统「允许安装未知应用」页并返回 [InstallResult.NeedPermission]；
 * - 具体确认安装由系统安装器完成；任何异常转为 [InstallResult.Failure]，不崩溃。
 */
object UpdateInstaller {
    const val AUTHORITY_SUFFIX = ".fileprovider"

    sealed interface InstallResult {
        data object Launched : InstallResult
        data object NeedPermission : InstallResult
        data class Failure(val reason: String) : InstallResult
    }

    fun canInstall(context: Context): Boolean =
        runCatching { context.packageManager.canRequestPackageInstalls() }.getOrDefault(false)

    fun openUnknownSourcesSettings(context: Context): Boolean = runCatching {
        val intent = Intent(
            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
            Uri.parse("package:${context.packageName}"),
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
        true
    }.getOrDefault(false)

    fun install(context: Context, apk: File): InstallResult {
        if (!apk.isFile) return InstallResult.Failure("安装包不存在")
        if (!canInstall(context)) {
            openUnknownSourcesSettings(context)
            return InstallResult.NeedPermission
        }
        return runCatching {
            val uri = FileProvider.getUriForFile(context, context.packageName + AUTHORITY_SUFFIX, apk)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            InstallResult.Launched
        }.getOrElse { e ->
            InstallResult.Failure(e.message ?: "无法拉起系统安装器")
        }
    }
}
