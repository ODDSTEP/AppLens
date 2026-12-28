package com.applens.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.applens.core.error.AppError
import com.applens.core.image.RgbaImage
import com.applens.core.model.AppFilter
import com.applens.core.model.AppInfo
import com.applens.core.model.AppSorting
import com.applens.core.model.valueOrNull
import com.applens.data.repository.AppInfoRepository
import com.applens.data.repository.SettingsRepository
import com.applens.data.source.ArchiveSummary
import com.applens.util.AppLogger
import com.applens.util.PermissionHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** 手动导入（兜底）的轻提示统计。 */
data class ImportNotice(val importedCount: Int, val skippedCount: Int)

/** 自动扫描结果提示：跳过无法解析文件数 + 是否因深度/数量上限截断。 */
data class ArchiveNotice(val skippedCount: Int = 0, val truncated: Boolean = false)

data class AppListUiState(
    val installedApps: List<AppInfo> = emptyList(),
    val archiveItems: List<ArchiveSummary> = emptyList(),
    val query: String = "",
    val filter: AppFilter = AppFilter.ALL,
    val sortKey: Int = AppSorting.KEY_NAME,
    val sortAscending: Boolean = true,
    val sortOpen: Boolean = false,
    val isLoading: Boolean = true,
    val error: AppError? = null,
    // R3：安装包自动扫描状态
    val archivePermissionGranted: Boolean = false,
    val archiveScanning: Boolean = false,
    val archiveScanned: Boolean = false,
    val archiveMessage: ArchiveNotice? = null,
    val isImporting: Boolean = false,
    val importNotice: ImportNotice? = null,
) {
    val visibleApps: List<AppInfo> get() {
        val key = query.trim()
        val filtered = installedApps.filter { app ->
            val matchesFilter = when (filter) {
                AppFilter.ALL -> true
                AppFilter.USER -> app.basic.valueOrNull()?.isSystemApp == false
                AppFilter.SYSTEM -> app.basic.valueOrNull()?.isSystemApp == true
                AppFilter.ARCHIVE -> false
            }
            matchesFilter && app.matches(key)
        }
        return AppSorting.sorted(filtered, sortKey, sortAscending)
    }

    val userApps: List<AppInfo> get() = visibleApps.filter { it.basic.valueOrNull()?.isSystemApp == false }
    val systemApps: List<AppInfo> get() = visibleApps.filter { it.basic.valueOrNull()?.isSystemApp == true }

    /** 扫描到的安装包：与已安装应用共用搜索与排序（名称/更新时间→文件修改时间/大小）。 */
    val visibleArchives: List<ArchiveSummary> get() {
        val key = query.trim()
        val filtered = archiveItems.filter { item ->
            key.isEmpty() ||
                item.packageName.contains(key, ignoreCase = true) ||
                item.appName.contains(key, ignoreCase = true)
        }
        val comparator: Comparator<ArchiveSummary> = when (AppSorting.sanitizeKey(sortKey)) {
            AppSorting.KEY_UPDATE -> Comparator { a, b ->
                val diff = a.modifiedAt.compareTo(b.modifiedAt)
                if (diff != 0) diff else String.CASE_INSENSITIVE_ORDER.compare(a.packageName, b.packageName)
            }
            AppSorting.KEY_SIZE -> Comparator { a, b ->
                val diff = a.sizeBytes.compareTo(b.sizeBytes)
                if (diff != 0) diff else String.CASE_INSENSITIVE_ORDER.compare(a.packageName, b.packageName)
            }
            else -> Comparator { a, b ->
                val diff = String.CASE_INSENSITIVE_ORDER.compare(a.appName, b.appName)
                if (diff != 0) diff else String.CASE_INSENSITIVE_ORDER.compare(a.packageName, b.packageName)
            }
        }
        return filtered.sortedWith(if (sortAscending) comparator else comparator.reversed())
    }

    private fun AppInfo.matches(key: String): Boolean {
        if (key.isEmpty()) return true
        if (packageName.contains(key, ignoreCase = true)) return true
        val appName = basic.valueOrNull()?.appName?.valueOrNull() ?: return false
        return appName.contains(key, ignoreCase = true)
    }
}

