package com.applens.data.repository

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * 回归测试：确保 :app 的 kotlinx.serialization 编译器插件生效，
 * 随 APK 打包的 dev_stats.json 能被反序列化为真实非零统计值，
 * 防止 @Serializable 编译器插件缺失导致 loadLocal/fetchRemote 静默回退到全零 DevStats()。
 */
class DevStatsRepositoryParseTest {

    @Test
    fun bundledAssetDeserializesToRealStats() {
        val asset = locateAsset()
        assertTrue("未找到 app/src/main/assets/dev_stats.json", asset.isFile)

        // 与 DevStatsRepository.json 保持一致的解析配置
        val json = Json { ignoreUnknownKeys = true }
        val stats = json.decodeFromString<DevStats>(asset.readText(Charsets.UTF_8))

        assertEquals("2026-12-24 11:57", stats.generated_at)
        assertEquals(12322, stats.code.main.lines)
        assertEquals(62, stats.code.test_cases)
        assertEquals(11, stats.versions_count)
        assertEquals(6, stats.commits)
        assertEquals(33, stats.user_messages)
        assertEquals(26.4, stats.span_hours, 0.0)
        assertEquals("26.4", DevStatsRepository.formatHours(stats.span_hours))
    }

    /** 兼容 Gradle 单元测试工作目录为 :app 模块目录或仓库根目录两种情况。 */
    private fun locateAsset(): File {
        var dir: File? = File(".").absoluteFile
        while (dir != null) {
            for (candidate in listOf(
                File(dir, "src/main/assets/dev_stats.json"),
                File(dir, "app/src/main/assets/dev_stats.json"),
            )) {
                if (candidate.isFile) return candidate
            }
            dir = dir.parentFile
        }
        return File("src/main/assets/dev_stats.json")
    }
}
