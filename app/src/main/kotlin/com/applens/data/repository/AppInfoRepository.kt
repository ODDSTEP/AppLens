package com.applens.data.repository

import android.net.Uri
import com.applens.core.model.AppInfo
import com.applens.core.model.FieldValue
import com.applens.core.model.SignatureInfo
import com.applens.core.image.RgbaImage
import com.applens.data.source.ApkFileDataSource
import com.applens.data.source.ArchiveApkDataSource
import com.applens.data.source.ArchiveImportResult
import com.applens.data.source.ArchiveScanResult
import com.applens.data.source.IconExtractor
import com.applens.data.source.PackageDataSource
import com.applens.data.source.SignatureDataSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext

interface AppInfoRepository {
    fun getInstalledApps(): Flow<List<AppInfo>>
    suspend fun getAppInfo(packageName: String): AppInfo

    /** 本地安装包（R3）：自动扫描摘要、图标懒加载、完整详情、SAF 导入兜底。 */
    suspend fun getArchiveInfo(apkPath: String): AppInfo
    suspend fun scanArchives(includeExternal: Boolean): ArchiveScanResult
    suspend fun loadArchiveIcon(apkPath: String): RgbaImage?
    /** 懒解析安装包主 ABI（`lib/<abi>/` 目录推断，优先 64 位）；无原生库返回 null。 */
    suspend fun loadArchiveAbi(apkPath: String): String?
    suspend fun importArchive(uri: Uri): ArchiveImportResult
}

/** 聚合数据源，输出统一 AppInfo（受限字段显式 Unavailable）。 */
class AndroidAppInfoRepository(
    private val packageDataSource: PackageDataSource,
    private val signatureDataSource: SignatureDataSource,
    private val apkFileDataSource: ApkFileDataSource,
    private val iconExtractor: IconExtractor,
    private val archiveDataSource: ArchiveApkDataSource,
) : AppInfoRepository {

    override fun getInstalledApps(): Flow<List<AppInfo>> = flow {
        emit(packageDataSource.queryInstalledApps())
    }.flowOn(Dispatchers.IO)

    override suspend fun getAppInfo(packageName: String): AppInfo = withContext(Dispatchers.IO) {
        val basic = packageDataSource.queryBasic(packageName)
        val dataPaths = packageDataSource.queryDataPaths(packageName)
        val install = packageDataSource.queryInstall(packageName)
        val (permissions, components) = packageDataSource.queryPermissionsAndComponents(packageName)
        val signatureRead = signatureDataSource.readSignatures(packageName)
        val apkAnalysis = apkFileDataSource.analyze(packageName)
        val iconMeta = iconExtractor.extractMeta(packageName)

        val data = when (dataPaths) {
            is FieldValue.Available -> {
                val paths = dataPaths.value
                when (apkAnalysis.data) {
                    is FieldValue.Available -> {
                        val analyzed = apkAnalysis.data.value
                        FieldValue.Available(
                            paths.copy(
                                apkSize = analyzed.apkSize,
                                apkSha256 = analyzed.apkSha256,
                                splits = paths.splits.mapIndexed { index, split ->
                                    analyzed.splits.getOrNull(index)?.let { split.copy(size = it.size, sha256 = it.sha256) }
                                        ?: split
                                },
                            )
                        )
                    }
                    is FieldValue.Unavailable -> dataPaths
                }
            }
            is FieldValue.Unavailable -> dataPaths
        }

        val signature = FieldValue.Available(
            SignatureInfo(
                signers = signatureRead.signers,
                scheme = apkAnalysis.scheme,
                signingInfoApi = signatureRead.api,
            )
        )

        AppInfo(
            packageName = packageName,
            basic = basic,
            data = data,
            install = install,
            signature = signature,
            permissions = permissions,
            components = components,
            icon = iconMeta,
        )
    }

    override suspend fun getArchiveInfo(apkPath: String): AppInfo = withContext(Dispatchers.IO) {
        when (val parsed = archiveDataSource.parse(java.io.File(apkPath))) {
            is FieldValue.Available -> parsed.value
            is FieldValue.Unavailable -> AppInfo(
                packageName = java.io.File(apkPath).nameWithoutExtension,
                basic = FieldValue.Unavailable(parsed.reason),
                data = FieldValue.Unavailable(parsed.reason),
                install = FieldValue.Unavailable(parsed.reason),
                signature = FieldValue.Unavailable(parsed.reason),
                permissions = FieldValue.Unavailable(parsed.reason),
                components = FieldValue.Unavailable(parsed.reason),
                icon = FieldValue.Unavailable(parsed.reason),
            )
        }
    }

    override suspend fun scanArchives(includeExternal: Boolean): ArchiveScanResult =
        withContext(Dispatchers.IO) {
            archiveDataSource.scan(includeExternal)
        }

    override suspend fun loadArchiveIcon(apkPath: String): RgbaImage? =
        withContext(Dispatchers.IO) {
            archiveDataSource.loadIcon(apkPath)
        }

    override suspend fun loadArchiveAbi(apkPath: String): String? =
        withContext(Dispatchers.IO) {
            archiveDataSource.abiOf(apkPath)
        }

    override suspend fun importArchive(uri: Uri): ArchiveImportResult = withContext(Dispatchers.IO) {
        archiveDataSource.import(uri)
    }
}
