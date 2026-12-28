package com.applens.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.applens.core.error.AppError
import com.applens.core.image.RgbaImage
import com.applens.core.model.AdaptiveLayer
import com.applens.core.model.FieldReasons
import com.applens.core.model.ExportRequest
import com.applens.core.model.ExportTarget
import com.applens.core.model.FieldValue
import com.applens.core.model.IconMeta
import com.applens.core.model.IconProcessingParams
import com.applens.core.model.IconProcessingResult
import com.applens.core.model.OutputFormat
import com.applens.core.model.SvgTraceParams
import com.applens.core.model.SvgTraceResult
import com.applens.core.model.valueOrNull
import com.applens.data.repository.IconWorkbenchRepository
import com.applens.util.AppLogger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.TimeoutCancellationException

data class WorkbenchUiState(
    val packageName: String? = null,
    val appName: String? = null,
    val apkPath: String? = null,
    val original: RgbaImage? = null,
    val scaled: RgbaImage? = null,
    val enhanced: RgbaImage? = null,
    val meta: IconMeta? = null,
    val params: IconProcessingParams = IconProcessingParams(),
    val svgParams: SvgTraceParams = SvgTraceParams(),
    val svgText: String? = null,
    val svgResult: SvgTraceResult? = null,
    val processingDurationMs: Long = 0L,
    val isExtracting: Boolean = false,
    val isProcessing: Boolean = false,
    val isTracing: Boolean = false,
    val error: AppError? = null,
    val warning: String? = null,
)

