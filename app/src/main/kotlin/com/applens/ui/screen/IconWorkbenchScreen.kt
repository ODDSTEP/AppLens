package com.applens.ui.screen

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.applens.R
import com.applens.core.error.AppError
import com.applens.core.model.AppInfo
import com.applens.core.model.AppListFormat
import com.applens.core.model.FieldValue
import com.applens.core.model.IconMeta
import com.applens.core.model.IconSourceType
import com.applens.core.model.OutputFormat
import com.applens.core.model.ResampleAlgorithm
import com.applens.core.model.valueOrNull
import com.applens.data.bridge.BitmapBridge
import com.applens.data.repository.ExportRepository
import com.applens.data.source.ArchiveSummary
import com.applens.ui.components.AppIconView
import com.applens.ui.components.AppListRow
import com.applens.ui.components.GroupPosition
import com.applens.ui.components.SmartisanAnimatedSheet
import com.applens.ui.components.SmartisanButton
import com.applens.ui.components.SmartisanCard
import com.applens.ui.components.SmartisanFullscreenPreview
import com.applens.ui.components.SmartisanGroupRow
import com.applens.ui.components.SmartisanIcon
import com.applens.ui.components.SmartisanIconButton
import com.applens.ui.components.SmartisanIconKind
import com.applens.ui.components.SmartisanListRow
import com.applens.ui.components.SmartisanSearchField
import com.applens.ui.components.SmartisanSectionTitle
import com.applens.ui.components.SmartisanSegmentedControl
import com.applens.ui.components.SmartisanSlider
import com.applens.ui.components.SmartisanTopBar
import com.applens.ui.components.groupPositionOf
import com.applens.ui.components.rememberAppIcon
import com.applens.ui.components.verticalStripeBackground
import com.applens.ui.theme.LocalSmartisanDims
import com.applens.ui.theme.LocalSmartisanTokens
import com.applens.viewmodel.AppListUiState
import com.applens.viewmodel.AppListViewModel
import com.applens.viewmodel.IconWorkbenchViewModel
import com.applens.ui.components.SmartisanText

