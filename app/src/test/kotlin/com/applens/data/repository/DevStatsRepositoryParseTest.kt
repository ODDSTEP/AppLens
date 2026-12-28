package com.applens.data.repository

import com.applens.BuildConfig
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * 回归测试：确保 :app 的 kotlinx.serialization 编译器插件生效，
 * 随 APK 打包的 dev_stats.json 能被反序列化为真实非零统计值，
 * 防止 @Serializable 编译器插件缺失导致 loadLocal/fetchRemote 静默回退到全零 DevStats()。
 *
 * 断言策略（**不依赖任何历史数值**，快照每次发版都会刷新，测试不得因此失败）：
 * 1. 结构：资源文件必须含全部必需顶层字段，且 JSON 类型正确；
 * 2. 非零：反序列化后的各统计字段必须为真实正值（本测试的回归核心）；
 * 3. 自洽：反序列化结果必须与资源文件原始内容逐字段一致，且 versions_count == versions.size；
 * 4. 完整性：每个版本条目字段齐全、日期格式合法、要点非空、版本号不重复；
 * 5. 契约：快照最新版本必须等于当前应用版本（发版后忘记刷新快照可被此处拦截）；
 * 6. 展示：formatHours 的输出必须与解析出的 span_hours 自洽。
 */
class DevStatsRepositoryParseTest {

    /** 版本日期字段的合法格式（yyyy-MM-dd）。 */
    private val datePattern = Regex("""\d{4}-\d{2}-\d{2}""")

