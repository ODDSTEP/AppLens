package com.applens.data.source

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.content.pm.Signature
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import com.applens.core.crypto.ApkSigningBlockParser
import com.applens.core.image.RgbaImage
import com.applens.core.model.AppInfo
import com.applens.core.model.AppListFormat
import com.applens.core.model.BasicInfo
import com.applens.core.model.DataInfo
import com.applens.core.model.FieldReasons
import com.applens.core.model.FieldValue
import com.applens.core.model.IconMeta
import com.applens.core.model.InstallInfo
import com.applens.core.model.PermissionEntry
import com.applens.core.model.SignatureInfo
import com.applens.core.model.valueOrNull
import com.applens.data.bridge.BitmapBridge
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.UUID

/** 扫描得到的安装包列表摘要（`getPackageArchiveInfo(path, 0)` 轻量解析，不含图标；abi 懒解析，默认 null）。 */
data class ArchiveSummary(
    val apkPath: String,
    val packageName: String,
    val appName: String,
    val versionName: String?,
    val sizeBytes: Long,
    val modifiedAt: Long,
    /** R6：APK 内 `lib/<abi>/` 推断的主 ABI（优先 64 位）；未解析或非原生包为 null（不显示徽章）。 */
    val abi: String? = null,
)

data class ArchiveScanResult(
    val items: List<ArchiveSummary>,
    val skippedFiles: Int,
    val truncated: Boolean,
)

/** 导入结果：非 APK / 解析失败一律如实返回 skipped 与原因，不抛异常。 */
data class ArchiveImportResult(
    val imported: Boolean,
    val apkPath: String?,
    val displayName: String?,
    val reason: String?,
)

/**
 * 本地 APK 安装包数据源（R3）：
 * - 自动扫描：`ApkScanner` 遍历外部存储 + `filesDir/selected_apks`，`getPackageArchiveInfo(path, 0)` 取摘要；
 * - 图标按需懒加载：`loadIcon` 解码后进内存 LRU（64 张），扫描阶段不解码图标；
 * - 手动选择兜底：SAF URI 复制到 `filesDir/selected_apks/<sha256前12位>-<sanitized>.apk`；
 * - 详情按需全量 `parse()`；安装包不提供的字段统一 `Unavailable`，绝不编造。
 */
class ArchiveApkDataSource(private val context: Context) {

    private val pm: PackageManager = context.packageManager
    private val scanner = ApkScanner(context)