/** P3 图标工作台（R3）：步骤提示为纯文字；空态为纯文字 + 蓝色文字按钮；参数/操作组内行化。 */
@Composable
fun IconWorkbenchScreen(
    viewModel: IconWorkbenchViewModel,
    appListViewModel: AppListViewModel,
    exportRepository: ExportRepository,
    onToggleTheme: () -> Unit,
    onHelp: () -> Unit,
    onGoToApps: () -> Unit,
    isDark: Boolean,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val tokens = LocalSmartisanTokens.current
    val dims = LocalSmartisanDims.current
    var compareFraction by remember { mutableFloatStateOf(0.5f) }
    var showExportSheet by remember { mutableStateOf(false) }
    var showSvgParamsSheet by remember { mutableStateOf(false) }
    var showFullscreen by remember { mutableStateOf(false) }
    // R8：进入工作台默认是选择器（未选应用）；选中后进入编辑态。
    // 顶栏返回：编辑态 → 清空选择回选择器；选择器（从「更换应用」进入且仍有选择）→ 回编辑态。
    var showPicker by rememberSaveable { mutableStateOf(false) }
    var pickerTab by rememberSaveable { mutableIntStateOf(0) }
    // 选择器搜索词提升到屏幕层：切编辑态/切 Tab 回来仍保留
    var pickerQuery by rememberSaveable { mutableStateOf("") }
    // R8：两个滚动区都显式持有可保存 state（切 Tab / 进出编辑态 / 外部返回不丢滚动）
    val editListState = rememberLazyListState()
    val pickerListState = rememberLazyListState()
    val listState by appListViewModel.uiState.collectAsStateWithLifecycle()
    val editing = state.packageName != null && !showPicker
    val pickerVisible = !editing
    val topBarBack: (() -> Unit)? = when {
        editing -> ({
            viewModel.clearSelection()
            showPicker = false
        })
        showPicker && state.packageName != null -> ({ showPicker = false })
        else -> null
    }
    LaunchedEffect(state.packageName) {
        if (state.packageName != null) showPicker = false
    }
    LaunchedEffect(pickerVisible, pickerTab) {
        if (pickerVisible && pickerTab == 1) appListViewModel.ensureArchivesScanned()
    }

    val originalBitmap = remember(state.original) { state.original?.let { BitmapBridge.toBitmap(it) } }
    val enhancedBitmap = remember(state.enhanced) { state.enhanced?.let { BitmapBridge.toBitmap(it) } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(tokens.page)
            .verticalStripeBackground(),
    ) {
        SmartisanTopBar(
            title = stringResource(R.string.workbench_title),
            onToggleTheme = onToggleTheme,
            onHelp = onHelp,
            isDark = isDark,
            onBack = topBarBack,
            backTooltip = stringResource(R.string.tooltip_back),
            themeTooltip = stringResource(R.string.tooltip_theme),
            helpTooltip = stringResource(R.string.tooltip_help),
        )
        if (pickerVisible) {
            WorkbenchPicker(
                listState = listState,
                appListViewModel = appListViewModel,
                pickerTab = pickerTab,
                onTabChange = { pickerTab = it },
                query = pickerQuery,
                onQueryChange = { pickerQuery = it },
                scrollState = pickerListState,
                onPickInstalled = { app ->
                    showPicker = false
                    viewModel.selectApp(
                        packageName = app.packageName,
                        appName = app.basic.valueOrNull()?.appName?.valueOrNull(),
                        apkPath = null,
                    )
                },
                onPickArchive = { item ->
                    showPicker = false
                    viewModel.selectApp(item.packageName, item.appName, item.apkPath)
                },
                onGoToApps = onGoToApps,
            )
        } else {
        LazyColumn(state = editListState, modifier = Modifier.fillMaxSize()) {
            item {
                Spacer(Modifier.height(dims.SectionTitleTop))
                SmartisanText(
                    text = stringResource(R.string.workbench_steps),
                    marquee = false,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp),
                    style = TextStyle(
                        fontSize = 12.sp,
                        color = tokens.listSubtitle,
                        lineHeight = 18.sp,
                    ),
                )
                if (state.packageName != null) {
                    Spacer(Modifier.height(7.dp))
                    SmartisanGroupRow(GroupPosition.SINGLE) {
                        SmartisanListRow(
                            label = state.appName ?: state.packageName.orEmpty(),
                            subtitle = state.packageName.orEmpty(),
                            value = stringResource(R.string.workbench_change_app),
                            monoValue = false,
                            labelSize = dims.AppRowTitleSize,
                            valueSize = dims.SettingsValueSize,
                            valueColor = tokens.accent,
                            horizontalStart = dims.SettingsRowStart,
                            horizontalEnd = dims.SettingsRowEnd,
                            trailing = {
                                SmartisanIcon(
                                    kind = SmartisanIconKind.CHEVRON,
                                    tint = tokens.textTertiary,
                                    modifier = Modifier.size(dims.ChevronSize),
                                )
                            },
                            onClick = { showPicker = true },
                            showDivider = false,
                        )
                    }
                }
                if (state.original == null) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 48.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        val error = state.error
                        when {
                            state.isExtracting -> {
                                SmartisanText(
                                    text = stringResource(R.string.workbench_extracting),
                                    style = TextStyle(fontSize = 14.sp, color = tokens.textSecondary),
                                )
                            }
                            error != null -> {
                                SmartisanText(
                                    text = error.userMessage,
                                    style = TextStyle(
                                        fontSize = 14.sp,
                                        color = tokens.red,
                                        textAlign = TextAlign.Center,
                                        lineHeight = 20.sp,
                                    ),
                                )
                                Spacer(Modifier.height(12.dp))
                                SmartisanText(
                                    text = stringResource(R.string.common_retry),
                                    modifier = Modifier
                                        .clickable { viewModel.retrySelect() }
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Medium, color = tokens.accent),
                                )
                                Spacer(Modifier.height(4.dp))
                                SmartisanText(
                                    text = stringResource(R.string.workbench_go_apps),
                                    modifier = Modifier
                                        .clickable { onGoToApps() }
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    style = TextStyle(fontSize = 13.5.sp, color = tokens.textSecondary),
                                )
                            }
                            else -> {
                                SmartisanText(
                                    text = stringResource(R.string.workbench_no_target),
                                    style = TextStyle(fontSize = 14.sp, color = tokens.textSecondary),
                                )
                                Spacer(Modifier.height(12.dp))
                                SmartisanText(
                                    text = stringResource(R.string.workbench_go_apps),
                                    modifier = Modifier
                                        .clickable { onGoToApps() }
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Medium, color = tokens.accent),
                                )
                            }
                        }
                    }
                } else {
                    // 预览区：单张组卡片（图片预览左右 12dp，其余 18dp）
                    SmartisanSectionTitle(stringResource(R.string.workbench_section_preview))
                    SmartisanCard {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 18.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            SmartisanText(
                                text = stringResource(R.string.boundary_scale),
                                style = TextStyle(
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = tokens.accent,
                                ),
                            )
                            Spacer(Modifier.weight(1f))
                            SmartisanIconButton(
                                kind = SmartisanIconKind.REFRESH,
                                tooltip = stringResource(R.string.tooltip_reset),
                                onClick = viewModel::reset,
                            )
                            SmartisanIconButton(
                                kind = SmartisanIconKind.FULLSCREEN,
                                tooltip = stringResource(R.string.tooltip_preview),
                                onClick = { showFullscreen = true },
                            )
                        }
                        val meta = state.meta
                        if (meta != null) {
                            SmartisanText(
                                text = stringResource(
                                    R.string.workbench_original_info,
                                    meta.originalWidth,
                                    meta.originalHeight,
                                    densityText(meta),
                                    sourceTypeText(meta.sourceType),
                                ),
                                modifier = Modifier.padding(horizontal = 18.dp),
                                style = TextStyle(
                                    fontSize = 11.sp,
                                    color = tokens.textSecondary,
                                    fontFamily = FontFamily.Monospace,
                                ),
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(220.dp)
                                .padding(horizontal = 12.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(tokens.raised),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (originalBitmap != null) {
                                Image(
                                    bitmap = originalBitmap.asImageBitmap(),
                                    contentDescription = stringResource(R.string.workbench_step_extract),
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                            if (enhancedBitmap != null) {
                                Image(
                                    bitmap = enhancedBitmap.asImageBitmap(),
                                    contentDescription = stringResource(R.string.workbench_step_enhance),
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .drawWithContent {
                                            val drawBase = this::drawContent
                                            clipRect(right = size.width * compareFraction) { drawBase() }
                                        },
                                )
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        SmartisanText(
                            text = stringResource(
                                R.string.workbench_size_text,
                                state.enhanced?.width ?: state.original?.width ?: 0,
                                state.enhanced?.height ?: state.original?.height ?: 0,
                            ),
                            modifier = Modifier.padding(horizontal = 18.dp),
                            style = TextStyle(
                                fontSize = 11.sp,
                                color = tokens.textTertiary,
                                fontFamily = FontFamily.Monospace,
                            ),
                        )
                        if (enhancedBitmap != null) {
                            SmartisanSlider(
                                value = compareFraction,
                                onValueChange = { compareFraction = it },
                                valueRange = 0f..1f,
                                modifier = Modifier.padding(horizontal = 18.dp),
                                tooltip = stringResource(R.string.tooltip_contrast),
                            )
                        }
                        SmartisanText(
                            text = stringResource(R.string.boundary_full),
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 6.dp),
                            style = TextStyle(fontSize = 11.sp, color = tokens.textSecondary),
                        )
                    }

                    // 放大与增强：组内行（TOP 算法 / MIDDLE USM 开关与滑块 / 生成与重置）
                    SmartisanSectionTitle(stringResource(R.string.workbench_section_enhance))
                    SmartisanGroupRow(GroupPosition.TOP) {
                        val algorithms = listOf(
                            ResampleAlgorithm.LANCZOS3 to stringResource(R.string.workbench_algorithm_lanczos3),
                            ResampleAlgorithm.BICUBIC to stringResource(R.string.workbench_algorithm_bicubic),
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = dims.RowMinHeight)
                                .padding(horizontal = 18.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.Center,
                        ) {
                            SmartisanText(
                                text = stringResource(R.string.workbench_algorithm),
                                style = TextStyle(fontSize = 13.5.sp, color = tokens.textSecondary),
                            )
                            Spacer(Modifier.height(6.dp))
                            SmartisanSegmentedControl(
                                options = algorithms.map { it.second },
                                selectedIndex = algorithms.indexOfFirst { it.first == state.params.algorithm }.coerceAtLeast(0),
                                onSelect = { index ->
                                    viewModel.updateParams { it.copy(algorithm = algorithms[index].first) }
                                },
                            )
                        }
                    }
                    SmartisanGroupRow(GroupPosition.MIDDLE) {
                        SmartisanListRow(
                            label = stringResource(R.string.workbench_usm_enabled),
                            value = stringResource(
                                if (state.params.unsharpEnabled) R.string.workbench_state_on else R.string.workbench_state_off
                            ),
                            monoValue = false,
                            labelSize = dims.SettingsTitleSize,
                            valueSize = dims.SettingsValueSize,
                            valueColor = if (state.params.unsharpEnabled) tokens.accent else tokens.listSubtitle,
                            horizontalStart = dims.SettingsRowStart,
                            horizontalEnd = dims.SettingsRowEnd,
                            onClick = {
                                viewModel.updateParams { it.copy(unsharpEnabled = !it.unsharpEnabled) }
                            },
                            showDivider = true,
                        )
                    }
                    SliderParamRow(
                        position = GroupPosition.MIDDLE,
                        label = stringResource(R.string.workbench_usm_amount),
                        valueText = "%.2f".format(state.params.usmAmount),
                        value = state.params.usmAmount,
                        range = 0f..2f,
                        onValueChange = { v -> viewModel.updateParams { it.copy(usmAmount = v) } },
                    )
                    SliderParamRow(
                        position = GroupPosition.MIDDLE,
                        label = stringResource(R.string.workbench_usm_radius),
                        valueText = "%.1f".format(state.params.usmRadius),
                        value = state.params.usmRadius,
                        range = 0.3f..3f,
                        onValueChange = { v -> viewModel.updateParams { it.copy(usmRadius = v) } },
                    )
                    ActionRow(
                        position = GroupPosition.MIDDLE,
                        text = stringResource(R.string.workbench_generate),
                        color = tokens.accent,
                        enabled = !state.isProcessing,
                        onClick = viewModel::generate,
                    )
                    ActionRow(
                        position = GroupPosition.BOTTOM,
                        text = stringResource(R.string.workbench_reset),
                        color = tokens.textSecondary,
                        onClick = viewModel::reset,
                    )

                    // 输出格式：TOP 分段 /（JPEG 提示 MIDDLE）/ BOTTOM 质量滑块
                    SmartisanSectionTitle(stringResource(R.string.workbench_section_format))
                    val formats = listOf(
                        OutputFormat.PNG to R.string.workbench_format_png,
                        OutputFormat.WEBP to R.string.workbench_format_webp,
                        OutputFormat.JPEG to R.string.workbench_format_jpeg,
                        OutputFormat.ICO to R.string.workbench_format_ico,
                    )
                    SmartisanGroupRow(GroupPosition.TOP) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = dims.RowMinHeight)
                                .padding(horizontal = 18.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.Center,
                        ) {
                            SmartisanSegmentedControl(
                                options = formats.map { stringResource(it.second) },
                                selectedIndex = formats.indexOfFirst { it.first == state.params.format }.coerceAtLeast(0),
                                onSelect = { index ->
                                    viewModel.updateParams { it.copy(format = formats[index].first) }
                                },
                            )
                        }
                    }
                    if (state.params.format == OutputFormat.JPEG) {
                        SmartisanGroupRow(GroupPosition.MIDDLE) {
                            TextRow(
                                text = stringResource(R.string.boundary_jpeg),
                                color = tokens.red,
                            )
                        }
                    }
                    SliderParamRow(
                        position = GroupPosition.BOTTOM,
                        label = stringResource(R.string.workbench_quality),
                        valueText = state.params.jpegQuality.toString(),
                        value = state.params.jpegQuality.toFloat(),
                        range = 50f..100f,
                        onValueChange = { v -> viewModel.updateParams { it.copy(jpegQuality = v.toInt()) } },
                    )

                    // 矢量转换：组内行（操作行 / 边界说明 / 结果）
                    SmartisanSectionTitle(stringResource(R.string.workbench_section_vector))
                    val svgResult = state.svgResult
                    val vectorRows = if (svgResult != null) 4 else 2
                    var vectorIndex = 0
                    SmartisanGroupRow(groupPositionOf(vectorIndex++, vectorRows)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = dims.RowMinHeight)
                                .padding(start = 18.dp, end = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            SmartisanText(
                                text = stringResource(R.string.workbench_trace_svg),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable(enabled = !state.isTracing) { viewModel.traceSvg() }
                                    .padding(vertical = 14.dp),
                                style = TextStyle(
                                    fontSize = dims.ButtonTextSize,
                                    fontWeight = FontWeight.Medium,
                                    color = if (state.isTracing) tokens.textDisabled else tokens.accent,
                                ),
                            )
                            SmartisanIconButton(
                                kind = SmartisanIconKind.TUNE,
                                tooltip = stringResource(R.string.tooltip_svg_params),
                                onClick = { showSvgParamsSheet = true },
                            )
                        }
                    }
                    SmartisanGroupRow(groupPositionOf(vectorIndex++, vectorRows)) {
                        TextRow(
                            text = stringResource(R.string.boundary_svg),
                            color = tokens.textSecondary,
                        )
                    }
                    if (svgResult != null) {
                        SmartisanGroupRow(groupPositionOf(vectorIndex++, vectorRows)) {
                            TextRow(
                                text = stringResource(R.string.workbench_trace_success, svgResult.pathCount, svgResult.colorCount),
                                color = tokens.accent,
                                mono = true,
                            )
                        }
                        SmartisanGroupRow(groupPositionOf(vectorIndex, vectorRows)) {
                            val snippet = state.svgText.orEmpty().take(260) +
                                if (state.svgText.orEmpty().length > 260) "…" else ""
                            TextRow(
                                text = snippet,
                                color = tokens.textTertiary,
                                mono = true,
                                fontSize = 10.sp,
                            )
                        }
                    }

                    // 保存与分享：组内行（提示 / 边界 / 保存操作）
                    SmartisanSectionTitle(stringResource(R.string.workbench_section_save))
                    val warning = state.warning
                    val error = state.error
                    val saveRows = 2 + (if (warning != null) 1 else 0) + (if (error != null) 1 else 0)
                    var saveIndex = 0
                    if (warning != null) {
                        SmartisanGroupRow(groupPositionOf(saveIndex++, saveRows)) {
                            TextRow(text = warning, color = tokens.red)
                        }
                    }
                    if (error != null) {
                        SmartisanGroupRow(groupPositionOf(saveIndex++, saveRows)) {
                            TextRow(text = errorText(error), color = tokens.red)
                        }
                    }
                    SmartisanGroupRow(groupPositionOf(saveIndex++, saveRows)) {
                        TextRow(
                            text = stringResource(R.string.boundary_offline),
                            color = tokens.textSecondary,
                            fontSize = 11.sp,
                        )
                    }
                    ActionRow(
                        position = groupPositionOf(saveIndex, saveRows),
                        text = stringResource(R.string.workbench_save_icon),
                        color = tokens.accent,
                        onClick = { showExportSheet = true },
                    )
                    Spacer(Modifier.height(16.dp))
                }
            }
        }
        }
    }

    if (showFullscreen) {
        SmartisanFullscreenPreview(
            bitmap = enhancedBitmap ?: originalBitmap,
            description = stringResource(R.string.tooltip_fullscreen),
            onDismiss = { showFullscreen = false },
        )
    }

    SvgParamsSheet(
        visible = showSvgParamsSheet,
        state = state,
        onDismiss = { showSvgParamsSheet = false },
        onUpdate = viewModel::updateSvgParams,
    )

    ExportSheet(
        visible = showExportSheet,
        format = state.params.format,
        sizeText = stringResource(
            R.string.workbench_size_text,
            state.enhanced?.width ?: 512,
            state.enhanced?.height ?: 512,
        ),
        estimatedBytes = state.svgText?.toByteArray(Charsets.UTF_8)?.size?.toLong(),
        exportRepository = exportRepository,
        onPrepare = { target ->
            if (state.params.format == OutputFormat.SVG) {
                viewModel.ensureSvgTraced()
            }
            viewModel.prepareExport(state.params.format, target)
        },
        onDismiss = { showExportSheet = false },
    )
}

