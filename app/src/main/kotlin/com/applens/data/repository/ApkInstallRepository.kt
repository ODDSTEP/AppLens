package com.applens.data.repository

import android.content.Context
import androidx.core.content.FileProvider
import com.applens.update.PackageActionRunner
import com.applens.util.AppLogger
import java.io.File
import java.security.MessageDigest

/**
 * 安装文件解析结果（ARCH §3.4）：
 * - Direct：FileProvider 已覆盖（主外部存储 / files/selected_apks / cache），零拷贝直接授权安装；
 * - Staged：未覆盖路径（外置 SD 卡等二级卷）经 cacheDir/install_staging/ 临时副本兜底；
 * - Failed：文件不存在 / 不可读 / 复制失败，reason 为具体原因（不写「操作失败」）。
 */
sealed interface InstallFileResolution {
    data class Direct(val apkFile: File) : InstallFileResolution
    data class Staged(val tempFile: File) : InstallFileResolution
    data class Failed(val reason: String) : InstallFileResolution
}

/**
 * APK 安装仓库（1.2.7）：FileProvider URI 解析、install_staging 临时副本复制/清理、安装结果复核。
 * 全部方法需在 IO 线程调用（ViewModel 侧 withContext(Dispatchers.IO)）。
 */
class ApkInstallRepository(private val context: Context) {

    private val stagingDir: File
        get() = File(context.cacheDir, STAGING_DIR)

    /**
     * 按 FileProvider 覆盖能力解析安装文件：
     * 先用 getUriForFile 探测（runCatching）→ 覆盖即 Direct（零拷贝）；
     * 抛 IllegalArgumentException（未覆盖）→ 复制到 cacheDir/install_staging/<sha256 前 12 位>-<name>.apk
     * 并复核副本完整性 → cache-path "." 必然覆盖副本路径，返回 Staged；
     * 任何 IO 异常转 Failed(具体原因)，不崩溃、不静默失败。
     */
    fun resolveInstallFile(apkPath: String): InstallFileResolution {
        val apkFile = File(apkPath)
        if (!apkFile.isFile) {
            return InstallFileResolution.Failed("安装包文件不存在：$apkPath")
        }
        if (!apkFile.canRead()) {
            return InstallFileResolution.Failed("安装包文件不可读：$apkPath")
        }
        val authority = context.packageName + PackageActionRunner.AUTHORITY_SUFFIX
        val direct = runCatching { FileProvider.getUriForFile(context, authority, apkFile) }
        if (direct.isSuccess) {
            AppLogger.i("INSTALL", "安装文件可直接授权（零拷贝） apkPath=$apkPath")
            return InstallFileResolution.Direct(apkFile)
        }
        AppLogger.i("INSTALL", "FileProvider 未覆盖安装包路径，准备临时副本 apkPath=$apkPath")
        return runCatching {
            val dir = stagingDir
            if (!dir.exists() && !dir.mkdirs()) {
                return@runCatching InstallFileResolution.Failed("无法创建临时副本目录：${dir.absolutePath}")
            }
            val target = File(dir, "${sha256Prefix(apkFile)}-${sanitizeName(apkFile.name)}")
            apkFile.copyTo(target, overwrite = true)
            if (target.length() != apkFile.length()) {
                target.delete()
                return@runCatching InstallFileResolution.Failed(
                    "临时副本不完整（源 ${apkFile.length()} 字节 / 副本 ${target.length()} 字节）",
                )
            }
            // cache-path "." 覆盖整个 cacheDir，探测失败说明配置异常，按失败如实上报
            FileProvider.getUriForFile(context, authority, target)
            InstallFileResolution.Staged(target)
        }.getOrElse { e ->
            AppLogger.e("INSTALL", "准备临时副本失败 apkPath=$apkPath", e)
            InstallFileResolution.Failed(e.message ?: "未知 IO 错误")
        }
    }

    /** 复核安装结果（REQ-013）：目标包名是否已进入已安装列表（getPackageInfo，runCatching 兜底）。 */
    fun isPackageInstalled(packageName: String): Boolean =
        PackageActionRunner.isPackageInstalled(context, packageName)

    /** 清理 install_staging 全部临时副本（幂等；ON_RESUME 与进程启动时调用，安装器持有 URI 期间不删）。 */
    fun cleanupStaging() {
        runCatching {
            stagingDir.deleteRecursively()
        }.onSuccess { deleted ->
            if (stagingDir.exists()) {
                AppLogger.w("INSTALL", "install_staging 清理后目录仍存在 dir=${stagingDir.absolutePath}")
            } else if (deleted) {
                AppLogger.i("INSTALL", "install_staging 临时副本已清理 dir=${stagingDir.absolutePath}")
            }
        }
    }

    private fun sha256Prefix(file: File): String = runCatching {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(64 * 1024)
            while (true) {
                val read = input.read(buffer)
                if (read <= 0) break
                digest.update(buffer, 0, read)
            }
        }
        digest.digest().joinToString("") { "%02x".format(it) }.take(12)
    }.getOrDefault("tmp")

    private fun sanitizeName(raw: String): String {
        val base = raw.substringAfterLast('/').substringAfterLast('\\').ifBlank { "install.apk" }
        val cleaned = base.map { ch ->
            if (ch.isLetterOrDigit() || ch == '.' || ch == '_' || ch == '-') ch else '_'
        }.joinToString("")
        return cleaned.ifBlank { "install.apk" }
    }

    companion object {
        const val STAGING_DIR = "install_staging"
    }
}