/** 图标提取、512 生成、参数调节、SVG 描摹（带协程取消与 10s 超时）、导出准备。 */
class IconWorkbenchViewModel(
    private val repository: IconWorkbenchRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(WorkbenchUiState())
    val uiState: StateFlow<WorkbenchUiState> = _uiState

    private var traceJob: Job? = null

    fun selectApp(packageName: String, appName: String? = null, apkPath: String? = null) {
        AppLogger.i("WORKBENCH", "提取图标开始 packageName=$packageName apkPath=$apkPath")
        traceJob?.cancel()
        _uiState.value = WorkbenchUiState(
            packageName = packageName,
            appName = appName,
            apkPath = apkPath,
            isExtracting = true,
        )
        viewModelScope.launch {
            val image = runCatching {
                withContext(Dispatchers.IO) { repository.extract(packageName, apkPath) }
            }.onFailure { AppLogger.e("WORKBENCH", "图标提取异常 packageName=$packageName", it) }
                .getOrElse { FieldValue.Unavailable(FieldReasons.ICON_EXTRACT_FAILED) }
            val meta = runCatching {
                withContext(Dispatchers.IO) { repository.extractMeta(packageName, apkPath) }
            }.getOrNull()?.valueOrNull()
            val result = image.valueOrNull()
            AppLogger.i(
                "WORKBENCH",
                "提取图标结束 packageName=$packageName success=${result != null} " +
                    "width=${result?.width} height=${result?.height} meta=$meta",
            )
            _uiState.update {
                it.copy(
                    original = result,
                    meta = meta ?: it.meta,
                    isExtracting = false,
                    error = if (image is FieldValue.Unavailable) AppError.ImageDecode(image.reason) else null,
                )
            }
        }
    }

    /**
     * R8：清空当前已选应用（回到选择器 / 离开工作台 Tab 时调用）。
     * 取消在途描摹并重置为初始空态；选择器里的搜索/分段状态由界面层 rememberSaveable 保留。
     */
    fun clearSelection() {
        traceJob?.cancel()
        traceJob = null
        _uiState.value = WorkbenchUiState()
    }

    /** R8：离开工作台 Tab（切到应用洞察/设置）时清空已选应用。 */
    fun onLeaveTab() {
        if (_uiState.value.packageName != null || _uiState.value.original != null) {
            clearSelection()
        }
    }

    /** 提取失败后重试：用当前 state 中保留的 packageName/appName/apkPath 重新提取。 */
    fun retrySelect() {
        val state = _uiState.value
        val packageName = state.packageName ?: return
        selectApp(packageName, state.appName, state.apkPath)
    }

    fun generate() {
        val state = _uiState.value
        val original = state.original ?: return
        AppLogger.i("WORKBENCH", "生成 512 开始 params=${state.params}")
        traceJob?.cancel()
        viewModelScope.launch {
            _uiState.update { it.copy(isProcessing = true, error = null, warning = null) }
            runCatching {
                val input = withContext(Dispatchers.IO) {
                    if (state.params.layer != AdaptiveLayer.COMPOSITE && state.packageName != null) {
                        val layers = repository.extractLayers(state.packageName, state.apkPath)
                        val selected = when (state.params.layer) {
                            AdaptiveLayer.FOREGROUND -> layers.foreground.valueOrNull()
                            AdaptiveLayer.BACKGROUND -> layers.background.valueOrNull()
                            AdaptiveLayer.COMPOSITE -> null
                        }
                        selected ?: original
                    } else {
                        original
                    }
                }
                withContext(Dispatchers.Default) {
                    repository.process(input, state.params, state.meta)
                }
            }.fold(
                onSuccess = { result: IconProcessingResult ->
                    val warning = result.warning.valueOrNull()
                    AppLogger.i(
                        "WORKBENCH",
                        "生成 512 完成 durationMs=${result.durationMs} warning=$warning",
                    )
                    _uiState.update {
                        it.copy(
                            scaled = result.scaled,
                            enhanced = result.enhanced,
                            meta = result.meta,
                            processingDurationMs = result.durationMs,
                            warning = warning,
                            svgText = null,
                            svgResult = null,
                            isProcessing = false,
                        )
                    }
                },
                onFailure = { throwable ->
                    val error = throwable as? AppError ?: if (throwable is OutOfMemoryError) {
                        AppError.OutOfMemory()
                    } else {
                        AppError.ImageDecode(throwable.message ?: "图标处理失败")
                    }
                    AppLogger.e("WORKBENCH", "生成 512 失败 error=$error", throwable)
                    _uiState.update { it.copy(isProcessing = false, error = error) }
                },
            )
        }
    }

    fun updateParams(transform: (IconProcessingParams) -> IconProcessingParams) {
        _uiState.update { it.copy(params = transform(it.params)) }
    }

    fun updateSvgParams(transform: (SvgTraceParams) -> SvgTraceParams) {
        _uiState.update { it.copy(svgParams = transform(it.svgParams)) }
    }

    fun reset() {
        traceJob?.cancel()
        _uiState.update {
            it.copy(
                scaled = null,
                enhanced = null,
                params = IconProcessingParams(),
                svgText = null,
                svgResult = null,
                warning = null,
                error = null,
                isProcessing = false,
                isTracing = false,
            )
        }
    }

    fun traceSvg(): Job? {
        val state = _uiState.value
        val image = state.enhanced ?: state.original ?: return null
        AppLogger.i("WORKBENCH", "SVG 描摹开始 params=${state.svgParams}")
        traceJob?.cancel()
        traceJob = viewModelScope.launch(Dispatchers.Default) {
            _uiState.update { it.copy(isTracing = true, error = null) }
            try {
                val result = withTimeout(state.svgParams.timeoutMs.toLong()) {
                    val activeJob = coroutineContext[Job] ?: traceJob
                    repository.traceSvg(image, state.svgParams) { activeJob?.isActive != false }
                }
                AppLogger.i(
                    "WORKBENCH",
                    "SVG 描摹完成 paths=${result.pathCount} colors=${result.colorCount}",
                )
                _uiState.update {
                    it.copy(
                        isTracing = false,
                        svgText = result.svgText,
                        svgResult = result,
                        params = it.params.copy(format = OutputFormat.SVG),
                    )
                }
            } catch (e: TimeoutCancellationException) {
                AppLogger.e("WORKBENCH", "SVG 描摹超时 params=${state.svgParams}", e)
                _uiState.update {
                    it.copy(isTracing = false, error = AppError.EncodeFailed(AppError.SVG_TIMEOUT_MESSAGE))
                }
            } catch (e: CancellationException) {
                AppLogger.d("WORKBENCH", "SVG 描摹已取消")
                _uiState.update { it.copy(isTracing = false) }
            } catch (e: AppError) {
                AppLogger.e("WORKBENCH", "SVG 描摹失败 error=$e", e)
                _uiState.update { it.copy(isTracing = false, error = e) }
            } catch (e: Exception) {
                AppLogger.e("WORKBENCH", "SVG 转换失败", e)
                _uiState.update { it.copy(isTracing = false, error = AppError.EncodeFailed("SVG 转换失败")) }
            }
        }
        return traceJob
    }

    /** 导出前确保 SVG 已描摹完成，避免异步未完成导致导出空内容。 */
    suspend fun ensureSvgTraced(): SvgTraceResult? {
        if (_uiState.value.svgText == null) {
            traceSvg()?.join()
        }
        return _uiState.value.svgResult
    }

    fun cancelTrace() {
        traceJob?.cancel()
        traceJob = null
        _uiState.update { it.copy(isTracing = false) }
    }

    /** 按当前格式生成导出请求；SVG 优先使用已描摹结果。 */
    suspend fun prepareExport(format: OutputFormat, target: ExportTarget): ExportRequest? {
        val state = _uiState.value
        val baseName = "AppLens-${state.packageName ?: "icon"}-512"
        val bytes = if (format == OutputFormat.SVG && state.svgText != null) {
            state.svgText.toByteArray(Charsets.UTF_8)
        } else {
            val image = state.enhanced ?: state.original ?: return null
            runCatching {
                repository.encode(image, format, state.params.jpegQuality)
            }.getOrElse { throwable ->
                throw throwable as? AppError ?: AppError.EncodeFailed(throwable.message ?: "编码失败")
            }
        }
        val request = ExportRequest("$baseName.${format.ext}", format, bytes, target)
        AppLogger.i("WORKBENCH", "准备导出图标 format=$format target=$target bytes=${bytes.size} fileName=${request.fileName}")
        return request
    }

    fun clearError() {
        _uiState.update { it.copy(error = null) }
    }
}