/** 组内滑块行：标题 + 当前值 + 滑块，行高 ≥60dp。 */
@Composable
private fun SliderParamRow(
    position: GroupPosition,
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
) {
    val tokens = LocalSmartisanTokens.current
    val dims = LocalSmartisanDims.current
    SmartisanGroupRow(position) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = dims.RowMinHeight)
                .padding(horizontal = 18.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.Center,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SmartisanText(
                    text = label,
                    style = TextStyle(fontSize = 13.5.sp, color = tokens.textSecondary),
                )
                Spacer(Modifier.weight(1f))
                SmartisanText(
                    text = valueText,
                    style = TextStyle(
                        fontSize = 13.5.sp,
                        color = tokens.textSecondary,
                        fontFamily = FontFamily.Monospace,
                    ),
                )
            }
            SmartisanSlider(
                value = value,
                onValueChange = onValueChange,
                valueRange = range,
            )
        }
    }
}

/** 组内整宽文字操作行（无阴影按钮，行高 ≥60dp）。 */
@Composable
private fun ActionRow(
    position: GroupPosition,
    text: String,
    color: Color,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val tokens = LocalSmartisanTokens.current
    val dims = LocalSmartisanDims.current
    SmartisanGroupRow(position) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = dims.RowMinHeight)
                .clickable(enabled = enabled) { onClick() }
                .padding(horizontal = 18.dp, vertical = 14.dp),
            contentAlignment = Alignment.Center,
        ) {
            SmartisanText(
                text = text,
                style = TextStyle(
                    fontSize = dims.ButtonTextSize,
                    fontWeight = FontWeight.Medium,
                    color = if (enabled) color else tokens.textDisabled,
                ),
            )
        }
    }
}

