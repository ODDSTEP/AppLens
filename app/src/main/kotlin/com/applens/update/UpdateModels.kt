package com.applens.update

import com.applens.core.model.UpdateVersion
import org.json.JSONObject

/** GitHub Release 附件（APK 或校验文件）；`digest` 形如 `sha256:xxxx`，可为空。 */
data class ReleaseAsset(
    val name: String,
    val downloadUrl: String,
    val size: Long,
    val digest: String,
) {
    val isApk: Boolean get() = name.endsWith(".apk", ignoreCase = true)

    /** digest 字段中的纯 hex（去掉 `sha256:` 前缀）。 */
    val sha256Hex: String get() = digest.removePrefix("sha256:").trim()

    companion object {
        fun fromJson(obj: JSONObject): ReleaseAsset? {
            val name = obj.optString("name", "")
            val url = obj.optString("browser_download_url", "")
            if (name.isEmpty() || url.isEmpty()) return null
            return ReleaseAsset(
                name = name,
                downloadUrl = url,
                size = obj.optLong("size", 0L),
                digest = obj.optString("digest", ""),
            )
        }
    }
}

/** GitHub Releases 单个发布（只保留更新流程所需字段）。 */
data class ReleaseInfo(
    val tag: String,
    val version: UpdateVersion?,
    val name: String,
    val body: String,
    val htmlUrl: String,
    val draft: Boolean,
    val prerelease: Boolean,
    val assets: List<ReleaseAsset>,
) {
    /** 选择安装包：优先名称含 universal 的 APK，否则第一个 APK。 */
    val apkAsset: ReleaseAsset?
        get() {
            val apks = assets.filter { it.isApk }
            if (apks.isEmpty()) return null
            return apks.firstOrNull { it.name.contains("universal", ignoreCase = true) } ?: apks.first()
        }

    companion object {
        fun fromJson(obj: JSONObject): ReleaseInfo? {
            val tag = obj.optString("tag_name", "")
            if (tag.isEmpty()) return null
            val assets = mutableListOf<ReleaseAsset>()
            val array = obj.optJSONArray("assets")
            if (array != null) {
                for (i in 0 until array.length()) {
                    array.optJSONObject(i)?.let { asset -> ReleaseAsset.fromJson(asset)?.let(assets::add) }
                }
            }
            return ReleaseInfo(
                tag = tag,
                version = UpdateVersion.parse(tag),
                name = obj.optString("name", ""),
                body = obj.optString("body", ""),
                htmlUrl = obj.optString("html_url", ""),
                draft = obj.optBoolean("draft", false),
                prerelease = obj.optBoolean("prerelease", false),
                assets = assets,
            )
        }
    }
}
