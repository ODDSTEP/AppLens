package com.applens.core.model

/**
 * 安装确认弹窗的 APK 摘要（REQ-008/009）。
 * 诚实原则：任何字段解析失败必须给出失败原因，绝不空白或猜测。
 *
 * @param apkPath 安装包文件绝对路径（唯一键，UI 缓存与日志以此为准）
 * @param sourcePath 来源路径（=apkPath，冗余字段便于 UI 直用）
 * @param sizeBytes 文件大小（字节）；整包解析失败时为 0
 * @param parseFailure 整包解析失败原因；非 null 时以下所有字段无效，UI 显示「无法解析该安装包：<reason>」
 * @param packageName 包名；解析失败为 null
 * @param appName 应用名；解析失败为 null
 * @param versionName 版本名；解析失败为 null
 * @param versionCode 版本号；解析失败为 null
 * @param sha256Fingerprint 签名证书 SHA-256（冒号分隔大写，与 SignerCertificate.sha256 同源）；解析失败为 null
 * @param md5Fingerprint 签名证书 MD5；解析失败为 null
 * @param signatureUnavailableReason 签名块解析失败原因；非 null 时指纹不可用，UI 显示「读取失败」（REQ-008 边）
 * @param signatureSchemes 签名方案标签列表（来自 [signatureSchemeLabels]），如 ["v1 (JAR)", "v2"]
 */
data class ApkSummaryInfo(
    val apkPath: String,
    val sourcePath: String,
    val sizeBytes: Long,
    val parseFailure: String? = null,
    val packageName: String? = null,
    val appName: String? = null,
    val versionName: String? = null,
    val versionCode: Long? = null,
    val sha256Fingerprint: String? = null,
    val md5Fingerprint: String? = null,
    val signatureUnavailableReason: String? = null,
    val signatureSchemes: List<String> = emptyList(),
) {
    /**
     * REQ-009「异」：应用名/包名/签名三类关键信息任一缺失即为「信息不完整」。
     * 签名块解析失败（signatureUnavailableReason != null）属如实标注，不算缺失。
     */
    val isComplete: Boolean
        get() = packageName != null && appName != null &&
            (sha256Fingerprint != null || signatureUnavailableReason == null)

    companion object {
        /** 整包解析失败工厂：parseFailure 非 null 时其余字段无效，UI 只展示失败原因。 */
        fun failed(apkPath: String, reason: String): ApkSummaryInfo =
            ApkSummaryInfo(apkPath = apkPath, sourcePath = apkPath, sizeBytes = 0, parseFailure = reason)
    }
}

/** SignatureScheme 集合 → 展示标签列表（与 SignatureSchemeResult.toString 同风格，供弹窗逐项展示）。 */
fun signatureSchemeLabels(schemes: Set<SignatureScheme>): List<String> =
    listOf(SignatureScheme.V1, SignatureScheme.V2, SignatureScheme.V3, SignatureScheme.V3_1)
        .filter { it in schemes }
        .map { scheme ->
            when (scheme) {
                SignatureScheme.V1 -> "v1 (JAR)"
                SignatureScheme.V2 -> "v2"
                SignatureScheme.V3 -> "v3"
                SignatureScheme.V3_1 -> "v3.1"
            }
        }
