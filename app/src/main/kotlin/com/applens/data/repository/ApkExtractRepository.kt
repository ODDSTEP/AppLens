package com.applens.data.repository

import android.Manifest
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.ContextCompat
import com.applens.util.AppLogger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

private const val TAG = "APK_EXTRACT"

/** 一次 APK 提取请求；[apkPath] 非空表示来自安装包详情页，直接复制该安装包而不查 PackageManager。 */
data class ApkExtractRequest(
    val packageName: String,
    val appName: String? = null,
    val versionName: String? = null,
    val apkPath: String? = null,
)

/** 提取结果（供详情页提示使用）。 */
data class ApkExtractResult(
    val displayName: String,
    val uri: String,
    val sizeBytes: Long,
    val entryCount: Int,
    val isZip: Boolean,
    /** 实际成功的写盘策略（日志与排查用）。 */
    val strategy: String = "",
    /** 面向用户的保存位置展示文案（由 [ApkExtractFiles.savedLocationFor] 计算）。 */
    val savedLocation: String = "",
) {
    /** 真实 Split 分包数：entryCount 含 base.apk，故需减 1。 */
    val splitCount: Int get() = (entryCount - 1).coerceAtLeast(0)
}

/** 写盘策略及按 API 级别的尝试顺序（纯 JVM，便于单元测试）。 */
enum class ApkWriteStrategy(val label: String) {
    MEDIASTORE("MediaStore Downloads"),
    PUBLIC_DOWNLOAD("公共 Download/AppLens 直写"),
    APP_EXTERNAL("应用外部 Download/AppLens 兜底"),
}

/** 纯 JVM 的文件名清理、源校验、策略排序、ZIP 条目命名与流式复制工具，便于单元测试。 */
object ApkExtractFiles {
    const val BUFFER_SIZE: Int = 64 * 1024
    /** 公共 Download 目录的面向用户展示路径。 */
    const val PUBLIC_DOWNLOAD_LOCATION: String = "Download/AppLens/"
    /** 应用专属目录兜底时的展示前缀。 */
    private const val APP_EXCLUSIVE_PREFIX: String = "应用专属目录 "
    private const val ANDROID_DATA_MARKER: String = "/Android/data/"
    private const val MAX_BASE_LENGTH: Int = 120
    private const val MEDIASTORE_API: Int = 29
    private val ILLEGAL_CHARS: Set<Char> = setOf('/', '\\', '?', '%', '*', ':', '|', '"', '<', '>')
    private val PRIVATE_PATH_PREFIXES: List<String> = listOf(
        "/data/data/", "/data/user/0/", "/data/user_de/0/",
    )

    /** API 29+ 先 MediaStore 再公共目录直写；API 26–28 先公共目录直写再应用外部目录。 */
    fun writeStrategyOrder(sdkInt: Int): List<ApkWriteStrategy> = if (sdkInt >= MEDIASTORE_API) {
        listOf(ApkWriteStrategy.MEDIASTORE, ApkWriteStrategy.PUBLIC_DOWNLOAD, ApkWriteStrategy.APP_EXTERNAL)
    } else {
        listOf(ApkWriteStrategy.PUBLIC_DOWNLOAD, ApkWriteStrategy.APP_EXTERNAL)
    }

    /**
     * 根据写盘策略与最终 uri 生成面向用户的保存位置展示文案。
     * MEDIASTORE / PUBLIC_DOWNLOAD 实际落在公共 `Download/AppLens/`；
     * APP_EXTERNAL 落在应用专属目录，按真实目录展示（`Android/data/...` 或 filesDir 兜底路径），不假称公共 Download。
     */
    fun savedLocationFor(strategyLabel: String, uri: String): String {
        val isPublic = strategyLabel == ApkWriteStrategy.MEDIASTORE.label ||
            strategyLabel == ApkWriteStrategy.PUBLIC_DOWNLOAD.label
        if (isPublic) return PUBLIC_DOWNLOAD_LOCATION
        val dir = filePathOf(uri).substringBeforeLast('/', missingDelimiterValue = "").trimEnd('/')
        if (dir.isEmpty()) return APP_EXCLUSIVE_PREFIX + PUBLIC_DOWNLOAD_LOCATION
        val markerIndex = dir.indexOf(ANDROID_DATA_MARKER)
        val display = if (markerIndex >= 0) dir.substring(markerIndex + 1) else dir
        return "$APP_EXCLUSIVE_PREFIX$display/"
    }

