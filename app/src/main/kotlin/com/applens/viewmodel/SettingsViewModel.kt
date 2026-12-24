package com.applens.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.applens.AppLensApplication
import com.applens.core.error.AppError
import com.applens.data.repository.ExportRepository
import com.applens.data.repository.SettingsRepository
import com.applens.util.ClipboardHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** 崩溃日志导出的三态结果：区分「无日志」与「导出失败」，避免用 null 混淆。 */
sealed interface CrashExportResult {
    /** 当前没有待导出的崩溃日志。 */
    data object NoLog : CrashExportResult

    /** 已写入公共 Download/AppLens/，携带展示文件名。 */
    data class Success(val fileName: String) : CrashExportResult

    /** 写入失败，携带面向用户的失败原因。 */
    data class Failed(val reason: String) : CrashExportResult
}

/** 主题模式、权限状态与崩溃日志提示状态。 */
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

    fun setMarqueeEnabled(enabled: Boolean) {
        viewModelScope.launch { runCatching { settingsRepository.setMarqueeEnabled(enabled) } }
    }

    /** 「支持开发者」入口是否已永久隐藏（DataStore 持久化，无恢复入口）。 */
    val supportHidden: StateFlow<Boolean> = settingsRepository.supportHidden
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    fun setSupportHidden(hidden: Boolean) {
        viewModelScope.launch { runCatching { settingsRepository.setSupportHidden(hidden) } }
    }

    private val _crashLog = MutableStateFlow(
        AppLensApplication.readPendingCrashLog(application)
    )
    val crashLog: StateFlow<String?> = _crashLog

    fun setThemeMode(mode: Int) {
        viewModelScope.launch { runCatching { settingsRepository.setThemeMode(mode) } }
    }

    fun toggleTheme() {
        val current = themeMode.value
        val next = if (current == 1) 0 else 1
        setThemeMode(next)
    }

    fun dismissCrashLog() {
        AppLensApplication.clearPendingCrashLog(getApplication())
        _crashLog.value = null
    }

    fun copyCrashLog(): Boolean {
        val text = _crashLog.value ?: return false
        return ClipboardHelper.copy(getApplication(), text)
    }

    /**
     * 导出待处理崩溃日志到公共 `Download/AppLens/`：
     * 复用 [ExportRepository.exportInfoText]（API 29+ 走 `MediaStore.Downloads`，API 26–28 走外部目录 + 媒体扫描），
     * IO 调度不阻塞主线程；返回 [CrashExportResult] 以便页面对「无日志 / 导出失败」分别提示。
     */
    suspend fun exportCrashLog(): CrashExportResult {
        val text = _crashLog.value?.takeIf { it.isNotBlank() } ?: return CrashExportResult.NoLog
        val fileName = "AppLens-crash-${timestampSuffix()}.log"
        return try {
            val result = withContext(Dispatchers.IO) {
                exportRepository.exportInfoText(fileName, text, "text/plain")
            }
            CrashExportResult.Success(result.displayName)
        } catch (e: Exception) {
            val reason = (e as? AppError)?.userMessage ?: e.message ?: "导出失败"
            CrashExportResult.Failed(reason)
        }
    }

    /** 页面上展示「无记录 / 有 N 条」。 */
    fun crashEntryCount(log: String?): Int = if (log.isNullOrBlank()) 0 else 1

    private fun timestampSuffix(): String =
        SimpleDateFormat("yyyyMMdd-HHmmss", Locale.CHINA).format(Date())
}
