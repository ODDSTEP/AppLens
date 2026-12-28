package com.applens.update

import android.content.Context
import com.applens.util.AppLogger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

/**
 * [检查更新] 下载 APK（R7-B）：
 * - 先直连 GitHub release 下载地址，失败回退 `https://gh-proxy.com/` + 原地址；
 * - 流式写 `cacheDir/update/`，按 Content-Length（或声明大小）回报 0..100 进度；
 * - 落盘后校验：字节数与声明一致、ZIP 本地头（`PK\u0003\u0004`）确保不是错误页；
 * - 若 release 提供 digest（`sha256:...`）则校验 SHA-256 并如实记录是否校验过；无 digest 跳过校验（不臆测）。
 */
object UpdateDownloader {
    const val PROXY_PREFIX = "https://gh-proxy.com/"
    private const val CONNECT_TIMEOUT_MS = 10_000
    private const val READ_TIMEOUT_MS = 20_000

    sealed interface Outcome {
        data class Success(val file: File, val sha256Verified: Boolean) : Outcome
        data class Failure(val reason: String) : Outcome
    }

    fun updateDir(context: Context): File =
        File(context.cacheDir, "update").apply { if (!exists()) mkdirs() }

    /** 目标 APK：`update-<tag>-<asset>.apk`（不同版本互不覆盖）。 */
    fun apkFile(context: Context, tag: String, assetName: String): File =
        File(updateDir(context), "update-${sanitize(tag)}-${sanitize(assetName)}")

    suspend fun download(
        url: String,
        dest: File,
        expectedSha256: String?,
        expectedSize: Long,
        onProgress: (Int) -> Unit,
    ): Outcome = withContext(Dispatchers.IO) {
        val candidates = listOf(url, PROXY_PREFIX + url)
        AppLogger.i("UPDATE", "开始下载更新包 dest=${dest.absolutePath} expectedSize=$expectedSize candidates=${candidates.size}")
        var lastError = "下载失败"
        for (candidate in candidates) {
            AppLogger.d("UPDATE", "尝试下载地址直连=${candidate == url}")
            runCatching { if (dest.exists()) dest.delete() }
            var connection: HttpURLConnection? = null
            try {
                connection = (URL(candidate).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = CONNECT_TIMEOUT_MS
                    readTimeout = READ_TIMEOUT_MS
                    useCaches = false
                    instanceFollowRedirects = true
                    setRequestProperty("User-Agent", UpdateChecker.USER_AGENT)
                }
                val code = connection.responseCode
                if (code != HttpURLConnection.HTTP_OK) {
                    lastError = "HTTP $code"
                    continue
                }
                val length = connection.contentLengthLong
                val total = if (length > 0L) length else expectedSize
                var downloaded = 0L
                var lastPercent = -1
                connection.inputStream.use { input ->
                    dest.outputStream().use { out ->
                        val buffer = ByteArray(64 * 1024)
                        while (true) {
                            val n = input.read(buffer)
                            if (n <= 0) break
                            out.write(buffer, 0, n)
                            downloaded += n
                            if (total > 0L) {
                                val percent = ((downloaded * 100) / total).toInt().coerceIn(0, 99)
                                if (percent != lastPercent) {
                                    lastPercent = percent
                                    onProgress(percent)
                                }
                            }
                        }
                    }
                }
                if (total > 0L && downloaded != total) {
                    runCatching { dest.delete() }
                    lastError = "下载不完整（$downloaded/$total 字节）"
                    continue
                }
                if (!looksLikeApk(dest)) {
                    runCatching { dest.delete() }
                    lastError = "下载内容不是安装包"
                    continue
                }
                val expected = expectedSha256?.trim().orEmpty()
                val verified = if (expected.isNotEmpty()) {
                    val actual = sha256Of(dest)
                    if (!actual.equals(expected, ignoreCase = true)) {
                        runCatching { dest.delete() }
                        lastError = "SHA-256 校验失败"
                        continue
                    }
                    true
                } else {
                    false
                }
                onProgress(100)
                AppLogger.i("UPDATE", "下载更新包成功 bytes=$downloaded sha256Verified=$verified")
                return@withContext Outcome.Success(dest, verified)
            } catch (e: IOException) {
                runCatching { dest.delete() }
                lastError = "网络不可用"
                AppLogger.e("UPDATE", "下载更新包网络异常", e)
            } catch (e: Exception) {
                runCatching { dest.delete() }
                lastError = e.message ?: "下载失败"
                AppLogger.e("UPDATE", "下载更新包失败", e)
            } finally {
                runCatching { connection?.disconnect() }
            }
        }
        AppLogger.w("UPDATE", "下载更新包最终失败 reason=$lastError")
        Outcome.Failure(lastError)
    }

    /** 下载内容是否像 APK：ZIP 本地文件头 `PK\\x03\\x04`（HTML 错误页/文本会在此被挡）。 */
    internal fun looksLikeApk(file: File): Boolean {
        if (!file.isFile || file.length() < 4) return false
        val magic = ByteArray(4)
        runCatching { file.inputStream().use { it.read(magic) } }.getOrNull() ?: return false
        return magic[0] == 0x50.toByte() && magic[1] == 0x4B.toByte() &&
            magic[2] == 0x03.toByte() && magic[3] == 0x04.toByte()
    }

    private fun sha256Of(file: File): String {
        val md = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(64 * 1024)
            while (true) {
                val n = input.read(buffer)
                if (n <= 0) break
                md.update(buffer, 0, n)
            }
        }
        return md.digest().joinToString("") { "%02x".format(it) }
    }

    private fun sanitize(raw: String): String =
        raw.map { if (it.isLetterOrDigit() || it == '.' || it == '_' || it == '-') it else '_' }
            .joinToString("")
            .take(80)
            .ifBlank { "update" }
}
