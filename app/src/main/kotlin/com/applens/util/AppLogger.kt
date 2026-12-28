package com.applens.util

import android.content.Context
import android.os.Build
import com.applens.BuildConfig
import com.applens.data.repository.ExportRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 实时详细运行日志：仅写应用私有 `filesDir/logs/applens-runtime.log`，永不自动上传。
 *
 * 每行格式：`yyyy-MM-dd HH:mm:ss.SSS | LEVEL | [thread] | tag | message`，
 * 异常追加完整 `stackTraceToString()`。所有写入同步执行并立即 flush；
 * 单文件达到 2MB 滚动为 `.1.log`（主文件 + 1 个滚动文件，共最多 2 个文件）。
 */
object AppLogger {

    const val LOG_DIR: String = "logs"
    const val LOG_FILE_NAME: String = "applens-runtime.log"
    const val MAX_FILE_BYTES: Long = 2L * 1024L * 1024L
    const val MAX_FILES: Int = 2
    const val DEFAULT_TAIL_BYTES: Int = 8000
    const val TAG_CRASH: String = "CRASH"

    enum class Level { D, I, W, E }

    private val initializationLock = Any()
    private var store: AppLogStore? = null

    /** 在 Application.onCreate 调用一次：初始化落盘目录、持久化开关状态并写启动分隔行。 */
    fun initialize(context: Context, enabled: Boolean) {
        synchronized(initializationLock) {
            val dir = File(context.filesDir, LOG_DIR)
            val firstStart = store == null
            val active = store ?: AppLogStore(dir).also { store = it }
            active.setEnabled(enabled)
            if (firstStart) {
                val info = buildString {
                    append("AppLens ").append(BuildConfig.VERSION_NAME)
                    append(" (build ").append(BuildConfig.VERSION_CODE).append(')')
                    append(" | SDK ").append(Build.VERSION.SDK_INT)
                    append(" | Android ").append(Build.VERSION.RELEASE)
                    append(" | device ").append(Build.MANUFACTURER).append(' ').append(Build.MODEL)
                    append(" | logEnabled=").append(enabled)
                }
                active.writeStartupHeader(info)
            }
        }
    }

    /** 与 SettingsRepository.logEnabled 保持同步；关闭后不再写新日志。 */
    fun setEnabled(enabled: Boolean) {
        store?.setEnabled(enabled)
    }

    fun isEnabled(): Boolean = store?.isEnabled() ?: true

    fun d(tag: String, message: String) = write(Level.D, tag, message, null)
    fun i(tag: String, message: String) = write(Level.I, tag, message, null)
    fun w(tag: String, message: String, throwable: Throwable? = null) =
        write(Level.W, tag, message, throwable)
    fun e(tag: String, message: String, throwable: Throwable? = null) =
        write(Level.E, tag, message, throwable)

    fun write(level: Level, tag: String, message: String, throwable: Throwable? = null) {
        store?.append(
            level = level,
            tag = tag,
            message = message,
            throwable = throwable,
            thread = Thread.currentThread().name,
            timeMillis = System.currentTimeMillis(),
        )
    }

    /** 读取日志尾部（最多 [maxBytes] 字节，自动按 UTF-8 边界修整）。 */
    fun readTail(maxBytes: Int = DEFAULT_TAIL_BYTES): String = store?.readTail(maxBytes).orEmpty()

    /** 读取完整日志（按时间顺序：滚动文件 → 主文件）。 */
    fun readAll(): String = store?.readAll().orEmpty()

    /** 当前日志条数（只统计规范格式行，不含启动分隔行与异常堆栈续行）。 */
    fun entryCount(): Int = store?.entryCount() ?: 0

    /** 当前日志文件总字节数（含滚动文件）。 */
    fun sizeBytes(): Long = store?.sizeBytes() ?: 0L

    /** 最近一次写入时间（毫秒）；未初始化时返回 0。 */
    fun lastWriteTimeMillis(): Long = store?.lastWriteTimeMillis() ?: 0L

    /** 清空全部日志（含滚动文件）。 */
    fun clear() {
        store?.clear()
    }

