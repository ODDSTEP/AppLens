package com.applens.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.applens.R
import com.applens.core.error.AppError
import com.applens.core.image.RgbaImage
import com.applens.core.model.AppFilter
import com.applens.core.model.ApkSummaryInfo
import com.applens.core.model.AppInfo
import com.applens.core.model.AppSorting
import com.applens.core.model.InstalledListRefreshGate
import com.applens.core.model.valueOrNull
import com.applens.data.repository.ApkInstallRepository
import com.applens.data.repository.AppInfoRepository
import com.applens.data.repository.InstallFileResolution
import com.applens.data.repository.SettingsRepository
import com.applens.data.source.ArchiveSummary
import com.applens.update.PackageActionRunner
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

/** 1.2.7 安装确认弹窗状态机（ARCH §3.5）：Hidden → Loading → Ready/Failed；未授权 → NeedPermission。 */
sealed interface InstallConfirmState {
    data object Hidden : InstallConfirmState
    /** 正文「正在解析安装包信息…」，主按钮禁用。 */
    data object Loading : InstallConfirmState
    data class Ready(val summary: ApkSummaryInfo) : InstallConfirmState
    /** 解析失败，「继续安装」禁用（REQ-008「异」）。 */
    data class Failed(val apkPath: String, val reason: String) : InstallConfirmState
    /** 未授权「允许安装未知应用」：引导弹窗「去设置」，不自动续装（REQ-011）。 */
    data object NeedPermission : InstallConfirmState
}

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
    // 1.2.7：安装确认状态机 + 列表页根层消息浮窗（安装结果反馈）
    val installConfirm: InstallConfirmState = InstallConfirmState.Hidden,
    val actionMessage: String? = null,
    val actionMessageIsError: Boolean = false,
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
    /**
     * 1.2.7（D-32-1）：已安装列表刷新门禁（等价于「job?.isActive」并发门禁），
     * 避免 ON_RESUME 自动重载与手动「重试」并发扫描同一份数据。
     */
    private val installedRefreshGate = InstalledListRefreshGate()
    /**
     * 1.2.7（D-32-1）：「已安装应用」列表是否可能已过期。
     * 离开列表页（进详情页 / 切 Tab）或退到后台期间，系统内可能发生卸载或安装，回到前台时必须重载。
     */
    private var installedAppsStale: Boolean = false
    /** 列表页进入次数（首次进入由 init 加载覆盖，之后每次进入都意味着期间离开过列表页）。 */
    private var listScreenEnterCount: Int = 0
    // 1.2.7：安装链路（FileProvider 解析 / 临时副本 / 清理 / 结果复核）
    private val installRepository = ApkInstallRepository(appContext)
    /** 安装已调起后记录 <pkg, appName>，ON_RESUME 复核消费（REQ-013）。 */
    private var lastInstallTarget: Pair<String, String>? = null
    /** 当前安装确认弹窗对应的 apkPath（Loading 阶段 Ready 尚未就绪时兜底）。 */
    private var pendingInstallPath: String? = null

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

    /**
     * 加载「已安装应用」列表（首次加载 / 手动「重试」）：显示加载态。
     * 并发门禁见 [InstalledListRefreshGate]：已有加载在途时本次请求排队，不并发扫描。
     */
    fun load() {
        startLoad(showLoading = true)
    }

    /**
     * 静默重载「已安装应用」列表（1.2.7 D-32-1）：卸载 / 安装后回到列表页时调用。
     *
     * - 不切换加载态：保留当前列表内容，避免回到列表页时整页闪成「加载中」；
     * - 加载在 IO 线程执行，UI 不阻塞；
     * - 失败时保留既有列表内容（不把可见列表换成错误态），仅记录日志。
     */
    fun refreshInstalledApps() {
        startLoad(showLoading = false)
    }

    /**
     * 标记「已安装应用」列表可能已过期（D-32-1）：
     * 退到后台期间系统内可能发生卸载或安装，回到前台时必须重载列表，
     * 否则被卸载的应用仍留在列表、新装的应用不出现。
     */
    fun markInstalledAppsStale() {
        installedAppsStale = true
    }

    /**
     * 列表页进入（含从详情页返回 / 切回 Tab，D-32-1）：
     * 首次进入由 init 的加载覆盖（不重复扫描）；之后的每次进入都意味着期间离开过列表页，
     * 期间可能发生卸载或安装，回到列表页必须重载「已安装应用」列表。
     */
    fun onListScreenEntered() {
        listScreenEnterCount += 1
        if (listScreenEnterCount > 1) {
            installedAppsStale = true
        }
    }

    /**
     * 触发一次列表加载。[showLoading] 为 true 时显示加载态（首次加载 / 手动重试）；
     * 为 false 时静默重载（保留现有列表内容）。
     */
    private fun startLoad(showLoading: Boolean) {
        if (!installedRefreshGate.request()) {
            AppLogger.i("APP_LIST", "已安装应用加载已在途，本次刷新请求已排队")
            return
        }
        val started = System.currentTimeMillis()
        viewModelScope.launch {
            try {
                if (showLoading) _uiState.update { it.copy(isLoading = true, error = null) }
                runCatching {
                    withContext(Dispatchers.IO) { repository.getInstalledApps().first() }
                }.fold(
                    onSuccess = { apps ->
                        AppLogger.i(
                            "APP_LIST",
                            "加载已安装应用完成 count=${apps.size} durationMs=${System.currentTimeMillis() - started}",
                        )
                        _uiState.update { it.copy(installedApps = apps, error = null) }
                    },
                    onFailure = { error ->
                        AppLogger.e("APP_LIST", "加载已安装应用失败 durationMs=${System.currentTimeMillis() - started}", error)
                        if (showLoading) {
                            _uiState.update { it.copy(error = AppError.DataRead(error.message ?: "应用列表加载失败")) }
                        }
                    },
                )
            } finally {
                if (showLoading) _uiState.update { it.copy(isLoading = false) }
                if (installedRefreshGate.finish()) {
                    // 加载期间又来了刷新请求（期间可能发生了卸载/安装）→ 补一次静默重载
                    AppLogger.i("APP_LIST", "已安装列表存在排队刷新请求，补一次静默重载")
                    startLoad(showLoading = false)
                }
            }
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

    // ── 1.2.7 安装本地 APK（REQ-007~013） ──────────────────────────────────

    /** 打开安装确认弹窗：置 Loading → IO 解析摘要（repository.loadArchiveSummary，路径维度缓存）→ Ready/Failed。 */
    fun openInstallConfirm(apkPath: String) {
        AppLogger.i("APP_LIST_UI", "打开安装确认弹窗 apkPath=$apkPath")
        pendingInstallPath = apkPath
        _uiState.update { it.copy(installConfirm = InstallConfirmState.Loading) }
        viewModelScope.launch {
            val summary = runCatching { repository.loadArchiveSummary(apkPath) }
                .getOrElse { error -> ApkSummaryInfo.failed(apkPath, error.message ?: "读取失败") }
            AppLogger.i(
                "INSTALL",
                "安装包摘要解析完成 apkPath=$apkPath parseFailure=${summary.parseFailure} pkg=${summary.packageName}",
            )
            _uiState.update { state ->
                if (state.installConfirm == InstallConfirmState.Loading) {
                    val reason = summary.parseFailure
                    if (reason != null) {
                        state.copy(installConfirm = InstallConfirmState.Failed(apkPath, reason))
                    } else {
                        state.copy(installConfirm = InstallConfirmState.Ready(summary))
                    }
                } else {
                    state
                }
            }
        }
    }

    /** 关闭安装确认弹窗（REQ-009「边」：取消不调起系统安装器）。 */
    fun dismissInstallConfirm() {
        AppLogger.d("APP_LIST_UI", "关闭安装确认弹窗")
        pendingInstallPath = null
        _uiState.update { it.copy(installConfirm = InstallConfirmState.Hidden) }
    }

    /**
     * 「继续安装」（REQ-010/011）：未授权 → NeedPermission（不自动续装）；
     * 已授权 → resolveInstallFile（Direct 零拷贝 / Staged 临时副本）→ launchInstall →
     * Launched（关弹窗 + 常规浮窗 + 记录 lastInstallTarget）/ Failure（红色浮窗，弹窗保持）。
     */
    fun requestInstall(context: Context) {
        val current = _uiState.value.installConfirm
        val ready = current as? InstallConfirmState.Ready
        val apkPath = ready?.summary?.apkPath ?: pendingInstallPath ?: return
        val canRequest = PackageActionRunner.canRequestInstall(context)
        AppLogger.i("INSTALL", "请求安装 apkPath=$apkPath canRequest=$canRequest")
        if (!canRequest) {
            _uiState.update { it.copy(installConfirm = InstallConfirmState.NeedPermission) }
            return
        }
        viewModelScope.launch {
            val resolution = runCatching {
                withContext(Dispatchers.IO) { installRepository.resolveInstallFile(apkPath) }
            }.getOrElse { error -> InstallFileResolution.Failed(error.message ?: "未知 IO 错误") }
            when (resolution) {
                is InstallFileResolution.Failed -> {
                    AppLogger.w("INSTALL", "安装文件解析失败 apkPath=$apkPath reason=${resolution.reason}")
                    _uiState.update {
                        it.copy(
                            actionMessage = context.getString(R.string.install_staging_failed_format, resolution.reason),
                            actionMessageIsError = true,
                        )
                    }
                }
                is InstallFileResolution.Direct ->
                    launchInstaller(context, apkPath, resolution.apkFile, tempCopyUsed = false, ready = ready)
                is InstallFileResolution.Staged ->
                    launchInstaller(context, apkPath, resolution.tempFile, tempCopyUsed = true, ready = ready)
            }
        }
    }

    private fun launchInstaller(
        context: Context,
        apkPath: String,
        file: java.io.File,
        tempCopyUsed: Boolean,
        ready: InstallConfirmState.Ready?,
    ) {
        when (val result = PackageActionRunner.launchInstall(context, file, tempCopyUsed)) {
            is PackageActionRunner.InstallLaunchResult.Launched -> {
                val summary = ready?.summary
                val pkg = summary?.packageName.orEmpty()
                val appName = summary?.appName ?: file.name
                if (pkg.isNotBlank()) lastInstallTarget = pkg to appName
                AppLogger.i("INSTALL", "安装已调起 pkg=$pkg apkPath=$apkPath tempCopyUsed=$tempCopyUsed")
                _uiState.update {
                    it.copy(
                        installConfirm = InstallConfirmState.Hidden,
                        actionMessage = context.getString(R.string.install_launched),
                        actionMessageIsError = false,
                    )
                }
            }
            is PackageActionRunner.InstallLaunchResult.Failure -> {
                AppLogger.w("INSTALL", "调起安装器失败 apkPath=$apkPath reason=${result.reason}")
                _uiState.update {
                    it.copy(
                        actionMessage = context.getString(R.string.install_failed_format, result.reason),
                        actionMessageIsError = true,
                    )
                }
            }
        }
    }

    /**
     * ON_RESUME（返回 AppLens 时，ARCH §1.3 / §3.5 + §8.4）：
     * ① 清理 install_staging 临时副本；② 复核 lastInstallTarget：
     * 已安装 → 「检测到 XX 已安装」；未安装 → 「已取消安装」（§8.4，不出现「安装成功」）；
     * ③ 重载「已安装应用」列表（D-32-1：卸载 / 安装后回到列表页必须反映最新状态）。
     */
    fun onAppResumed(context: Context) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { installRepository.cleanupStaging() }
            val target = lastInstallTarget ?: return@launch
            lastInstallTarget = null
            val (pkg, appName) = target
            val installed = runCatching { installRepository.isPackageInstalled(pkg) }.getOrDefault(false)
            AppLogger.i("INSTALL", "ON_RESUME 复核安装结果 pkg=$pkg appName=$appName installed=$installed")
            _uiState.update {
                if (installed) {
                    it.copy(
                        actionMessage = context.getString(R.string.install_recheck_installed_format, appName),
                        actionMessageIsError = false,
                    )
                } else {
                    it.copy(
                        actionMessage = context.getString(R.string.install_cancelled),
                        actionMessageIsError = false,
                    )
                }
            }
        }
        refreshInstalledAppsIfStale()
    }

    /**
     * 列表可能已过期时重载「已安装应用」列表（D-32-1）。
     * 过期标记由「重新进入列表页」（见 [onListScreenEntered]）与「退到后台」（见 [markInstalledAppsStale]）两处置位，
     * 因此启动首帧不会重复扫描，而卸载 / 安装后返回列表页一定拿到最新快照。
     */
    private fun refreshInstalledAppsIfStale() {
        if (!installedAppsStale) {
            AppLogger.d("APP_LIST", "ON_RESUME：已安装列表未过期，跳过重载")
            return
        }
        installedAppsStale = false
        AppLogger.i("APP_LIST", "ON_RESUME：重载已安装应用列表（卸载/安装后返回列表页）")
        refreshInstalledApps()
    }

    /** 供浮窗 4 秒后清除消息（AppListScreen LaunchedEffect 驱动）。 */
    fun consumeActionMessage() {
        _uiState.update { it.copy(actionMessage = null, actionMessageIsError = false) }
    }
}