/** 组内说明文字行。 */
@Composable
private fun TextRow(
    text: String,
    color: Color,
    mono: Boolean = false,
    fontSize: androidx.compose.ui.unit.TextUnit = 12.sp,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 44.dp)
            .padding(horizontal = 18.dp, vertical = 10.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        SmartisanText(
            text = text,
            marquee = false,
            style = TextStyle(
                fontSize = fontSize,
                color = color,
                fontFamily = if (mono) FontFamily.Monospace else FontFamily.SansSerif,
                lineHeight = (fontSize.value * 1.5f).sp,
            ),
        )
    }
}

@Composable
private fun densityText(meta: IconMeta): String = when (val density = meta.density) {
    is FieldValue.Available -> stringResource(R.string.workbench_density_format, density.value)
    is FieldValue.Unavailable -> stringResource(R.string.workbench_density_unknown)
}

@Composable
private fun sourceTypeText(type: IconSourceType): String = when (type) {
    IconSourceType.NORMAL -> stringResource(R.string.workbench_source_normal)
    IconSourceType.ADAPTIVE -> stringResource(R.string.workbench_source_adaptive)
}

@Composable
private fun errorText(error: AppError): String = when {
    error is AppError.OutOfMemory -> stringResource(R.string.workbench_oom)
    error.userMessage == AppError.SVG_TIMEOUT_MESSAGE -> stringResource(R.string.workbench_trace_timeout)
    error is AppError.Cancelled -> stringResource(R.string.workbench_trace_cancelled)
    else -> error.userMessage
}

