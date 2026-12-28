package com.applens.data.repository

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import androidx.documentfile.provider.DocumentFile
import com.applens.core.error.AppError
import com.applens.core.model.ExportRequest
import com.applens.core.model.ExportResult
import com.applens.core.model.ExportTarget
import com.applens.core.model.OutputFormat
import com.applens.util.AppLogger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

interface ExportRepository {
    suspend fun save(request: ExportRequest): ExportResult
    suspend fun share(request: ExportRequest): Result<Unit>
    suspend fun exportInfoText(fileName: String, content: String, mime: String): ExportResult
    fun setSafTreeUri(uri: Uri?)
}

/** MediaStore（API 29+）/ 公共目录 + MediaScanner（26–28）/ SAF / FileProvider 分享。 */
class AndroidExportRepository(private val context: Context) : ExportRepository {

    private var safTreeUri: Uri? = null

    override fun setSafTreeUri(uri: Uri?) {
        safTreeUri = uri
    }

    override suspend fun save(request: ExportRequest): ExportResult = withContext(Dispatchers.IO) {
        AppLogger.i("EXPORT", "保存请求 fileName=${request.fileName} target=${request.target} format=${request.format} bytes=${request.bytes.size}")
        runCatching {
            when (request.target) {
                ExportTarget.SAF -> saveToSaf(request)
                ExportTarget.GALLERY, ExportTarget.DOWNLOADS -> saveToPublic(request)
                ExportTarget.SHARE -> writeToCache(request)
            }
        }.onSuccess { AppLogger.i("EXPORT", "保存成功 fileName=${it.displayName} uri=${it.uri} bytes=${it.byteCount}") }
            .onFailure { AppLogger.e("EXPORT", "保存失败 fileName=${request.fileName}", it) }
            .getOrThrow()
    }

    override suspend fun share(request: ExportRequest): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val cached = writeToCache(request)
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                File(cached.uri.removePrefix("file://")),
            )
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = request.format.mime
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, request.fileName)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(Intent.createChooser(intent, request.fileName).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }.fold(
            onSuccess = { Result.success(Unit) },
            onFailure = { Result.failure(AppError.ExportDenied(it.message ?: "分享失败")) },
        )
    }

    override suspend fun exportInfoText(fileName: String, content: String, mime: String): ExportResult =
        withContext(Dispatchers.IO) {
            val bytes = content.toByteArray(Charsets.UTF_8)
            val request = ExportRequest(fileName, OutputFormat.TXT, bytes, ExportTarget.DOWNLOADS)
            AppLogger.i("EXPORT", "导出文本 fileName=$fileName mime=$mime bytes=${bytes.size}")
            saveToPublic(request, mime)
        }

    private fun saveToPublic(request: ExportRequest, mimeOverride: String? = null): ExportResult {
        val mime = mimeOverride ?: request.format.mime
        val strategy = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) "MediaStore" else "应用外部目录"
        AppLogger.d("EXPORT", "公共目录策略=$strategy sdk=${Build.VERSION.SDK_INT} mime=$mime")
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            saveViaMediaStore(request, mime)
        } else {
            saveViaAppExternalDir(request, mime)
        }
    }

    private fun saveViaMediaStore(request: ExportRequest, mime: String): ExportResult {
        val isImage = request.target == ExportTarget.GALLERY
        val collection = if (isImage) {
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        } else {
            MediaStore.Downloads.EXTERNAL_CONTENT_URI
        }
        val relativePath = if (isImage) {
            "${Environment.DIRECTORY_PICTURES}/AppLens/"
        } else {
            "${Environment.DIRECTORY_DOWNLOADS}/AppLens/"
        }
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, request.fileName)
            put(MediaStore.MediaColumns.MIME_TYPE, mime)
            put(MediaStore.MediaColumns.RELATIVE_PATH, relativePath)
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }
        val uri = runCatching { context.contentResolver.insert(collection, values) }.getOrNull()
            ?: throw AppError.ExportDenied()
        runCatching {
            context.contentResolver.openOutputStream(uri)?.use { it.write(request.bytes) }
                ?: throw AppError.ExportDenied()
            values.clear()
            values.put(MediaStore.MediaColumns.IS_PENDING, 0)
            context.contentResolver.update(uri, values, null, null)
        }.getOrElse { throw AppError.ExportDenied(it.message ?: "导出失败") }
        return ExportResult(request.fileName, uri.toString(), request.bytes.size.toLong(), request.format)
    }

    /** API 26–28：写入免权限的应用外部公共目录并触发媒体扫描。 */
    private fun saveViaAppExternalDir(request: ExportRequest, mime: String): ExportResult {
        val dirName = if (request.target == ExportTarget.GALLERY) {
            Environment.DIRECTORY_PICTURES
        } else {
            Environment.DIRECTORY_DOWNLOADS
        }
        val dir = File(context.getExternalFilesDir(dirName) ?: context.filesDir, "AppLens")
        if (!dir.exists() && !dir.mkdirs()) throw AppError.ExportDenied()
        val file = File(dir, request.fileName)
        runCatching { file.writeBytes(request.bytes) }.getOrElse { throw AppError.ExportDenied(it.message ?: "导出失败") }
        MediaScannerConnection.scanFile(context, arrayOf(file.absolutePath), arrayOf(mime), null)
        return ExportResult(request.fileName, file.toUri().toString(), request.bytes.size.toLong(), request.format)
    }

    private fun saveToSaf(request: ExportRequest): ExportResult {
        val tree = safTreeUri ?: throw AppError.ExportDenied("未选择保存目录")
        val root = DocumentFile.fromTreeUri(context, tree) ?: throw AppError.ExportDenied()
        val doc = root.createFile(request.format.mime, request.fileName) ?: throw AppError.ExportDenied()
        runCatching {
            context.contentResolver.openOutputStream(doc.uri)?.use { it.write(request.bytes) }
                ?: throw AppError.ExportDenied()
        }.getOrElse { throw AppError.ExportDenied(it.message ?: "导出失败") }
        return ExportResult(request.fileName, doc.uri.toString(), request.bytes.size.toLong(), request.format)
    }

    private fun writeToCache(request: ExportRequest): ExportResult {
        val dir = File(context.cacheDir, "exports")
        if (!dir.exists() && !dir.mkdirs()) throw AppError.ExportDenied()
        val file = File(dir, request.fileName)
        runCatching { file.writeBytes(request.bytes) }.getOrElse { throw AppError.ExportDenied(it.message ?: "导出失败") }
        return ExportResult(request.fileName, file.toUri().toString(), request.bytes.size.toLong(), request.format)
    }
}