    /** 导出完整运行日志到公共 `Download/AppLens/AppLens-log-<时间戳>.log`，返回展示文件名。 */
    suspend fun exportToDownload(
        context: Context,
        exportRepository: ExportRepository,
        prefix: String = "AppLens-log",
    ): String? {
        val text = readAll()
        if (text.isBlank()) return null
        val fileName = "$prefix-${timestampSuffix()}.log"
        val result = withContext(Dispatchers.IO) {
            exportRepository.exportInfoText(fileName, text, "text/plain")
        }
        i("LOG", "导出运行日志：$fileName，bytes=${text.toByteArray(Charsets.UTF_8).size}")
        return result.displayName
    }

    private fun timestampSuffix(): String =
        SimpleDateFormat("yyyyMMdd-HHmmss", Locale.CHINA).format(Date())
}

/**
 * 纯 JVM 日志存储核心：格式化、滚动、开关、统计与读取，便于单元测试直接验证。
 * 全部方法 synchronized，保证多线程并发写行的完整性。
 */
class AppLogStore(
    private val dir: File,
    private val maxFileBytes: Long = AppLogger.MAX_FILE_BYTES,
    private val maxFiles: Int = AppLogger.MAX_FILES,
) {
    @Volatile
    private var enabled: Boolean = true

    @Volatile
    private var lastWriteMs: Long = 0L

    private val timestampFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.US)

    init {
        lastWriteMs = mainFile().lastModified()
    }

    fun setEnabled(value: Boolean) {
        enabled = value
    }

    fun isEnabled(): Boolean = enabled

    fun mainFile(): File = File(dir, AppLogger.LOG_FILE_NAME)

    fun rotatedFile(index: Int): File = File(dir, "applens-runtime.$index.log")

    /** 格式化单行日志；异常完整堆栈附在行后，消息内换行归一为空格以保持一行一条。 */
    fun formatEntry(
        timeMillis: Long,
        level: AppLogger.Level,
        thread: String,
        tag: String,
        message: String,
        throwable: Throwable? = null,
    ): String {
        val timestamp = synchronized(timestampFormat) { timestampFormat.format(Date(timeMillis)) }
        return buildString {
            append(timestamp)
            append(" | ").append(level.name)
            append(" | [").append(thread).append(']')
            append(" | ").append(tag)
            append(" | ").append(message.replace('\r', ' ').replace('\n', ' '))
            if (throwable != null) {
                append('\n').append(throwable.stackTraceToString())
            }
            append('\n')
        }
    }

    /** 启动分隔行 + 版本/SDK/机型信息（不受 enabled 影响前也受开关约束，避免关闭后写盘）。 */
    @Synchronized
    fun writeStartupHeader(info: String) {
        if (!enabled) return
        val separator = "---------- $info ----------\n"
        val line = formatEntry(
            timeMillis = System.currentTimeMillis(),
            level = AppLogger.Level.I,
            thread = Thread.currentThread().name,
            tag = "STARTUP",
            message = info,
        )
        appendRaw(separator + line)
    }

    /** 同步追加一条日志并立即 flush；返回是否实际写入。 */
    @Synchronized
    fun append(
        level: AppLogger.Level,
        tag: String,
        message: String,
        throwable: Throwable?,
        thread: String,
        timeMillis: Long,
    ): Boolean {
        if (!enabled) return false
        val entry = formatEntry(timeMillis, level, thread, tag, message, throwable)
        return appendRaw(entry)
    }

    @Synchronized
    private fun appendRaw(text: String): Boolean {
        val bytes = text.toByteArray(Charsets.UTF_8)
        if (bytes.isEmpty()) return false
        if (!dir.exists() && !dir.mkdirs()) return false
        val main = mainFile()
        rotateIfNeeded(main, bytes.size)
        return runCatching {
            FileOutputStream(main, true).use { out ->
                out.write(bytes)
                out.flush()
            }
            lastWriteMs = System.currentTimeMillis()
            true
        }.getOrDefault(false)
    }

    /** 主文件写入前超过阈值时滚动：删除最旧滚动文件，主文件改名为 `.1.log`。 */
    private fun rotateIfNeeded(main: File, incomingBytes: Int) {
        if (main.length() + incomingBytes <= maxFileBytes) return
        val rotatedCount = (maxFiles - 1).coerceAtLeast(0)
        for (index in rotatedCount downTo 1) {
            runCatching { rotatedFile(index).delete() }
        }
        if (rotatedCount < 1 || !main.exists() || main.length() <= 0L) return
        val target = rotatedFile(1)
        if (!main.renameTo(target)) {
            runCatching {
                target.writeBytes(main.readBytes())
                main.delete()
            }
        }
    }

    /** 按时间顺序返回全部日志文本（最旧滚动文件在前，主文件在后）。 */
    @Synchronized
    fun readAll(): String = buildString {
        val rotatedCount = (maxFiles - 1).coerceAtLeast(0)
        for (index in rotatedCount downTo 1) {
            val file = rotatedFile(index)
            if (file.isFile) append(file.readText(Charsets.UTF_8))
        }
        val main = mainFile()
        if (main.isFile) append(main.readText(Charsets.UTF_8))
    }

    /** 读取末尾 [maxBytes] 字节，跨文件边界拼接并按 UTF-8 字符边界修整。 */
    @Synchronized
    fun readTail(maxBytes: Int): String {
        if (maxBytes <= 0) return ""
        val files = buildList {
            val rotatedCount = (maxFiles - 1).coerceAtLeast(0)
            for (index in rotatedCount downTo 1) add(rotatedFile(index))
            add(mainFile())
        }.filter { it.isFile && it.length() > 0L }
        var remaining = maxBytes
        val tail = ByteArrayOutputStreamCompat()
        for (file in files.asReversed()) {
            val length = file.length().toInt().coerceAtMost(remaining)
            val bytes = RandomAccessRead(file, length)
            tail.write(bytes)
            remaining -= bytes.size
            if (remaining <= 0) break
        }
        val raw = tail.toByteArrayWithReversedChunks()
        return String(raw, Charsets.UTF_8).trimStart('\uFFFD')
    }

    @Synchronized
    fun entryCount(): Int {
        var count = 0
        val files = buildList {
            val rotatedCount = (maxFiles - 1).coerceAtLeast(0)
            for (index in rotatedCount downTo 1) add(rotatedFile(index))
            add(mainFile())
        }
        for (file in files) {
            if (!file.isFile) continue
            runCatching {
                file.forEachLine(Charsets.UTF_8) { line ->
                    if (ENTRY_PATTERN.matcher(line).find()) count++
                }
            }
        }
        return count
    }

    @Synchronized
    fun sizeBytes(): Long {
        var total = 0L
        val files = buildList {
            val rotatedCount = (maxFiles - 1).coerceAtLeast(0)
            for (index in rotatedCount downTo 1) add(rotatedFile(index))
            add(mainFile())
        }
        for (file in files) {
            if (file.isFile) total += file.length()
        }
        return total
    }

    @Synchronized
    fun lastWriteTimeMillis(): Long = lastWriteMs

    /** 清空主文件与滚动文件，保留空的主文件。 */
    @Synchronized
    fun clear() {
        val rotatedCount = (maxFiles - 1).coerceAtLeast(0)
        for (index in 1..rotatedCount) {
            runCatching { rotatedFile(index).delete() }
        }
        runCatching {
            FileOutputStream(mainFile(), false).use { it.flush() }
        }
        lastWriteMs = 0L
    }

    private companion object {
        val ENTRY_PATTERN = java.util.regex.Pattern.compile(
            "^\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}:\\d{2}\\.\\d{3} \\| [DIWE] \\|",
        )
    }
}