    @Test
    fun bundledAssetDeserializesToConsistentRealStats() {
        val asset = locateAsset()
        assertTrue("未找到 app/src/main/assets/dev_stats.json", asset.isFile)
        val raw = asset.readText(Charsets.UTF_8)

        // 与 DevStatsRepository.json 保持一致的解析配置
        val json = Json { ignoreUnknownKeys = true }
        val stats = json.decodeFromString<DevStats>(raw)
        val root = json.parseToJsonElement(raw).jsonObject

        // —— 1. 结构：必需顶层字段存在且 JSON 类型正确 ——
        for (key in listOf("project", "repo", "generated_at", "first_at", "last_at")) {
            assertTrue("顶层字段 $key 缺失或不是字符串", root.stringAt(key) != null)
        }
        for (key in listOf("versions_count", "commits", "user_messages", "tool_calls", "dev_days")) {
            assertTrue("顶层字段 $key 缺失或不是整数", root.intAt(key) != null)
        }
        assertTrue("顶层字段 span_hours 缺失或不是数值", root.doubleAt("span_hours") != null)
        assertTrue("顶层字段 code 缺失或不是对象", root.elementAt("code") is JsonObject)
        assertTrue("顶层字段 versions 缺失或不是数组", root.elementAt("versions") is JsonArray)

        // —— 2. 非零：反序列化结果必须是真实正值（防止 @Serializable 插件缺失导致静默回退全零）——
        assertTrue("generated_at 不应为空", stats.generated_at.isNotBlank())
        assertTrue("code.main.lines 应大于 0，实际 ${stats.code.main.lines}", stats.code.main.lines > 0)
        assertTrue("code.main.files 应大于 0，实际 ${stats.code.main.files}", stats.code.main.files > 0)
        assertTrue("code.test_cases 应大于 0，实际 ${stats.code.test_cases}", stats.code.test_cases > 0)
        assertTrue("versions_count 应大于 0，实际 ${stats.versions_count}", stats.versions_count > 0)
        assertTrue("commits 应大于 0，实际 ${stats.commits}", stats.commits > 0)
        assertTrue("user_messages 应大于 0，实际 ${stats.user_messages}", stats.user_messages > 0)
        assertTrue("span_hours 应大于 0，实际 ${stats.span_hours}", stats.span_hours > 0.0)
        assertTrue("span_hours 不应为 NaN", !stats.span_hours.isNaN())

        // —— 3. 自洽：反序列化结果必须与资源文件原始内容逐字段一致 ——
        assertEquals("generated_at 与资源文件不一致", root.stringAt("generated_at"), stats.generated_at)
        assertEquals("code.main.lines 与资源文件不一致", root.intAt("code.main.lines"), stats.code.main.lines)
        assertEquals("code.main.files 与资源文件不一致", root.intAt("code.main.files"), stats.code.main.files)
        assertEquals("code.test_cases 与资源文件不一致", root.intAt("code.test_cases"), stats.code.test_cases)
        assertEquals("versions_count 与资源文件不一致", root.intAt("versions_count"), stats.versions_count)
        assertEquals("commits 与资源文件不一致", root.intAt("commits"), stats.commits)
        assertEquals("user_messages 与资源文件不一致", root.intAt("user_messages"), stats.user_messages)
        assertEquals("span_hours 与资源文件不一致", root.doubleAt("span_hours"), stats.span_hours)

        // —— 4. 版本列表：非空、长度与 versions_count 一致、条目结构完整、版本号唯一 ——
        val versions = root.elementAt("versions") as JsonArray
        assertTrue("versions 列表不应为空", versions.isNotEmpty())
        assertEquals("versions_count 应与 versions 数组长度一致", versions.size, stats.versions_count)

        val seenVersions = mutableSetOf<String>()
        for ((index, element) in versions.withIndex()) {
            val item = element as? JsonObject
            assertNotNull("versions[$index] 应为对象", item)
            val version = item!!.stringAt("version")
            val date = item.stringAt("date")
            assertTrue("versions[$index].version 不应为空", !version.isNullOrBlank())
            assertTrue("versions[$index].date 应为 yyyy-MM-dd，实际 $date", date != null && datePattern.matches(date))
            assertTrue("versions[$index].summary 不应为空", !item.stringAt("summary").isNullOrBlank())
            val points = item.elementAt("points") as? JsonArray
            assertNotNull("versions[$index].points 应为数组", points)
            assertTrue("versions[$index].points 不应为空", points!!.isNotEmpty())
            for ((pointIndex, point) in points.withIndex()) {
                val text = (point as? JsonPrimitive)?.takeIf { it.isString }?.content
                assertTrue("versions[$index].points[$pointIndex] 应为非空字符串", !text.isNullOrBlank())
            }
            assertTrue("版本号重复：$version", seenVersions.add(version!!))
        }

        // —— 5. 契约：快照最新版本必须与当前应用版本一致（发版后忘记刷新快照可被此处拦截）——
        assertEquals(
            "快照最新版本应与当前应用版本一致",
            BuildConfig.VERSION_NAME,
            (versions.first() as JsonObject).stringAt("version"),
        )

        // —— 6. 展示：formatHours 输出必须与解析出的 span_hours 自洽 ——
        val formatted = DevStatsRepository.formatHours(stats.span_hours)
        assertTrue("formatHours 输出不应为空", formatted.isNotBlank())
        assertEquals("formatHours 输出应与 span_hours 一致", stats.span_hours, formatted.toDouble(), 0.05)
    }

    /** 按点分路径读取 JsonElement；任一层缺失或不是对象时返回 null。 */
    private fun JsonObject.elementAt(path: String): JsonElement? {
        var current: JsonElement = this
        for (segment in path.split('.')) {
            current = (current as? JsonObject)?.get(segment) ?: return null
        }
        return current
    }

    /** 按点分路径读取整数字段；缺失或类型不符时返回 null。 */
    private fun JsonObject.intAt(path: String): Int? = (elementAt(path) as? JsonPrimitive)?.intOrNull

    /** 按点分路径读取双精度字段；缺失或类型不符时返回 null。 */
    private fun JsonObject.doubleAt(path: String): Double? = (elementAt(path) as? JsonPrimitive)?.doubleOrNull

    /** 按点分路径读取字符串字段；缺失或类型不符时返回 null。 */
    private fun JsonObject.stringAt(path: String): String? =
        (elementAt(path) as? JsonPrimitive)?.takeIf { it.isString }?.content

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