    /** 将 file:// uri 还原为本地路径（仅处理 [Uri.fromFile] 产出的简单转义）。 */
    private fun filePathOf(uri: String): String {
        val raw = if (uri.startsWith("file://")) uri.removePrefix("file://") else uri
        return raw.replace("%20", " ")
    }

    /** 是否位于禁止访问的应用私有数据目录（允许 `/data/app/.../base.apk` 与 `/system/app/...` 下的 APK）。 */
    fun isPrivateApkPath(path: String): Boolean {
        val lower = path.lowercase(Locale.ROOT)
        return PRIVATE_PATH_PREFIXES.any { lower.contains(it) }
    }

    /** 校验 APK 源文件并给出具体可读的失败原因；仅接受公开 APK 路径。 */
    fun validateSource(path: String?, isBase: Boolean, splitIndex: Int = 0): File {
        val label = if (isBase) "主 APK" else "第 $splitIndex 个分包 APK"
        if (path.isNullOrBlank()) {
            throw IllegalStateException("$label 路径为空：无法获取 APK 路径")
        }
        if (isPrivateApkPath(path)) {
            throw IllegalStateException("$label 位于应用私有目录，已拒绝访问：$path")
        }
        if (!path.lowercase(Locale.ROOT).endsWith(".apk")) {
            throw IllegalStateException("$label 不是 .apk 文件：$path")
        }
        val file = File(path)
        val exists = file.exists()
        val isFile = file.isFile
        val canRead = file.canRead()
        val length = if (exists) file.length() else -1L
        if (!isFile || !canRead || length <= 0L) {
            throw IllegalStateException(
                "$label 不可读：$path（exists=$exists, isFile=$isFile, canRead=$canRead, length=$length）",
            )
        }
        return file
    }

    /** 在已占用文件名集合中生成不冲突的展示名（同名追加 -1 / -2 ...）。 */
    fun uniqueDisplayName(existing: Set<String>, base: String, extension: String): String {
        val suffix = ".$extension"
        var candidate = "$base$suffix"
        var index = 1
        while (candidate in existing) {
            val tag = "-$index"
            candidate = base.take(MAX_BASE_LENGTH - tag.length) + tag + suffix
            index++
        }
        return candidate
    }

    /** 过滤非法路径字符与控制字符，收缩空白与下划线，限制长度。 */
    fun sanitizeSegment(raw: String?, maxLength: Int): String {
        if (raw.isNullOrBlank()) return ""
        val cleaned = buildString(raw.length) {
            for (ch in raw.trim()) {
                append(if (ch in ILLEGAL_CHARS || ch.isISOControl()) '_' else ch)
            }
        }
        val collapsed = cleaned.replace(Regex("_+"), "_")
        val trimmed = collapsed.trim { it == '_' || it == '.' || it.isWhitespace() }
        return trimmed.take(maxLength).trim { it == '_' || it == '.' || it.isWhitespace() }
    }

    /** 生成 `<应用名>-<包名>-<versionName>` 基础文件名（不含扩展名）。 */
    fun baseName(appName: String?, packageName: String?, versionName: String?): String {
        val parts = listOf(
            sanitizeSegment(appName, 40),
            sanitizeSegment(packageName, 96),
            sanitizeSegment(versionName, 24),
        ).filter { it.isNotEmpty() }
        val joined = parts.joinToString("-")
            .take(MAX_BASE_LENGTH)
            .trim { it == '_' || it == '.' || it.isWhitespace() || it == '-' }
        return joined.ifEmpty { "APK" }
    }

    /** Split APK 打包条目名：base.apk + split-1.apk / split-2.apk ...，保证唯一。 */
    fun splitEntryNames(count: Int): List<String> {
        require(count > 0) { "APK 条目数必须大于 0" }
        return buildList(count) {
            add("base.apk")
            for (index in 1 until count) add("split-$index.apk")
        }
    }

    /** 在目录内生成不冲突的目标文件（同名追加 -1 / -2 ...）。 */
    fun uniqueFile(dir: File, base: String, extension: String): File {
        val safeBase = base.take(MAX_BASE_LENGTH)
        val suffix = ".$extension"
        var candidate = File(dir, safeBase + suffix)
        var index = 1
        while (candidate.exists()) {
            val tag = "-$index"
            candidate = File(dir, safeBase.take(MAX_BASE_LENGTH - tag.length) + tag + suffix)
            index++
        }
        return candidate
    }

