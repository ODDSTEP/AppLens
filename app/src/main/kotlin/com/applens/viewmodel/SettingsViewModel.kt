package com.applens.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.applens.AppLensApplication
import com.applens.core.error.AppError
import com.applens.data.repository.ExportRepository
import com.applens.data.repository.SettingsRepository
import com.applens.util.AppLogger
import com.applens.util.ClipboardHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** 运行日志导出的三态结果：区分「无日志」与「导出失败」，避免用 null 混淆。 */
sealed interface CrashExportResult {
    /** 当前没有待导出的日志。 */
    data object NoLog : CrashExportResult

    /** 已写入公共 Download/AppLens/，携带展示文件名。 */
    data class Success(val fileName: String) : CrashExportResult

    /** 写入失败，携带面向用户的失败原因。 */
    data class Failed(val reason: String) : CrashExportResult
}

/** 主题模式、权限状态、日志开关与崩溃后下次启动提示状态。 */
class SettingsViewModel(
    application: Application,
    private val settingsRepository: SettingsRepository,
    private val exportRepository: ExportRepository,
) : AndroidViewModel(application) {

    val themeMode: StateFlow<Int> = settingsRepository.themeMode
        .stateIn(viewModelScope, SharingStarted.Eagerly, -1)

    /** R7-A：全局「长文字滚动显示」开关，默认开。 */
    val marqueeEnabled: StateFlow<Boolean> = settingsRepository.marqueeEnabled
        .stateIn(viewModelScope, SharingStarted.Eagerly, true)

    /** 「支持开发者」入口是否已永久隐藏（DataStore 持久化，无恢复入口）。 */
    val supportHidden: StateFlow<Boolean> = settingsRepository.supportHidden
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    /** 1.2.6：实时运行日志开关（key=log_enabled，默认开启）。 */
    val logEnabled: StateFlow<Boolean> = settingsRepository.logEnabled
        .stateIn(viewModelScope, SharingStarted.Eagerly, true)

    private val _crashLog = MutableStateFlow(
        AppLensApplication.readPendingCrashLog(application)?.let { crashSummary ->
            buildString {
                append("崩溃摘要：\n").append(crashSummary.take(1500))
                val tail = AppLogger.readTail(6000)
                if (tail.isNotBlank()) {
                    append("\n\n完整运行日志（尾部）：\n").append(tail)
                }
            }
        }
    )
    /** 非空表示上次运行发生过异常，需要展示「完整运行日志已记录」提示。 */
    val crashLog: StateFlow<String?> = _crashLog

    init {
        if (_crashLog.value != null) {
            AppLogger.i("CRASH_UI", "检测到上次崩溃标记，展示下次启动提示")
        }
    }

    fun setLogEnabled(enabled: Boolean) {
        AppLogger.setEnabled(enabled)
        AppLogger.i("LOG", "设置实时记录日志 enabled=$enabled")
        viewModelScope.launch {
            runCatching { settingsRepository.setLogEnabled(enabled) }
                .onFailure { AppLogger.e("LOG", "持久化 log_enabled 失败", it) }
        }
    }

    fun logEntryCount(): Int = AppLogger.entryCount()
    fun logSizeBytes(): Long = AppLogger.sizeBytes()
    fun logLastWriteTimeMillis(): Long = AppLogger.lastWriteTimeMillis()

    fun copyRuntimeLog(): Boolean {
        val text = AppLogger.readAll().ifBlank { _crashLog.value.orEmpty() }
        if (text.isBlank()) return false
        val ok = ClipboardHelper.copy(getApplication(), text)
        AppLogger.i("LOG", "复制运行日志 ok=$ok bytes=${text.length}")
        return ok
    }

    fun clearRuntimeLog() {
        AppLogger.clear()
        AppLogger.i("LOG", "清空运行日志")
    }

    fun setThemeMode(mode: Int) {
        AppLogger.i("SETTINGS", "设置主题模式 mode=$mode")
        viewModelScope.launch { runCatching { settingsRepository.setThemeMode(mode) } }
    }

    fun setMarqueeEnabled(enabled: Boolean) {
        AppLogger.i("SETTINGS", "设置长文字滚动显示 enabled=$enabled")
        viewModelScope.launch { runCatching { settingsRepository.setMarqueeEnabled(enabled) } }
    }

    fun setSupportHidden(hidden: Boolean) {
        AppLogger.i("SETTINGS", "永久隐藏支持开发者入口 hidden=$hidden")
        viewModelScope.launch { runCatching { settingsRepository.setSupportHidden(hidden) } }
    }

    fun toggleTheme() {
        val current = themeMode.value
        val next = if (current == 1) 0 else 1
        setThemeMode(next)
    }

    fun dismissCrashLog() {
        AppLogger.i("CRASH_UI", "关闭崩溃提示并清除标记")
        AppLensApplication.clearPendingCrashLog(getApplication())
        _crashLog.value = null
    }

    /** 崩溃提示弹窗的「复制日志」：优先复制完整运行日志，无日志时回退崩溃摘要。 */
    fun copyCrashLog(): Boolean {
        val text = AppLogger.readAll().ifBlank { _crashLog.value.orEmpty() }
        if (text.isBlank()) return false
        val ok = ClipboardHelper.copy(getApplication(), text)
        AppLogger.i("CRASH_UI", "复制完整运行日志 ok=$ok length=${text.length}")
        return ok
    }

    /**
     * 导出完整运行日志到公共 `Download/AppLens/AppLens-log-<时间戳>.log`（text/plain）。
     * 复用 [ExportRepository.exportInfoText]，IO 调度不阻塞主线程。
     */
    suspend fun exportCrashLog(): CrashExportResult {
        val fileName = try {
            AppLogger.exportToDownload(getApplication(), exportRepository)
        } catch (error: Exception) {
            val reason = (error as? AppError)?.userMessage ?: error.message ?: "导出失败"
            AppLogger.e("LOG", "导出运行日志失败 reason=$reason", error)
            return CrashExportResult.Failed(reason)
        }
        return fileName?.let { CrashExportResult.Success(it) } ?: CrashExportResult.NoLog
    }

    /** 页面上展示「无记录 / 有 N 条」。 */
    fun crashEntryCount(log: String?): Int = if (log.isNullOrBlank()) 0 else 1
}
