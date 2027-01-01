package com.applens.update

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.core.content.FileProvider
import com.applens.core.model.UninstallOutcome
import com.applens.core.model.resolveUninstallOutcome
import com.applens.util.AppLogger
import java.io.File

/**
 * 卸载与安装的系统交互唯一入口（1.2.7）：
 * AppLens 不执行任何卸载/安装实质动作，只做「发起 → 交给系统 → 回来复核 → 如实反馈」。
 *
 * - 卸载：ACTION_DELETE + package:uri + EXTRA_RETURN_RESULT，经 ActivityResultLauncher 发起；
 *   结果复核以包存在性为准（resolveUninstallOutcome），ROM 返回码不可靠；
 * - 安装：ACTION_VIEW + FileProvider content uri + application/vnd.android.package-archive
 *   + FLAG_GRANT_READ_URI_PERMISSION；未授权「允许安装未知应用」时由 UI 引导（不自动续装）。
 * 任何异常一律转 Failure(具体原因)，不崩溃、不静默失败。
 */
object PackageActionRunner {

    const val AUTHORITY_SUFFIX = ".fileprovider"
    const val APK_MIME = "application/vnd.android.package-archive"

    // ── 卸载 ────────────────────────────────────────────────────────────────

    /** 包是否存在性复核（卸载预检与结果复核共用；NameNotFoundException 视为不存在）。 */
    fun isPackageInstalled(context: Context, packageName: String): Boolean = runCatching {
        context.packageManager.getPackageInfo(packageName, 0)
        true
    }.getOrDefault(false)

    /** 卸载发起 Intent（REQ-003）：ACTION_DELETE + package:uri + EXTRA_RETURN_RESULT；经 launcher 启动，不加 NEW_TASK。 */
    fun buildUninstallIntent(packageName: String): Intent = Intent(Intent.ACTION_DELETE).apply {
        data = Uri.parse("package:$packageName")
        putExtra(Intent.EXTRA_RETURN_RESULT, true)
    }

    /**
     * 卸载结果复核（REQ-004）：调用 [resolveUninstallOutcome]，失败 reason 为 [com.applens.core.model.UninstallReasons] 常量原文。
     * 自卸载（AppLens 自身）进程被系统结束属预期、收不到回调，此处不特判。
     */
    fun evaluateUninstall(context: Context, packageName: String, resultCode: Int): UninstallOutcome {
        val stillExists = isPackageInstalled(context, packageName)
        val outcome = resolveUninstallOutcome(resultCode, stillExists)
        AppLogger.i(
            "INSTALL",
            "卸载结果复核 packageName=$packageName resultCode=$resultCode " +
                "packageStillExists=$stillExists outcome=$outcome",
        )
        return outcome
    }

    // ── 安装 ────────────────────────────────────────────────────────────────

    /** 是否已被授予「允许安装未知应用」（REQ-011，复用 UpdateInstaller.canInstall 语义）。 */
    fun canRequestInstall(context: Context): Boolean =
        runCatching { context.packageManager.canRequestPackageInstalls() }.getOrDefault(false)

    /** 打开系统「允许安装未知应用」页；失败返回 false，由 UI 提示手动前往（REQ-011「异」）。 */
    fun openUnknownSourcesSettings(context: Context): Boolean = runCatching {
        val intent = Intent(
            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
            Uri.parse("package:${context.packageName}"),
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
        true
    }.getOrDefault(false)

    sealed interface InstallLaunchResult {
        /** tempCopyUsed=true 表示经过了临时副本（cacheDir/install_staging/），仅日志与隐私说明用途。 */
        data class Launched(val tempCopyUsed: Boolean) : InstallLaunchResult
        data class Failure(val reason: String) : InstallLaunchResult
    }

    /**
     * 调起系统安装器：ACTION_VIEW + content uri + [APK_MIME] + FLAG_GRANT_READ_URI_PERMISSION。
     * FileProvider 的 IllegalArgumentException / ActivityNotFoundException 等一律转 Failure(具体原因)。
     *
     * @param tempCopyUsed 由调用方（ViewModel）依据 InstallFileResolution 类型传入
     */
    fun launchInstall(context: Context, apkFile: File, tempCopyUsed: Boolean = false): InstallLaunchResult {
        if (!apkFile.isFile) {
            return InstallLaunchResult.Failure("安装包文件不存在：${apkFile.absolutePath}")
        }
        return runCatching {
            val uri = FileProvider.getUriForFile(context, context.packageName + AUTHORITY_SUFFIX, apkFile)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, APK_MIME)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            AppLogger.i(
                "INSTALL",
                "已调起系统安装器 apk=${apkFile.absolutePath} tempCopyUsed=$tempCopyUsed",
            )
            InstallLaunchResult.Launched(tempCopyUsed)
        }.getOrElse { e ->
            val reason = when (e) {
                is ActivityNotFoundException -> "设备上没有可处理安装请求的系统组件"
                is IllegalArgumentException ->
                    "该路径无法生成受授权的访问 URI：${e.message ?: "未知原因"}"
                else -> e.message ?: "未知错误"
            }
            AppLogger.e("INSTALL", "调起系统安装器失败 apk=${apkFile.absolutePath}", e)
            InstallLaunchResult.Failure(reason)
        }
    }
}