/**
 * 应用列表：已安装应用 + 本机 APK 自动扫描（R3）。
 * 进入「安装包」Tab / 从系统设置返回（ON_RESUME）时自动判权限并扫描；手动选择为兜底。
 */
class AppListViewModel(
    private val repository: AppInfoRepository,
    private val settingsRepository: SettingsRepository,
    private val appContext: Context,
) : ViewModel() {

    private val _uiState = MutableStateFlow(AppListUiState())
    val uiState: StateFlow<AppListUiState> = _uiState
    private var scanJob: Job? = null

    init {
        val hasAllFiles = PermissionHelper.hasAllFilesAccess(appContext)
        AppLogger.i("APP_LIST", "init hasAllFilesAccess=$hasAllFiles")
        _uiState.value = AppListUiState(
            archivePermissionGranted = hasAllFiles
        )
        viewModelScope.launch {
            val restoredFilter = runCatching { settingsRepository.appFilter.first() }.getOrDefault(AppFilter.ALL)
            val restoredKey = runCatching { settingsRepository.sortKey.first() }.getOrDefault(AppSorting.KEY_NAME)
            val restoredAsc = runCatching { settingsRepository.sortAscending.first() }
                .getOrDefault(AppSorting.defaultAscending(restoredKey))
            _uiState.update {
                it.copy(filter = restoredFilter, sortKey = restoredKey, sortAscending = restoredAsc)
            }
        }
        load()
    }

    fun load() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            val started = System.currentTimeMillis()
            runCatching {
                withContext(Dispatchers.IO) { repository.getInstalledApps().first() }
            }.fold(
                onSuccess = { apps ->
                    AppLogger.i(
                        "APP_LIST",
                        "加载已安装应用完成 count=${apps.size} durationMs=${System.currentTimeMillis() - started}",
                    )
                    _uiState.update { it.copy(installedApps = apps) }
                },
                onFailure = { error ->
                    AppLogger.e("APP_LIST", "加载已安装应用失败 durationMs=${System.currentTimeMillis() - started}", error)
                    _uiState.update { it.copy(error = AppError.DataRead(error.message ?: "应用列表加载失败")) }
                },
            )
            _uiState.update { it.copy(isLoading = false) }
        }
    }

    fun setQuery(value: String) {
        _uiState.update { it.copy(query = value) }
    }

    fun setFilter(value: AppFilter) {
        AppLogger.i("APP_LIST", "切换筛选 filter=$value")
        _uiState.update { it.copy(filter = value, sortOpen = false, importNotice = null) }
        viewModelScope.launch { runCatching { settingsRepository.setAppFilter(value) } }
    }

    fun toggleSortOpen() {
        _uiState.update { it.copy(sortOpen = !it.sortOpen) }
        AppLogger.d("APP_LIST", "切换排序浮层 open=${_uiState.value.sortOpen}")
    }

    fun dismissSort() {
        _uiState.update { it.copy(sortOpen = false) }
    }

    /** 点当前项：切升/降序；点其他项：切到该项默认方向。浮层保持展开。 */
    fun selectSortKey(key: Int) {
        val safeKey = AppSorting.sanitizeKey(key)
        val nextAscending = if (safeKey == _uiState.value.sortKey) {
            !_uiState.value.sortAscending
        } else {
            AppSorting.defaultAscending(safeKey)
        }
        AppLogger.i("APP_LIST", "更改排序 sortKey=$safeKey ascending=$nextAscending")
        _uiState.update { it.copy(sortKey = safeKey, sortAscending = nextAscending) }
        viewModelScope.launch {
            runCatching {
                settingsRepository.setSortKey(safeKey)
                settingsRepository.setSortAscending(nextAscending)
            }
        }
    }

    /** 进入「安装包」页或从系统权限页返回：重新判权限并触发扫描。 */
    fun onArchiveTabEntered() {
        val granted = PermissionHelper.hasAllFilesAccess(appContext)
        AppLogger.i("APP_LIST", "进入安装包页/从权限页返回 hasAllFilesAccess=$granted")
        _uiState.update { it.copy(archivePermissionGranted = granted) }
        scanArchives(includeExternal = granted)
    }

    fun rescanArchives() {
        onArchiveTabEntered()
    }

    /**
     * 工作台选择器复用：仅在「尚未扫描且没有进行中的扫描」时触发一次；
     * 已有缓存结果（archiveScanned=true）时直接复用，避免每次打开选择器重复全盘扫描。
     */
    fun ensureArchivesScanned() {
        val granted = PermissionHelper.hasAllFilesAccess(appContext)
        val current = _uiState.value
        if (granted != current.archivePermissionGranted) {
            _uiState.update { it.copy(archivePermissionGranted = granted) }
        }
        val state = _uiState.value
        if (state.archiveScanned || state.archiveScanning || scanJob?.isActive == true) return
        scanArchives(includeExternal = granted)
    }

    private fun scanArchives(includeExternal: Boolean) {
        if (scanJob?.isActive == true) return
        val started = System.currentTimeMillis()
        AppLogger.i("APP_LIST", "安装包扫描开始 includeExternal=$includeExternal")
        scanJob = viewModelScope.launch {
            _uiState.update { it.copy(archiveScanning = true, archiveMessage = null) }
            val result = runCatching {
                withContext(Dispatchers.IO) { repository.scanArchives(includeExternal) }
            }.onFailure { AppLogger.e("APP_LIST", "安装包扫描异常", it) }.getOrNull()
            _uiState.update { state ->
                if (result == null) {
                    AppLogger.w("APP_LIST", "安装包扫描无结果 durationMs=${System.currentTimeMillis() - started}")
                    state.copy(archiveScanning = false, archiveScanned = true)
                } else {
                    AppLogger.i(
                        "APP_LIST",
                        "安装包扫描结束 hits=${result.items.size} skipped=${result.skippedFiles} " +
                            "truncated=${result.truncated} durationMs=${System.currentTimeMillis() - started}",
                    )
                    val notice = if (result.skippedFiles > 0 || result.truncated) {
                        ArchiveNotice(skippedCount = result.skippedFiles, truncated = result.truncated)
                    } else {
                        null
                    }
                    state.copy(
                        archiveItems = result.items,
                        archiveScanning = false,
                        archiveScanned = true,
                        archiveMessage = notice,
                    )
                }
            }
        }
    }

    /** 手动选择 APK（兜底）：复制到 selected_apks 后重新扫描合并进列表。 */
    fun importArchives(uris: List<Uri>) {
        if (uris.isEmpty() || _uiState.value.isImporting) return
        viewModelScope.launch {
            _uiState.update { it.copy(isImporting = true, importNotice = null) }
            val results = withContext(Dispatchers.IO) {
                uris.map { uri -> runCatching { repository.importArchive(uri) }.getOrNull() }
            }
            val imported = results.count { it?.imported == true }
            val skipped = results.size - imported
            val granted = PermissionHelper.hasAllFilesAccess(appContext)
            AppLogger.i("APP_LIST", "手动导入安装包 uris=${uris.size} imported=$imported skipped=$skipped")
            _uiState.update {
                it.copy(
                    isImporting = false,
                    importNotice = ImportNotice(imported, skipped),
                    archivePermissionGranted = granted,
                )
            }
            // 取消可能在途的旧扫描，避免旧结果覆盖导入后的新列表
            scanJob?.cancel()
            scanJob = null
            scanArchives(includeExternal = granted)
        }
    }

    fun dismissImportNotice() {
        _uiState.update { it.copy(importNotice = null) }
    }

    /** 列表行图标懒加载（内部 LRU 缓存，IO 线程）。 */
    suspend fun loadArchiveIcon(apkPath: String): RgbaImage? =
        runCatching { repository.loadArchiveIcon(apkPath) }.getOrNull()

    /** 列表行 ABI 徽章懒解析（zip 目录内 lib/<abi>/ 推断，内部缓存，IO 线程）。 */
    suspend fun loadArchiveAbi(apkPath: String): String? =
        runCatching { repository.loadArchiveAbi(apkPath) }.getOrNull()
}
