package com.applens.core.model

/** 签名方案精确检测枚举（与 apksigner verify -v 口径对齐）。 */
enum class SignatureScheme { V1, V2, V3, V3_1 }

enum class ComponentType { ACTIVITY, SERVICE, RECEIVER, PROVIDER }

enum class IconSourceType { NORMAL, ADAPTIVE }

enum class AppFilter { ALL, USER, SYSTEM, ARCHIVE }

/** §3 应用基本信息（12 项）。 */
data class BasicInfo(
    val appName: FieldValue<String>,
    val versionName: FieldValue<String>,
    val versionCode: FieldValue<Long>,
    val minSdk: FieldValue<Int>,
    val targetSdk: FieldValue<Int>,
    val uid: FieldValue<Int>,
    val isSystemApp: Boolean,
    val mainActivity: FieldValue<String>,
    val applicationClassName: FieldValue<String>,
    val primaryAbi: FieldValue<String>,
    val installSource: FieldValue<String>,
    val compileSdk: FieldValue<Int>,
)

/** 单个 split APK 的路径、大小与 SHA-256。 */
data class SplitApkInfo(
    val path: String,
    val size: FieldValue<Long>,
    val sha256: FieldValue<String>,
)

/** §3 应用数据信息。 */
data class DataInfo(
    val sourceDir: FieldValue<String>,
    val apkSize: FieldValue<Long>,
    val nativeLibraryDir: FieldValue<String>,
    val dataDir: FieldValue<String>,
    val splits: List<SplitApkInfo>,
    val apkSha256: FieldValue<String>,
)

/** §3 安装升级信息。 */
data class InstallInfo(
    val firstInstallTime: FieldValue<Long>,
    val lastUpdateTime: FieldValue<Long>,
)

/** 签名方案精确检测结果。 */
data class SignatureSchemeResult(
    val detected: Set<SignatureScheme>,
    val evidence: Map<SignatureScheme, String>,
    val unreadableReason: FieldValue<String>,
) {
    override fun toString(): String = if (detected.isEmpty()) {
        "未检出签名方案"
    } else {
        detected.joinToString(" / ") { scheme ->
            when (scheme) {
                SignatureScheme.V1 -> "v1 (JAR)"
                SignatureScheme.V2 -> "v2"
                SignatureScheme.V3 -> "v3"
                SignatureScheme.V3_1 -> "v3.1"
            }
        }
    }
}

/** 单个签名者证书信息。 */
data class SignerCertificate(
    val index: Int,
    val md5: String,
    val sha1: String,
    val sha256: String,
    val owner: String,
    val subject: String,
    val serialNumber: String,
    val sigAlgName: String,
    val notBefore: String,
    val notAfter: String,
    val publicKeyInfo: FieldValue<String>,
)

/** §3 签名信息。 */
data class SignatureInfo(
    val signers: List<SignerCertificate>,
    val scheme: FieldValue<SignatureSchemeResult>,
    val signingInfoApi: String,
)

/** 权限条目（含保护级别与授予状态）。 */
data class PermissionEntry(
    val name: String,
    val protectionLevel: FieldValue<String>,
    val granted: FieldValue<Boolean>,
)

/** intent-filter 展开信息。 */
data class IntentFilterInfo(
    val actions: List<String> = emptyList(),
    val categories: List<String> = emptyList(),
    val data: List<String> = emptyList(),
)

/** 四大组件条目。 */
data class ComponentEntry(
    val name: String,
    val type: ComponentType,
    val exported: FieldValue<Boolean>,
    val enabled: FieldValue<Boolean>,
    val permission: FieldValue<String>,
    val launchMode: FieldValue<String>,
    val intentFilters: List<IntentFilterInfo> = emptyList(),
)

/** 四大组件分组集合。 */
data class ComponentBundle(
    val activities: List<ComponentEntry> = emptyList(),
    val services: List<ComponentEntry> = emptyList(),
    val receivers: List<ComponentEntry> = emptyList(),
    val providers: List<ComponentEntry> = emptyList(),
)

/** §3 图标元数据。 */
data class IconMeta(
    val originalWidth: Int,
    val originalHeight: Int,
    val density: FieldValue<Int>,
    val sourceType: IconSourceType,
)

/** 聚合应用信息：每个受限分组以 [FieldValue.Unavailable] 显式标记。 */
data class AppInfo(
    val packageName: String,
    val basic: FieldValue<BasicInfo>,
    val data: FieldValue<DataInfo>,
    val install: FieldValue<InstallInfo>,
    val signature: FieldValue<SignatureInfo>,
    val permissions: FieldValue<List<PermissionEntry>>,
    val components: FieldValue<ComponentBundle>,
    val icon: FieldValue<IconMeta>,
)