    /** 64KB 缓冲区流式复制，返回复制字节数；不将整个文件读入内存。 */
    fun copyStream(input: InputStream, output: OutputStream): Long {
        val buffer = ByteArray(BUFFER_SIZE)
        var total = 0L
        while (true) {
            val read = input.read(buffer)
            if (read < 0) break
            output.write(buffer, 0, read)
            total += read
        }
        return total
    }
}

/** 统计实际写入字节数的输出流包装。 */
private class CountingOutputStream(private val delegate: OutputStream) : OutputStream() {
    var bytesWritten: Long = 0L
        private set

    override fun write(b: Int) {
        delegate.write(b)
        bytesWritten++
    }

    override fun write(b: ByteArray, off: Int, len: Int) {
        delegate.write(b, off, len)
        bytesWritten += len
    }

    override fun flush() = delegate.flush()
    override fun close() = delegate.close()
}

private data class ApkSource(val file: File, val entryName: String)

/** 提取 APK 的 Android 实现：只读取 PackageManager 提供的公开 APK 路径，全程 IO 线程流式写入。 */
interface ApkExtractRepository {
    suspend fun extract(request: ApkExtractRequest): ApkExtractResult
}

class AndroidApkExtractRepository(private val context: Context) : ApkExtractRepository {

    private val pm: PackageManager = context.packageManager

    override suspend fun extract(request: ApkExtractRequest): ApkExtractResult =
        withContext(Dispatchers.IO) { extractBlocking(request) }

    private fun extractBlocking(request: ApkExtractRequest): ApkExtractResult {
        val archivePath = request.apkPath?.takeIf { it.isNotBlank() }
        AppLogger.i(
            TAG,
            "请求开始 packageName=${request.packageName} appName=${request.appName} " +
                "versionName=${request.versionName} apkPath=$archivePath sdk=${Build.VERSION.SDK_INT}",
        )
        try {
            // 1. 先校验全部源文件，全部通过后才创建目标文件，避免留下 0 字节或损坏文件。
            val sources: List<ApkSource>
            val baseName: String
            if (archivePath != null) {
                val file = ApkExtractFiles.validateSource(archivePath, isBase = true)
                AppLogger.i(TAG, "源校验通过（安装包）path=${file.absolutePath} size=${file.length()}")
                sources = listOf(ApkSource(file, "base.apk"))
                baseName = ApkExtractFiles.baseName(
                    appName = request.appName,
                    packageName = request.packageName.ifBlank { file.nameWithoutExtension },
                    versionName = request.versionName,
                )
            } else {
                val app = runCatching { pm.getApplicationInfo(request.packageName, 0) }.getOrNull()
                    ?: throw IllegalStateException("未找到应用 ${request.packageName}，或无法读取其 APK 路径")
                AppLogger.i(
                    TAG,
                    "PackageManager sourceDir=${app.sourceDir} splitSourceDirs=${app.splitSourceDirs?.size ?: 0}",
                )
                val base = ApkExtractFiles.validateSource(app.sourceDir, isBase = true)
                AppLogger.i(TAG, "主 APK 校验通过 path=${base.absolutePath} size=${base.length()}")
                val splitPaths = app.splitSourceDirs ?: emptyArray()
                val splits = splitPaths.mapIndexed { index, path ->
                    val splitIndex = index + 1
                    val file = ApkExtractFiles.validateSource(path, isBase = false, splitIndex = splitIndex)
                    AppLogger.i(TAG, "分包 $splitIndex 校验通过 path=${file.absolutePath} size=${file.length()}")
                    ApkSource(file, "split-$splitIndex.apk")
                }
                sources = listOf(ApkSource(base, "base.apk")) + splits
                val label = runCatching { app.loadLabel(pm).toString() }.getOrNull()
                baseName = ApkExtractFiles.baseName(
                    appName = request.appName?.takeIf { it.isNotBlank() } ?: label,
                    packageName = request.packageName,
                    versionName = request.versionName,
                )
            }
            val entryNames = ApkExtractFiles.splitEntryNames(sources.size)
            val namedSources = sources.mapIndexed { index, source -> source.copy(entryName = entryNames[index]) }
            val isZip = namedSources.size > 1
            val extension = if (isZip) "zip" else "apk"
            val mime = if (isZip) "application/zip" else "application/vnd.android.package-archive"
            val displayName = "$baseName.$extension"
            val strategies = ApkExtractFiles.writeStrategyOrder(Build.VERSION.SDK_INT)
            AppLogger.i(
                TAG,
                "准备写盘 displayName=$displayName isZip=$isZip entries=${entryNames.size} " +
                    "strategies=${strategies.joinToString(",") { it.label }}",
            )

            // 2. 多策略兜底流式写入公共 Download/AppLens/，异常时清理已创建目标。
            val (uri, sizeBytes, strategy) = writeToDownload(
                displayName = displayName,
                baseName = baseName,
                extension = extension,
                mime = mime,
                strategies = strategies,
            ) { output ->
                if (isZip) {
                    val zip = ZipOutputStream(output)
                    for (source in namedSources) {
                        zip.putNextEntry(ZipEntry(source.entryName))
                        FileInputStream(source.file).use { input ->
                            val written = ApkExtractFiles.copyStream(input, zip)
                            AppLogger.d(TAG, "ZIP 条目 ${source.entryName} 写入 $written 字节")
                        }
                        zip.closeEntry()
                    }
                    zip.finish()
                } else {
                    FileInputStream(namedSources.first().file).use { input ->
                        ApkExtractFiles.copyStream(input, output)
                    }
                }
            }
            val savedLocation = ApkExtractFiles.savedLocationFor(strategy, uri)
            val result = ApkExtractResult(
                displayName = displayName,
                uri = uri,
                sizeBytes = sizeBytes,
                entryCount = namedSources.size,
                isZip = isZip,
                strategy = strategy,
                savedLocation = savedLocation,
            )
            AppLogger.i(
                TAG,
                "提取成功 displayName=${result.displayName} uri=$uri bytes=$sizeBytes " +
                    "isZip=${result.isZip} strategy=$strategy savedLocation=$savedLocation entries=${result.entryCount}",
            )
            return result
        } catch (error: Throwable) {
            AppLogger.e(TAG, "提取失败 packageName=${request.packageName} reason=${error.message}", error)
            throw error
        }
    }

