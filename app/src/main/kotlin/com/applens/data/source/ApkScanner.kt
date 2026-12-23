package com.applens.data.source

import android.content.Context
import android.os.Environment
import java.io.File
import java.util.Locale

/** 扫描到的 APK 文件（仅路径/大小/修改时间，不解码图标）。 */
data class ScannedApk(val path: String, val sizeBytes: Long, val modifiedAt: Long)

data class ApkScanOutcome(val apks: List<ScannedApk>, val truncated: Boolean)

/**
 * 遍历外部存储查找所有 `.apk`（R3 自动扫描）：
 * - 跳过隐藏目录/文件（`.` 开头）、符号链接（`Files.isSymbolicLink`）；
 * - 跳过常见媒体目录（不区分大小写）：DCIM / Pictures / Movies / Music / Recordings / Podcasts /
 *   Ringtones / Alarms / Notifications / Sounds / Audiobooks，避免照片等占满条目配额；
 *   保留 Download / Documents / tencent / Android 下非 data/obb/media 的部分；
 * - 跳过 `Android/data`、`Android/obb`、`Android/media`；
 * - 深度 ≤ [MAX_DEPTH]、遍历条目数 ≤ [MAX_FILES]、总耗时 ≤ [MAX_DURATION_MS]，任一超限标记 truncated；
 * - 单目录 SecurityException / IO 异常继续扫描其余目录；
 * - 仅收大小 > 0 的 `.apk`（忽略大小写），canonicalPath 只计算一次并用于去重，按修改时间倒序。
 * 调用方需在 Dispatchers.IO 执行。
 */
class ApkScanner(private val context: Context) {

    fun defaultRoots(includeExternal: Boolean): List<File> {
        val roots = mutableListOf<File>()
        if (includeExternal) {
            runCatching { Environment.getExternalStorageDirectory() }.getOrNull()?.let { roots.add(it) }
        }
        // 手动导入的兜底缓存目录始终纳入扫描（应用私有，无需存储权限）
        roots.add(File(context.filesDir, ArchiveApkDataSource.ARCHIVE_DIR))
        return roots
    }

    fun scan(roots: List<File>): ApkScanOutcome {
        val seenPaths = LinkedHashMap<String, ScannedApk>()
        val visitedDirs = HashSet<String>()
        val queue = ArrayDeque<Pair<File, Int>>()
        for (root in roots) {
            if (!root.exists()) continue
            val canonical = runCatching { root.canonicalPath }.getOrNull() ?: continue
            if (visitedDirs.add(canonical)) queue.add(root to 0)
        }

        var visitedEntries = 0
        var truncated = false
        val deadlineNanos = System.nanoTime() + MAX_DURATION_MS * 1_000_000L
        while (queue.isNotEmpty()) {
            if (System.nanoTime() > deadlineNanos) {
                truncated = true
                break
            }
            val (dir, depth) = queue.removeFirst()
            if (depth > MAX_DEPTH) {
                truncated = true
                continue
            }
            val children = runCatching { dir.listFiles() }.getOrNull() ?: continue
            for (child in children) {
                if (visitedEntries >= MAX_FILES) {
                    truncated = true
                    break
                }
                val name = child.name
                if (name.startsWith(".")) continue
                visitedEntries++
                val symlink = runCatching { java.nio.file.Files.isSymbolicLink(child.toPath()) }.getOrDefault(false)
                if (symlink) continue
                if (child.isDirectory) {
                    if (isSkippedDir(child)) continue
                    val canonical = runCatching { child.canonicalPath }.getOrNull() ?: continue
                    if (!visitedDirs.add(canonical)) continue
                    if (depth < MAX_DEPTH) queue.add(child to depth + 1) else truncated = true
                } else if (child.isFile) {
                    if (!name.endsWith(".apk", ignoreCase = true)) continue
                    val size = runCatching { child.length() }.getOrDefault(0L)
                    if (size <= 0L) continue
                    // canonicalPath 每个候选 APK 只计算一次，同时作为去重键
                    val canonical = runCatching { child.canonicalPath }.getOrNull() ?: child.absolutePath
                    if (!seenPaths.containsKey(canonical)) {
                        seenPaths[canonical] = ScannedApk(canonical, size, child.lastModified())
                    }
                }
            }
            if (truncated && visitedEntries >= MAX_FILES) break
        }
        val sorted = seenPaths.values.sortedByDescending { it.modifiedAt }
        return ApkScanOutcome(sorted, truncated)
    }

    /** 仅扫描应用私有的手动导入目录（无存储权限时也可用）。 */
    fun scanSelectedOnly(): ApkScanOutcome = scan(
        roots = listOf(File(context.filesDir, ArchiveApkDataSource.ARCHIVE_DIR))
    )

    private fun isSkippedDir(dir: File): Boolean {
        val name = dir.name.lowercase(Locale.ROOT)
        if (name in SKIPPED_MEDIA_DIRS) return true
        val parentName = dir.parentFile?.name ?: return false
        if (!parentName.equals("Android", ignoreCase = true)) return false
        return name == "data" || name == "obb" || name == "media"
    }

    companion object {
        const val MAX_DEPTH = 10
        const val MAX_FILES = 20000
        const val MAX_DURATION_MS = 8000L

        /** 常见媒体目录（小写）：跳过以免照片/视频占满遍历配额。 */
        private val SKIPPED_MEDIA_DIRS = setOf(
            "dcim", "pictures", "movies", "music", "recordings", "podcasts",
            "ringtones", "alarms", "notifications", "sounds", "audiobooks",
        )
    }
}
