package com.applens.update

import com.applens.core.model.UpdateVersion
import com.applens.util.AppLogger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/**
 * [检查更新] 查询 GitHub Releases（R7-B / R8.1 文案统一）：
 * - `GET https://api.github.com/repos/ODDSTEP/AppLens/releases?per_page=100`，Accept `application/vnd.github+json`，
 *   连接/读取各 8s 超时，User-Agent 固定 `AppLens-UpdateChecker`；
 * - 跳过 draft、跳过非法 tag；当前为正式版时跳过 prerelease；
 * - 只考虑带 APK 附件的 release，取版本号最大者，且必须严格大于当前版本；
 * - 网络/解析异常统一返回 [CheckResult.Error]，不抛到 UI。
 * 仅用户主动触发时调用（不自启动、不后台轮询）。
 */
object UpdateChecker {
    const val REPOSITORY = "ODDSTEP/AppLens"
    const val REPO_URL = "https://github.com/$REPOSITORY"
    const val USER_AGENT = "AppLens-UpdateChecker"
    private const val TIMEOUT_MS = 8_000
    private const val API_URL = "https://api.github.com/repos/$REPOSITORY/releases?per_page=100"

    sealed interface CheckResult {
        data class UpdateAvailable(val release: ReleaseInfo) : CheckResult
        data object UpToDate : CheckResult
        data class Error(val reason: String) : CheckResult
    }

    suspend fun check(current: UpdateVersion, currentIsPre: Boolean = false): CheckResult =
        withContext(Dispatchers.IO) {
            AppLogger.i("UPDATE", "检查更新开始 current=$current currentIsPre=$currentIsPre")
            var connection: HttpURLConnection? = null
            try {
                connection = (URL(API_URL).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = TIMEOUT_MS
                    readTimeout = TIMEOUT_MS
                    useCaches = false
                    setRequestProperty("Accept", "application/vnd.github+json")
                    setRequestProperty("User-Agent", USER_AGENT)
                }
                val code = connection.responseCode
                if (code != HttpURLConnection.HTTP_OK) {
                    AppLogger.w("UPDATE", "检查更新 HTTP 异常 code=$code")
                    return@withContext CheckResult.Error("HTTP $code")
                }
                val body = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                val result = parseResponse(body, current, currentIsPre)
                AppLogger.i("UPDATE", "检查更新结束 result=$result")
                result
            } catch (e: IOException) {
                AppLogger.e("UPDATE", "检查更新网络不可用", e)
                CheckResult.Error("网络不可用")
            } catch (e: Exception) {
                AppLogger.e("UPDATE", "检查更新响应解析失败", e)
                CheckResult.Error("响应解析失败")
            } finally {
                runCatching { connection?.disconnect() }
            }
        }

    /** 解析 Releases JSON 并挑选优于 [current] 的最高版本（拆出便于无网络验证逻辑）。 */
    internal fun parseResponse(body: String, current: UpdateVersion, currentIsPre: Boolean): CheckResult {
        val array = runCatching { JSONArray(body) }.getOrNull() ?: return CheckResult.Error("响应解析失败")
        var best: ReleaseInfo? = null
        for (i in 0 until array.length()) {
            val info = array.optJSONObject(i)?.let { ReleaseInfo.fromJson(it) } ?: continue
            if (info.draft) continue
            val version = info.version ?: continue
            if (info.prerelease && !currentIsPre) continue
            if (version <= current) continue
            if (info.apkAsset == null) continue
            if (best == null || version > best.version!!) best = info
        }
        val found = best ?: return CheckResult.UpToDate
        return CheckResult.UpdateAvailable(found)
    }
}