    /** 按策略顺序尝试写盘；每一步失败都记录堆栈并在策略间兜底。 */
    private fun writeToDownload(
        displayName: String,
        baseName: String,
        extension: String,
        mime: String,
        strategies: List<ApkWriteStrategy>,
        write: (OutputStream) -> Unit,
    ): Triple<String, Long, String> {
        var lastError: Throwable? = null
        for (strategy in strategies) {
            AppLogger.i(TAG, "尝试写盘策略=${strategy.label} 期望文件名=$displayName")
            try {
                val (uri, bytes) = when (strategy) {
                    ApkWriteStrategy.MEDIASTORE ->
                        writeViaMediaStore(baseName, extension, mime, write)
                    ApkWriteStrategy.PUBLIC_DOWNLOAD ->
                        writeViaPublicDir(baseName, extension, mime, write)
                    ApkWriteStrategy.APP_EXTERNAL ->
                        writeViaAppExternalDir(baseName, extension, mime, write)
                }
                if (bytes <= 0L) throw IllegalStateException("写入 0 字节，视为失败")
                return Triple(uri, bytes, strategy.label)
            } catch (error: Throwable) {
                lastError = error
                AppLogger.e(TAG, "写盘策略失败 strategy=${strategy.label} reason=${error.message}", error)
            }
        }
        throw IllegalStateException(
            "写入 Download/AppLens/ 失败（已尝试 ${strategies.joinToString(" → ") { it.label }}）：" +
                (lastError?.message ?: "未知错误"),
        )
    }

    @Suppress("DEPRECATION")
    private fun queryExistingMediaStoreNames(): Set<String> {
        val projection = arrayOf(MediaStore.MediaColumns.DISPLAY_NAME)
        val selection = "${MediaStore.MediaColumns.RELATIVE_PATH}=?"
        val args = arrayOf("${Environment.DIRECTORY_DOWNLOADS}/AppLens/")
        val cursor = runCatching {
            context.contentResolver.query(
                MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                projection,
                selection,
                args,
                null,
            )
        }.getOrNull() ?: return emptySet()
        return cursor.use {
            val column = it.getColumnIndex(MediaStore.MediaColumns.DISPLAY_NAME)
            if (column < 0) return@use emptySet()
            buildSet {
                while (it.moveToNext()) {
                    it.getString(column)?.let { name -> add(name) }
                }
            }
        }
    }