/** 读取文件末尾 [count] 字节，避免将整个 2MB 文件读入内存。 */
private fun RandomAccessRead(file: File, count: Int): ByteArray {
    val result = ByteArray(count)
    java.io.RandomAccessFile(file, "r").use { raf ->
        val start = (raf.length() - count).coerceAtLeast(0L)
        raf.seek(start)
        var offset = 0
        while (offset < count) {
            val read = raf.read(result, offset, count - offset)
            if (read < 0) break
            offset += read
        }
        return if (offset == count) result else result.copyOf(offset)
    }
}

/** 轻量字节累加器（反向片段拼接用）。 */
private class ByteArrayOutputStreamCompat {
    private val chunks = mutableListOf<ByteArray>()
    var size: Int = 0
        private set

    fun write(bytes: ByteArray) {
        if (bytes.isEmpty()) return
        chunks.add(bytes)
        size += bytes.size
    }

    /** 按块收集顺序的逆序拼接（每块内部字节顺序不变，用于从尾到头读取后还原时间顺序）。 */
    fun toByteArrayWithReversedChunks(): ByteArray {
        val out = ByteArray(size)
        var offset = 0
        for (chunk in chunks.asReversed()) {
            System.arraycopy(chunk, 0, out, offset, chunk.size)
            offset += chunk.size
        }
        return out
    }
}
