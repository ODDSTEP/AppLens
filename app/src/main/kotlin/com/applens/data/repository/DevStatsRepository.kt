package com.applens.data.repository

import android.content.Context
import com.applens.util.AppLogger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.abs

/** 公开开发数据快照结构（与 AppLens-dev-stats/dev_stats.json 同源；仅展示统计数字，不含任何用户信息）。 */
@Serializable
data class DevStats(
    val generated_at: String = "",
    val code: DevCodeStats = DevCodeStats(),
    val versions_count: Int = 0,
    val commits: Int = 0,
    val user_messages: Int = 0,
    val span_hours: Double = 0.0,
)

@Serializable
data class DevCodeStats(
    val main: DevMainCodeStats = DevMainCodeStats(),
    val test_cases: Int = 0,
)

@Serializable
data class DevMainCodeStats(
    val lines: Int = 0,
    val files: Int = 0,
)

/** 公开开发数据读取：本地 assets 兜底 + 远端只读 GET（8s 超时，失败保留本地，不上传任何数据）。 */
object DevStatsRepository {
    private const val REMOTE_URL = "https://oddstep.github.io/AppLens-dev-stats/dev_stats.json"
    private const val ASSET_NAME = "dev_stats.json"
    private const val TIMEOUT_MS = 8_000
    private const val MAX_BYTES = 512 * 1024
    private val json = Json { ignoreUnknownKeys = true }

    /** 读取随 APK 打包的本地快照；解析失败时返回全零兜底，不让页面崩溃。 */
    suspend fun loadLocal(context: Context): DevStats = withContext(Dispatchers.IO) {
        runCatching {
            context.assets.open(ASSET_NAME).bufferedReader(Charsets.UTF_8).use { reader ->
                json.decodeFromString<DevStats>(reader.readText())
            }
        }.onSuccess { AppLogger.i("SUPPORT", "加载本地公开开发数据成功 generatedAt=${it.generated_at} lines=${it.code.main.lines}") }
            .onFailure { AppLogger.e("SUPPORT", "加载本地公开开发数据失败", it) }
            .getOrDefault(DevStats())
    }

    /** 只读拉取远端最新公开数据；网络异常 / 超时 / 解析失败一律返回 null，由调用方保留本地数据。 */
    suspend fun fetchRemote(): DevStats? = withContext(Dispatchers.IO) {
        var connection: HttpURLConnection? = null
        try {
            connection = (URL(REMOTE_URL).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = TIMEOUT_MS
                readTimeout = TIMEOUT_MS
                useCaches = false
                setRequestProperty("Accept", "application/json")
            }
            if (connection.responseCode != HttpURLConnection.HTTP_OK) {
                AppLogger.w("SUPPORT", "拉取远端公开开发数据 HTTP ${connection.responseCode}")
                return@withContext null
            }
            val text = connection.inputStream.use { stream ->
                // 先累积原始字节再一次性按 UTF-8 解码，避免多字节中文字符跨 8KB 分片边界被截断
                val buffer = java.io.ByteArrayOutputStream()
                val chunk = ByteArray(8 * 1024)
                var total = 0
                while (true) {
                    val read = stream.read(chunk)
                    if (read <= 0) break
                    total += read
                    if (total > MAX_BYTES) return@withContext null
                    buffer.write(chunk, 0, read)
                }
                buffer.toString(Charsets.UTF_8.name())
            }
            runCatching { json.decodeFromString<DevStats>(text) }
                .onSuccess { AppLogger.i("SUPPORT", "拉取远端公开开发数据成功 generatedAt=${it.generated_at}") }
                .onFailure { AppLogger.e("SUPPORT", "解析远端公开开发数据失败", it) }
                .getOrNull()
        } catch (e: Exception) {
            AppLogger.e("SUPPORT", "拉取远端公开开发数据失败", e)
            null
        } finally {
            connection?.disconnect()
        }
    }

    /** 开发时长展示：整数不带小数点，非整数保留 1 位（12.3）。 */
    fun formatHours(hours: Double): String =
        if (abs(hours - kotlin.math.round(hours)) < 1e-6) {
            kotlin.math.round(hours).toLong().toString()
        } else {
            String.format(java.util.Locale.US, "%.1f", hours)
        }
}