    private fun writeViaMediaStore(
        baseName: String,
        extension: String,
        mime: String,
        write: (OutputStream) -> Unit,
    ): Pair<String, Long> {
        val existing = queryExistingMediaStoreNames()
        val fileName = ApkExtractFiles.uniqueDisplayName(existing, baseName, extension)
        val relativePath = "${Environment.DIRECTORY_DOWNLOADS}/AppLens/"
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
            put(MediaStore.MediaColumns.MIME_TYPE, mime)
            put(MediaStore.MediaColumns.RELATIVE_PATH, relativePath)
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }
        val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
            ?: throw IllegalStateException("MediaStore 无法创建 Download/AppLens/$fileName 条目")
        AppLogger.i(TAG, "MediaStore 已创建 pending 条目 uri=$uri displayName=$fileName")
        var completed = false
        try {
            // 不带 "w"：部分国产 ROM 对 openOutputStream(uri, "w") 兼容性差
            val stream = context.contentResolver.openOutputStream(uri)
                ?: throw IllegalStateException("MediaStore 无法打开输出流 uri=$uri")
            val counting = CountingOutputStream(stream)
            counting.use { write(it) }
            AppLogger.i(TAG, "MediaStore 写入完成 uri=$uri bytes=${counting.bytesWritten}")
            values.clear()
            values.put(MediaStore.MediaColumns.IS_PENDING, 0)
            val updated = context.contentResolver.update(uri, values, null, null)
            if (updated <= 0) throw IllegalStateException("MediaStore 更新 IS_PENDING=0 未生效（updated=$updated），改用直写兜底 uri=$uri")
            completed = true
            return uri.toString() to counting.bytesWritten
        } finally {
            if (!completed) {
                val deleted = runCatching { context.contentResolver.delete(uri, null, null) }.getOrDefault(false)
                AppLogger.w(TAG, "MediaStore 清理 pending 条目 uri=$uri deleted=$deleted")
            }
        }
    }

    /** API 29+ 在具备 MANAGE_EXTERNAL_STORAGE 或写权限时直写公共 Download/AppLens/。 */
    @Suppress("DEPRECATION")
    private fun hasPublicDownloadWriteAccess(): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            return Environment.isExternalStorageManager()
        }
        return ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_EXTERNAL_STORAGE) ==
            PackageManager.PERMISSION_GRANTED
    }

    @Suppress("DEPRECATION")
    private fun publicDownloadDir(): File =
        File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "AppLens")

    @Suppress("DEPRECATION")
    private fun appExternalDownloadDir(): File =
        context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
            ?.let { File(it, "AppLens") }
            ?: File(context.filesDir, "Download/AppLens")

    private fun writeViaPublicDir(
        baseName: String,
        extension: String,
        mime: String,
        write: (OutputStream) -> Unit,
    ): Pair<String, Long> {
        if (!hasPublicDownloadWriteAccess()) {
            throw IllegalStateException("未获得公共 Download 目录写权限（isExternalStorageManager=false）")
        }
        return writeToDirectory(
            dir = publicDownloadDir(),
            baseName = baseName,
            extension = extension,
            mime = mime,
            label = ApkWriteStrategy.PUBLIC_DOWNLOAD.label,
            write = write,
        )
    }

    private fun writeViaAppExternalDir(
        baseName: String,
        extension: String,
        mime: String,
        write: (OutputStream) -> Unit,
    ): Pair<String, Long> = writeToDirectory(
        dir = appExternalDownloadDir(),
        baseName = baseName,
        extension = extension,
        mime = mime,
        label = ApkWriteStrategy.APP_EXTERNAL.label,
        write = write,
    )

    private fun writeToDirectory(
        dir: File,
        baseName: String,
        extension: String,
        mime: String,
        label: String,
        write: (OutputStream) -> Unit,
    ): Pair<String, Long> {
        if (!dir.exists() && !dir.mkdirs()) {
            throw IllegalStateException("无法创建目录 ${dir.absolutePath}")
        }
        val file = ApkExtractFiles.uniqueFile(dir, baseName, extension)
        AppLogger.i(TAG, "$label 目标路径=${file.absolutePath}")
        var completed = false
        try {
            val counting = CountingOutputStream(FileOutputStream(file))
            counting.use { write(it) }
            AppLogger.i(TAG, "$label 写入完成 path=${file.absolutePath} bytes=${counting.bytesWritten}")
            MediaScannerConnection.scanFile(context, arrayOf(file.absolutePath), arrayOf(mime), null)
            completed = true
            return Uri.fromFile(file).toString() to counting.bytesWritten
        } finally {
            if (!completed) {
                val deleted = !file.exists() || file.delete()
                AppLogger.w(TAG, "$label 清理半成品 path=${file.absolutePath} deleted=$deleted")
            }
        }
    }
}