@Composable
private fun SvgParamsSheet(
    visible: Boolean,
    state: com.applens.viewmodel.WorkbenchUiState,
    onDismiss: () -> Unit,
    onUpdate: ((com.applens.core.model.SvgTraceParams) -> com.applens.core.model.SvgTraceParams) -> Unit,
) {
    val tokens = LocalSmartisanTokens.current
    val p = state.svgParams
    SmartisanAnimatedSheet(visible = visible, onDismiss = onDismiss) {
        SmartisanText(
            text = stringResource(R.string.workbench_trace_params),
            style = TextStyle(fontSize = 17.sp, fontWeight = FontWeight.Bold, color = tokens.textEmphasis),
        )
        Spacer(Modifier.height(8.dp))
        SmartisanText(text = "${stringResource(R.string.workbench_trace_max_colors)} ${p.maxColors}", style = TextStyle(fontSize = 12.sp, color = tokens.textSecondary))
        SmartisanSlider(value = p.maxColors.toFloat(), onValueChange = { v -> onUpdate { it.copy(maxColors = v.toInt().coerceIn(2, 32)) } }, valueRange = 2f..32f)
        SmartisanText(text = "${stringResource(R.string.workbench_trace_threshold)} ${p.threshold}", style = TextStyle(fontSize = 12.sp, color = tokens.textSecondary))
        SmartisanSlider(value = p.threshold.toFloat(), onValueChange = { v -> onUpdate { it.copy(threshold = v.toInt().coerceIn(64, 192)) } }, valueRange = 64f..192f)
        SmartisanText(text = "${stringResource(R.string.workbench_trace_min_region)} ${p.minRegionPixels}", style = TextStyle(fontSize = 12.sp, color = tokens.textSecondary))
        SmartisanSlider(value = p.minRegionPixels.toFloat(), onValueChange = { v -> onUpdate { it.copy(minRegionPixels = v.toInt().coerceIn(1, 128)) } }, valueRange = 1f..128f)
        SmartisanText(text = "${stringResource(R.string.workbench_trace_epsilon)} ${"%.1f".format(p.simplifyEpsilon)}", style = TextStyle(fontSize = 12.sp, color = tokens.textSecondary))
        SmartisanSlider(value = p.simplifyEpsilon, onValueChange = { v -> onUpdate { it.copy(simplifyEpsilon = v) } }, valueRange = 0f..4f)
        Spacer(Modifier.height(10.dp))
        SmartisanButton(text = stringResource(R.string.common_ok), onClick = onDismiss, modifier = Modifier.fillMaxWidth())
    }
}

