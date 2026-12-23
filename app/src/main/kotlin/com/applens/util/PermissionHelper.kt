package com.applens.util

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import androidx.core.content.ContextCompat

/** 应用列表可见性、存储扫描权限检测与系统设置引导；不申请任何网络权限。 */
object PermissionHelper {

    private const val QUERY_ALL_PACKAGES = "android.permission.QUERY_ALL_PACKAGES"

    fun isAppListVisible(context: Context): Boolean = runCatching {
        val pm = context.packageManager
        if (pm.checkPermission(QUERY_ALL_PACKAGES, context.packageName) == PackageManager.PERMISSION_GRANTED) {
            true
        } else {
            pm.getInstalledPackages(0).size > 1
        }
    }.getOrDefault(false)

    fun openAppDetailsSettings(context: Context) {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.parse("package:${context.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    /**
     * 本机 APK 自动扫描权限：
     * API 30+ 用「所有文件访问权限」（Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION）；
     * API ≤29 用 READ_EXTERNAL_STORAGE 运行时权限。
     */
    fun hasAllFilesAccess(context: Context): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            runCatching { Environment.isExternalStorageManager() }.getOrDefault(false)
        } else {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.READ_EXTERNAL_STORAGE,
            ) == PackageManager.PERMISSION_GRANTED
        }

    /** 跳转系统「所有文件访问权限」页；API ≤29 跳应用详情页由系统/应用发起运行时请求。 */
    fun openAllFilesAccessSettings(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
            openAppDetailsSettings(context)
            return
        }
        val appIntent = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION).apply {
            data = Uri.parse("package:${context.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val fallback = Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (runCatching { context.startActivity(appIntent) }.isFailure) {
            runCatching { context.startActivity(fallback) }
        }
    }
}