    private val iconCache = object : LinkedHashMap<String, RgbaImage>(64, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, RgbaImage>?): Boolean =
            size > ICON_CACHE_LIMIT
    }

    /** 懒解析的 ABI 结果缓存（null 结果同样缓存，避免反复打开 zip）。 */
    private val abiCache = HashMap<String, String?>()

    private val archiveDir: File
        get() = File(context.filesDir, ARCHIVE_DIR).apply { if (!exists()) mkdirs() }

    /** 自动扫描所有可访问 APK；includeExternal=false 时仅扫描应用私有的手动导入目录。 */
    fun scan(includeExternal: Boolean): ArchiveScanResult {
        val outcome = if (includeExternal) {
            scanner.scan(scanner.defaultRoots(includeExternal = true))
        } else {
            scanner.scanSelectedOnly()
        }
        var skipped = 0
        val items = mutableListOf<ArchiveSummary>()
        for (apk in outcome.apks) {
            val summary = summarize(apk)
            if (summary == null) skipped++ else items.add(summary)
        }
        return ArchiveScanResult(items = items, skippedFiles = skipped, truncated = outcome.truncated)
    }

    @Suppress("DEPRECATION")
    private fun summarize(apk: ScannedApk): ArchiveSummary? {
        val info = runCatching { pm.getPackageArchiveInfo(apk.path, 0) }.getOrNull() ?: return null
        val app = info.applicationInfo ?: return null
        app.sourceDir = apk.path
        app.publicSourceDir = apk.path
        val pkg = info.packageName?.takeIf { it.isNotBlank() } ?: return null
        val label = runCatching {
            val res = pm.getResourcesForApplication(app)
            if (app.labelRes != 0) res.getText(app.labelRes).toString() else null
        }.getOrNull()?.takeIf { it.isNotBlank() }
            ?: app.nonLocalizedLabel?.toString()?.takeIf { it.isNotBlank() }
            ?: pkg
        return ArchiveSummary(
            apkPath = apk.path,
            packageName = pkg,
            appName = label,
            versionName = info.versionName,
            sizeBytes = apk.sizeBytes,
            modifiedAt = apk.modifiedAt,
        )
    }

    /** 按需懒加载图标（内存 LRU 缓存），失败返回 null 由 UI 显示占位图标。 */
    fun loadIcon(apkPath: String): RgbaImage? {
        synchronized(iconCache) { iconCache[apkPath]?.let { return it } }
        val image = (extractIcon(apkPath) as? FieldValue.Available)?.value ?: return null
        synchronized(iconCache) { iconCache[apkPath] = image }
        return image
    }

    /**
     * 懒解析 APK 主 ABI：读取 zip 中央目录里 `lib/<abi>/…` 的目录名集合，按
     * [AppListFormat.pickPrimaryAbi] 优先 64 位；无原生库 / 读取失败返回 null（不猜、不显示徽章）。
     * 结果按路径缓存；只读目录不解压，代价低，可在行进入视野时调用。
     */
    fun abiOf(apkPath: String): String? {
        synchronized(abiCache) {
            if (abiCache.containsKey(apkPath)) return abiCache[apkPath]
        }
        val abi = runCatching {
            val file = File(apkPath)
            if (!file.isFile) return@runCatching null
            java.util.zip.ZipFile(file).use { zip ->
                val abis = HashSet<String>()
                val entries = zip.entries()
                while (entries.hasMoreElements()) {
                    val name = entries.nextElement().name
                    if (!name.startsWith("lib/")) continue
                    val rest = name.removePrefix("lib/")
                    val abiName = rest.substringBefore('/')
                    if (abiName.isNotEmpty() && rest.length > abiName.length) abis.add(abiName)
                }
                AppListFormat.pickPrimaryAbi(abis)
            }
        }.getOrNull()
        synchronized(abiCache) { abiCache[apkPath] = abi }
        return abi
    }

    /** 复制并解析；非 APK / 损坏文件返回 skipped，且不留下损坏副本。 */
    fun import(uri: Uri): ArchiveImportResult = runCatching {
        val displayName = queryDisplayName(uri) ?: "archive.apk"
        val temp = File(archiveDir, ".tmp-${UUID.randomUUID()}")
        val digest = MessageDigest.getInstance("SHA-256")
        var copied = 0L
        val stream = context.contentResolver.openInputStream(uri)
        if (stream == null) {
            temp.delete()
            return ArchiveImportResult(false, null, displayName, "无法读取所选文件")
        }
        stream.use { input ->
            FileOutputStream(temp).use { out ->
                val buffer = ByteArray(64 * 1024)
                while (true) {
                    val read = input.read(buffer)
                    if (read <= 0) break
                    out.write(buffer, 0, read)
                    digest.update(buffer, 0, read)
                    copied += read
                }
            }
        }
        if (copied <= 0L) {
            temp.delete()
            return ArchiveImportResult(false, null, displayName, "文件为空")
        }
        val sha = digest.digest().joinToString("") { "%02x".format(it) }
        val target = File(archiveDir, "${sha.take(12)}-${sanitizeName(displayName)}")
        val existed = target.isFile
        if (existed) {
            temp.delete()
        } else if (temp.renameTo(target)) {
            // 已改名到目标路径
        } else {
            runCatching {
                temp.copyTo(target, overwrite = true)
            }.onFailure {
                temp.delete()
                return ArchiveImportResult(false, null, displayName, it.message)
            }
            temp.delete()
        }
        when (val parsed = parse(target)) {
            is FieldValue.Unavailable -> {
                if (!existed) target.delete()
                ArchiveImportResult(false, null, displayName, parsed.reason)
            }
            is FieldValue.Available -> ArchiveImportResult(true, target.absolutePath, displayName, null)
        }
    }.getOrElse { ArchiveImportResult(false, null, null, it.message) }

    /** 解析 APK 文件为完整 AppInfo；任何异常都降级为 Unavailable(READ_FAILED)。 */
    fun parse(apkFile: File): FieldValue<AppInfo> = runCatching {
        if (!apkFile.isFile) return FieldValue.Unavailable(FieldReasons.READ_FAILED)
        val info = getArchivePackageInfo(apkFile) ?: return FieldValue.Unavailable(FieldReasons.READ_FAILED)
        val app = info.applicationInfo ?: return FieldValue.Unavailable(FieldReasons.READ_FAILED)
        app.sourceDir = apkFile.absolutePath
        app.publicSourceDir = apkFile.absolutePath
        val res = runCatching { pm.getResourcesForApplication(app) }.getOrNull()
        val appName = archiveLabel(app, info, res)
        val launcher = ComponentMapper.findLauncherActivity(info)
        val abi = runCatching {
            ApplicationInfo::class.java.getField("primaryCpuAbi").get(app) as? String
        }.getOrNull()
        val compileSdk = app.compileSdkVersion.takeIf { it > 0 }

        val basic = BasicInfo(
            appName = appName?.let { FieldValue.Available(it) }
                ?: FieldValue.Unavailable(FieldReasons.SYSTEM_NOT_PROVIDED),
            versionName = info.versionName?.let { FieldValue.Available(it) }
                ?: FieldValue.Unavailable(FieldReasons.SYSTEM_NOT_PROVIDED),
            versionCode = FieldValue.Available(ComponentMapper.longVersionCode(info)),
            minSdk = FieldValue.Available(app.minSdkVersion),
            targetSdk = FieldValue.Available(app.targetSdkVersion),
            uid = FieldValue.Unavailable(FieldReasons.ARCHIVE_NOT_APPLICABLE),
            isSystemApp = ComponentMapper.isSystem(app),
            // 安装包没有「已安装」的主入口，仍从 manifest 的 MAIN/LAUNCHER 解析；找不到为「无」
            mainActivity = FieldValue.Available(launcher ?: "无"),
            applicationClassName = app.className?.let { FieldValue.Available(it) }
                ?: FieldValue.Unavailable(FieldReasons.SYSTEM_NOT_PROVIDED),
            primaryAbi = abi?.let { FieldValue.Available(it) }
                ?: FieldValue.Unavailable(FieldReasons.ARCHIVE_NOT_APPLICABLE),
            installSource = FieldValue.Unavailable(FieldReasons.ARCHIVE_NOT_APPLICABLE),
            compileSdk = compileSdk?.let { FieldValue.Available(it) }
                ?: FieldValue.Unavailable(FieldReasons.ARCHIVE_NOT_APPLICABLE),
        )
        val data = DataInfo(
            sourceDir = FieldValue.Available(apkFile.absolutePath),
            apkSize = FieldValue.Available(apkFile.length()),
            nativeLibraryDir = FieldValue.Unavailable(FieldReasons.ARCHIVE_NOT_APPLICABLE),
            dataDir = FieldValue.Unavailable(FieldReasons.ARCHIVE_NOT_APPLICABLE),
            splits = emptyList(),
            apkSha256 = sha256Of(apkFile)?.let { FieldValue.Available(it) }
                ?: FieldValue.Unavailable(FieldReasons.READ_FAILED),
        )
        val install = InstallInfo(
            firstInstallTime = FieldValue.Unavailable(FieldReasons.ARCHIVE_NOT_APPLICABLE),
            lastUpdateTime = FieldValue.Unavailable(FieldReasons.ARCHIVE_NOT_APPLICABLE),
        )
        val signatures = readArchiveSignatures(info)
        val signers = SignatureDataSource.toSignerCertificates(signatures)
        val scheme = FieldValue.Available(ApkSigningBlockParser.detect(apkFile))
        val signature = SignatureInfo(
            signers = signers,
            scheme = scheme,
            signingInfoApi = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                "GET_SIGNING_CERTIFICATES (APK)"
            } else {
                "GET_SIGNATURES (APK)"
            },
        )
        val permissions = (info.requestedPermissions ?: emptyArray()).map { name ->
            PermissionEntry(
                name = name,
                protectionLevel = ComponentMapper.permissionLevel(pm, name),
                granted = FieldValue.Unavailable(FieldReasons.ARCHIVE_NOT_APPLICABLE),
            )
        }
        val components = ComponentMapper.toBundle(info)
        val drawable = IconRendering.loadArchiveDrawable(pm, app)
        val iconMeta = drawable?.let { FieldValue.Available(IconRendering.metaOf(it)) }
            ?: FieldValue.Unavailable(FieldReasons.ICON_EXTRACT_FAILED)

        FieldValue.Available(
            AppInfo(
                packageName = info.packageName,
                basic = FieldValue.Available(basic),
                data = FieldValue.Available(data),
                install = FieldValue.Available(install),
                signature = FieldValue.Available(signature),
                permissions = FieldValue.Available(permissions),
                components = FieldValue.Available(components),
                icon = iconMeta,
            )
        )
    }.getOrElse { FieldValue.Unavailable(FieldReasons.READ_FAILED) }

    /** 安装包图标（列表行与图标工作台共用）。 */
    fun extractIcon(apkPath: String): FieldValue<RgbaImage> = runCatching {
        val drawable = IconRendering.loadArchiveDrawable(pm, apkPath)
            ?: return FieldValue.Unavailable(FieldReasons.ICON_EXTRACT_FAILED)
        FieldValue.Available(BitmapBridge.toRgbaImage(IconRendering.render(drawable)))
    }.getOrElse { FieldValue.Unavailable(FieldReasons.ICON_EXTRACT_FAILED) }

    private fun archiveLabel(
        app: ApplicationInfo,
        info: PackageInfo,
        res: android.content.res.Resources?,
    ): String? {
        app.nonLocalizedLabel?.toString()?.takeIf { it.isNotBlank() }?.let { return it }
        if (res != null && app.labelRes != 0) {
            runCatching { res.getText(app.labelRes).toString() }.getOrNull()
                ?.takeIf { it.isNotBlank() }?.let { return it }
        }
        return info.packageName.takeIf { it.isNotBlank() }
    }

    @Suppress("DEPRECATION")
    private fun getArchivePackageInfo(apkFile: File): PackageInfo? {
        val signatureFlag = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            PackageManager.GET_SIGNING_CERTIFICATES
        } else {
            PackageManager.GET_SIGNATURES
        }
        val flags = PackageManager.GET_ACTIVITIES or
            PackageManager.GET_SERVICES or
            PackageManager.GET_RECEIVERS or
            PackageManager.GET_PROVIDERS or
            PackageManager.GET_PERMISSIONS or
            signatureFlag
        return pm.getPackageArchiveInfo(apkFile.absolutePath, flags)
    }

    @Suppress("DEPRECATION")
    private fun readArchiveSignatures(info: PackageInfo): Array<Signature> {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val modern: Array<Signature> = info.signingInfo?.apkContentsSigners ?: emptyArray()
            if (modern.isNotEmpty()) return modern
        }
        val legacy: Array<Signature> = info.signatures ?: emptyArray()
        return legacy
    }

    private fun queryDisplayName(uri: Uri): String? = runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (index >= 0) cursor.getString(index) else null
            } else {
                null
            }
        }
    }.getOrNull() ?: uri.lastPathSegment

    private fun sanitizeName(raw: String): String {
        val base = raw.substringAfterLast('/').substringAfterLast('\\').ifBlank { "archive.apk" }
        val cleaned = base.map { ch ->
            if (ch.isLetterOrDigit() || ch == '.' || ch == '_' || ch == '-') ch else '_'
        }.joinToString("")
        val stem = cleaned.removeSuffix(".apk").removeSuffix(".APK").ifBlank { "archive" }.take(48)
        return "$stem.apk"
    }

    private fun sha256Of(file: File): String? = runCatching {
        val digest = MessageDigest.getInstance("SHA-256")
        val buffer = ByteArray(64 * 1024)
        file.inputStream().use { input ->
            while (true) {
                val read = input.read(buffer)
                if (read <= 0) break
                digest.update(buffer, 0, read)
            }
        }
        digest.digest().joinToString("") { "%02x".format(it) }
    }.getOrNull()

    companion object {
        const val ARCHIVE_DIR = "selected_apks"
        const val ICON_CACHE_LIMIT = 64
    }
}