/**
 * 工作台应用选择器（R8 排版）：搜索框 → 分段（8dp）→ 分组标题「选择应用」→ 应用列表卡片（64dp 行，与「应用洞察」一致）。
 * 行复用 [AppListRow]：42dp 图标 + 名称/包名 + ABI 徽章（安装包 ABI 按行懒解析）。
 * 数据复用 [AppListViewModel] 的已加载/已扫描结果（安装包仅在未扫描时触发一次扫描）。
 */
@Composable
private fun WorkbenchPicker(
    listState: AppListUiState,
    appListViewModel: AppListViewModel,
    pickerTab: Int,
    onTabChange: (Int) -> Unit,
    query: String,
    onQueryChange: (String) -> Unit,
    scrollState: LazyListState,
    onPickInstalled: (AppInfo) -> Unit,
    onPickArchive: (ArchiveSummary) -> Unit,
    onGoToApps: () -> Unit,
) {
    val tokens = LocalSmartisanTokens.current
    val dims = LocalSmartisanDims.current
    val key = query.trim()
    val apps = remember(listState.installedApps, key) {
        listState.installedApps.filter { app ->
            key.isEmpty() ||
                app.packageName.contains(key, ignoreCase = true) ||
                (app.basic.valueOrNull()?.appName?.valueOrNull()?.contains(key, ignoreCase = true) == true)
        }.sortedWith(
            compareBy(String.CASE_INSENSITIVE_ORDER) { app ->
                app.basic.valueOrNull()?.appName?.valueOrNull() ?: app.packageName
            }
        )
    }
    val archives = remember(listState.archiveItems, key) {
        listState.archiveItems.filter { item ->
            key.isEmpty() ||
                item.packageName.contains(key, ignoreCase = true) ||
                item.appName.contains(key, ignoreCase = true)
        }.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.appName })
    }
    LazyColumn(state = scrollState, modifier = Modifier.fillMaxSize()) {
        item(key = "picker-top") {
            Spacer(Modifier.height(dims.SectionTitleTop))
            SmartisanSearchField(
                value = query,
                placeholder = stringResource(R.string.common_search_hint),
                onValueChange = onQueryChange,
                onClear = { onQueryChange("") },
            )
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = dims.CardEdgeMargin),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SmartisanSegmentedControl(
                    options = listOf(
                        stringResource(R.string.workbench_picker_installed),
                        stringResource(R.string.workbench_picker_archive),
                    ),
                    selectedIndex = pickerTab,
                    onSelect = onTabChange,
                    modifier = Modifier.weight(1f),
                )
            }
            // 分组标题移到列表卡片正上方（自带 上 7dp / 下 7dp / 左 18dp，与「应用洞察」分组标题节奏一致）
            SmartisanSectionTitle(stringResource(R.string.workbench_pick_title))
        }
        if (pickerTab == 0) {
            if (apps.isEmpty()) {
                item(key = "picker-apps-empty") {
                    SmartisanText(
                        text = stringResource(R.string.workbench_picker_empty),
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 24.dp),
                        style = TextStyle(fontSize = 14.sp, color = tokens.textSecondary),
                    )
                }
            } else {
                itemsIndexed(apps, key = { _, app -> "pick-app-${app.packageName}" }) { index, app ->
                    val basic = app.basic.valueOrNull()
                    val appName = basic?.appName?.valueOrNull() ?: app.packageName
                    val drawable = rememberAppIcon(app.packageName)
                    AppListRow(
                        name = appName,
                        packageName = app.packageName,
                        abiLabel = AppListFormat.abiLabel(basic?.primaryAbi?.valueOrNull()),
                        primary = AppListFormat.versionLabel(basic?.versionName?.valueOrNull()),
                        position = groupPositionOf(index, apps.size),
                        leading = { AppIconView(drawable) },
                        onClick = { onPickInstalled(app) },
                    )
                }
            }
        } else {
            if (!listState.archivePermissionGranted) {
                item(key = "picker-archive-permission") {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        SmartisanText(
                            text = stringResource(R.string.list_archive_permission_required),
                            style = TextStyle(fontSize = 14.sp, color = tokens.listSubtitle, lineHeight = 20.sp),
                        )
                        Spacer(Modifier.height(6.dp))
                        SmartisanText(
                            text = stringResource(R.string.workbench_picker_archive_hint),
                            style = TextStyle(fontSize = 12.sp, color = tokens.textSecondary, lineHeight = 18.sp),
                        )
                        Spacer(Modifier.height(10.dp))
                        SmartisanText(
                            text = stringResource(R.string.workbench_go_apps),
                            modifier = Modifier
                                .clickable { onGoToApps() }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Medium, color = tokens.accent),
                        )
                    }
                }
            } else if (listState.archiveScanning || !listState.archiveScanned) {
                item(key = "picker-archive-scanning") {
                    SmartisanText(
                        text = stringResource(R.string.list_archive_scanning),
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 24.dp),
                        style = TextStyle(fontSize = 14.sp, color = tokens.textSecondary),
                    )
                }
            } else if (archives.isEmpty()) {
                item(key = "picker-archive-empty") {
                    SmartisanText(
                        text = stringResource(R.string.list_archive_not_found),
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 24.dp),
                        style = TextStyle(fontSize = 14.sp, color = tokens.textSecondary),
                    )
                }
            } else {
                itemsIndexed(archives, key = { _, item -> "pick-apk-${item.apkPath}" }) { index, item ->
                    PickerArchiveRow(
                        item = item,
                        position = groupPositionOf(index, archives.size),
                        appListViewModel = appListViewModel,
                        onClick = { onPickArchive(item) },
                    )
                }
            }
        }
        item(key = "picker-bottom") { Spacer(Modifier.height(dims.ListBottomPadding)) }
    }
}

