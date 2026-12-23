package com.applens.data.source

import android.content.Context
import android.content.pm.PackageManager
import com.applens.core.crypto.ApkSigningBlockParser
import com.applens.core.model.DataInfo
import com.applens.core.model.FieldReasons
import com.applens.core.model.FieldValue
import com.applens.core.model.SignatureSchemeResult
import com.applens.core.model.SplitApkInfo
import java.io.File
import java.io.FileInputStream
import java.security.MessageDigest

/** APK / split APK 大小、SHA-256 与签名方案精确检测。 */
class ApkFileDataSource(private val context: Context) {

    private val pm: PackageManager = context.packageManager

    fun analyze(packageName: String): ApkAnalysis = runCatching {
        val app = pm.getApplicationInfo(packageName, 0)
        val primary = app.sourceDir?.let { File(it) }
        val primarySize = primary?.takeIf { it.isFile }?.length()
        val primaryHash = primary?.let { sha256(it) }
        val splits = (app.splitSourceDirs ?: emptyArray()).map { path ->
            val file = File(path)
            SplitApkInfo(
                path = path,
                size = if (file.isFile) FieldValue.Available(file.length()) else FieldValue.Unavailable(FieldReasons.READ_FAILED),
                sha256 = if (file.isFile) sha256(file) else FieldValue.Unavailable(FieldReasons.READ_FAILED),
            )
        }
        val scheme = primary?.takeIf { it.isFile }?.let { ApkSigningBlockParser.detect(it) }
            ?: SignatureSchemeResult(emptySet(), emptyMap(), FieldValue.Unavailable(FieldReasons.APK_UNREADABLE))

        val data = DataInfo(
            sourceDir = app.sourceDir?.let { FieldValue.Available(it) }
                ?: FieldValue.Unavailable(FieldReasons.SYSTEM_NOT_PROVIDED),
            apkSize = primarySize?.let { FieldValue.Available(it) }
                ?: FieldValue.Unavailable(FieldReasons.READ_FAILED),
            nativeLibraryDir = app.nativeLibraryDir?.let { FieldValue.Available(it) }
                ?: FieldValue.Unavailable(FieldReasons.SYSTEM_NOT_PROVIDED),
            dataDir = app.dataDir?.let { FieldValue.Available(it) }
                ?: FieldValue.Unavailable(FieldReasons.SYSTEM_NOT_PROVIDED),
            splits = splits,
            apkSha256 = primaryHash ?: FieldValue.Unavailable(FieldReasons.READ_FAILED),
        )
        ApkAnalysis(FieldValue.Available(data), FieldValue.Available(scheme))
    }.getOrDefault(
        ApkAnalysis(
            FieldValue.Unavailable(FieldReasons.READ_FAILED),
            FieldValue.Unavailable(FieldReasons.APK_UNREADABLE),
        )
    )

    fun sha256(file: File): FieldValue<String> = runCatching {
        val digest = MessageDigest.getInstance("SHA-256")
        val buffer = ByteArray(64 * 1024)
        FileInputStream(file).use { input ->
            while (true) {
                val read = input.read(buffer)
                if (read <= 0) break
                digest.update(buffer, 0, read)
            }
        }
        FieldValue.Available(digest.digest().joinToString("") { "%02x".format(it) })
    }.getOrDefault(FieldValue.Unavailable(FieldReasons.READ_FAILED))
}

data class ApkAnalysis(
    val data: FieldValue<DataInfo>,
    val scheme: FieldValue<SignatureSchemeResult>,
)