/** 选择器里的「安装包」行：与「应用洞察」列表同版式（图标/ABI 按行懒加载）。 */
@Composable
private fun PickerArchiveRow(
    item: ArchiveSummary,
    position: GroupPosition,
    appListViewModel: AppListViewModel,
    onClick: () -> Unit,
) {
    val tokens = LocalSmartisanTokens.current
    val dims = LocalSmartisanDims.current
    val iconBitmap by produceState<ImageBitmap?>(initialValue = null, key1 = item.apkPath) {
        value = appListViewModel.loadArchiveIcon(item.apkPath)?.let { BitmapBridge.toBitmap(it).asImageBitmap() }
    }
    val abi by produceState<String?>(initialValue = item.abi, key1 = item.apkPath) {
        value = item.abi ?: appListViewModel.loadArchiveAbi(item.apkPath)
    }
    AppListRow(
        name = item.appName,
        packageName = item.packageName,
        abiLabel = AppListFormat.abiLabel(abi),
        primary = AppListFormat.versionLabel(item.versionName),
        position = position,
        leading = {
            val bitmap = iconBitmap
            if (bitmap != null) {
                Image(
                    bitmap = bitmap,
                    contentDescription = item.appName,
                    modifier = Modifier.size(dims.AppRowIconSize),
                )
            } else {
                SmartisanIcon(
                    kind = SmartisanIconKind.ANDROID,
                    tint = tokens.textTertiary,
                    modifier = Modifier.size(dims.AppRowIconSize),
                )
            }
        },
        onClick = onClick,
    )
}
