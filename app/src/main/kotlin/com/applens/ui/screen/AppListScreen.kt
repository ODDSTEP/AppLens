package com.applens.ui.screen

import android.Manifest
import android.graphics.BlurMaskFilter
import android.graphics.Paint
import android.graphics.RectF
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.applens.R
import com.applens.core.model.AppFilter
import com.applens.core.model.AppInfo
import com.applens.core.model.AppListFormat
import com.applens.core.model.AppSorting
import com.applens.core.model.valueOrNull
import com.applens.data.bridge.BitmapBridge
import com.applens.data.source.ArchiveSummary
import com.applens.ui.components.AppIconView
import com.applens.ui.components.AppListRow
import com.applens.ui.components.AppMessageOverlay
import com.applens.ui.components.GroupPosition
import com.applens.ui.components.SmartisanButton
import com.applens.ui.components.SmartisanCenterDialog
import com.applens.ui.components.SmartisanIcon
import com.applens.ui.components.SmartisanIconButton
import com.applens.ui.components.SmartisanIconKind
import com.applens.ui.components.SmartisanSearchField
import com.applens.ui.components.SmartisanSectionTitle
import com.applens.ui.components.SmartisanSegmentedControl
import com.applens.ui.components.SmartisanTopBar
import com.applens.ui.components.appListMetrics
import com.applens.ui.components.groupPositionOf
import com.applens.ui.components.rememberAppIcon
import com.applens.ui.components.rememberCopyText
import com.applens.ui.components.verticalStripeBackground
import com.applens.ui.theme.LocalSmartisanDims
import com.applens.ui.theme.LocalSmartisanTokens
import com.applens.update.PackageActionRunner
import com.applens.util.AppLogger
import com.applens.util.PermissionHelper
import com.applens.viewmodel.AppListUiState
import com.applens.viewmodel.AppListViewModel
import com.applens.viewmodel.InstallConfirmState
import com.applens.ui.components.SmartisanText
import kotlinx.coroutines.delay

/** P1 应用列表页（R3）：搜索、四段筛选、排序浮层、自动扫描本机安装包（权限引导 + 重新扫描 + 手动兜底）。 */
@Composable
fun AppListScreen(
    viewModel: AppListViewModel,
    onOpenDetail: (String, String?) -> Unit,
    onToggleTheme: () -> Unit,
    onHelp: () -> Unit,
    isDark: Boolean,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    // R8.1（P3-7）：跳系统设置前清焦点，避免搜索框聚焦在返回时被 bringIntoView 拉动列表
    val focusManager = LocalFocusManager.current
    val tokens = LocalSmartisanTokens.current
    val dims = LocalSmartisanDims.current
    val visible = remember { PermissionHelper.isAppListVisible(context) }
    val copyText = rememberCopyText()
    val listState = rememberLazyListState()
    val archivePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty()) viewModel.importArchives(uris)
    }
    val legacyPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) viewModel.onArchiveTabEntered()
    }

    fun requestArchiveAccess() {
        AppLogger.i("APP_LIST_UI", "请求安装包扫描权限 sdk=${Build.VERSION.SDK_INT}")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            focusManager.clearFocus()
            PermissionHelper.openAllFilesAccessSettings(context)
        } else {
            legacyPermissionLauncher.launch(Manifest.permission.READ_EXTERNAL_STORAGE)
        }
    }

    LaunchedEffect(listState.isScrollInProgress) {
        if (listState.isScrollInProgress) viewModel.dismissSort()
    }
    LaunchedEffect(state.filter) {
        if (state.filter == AppFilter.ARCHIVE) viewModel.onArchiveTabEntered()
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                // 退到后台：期间系统内可能发生卸载/安装，回来时列表必须重载（1.2.7 D-32-1）
                Lifecycle.Event.ON_PAUSE -> viewModel.markInstalledAppsStale()
                Lifecycle.Event.ON_RESUME -> {
                    // 1.2.7：任何 ON_RESUME 都复核安装结果并清理 install_staging（ARCH §3.5）
                    // 并在列表可能已过期时重载「已安装应用」列表（D-32-1）
                    viewModel.onAppResumed(context)
                    if (viewModel.uiState.value.filter == AppFilter.ARCHIVE) viewModel.onArchiveTabEntered()
                }
                else -> {}
            }
        }
        // 先标记「列表可能已过期」，再注册观察者：注册时若已 RESUMED 会同步派发 ON_RESUME，
        // 顺序颠倒会导致本次返回的重载被漏掉。
        viewModel.onListScreenEntered()
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    // 1.2.7：安装结果浮窗 4 秒自动消失
    LaunchedEffect(state.actionMessage) {
        if (state.actionMessage != null) {
            delay(4000L)
            viewModel.consumeActionMessage()
        }
    }
    // 1.2.7：授权引导「去设置」跳转失败提示（每次进入 NeedPermission 态时复位）
    var unknownSourcesOpenFailed by remember { mutableStateOf(false) }
    LaunchedEffect(state.installConfirm) {
        if (state.installConfirm == InstallConfirmState.NeedPermission) unknownSourcesOpenFailed = false
    }

    Box(modifier = Modifier.fillMaxSize()) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(tokens.page)
            .verticalStripeBackground(),
    ) {
        SmartisanTopBar(
            title = stringResource(R.string.list_title),
            onToggleTheme = onToggleTheme,
            onHelp = onHelp,
            isDark = isDark,
            themeTooltip = stringResource(R.string.tooltip_theme),
            helpTooltip = stringResource(R.string.tooltip_help),
        )
        LazyColumn(state = listState, modifier = Modifier.fillMaxSize()) {
            item(key = "search") {
                Spacer(Modifier.height(7.dp))
                SmartisanSearchField(
                    value = state.query,
                    placeholder = stringResource(R.string.common_search_hint),
                    onValueChange = viewModel::setQuery,
                    onClear = { viewModel.setQuery("") },
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = dims.CardEdgeMargin),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val filterLabels = listOf(
                        stringResource(R.string.list_filter_all),
                        stringResource(R.string.list_filter_user),
                        stringResource(R.string.list_filter_system),
                        stringResource(R.string.list_filter_archive),
                    )
                    SmartisanSegmentedControl(
                        options = filterLabels,
                        selectedIndex = state.filter.ordinal,
                        onSelect = { index -> viewModel.setFilter(AppFilter.values()[index]) },
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(4.dp))
                    SortAnchor(
                        state = state,
                        onToggle = viewModel::toggleSortOpen,
                        onDismiss = viewModel::dismissSort,
                        onSelect = viewModel::selectSortKey,
                    )
                }
            }

            if (!visible) {
                item(key = "permission") {
                    Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 16.dp)) {
                        SmartisanText(
                            text = stringResource(R.string.list_permission_limited),
                            style = TextStyle(fontSize = 14.sp, color = tokens.listSubtitle, lineHeight = 20.sp),
                        )
                        Spacer(Modifier.height(10.dp))
                        SmartisanText(
                            text = stringResource(R.string.list_permission_settings),
                            modifier = Modifier
                                .clickable {
                                    focusManager.clearFocus()
                                    PermissionHelper.openAppDetailsSettings(context)
                                }
                                .padding(vertical = 8.dp),
                            style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Medium, color = tokens.accent),
                        )
                    }
                }
            } else if (state.isLoading) {
                item(key = "loading") {
                    SmartisanText(
                        text = stringResource(R.string.common_loading),
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
                        style = TextStyle(fontSize = 14.sp, color = tokens.textSecondary),
                    )
                }
            } else if (state.error != null) {
                item(key = "error") {
                    Column(Modifier.padding(horizontal = 18.dp, vertical = 16.dp)) {
                        SmartisanText(
                            text = stringResource(R.string.list_load_error),
                            style = TextStyle(fontSize = 14.sp, color = tokens.red),
                        )
                        Spacer(Modifier.height(8.dp))
                        SmartisanButton(text = stringResource(R.string.common_retry), onClick = viewModel::load)
                    }
                }
            } else if (state.filter == AppFilter.ARCHIVE) {
                archiveLazySection(
                    state = state,
                    viewModel = viewModel,
                    onPick = { archivePicker.launch(arrayOf("*/*")) },
                    onRequestPermission = { requestArchiveAccess() },
                    onOpenDetail = onOpenDetail,
                    onCopyText = copyText,
                )
            } else {
                installedLazySection(
                    state = state,
                    onOpenDetail = onOpenDetail,
                    onCopyText = copyText,
                )
            }
            item(key = "bottom") { Spacer(Modifier.height(dims.ListBottomPadding)) }
        }
    }
    // 1.2.7 根层底部消息浮窗（安装结果反馈，4 秒）
    AppMessageOverlay(message = state.actionMessage, isError = state.actionMessageIsError)
    }

    // 1.2.7 安装确认弹窗（加载 / 字段 / 失败三态）与未授权引导弹窗（REQ-008~011）
    when (val confirm = state.installConfirm) {
        InstallConfirmState.Hidden -> {}
        InstallConfirmState.Loading -> InstallConfirmDialog(
            confirm = confirm,
            viewModel = viewModel,
            copyText = copyText,
            onDismiss = viewModel::dismissInstallConfirm,
            onContinue = { viewModel.requestInstall(context) },
            onGoSettings = {
                val opened = PackageActionRunner.openUnknownSourcesSettings(context)
                AppLogger.i("APP_LIST_UI", "跳转允许安装未知应用设置 opened=$opened")
                if (!opened) unknownSourcesOpenFailed = true
            },
            goSettingsFailed = unknownSourcesOpenFailed,
        )
        is InstallConfirmState.Ready -> InstallConfirmDialog(
            confirm = confirm,
            viewModel = viewModel,
            copyText = copyText,
            onDismiss = viewModel::dismissInstallConfirm,
            onContinue = {
                AppLogger.i("APP_LIST_UI", "点击继续安装 pkg=${confirm.summary.packageName}")
                viewModel.requestInstall(context)
            },
            onGoSettings = {
                val opened = PackageActionRunner.openUnknownSourcesSettings(context)
                AppLogger.i("APP_LIST_UI", "跳转允许安装未知应用设置 opened=$opened")
                if (!opened) unknownSourcesOpenFailed = true
            },
            goSettingsFailed = unknownSourcesOpenFailed,
        )
        is InstallConfirmState.Failed -> InstallConfirmDialog(
            confirm = confirm,
            viewModel = viewModel,
            copyText = copyText,
            onDismiss = viewModel::dismissInstallConfirm,
            onContinue = { viewModel.requestInstall(context) },
            onGoSettings = {
                val opened = PackageActionRunner.openUnknownSourcesSettings(context)
                if (!opened) unknownSourcesOpenFailed = true
            },
            goSettingsFailed = unknownSourcesOpenFailed,
        )
        InstallConfirmState.NeedPermission -> InstallConfirmDialog(
            confirm = confirm,
            viewModel = viewModel,
            copyText = copyText,
            onDismiss = viewModel::dismissInstallConfirm,
            onContinue = { viewModel.requestInstall(context) },
            onGoSettings = {
                val opened = PackageActionRunner.openUnknownSourcesSettings(context)
                AppLogger.i("APP_LIST_UI", "授权引导去设置 opened=$opened")
                if (!opened) unknownSourcesOpenFailed = true
            },
            goSettingsFailed = unknownSourcesOpenFailed,
        )
    }
}

/** 顶部右侧排序按钮 + 浮层（非 Material DropdownMenu；极淡底阴影）。 */
@Composable
private fun SortAnchor(
    state: AppListUiState,
    onToggle: () -> Unit,
    onDismiss: () -> Unit,
    onSelect: (Int) -> Unit,
) {
    val tokens = LocalSmartisanTokens.current
    val dims = LocalSmartisanDims.current
    val offsetY = with(LocalDensity.current) {
        (dims.IconHotspot + dims.SortPopupOffsetY).roundToPx()
    }
    Box {
        SmartisanIconButton(
            kind = SmartisanIconKind.SORT,
            tooltip = stringResource(R.string.tooltip_sort),
            onClick = onToggle,
            tintOverride = if (state.sortOpen) tokens.accent else null,
        )
        if (state.sortOpen) {
            Popup(
                alignment = Alignment.TopEnd,
                offset = IntOffset(0, offsetY),
                onDismissRequest = onDismiss,
                properties = PopupProperties(
                    focusable = true,
                    dismissOnClickOutside = true,
                    dismissOnBackPress = true,
                ),
            ) {
                SortPopup(
                    sortKey = state.sortKey,
                    ascending = state.sortAscending,
                    onSelect = onSelect,
                )
            }
        }
    }
}

@Composable
private fun SortPopup(
    sortKey: Int,
    ascending: Boolean,
    onSelect: (Int) -> Unit,
) {
    val tokens = LocalSmartisanTokens.current
    val dims = LocalSmartisanDims.current
    val shape = RoundedCornerShape(dims.SortPopupCorner)
    val items = listOf(
        AppSorting.KEY_NAME to stringResource(R.string.list_sort_name),
        AppSorting.KEY_UPDATE to stringResource(R.string.list_sort_update),
        AppSorting.KEY_SIZE to stringResource(R.string.list_sort_size),
    )
    Column(
        modifier = Modifier
            .width(dims.SortPopupWidth)
            .drawBottomOnlyShadow(tokens.shadow, dims.SortPopupVerticalPadding * 2)
            .clip(shape)
            .background(tokens.card)
            .border(dims.CardBorder, tokens.border, shape)
            .padding(vertical = dims.SortPopupVerticalPadding),
    ) {
        items.forEach { (key, label) ->
            val current = key == sortKey
            val arrow = if (current) {
                if (ascending) stringResource(R.string.sort_arrow_asc) else stringResource(R.string.sort_arrow_desc)
            } else {
                ""
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(dims.SortPopupRowHeight)
                    .clickable { onSelect(key) }
                    .padding(horizontal = dims.SortPopupHorizontalPadding),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SmartisanText(
                    text = if (arrow.isEmpty()) label else "$label $arrow",
                    style = TextStyle(
                        fontSize = 15.sp,
                        fontWeight = if (current) FontWeight.Medium else FontWeight.Normal,
                        color = if (current) tokens.accent else tokens.textPrimary,
                    ),
                )
                Spacer(Modifier.weight(1f))
                if (current) {
                    SmartisanIcon(
                        kind = SmartisanIconKind.CHECK,
                        tint = tokens.accent,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

/** 极淡底阴影（R4：与组卡片一致的 BlurMaskFilter 真实模糊，仅底部露出）。 */
private fun Modifier.drawBottomOnlyShadow(shadow: Color, height: Dp): Modifier = drawBehind {
    // API 26–27 硬件画布不支持 BlurMaskFilter：不画，浮层仍有 0.5dp 描边
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return@drawBehind
    val blur = 8.dp.toPx()
    val shift = 4.dp.toPx()
    val band = height.toPx()
    val spill = blur * 2f
    // R8：与 SortPopupCorner(10dp) 一致的阴影形状圆角
    val corner = 10.dp.toPx()
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = shadow.copy(alpha = minOf(shadow.alpha, 0.08f)).toArgb()
        maskFilter = BlurMaskFilter(blur, BlurMaskFilter.Blur.NORMAL)
    }
    val canvas = drawContext.canvas.nativeCanvas
    val save = canvas.save()
    // 上边界为 0：浮层圆角外侧的阴影沿圆角保留，浮层本体由后续 clip+background 覆盖
    canvas.clipRect(-spill, 0f, size.width + spill, size.height + band)
    canvas.drawRoundRect(RectF(0f, shift, size.width, size.height + shift), corner, corner, paint)
    canvas.restoreToCount(save)
}

/** 已安装应用分组（保持 LazyColumn 懒加载：逐行渲染，首/中/尾组位置）。 */
private fun LazyListScope.installedLazySection(
    state: AppListUiState,
    onOpenDetail: (String, String?) -> Unit,
    onCopyText: (String) -> Unit,
) {
    val groups: List<Pair<Int, List<AppInfo>>> = when (state.filter) {
        AppFilter.USER -> listOf(R.string.list_section_user_apps to state.userApps)
        AppFilter.SYSTEM -> listOf(R.string.list_section_system_apps to state.systemApps)
        else -> listOf(
            R.string.list_section_user_apps to state.userApps,
            R.string.list_section_system_apps to state.systemApps,
        )
    }
    val nonEmpty = groups.filter { it.second.isNotEmpty() }
    if (nonEmpty.isEmpty()) {
        item(key = "empty-installed") {
            val tokens = LocalSmartisanTokens.current
            val textRes = if (state.query.isNotEmpty()) R.string.list_empty_search else R.string.list_empty_apps
            SmartisanText(
                text = stringResource(textRes),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 24.dp),
                style = TextStyle(fontSize = 14.sp, color = tokens.textSecondary),
            )
        }
        return
    }
    nonEmpty.forEach { (titleRes, apps) ->
        item(key = "title-$titleRes") {
            SmartisanSectionTitle(stringResource(titleRes))
        }
        itemsIndexed(apps, key = { _, app -> "app-$titleRes-${app.packageName}" }) { index, app ->
            InstalledAppRow(
                app = app,
                sortKey = state.sortKey,
                position = groupPositionOf(index, apps.size),
                onClick = {
                    AppLogger.i("APP_LIST_UI", "点击已安装应用打开详情 packageName=${app.packageName}")
                    onOpenDetail(app.packageName, null)
                },
                // R7-A：应用洞察只做查看信息，长按仅复制包名（不再有跳工作台入口）
                onLongClick = { onCopyText(app.packageName) },
            )
        }
    }
}

/** 安装包分组（R3）：扫描状态行 → 权限引导 → 空态 → 逐行组卡片 → 手选兜底。 */
private fun LazyListScope.archiveLazySection(
    state: AppListUiState,
    viewModel: AppListViewModel,
    onPick: () -> Unit,
    onRequestPermission: () -> Unit,
    onOpenDetail: (String, String?) -> Unit,
    onCopyText: (String) -> Unit,
) {
    item(key = "archive-toolbar") {
        val tokens = LocalSmartisanTokens.current
        val dims = LocalSmartisanDims.current
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                // 底部不留 padding：紧随其后的组标题自带 top=7dp，避免叠加成 11dp
                .padding(start = 18.dp, end = 18.dp, top = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val statusText = if (!state.archivePermissionGranted) {
                ""
            } else {
                when {
                    state.archiveScanning -> stringResource(R.string.list_archive_scanning)
                    state.archiveScanned -> stringResource(R.string.list_archive_scanned_count, state.archiveItems.size)
                    else -> ""
                }
            }
            SmartisanText(
                text = statusText,
                style = TextStyle(fontSize = dims.ListRowSubtitleSize, color = tokens.listSubtitle),
            )
            Spacer(Modifier.weight(1f))
            if (state.archivePermissionGranted) {
                SmartisanText(
                    text = stringResource(R.string.list_archive_rescan),
                    modifier = Modifier
                        .clickable(enabled = !state.archiveScanning) { viewModel.rescanArchives() }
                        .padding(horizontal = 4.dp, vertical = 6.dp),
                    style = TextStyle(
                        fontSize = dims.SettingsValueSize,
                        fontWeight = FontWeight.Medium,
                        color = if (state.archiveScanning) tokens.textDisabled else tokens.accent,
                    ),
                )
            }
        }
        if (state.isImporting) {
            SmartisanText(
                text = stringResource(R.string.list_archive_importing),
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 2.dp),
                style = TextStyle(fontSize = 12.sp, color = tokens.textSecondary),
            )
        }
        state.archiveMessage?.let { message ->
            if (message.skippedCount > 0) {
                SmartisanText(
                    text = stringResource(R.string.list_archive_skipped_parse_format, message.skippedCount),
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 2.dp),
                    style = TextStyle(fontSize = 12.sp, color = tokens.red),
                )
            }
            if (message.truncated) {
                SmartisanText(
                    text = stringResource(R.string.list_archive_truncated),
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 2.dp),
                    style = TextStyle(fontSize = 12.sp, color = tokens.textSecondary),
                )
            }
        }
        state.importNotice?.let { notice ->
            val text = when {
                notice.skippedCount > 0 && notice.importedCount > 0 ->
                    stringResource(R.string.list_archive_manual_partial_format, notice.importedCount, notice.skippedCount)
                notice.skippedCount > 0 -> stringResource(R.string.list_archive_skipped_format, notice.skippedCount)
                else -> stringResource(R.string.list_archive_imported_format, notice.importedCount)
            }
            SmartisanText(
                text = text,
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 2.dp),
                style = TextStyle(fontSize = 12.sp, color = if (notice.skippedCount > 0) tokens.red else tokens.accent),
            )
        }
    }

    if (!state.archivePermissionGranted) {
        item(key = "archive-permission") {
            val tokens = LocalSmartisanTokens.current
            val dims = LocalSmartisanDims.current
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                SmartisanText(
                    text = stringResource(R.string.list_archive_permission_required),
                    style = TextStyle(fontSize = 14.sp, color = tokens.listSubtitle, lineHeight = 20.sp),
                )
                Spacer(Modifier.height(10.dp))
                SmartisanText(
                    text = stringResource(R.string.list_archive_grant_permission),
                    modifier = Modifier
                        .clickable { onRequestPermission() }
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    style = TextStyle(
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = tokens.accent,
                    ),
                )
                Spacer(Modifier.height(4.dp))
                SmartisanText(
                    text = stringResource(R.string.list_select_apk),
                    modifier = Modifier
                        .clickable { onPick() }
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    style = TextStyle(fontSize = dims.ListRowSubtitleSize, color = tokens.textSecondary),
                )
            }
        }
    }

    val archives = state.visibleArchives
    if (archives.isEmpty()) {
        if (state.archivePermissionGranted && state.archiveScanned && !state.archiveScanning) {
            item(key = "archive-empty") {
                val tokens = LocalSmartisanTokens.current
                val dims = LocalSmartisanDims.current
                Column(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    SmartisanText(
                        text = stringResource(R.string.list_archive_not_found),
                        style = TextStyle(fontSize = 14.sp, color = tokens.textSecondary),
                    )
                    Spacer(Modifier.height(10.dp))
                    SmartisanText(
                        text = stringResource(R.string.list_archive_rescan),
                        modifier = Modifier
                            .clickable { viewModel.rescanArchives() }
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Medium, color = tokens.accent),
                    )
                    Spacer(Modifier.height(2.dp))
                    SmartisanText(
                        text = stringResource(R.string.list_select_apk),
                        modifier = Modifier
                            .clickable { onPick() }
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        style = TextStyle(fontSize = dims.ListRowSubtitleSize, color = tokens.textSecondary),
                    )
                }
            }
        }
        return
    }

    item(key = "archive-title") {
        SmartisanSectionTitle(stringResource(R.string.list_section_archives))
    }
    itemsIndexed(archives, key = { _, item -> "archive-${item.apkPath}" }) { index, item ->
        ArchiveRow(
            item = item,
            sortKey = state.sortKey,
            position = groupPositionOf(index, archives.size),
            viewModel = viewModel,
            onClick = {
                AppLogger.i("APP_LIST_UI", "点击安装包打开详情 packageName=${item.packageName} apkPath=${item.apkPath}")
                onOpenDetail(item.packageName, item.apkPath)
            },
            onLongClick = { onCopyText(item.apkPath) },
        )
    }
    if (state.archivePermissionGranted) {
        item(key = "archive-manual-footer") {
            val tokens = LocalSmartisanTokens.current
            val dims = LocalSmartisanDims.current
            Box(
                modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp),
                contentAlignment = Alignment.Center,
            ) {
                SmartisanText(
                    text = stringResource(R.string.list_select_apk),
                    modifier = Modifier
                        .clickable { onPick() }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    style = TextStyle(fontSize = dims.ListRowSubtitleSize, color = tokens.textSecondary),
                )
            }
        }
    }
}

@Composable
private fun InstalledAppRow(
    app: AppInfo,
    sortKey: Int,
    position: GroupPosition,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    val basic = app.basic.valueOrNull()
    val appName = basic?.appName?.valueOrNull() ?: app.packageName
    val version = basic?.versionName?.valueOrNull()
    val updateAt = app.install.valueOrNull()?.lastUpdateTime?.valueOrNull()
    val sizeBytes = app.data.valueOrNull()?.apkSize?.valueOrNull()
    val abi = AppListFormat.abiLabel(basic?.primaryAbi?.valueOrNull())
    val (primary, secondary) = appListMetrics(sortKey, version, updateAt, sizeBytes)
    val drawable = rememberAppIcon(app.packageName)
    AppListRow(
        name = appName,
        packageName = app.packageName,
        abiLabel = abi,
        primary = primary,
        secondary = secondary,
        position = position,
        leading = { AppIconView(drawable) },
        onClick = onClick,
        onLongClick = onLongClick,
    )
}

@Composable
private fun ArchiveRow(
    item: ArchiveSummary,
    sortKey: Int,
    position: GroupPosition,
    viewModel: AppListViewModel,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    val tokens = LocalSmartisanTokens.current
    val dims = LocalSmartisanDims.current
    // 图标进入视野才异步加载（produceState + LRU 缓存），扫描阶段不解码图标
    val iconBitmap by produceState<ImageBitmap?>(initialValue = null, key1 = item.apkPath) {
        value = viewModel.loadArchiveIcon(item.apkPath)?.let { BitmapBridge.toBitmap(it).asImageBitmap() }
    }
    // ABI 同样按行懒解析（zip 目录 lib/<abi>/，内部缓存）
    val abi by produceState<String?>(initialValue = item.abi, key1 = item.apkPath) {
        value = item.abi ?: viewModel.loadArchiveAbi(item.apkPath)
    }
    val (primary, secondary) = appListMetrics(sortKey, item.versionName, item.modifiedAt, item.sizeBytes)
    AppListRow(
        name = item.appName,
        packageName = item.packageName,
        abiLabel = AppListFormat.abiLabel(abi),
        primary = primary,
        secondary = secondary,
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
        onLongClick = onLongClick,
        // 1.2.7 行尾「安装」按钮（REQ-007）：位于行点击热区之外，点击不进详情页、长按不复制路径
        trailing = { active ->
            SmartisanText(
                text = stringResource(R.string.install_action),
                modifier = Modifier
                    .widthIn(min = 44.dp)
                    .heightIn(min = 32.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) {
                        AppLogger.i("APP_LIST_UI", "点击安装按钮 packageName=${item.packageName} apkPath=${item.apkPath}")
                        viewModel.openInstallConfirm(item.apkPath)
                    },
                style = TextStyle(
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (active) tokens.onAccent else tokens.accent,
                ),
            )
        },
    )
}

/**
 * 1.2.7 安装确认弹窗（REQ-008/009 + PRD §6.4）：按 InstallConfirmState 四态渲染。
 * Loading：正文「正在解析安装包信息…」、主按钮禁用；Ready：头部图标 + 应用名/包名/版本/签名 SHA-256(+MD5)/
 * 签名方案/大小/路径 七类信息齐全，信息不完整顶部红字标注；Failed：具体原因 + 主按钮禁用；
 * NeedPermission：说明 + 「去设置」，跳转失败给红字手动路径提示（REQ-011）。
 * 底部固定两行诚实说明：临时授权读取说明 + 「最终安装由系统安装器完成」。
 */
@Composable
private fun InstallConfirmDialog(
    confirm: InstallConfirmState,
    viewModel: AppListViewModel,
    copyText: (String) -> Unit,
    onDismiss: () -> Unit,
    onContinue: () -> Unit,
    onGoSettings: () -> Unit,
    goSettingsFailed: Boolean,
) {
    val tokens = LocalSmartisanTokens.current
    val dims = LocalSmartisanDims.current
    val cancelLabel = stringResource(R.string.install_dialog_cancel)
    val continueLabel = stringResource(R.string.install_dialog_continue)
    val (title, primaryEnabled) = when (confirm) {
        InstallConfirmState.NeedPermission ->
            stringResource(R.string.install_need_permission_title) to true
        else -> stringResource(R.string.install_dialog_title) to (confirm is InstallConfirmState.Ready)
    }
    SmartisanCenterDialog(
        visible = true,
        title = title,
        onDismiss = onDismiss,
        primaryText = if (confirm == InstallConfirmState.NeedPermission) {
            stringResource(R.string.install_need_permission_go_settings)
        } else {
            continueLabel
        },
        onPrimary = when (confirm) {
            InstallConfirmState.NeedPermission -> onGoSettings
            else -> onContinue
        },
        primaryEnabled = primaryEnabled,
        secondaryText = cancelLabel,
        onSecondary = onDismiss,
    ) {
        when (confirm) {
            InstallConfirmState.Loading -> {
                SmartisanText(
                    text = stringResource(R.string.install_dialog_parsing),
                    marquee = false,
                    style = TextStyle(fontSize = dims.CenterDialogBodySize, color = tokens.textSecondary),
                )
            }
            is InstallConfirmState.Failed -> {
                SmartisanText(
                    text = stringResource(R.string.install_dialog_parse_failed_format, confirm.reason),
                    marquee = false,
                    maxLines = 6,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Visible,
                    style = TextStyle(
                        fontSize = dims.CenterDialogBodySize,
                        color = tokens.red,
                        lineHeight = dims.CenterDialogBodyLineHeight,
                    ),
                )
            }
            InstallConfirmState.NeedPermission -> {
                SmartisanText(
                    text = stringResource(R.string.install_need_permission_body),
                    marquee = false,
                    maxLines = 6,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Visible,
                    style = TextStyle(
                        fontSize = dims.CenterDialogBodySize,
                        color = tokens.textPrimary,
                        lineHeight = dims.CenterDialogBodyLineHeight,
                    ),
                )
                if (goSettingsFailed) {
                    Spacer(Modifier.height(8.dp))
                    SmartisanText(
                        text = stringResource(R.string.install_unknown_sources_open_failed),
                        marquee = false,
                        maxLines = 6,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Visible,
                        style = TextStyle(fontSize = 11.sp, color = tokens.red, lineHeight = 16.sp),
                    )
                }
            }
            is InstallConfirmState.Ready -> ReadyInstallContent(
                summary = confirm.summary,
                viewModel = viewModel,
                copyText = copyText,
            )
            InstallConfirmState.Hidden -> {}
        }
    }
}

/** Ready 态正文：头部图标 + 七类字段 + 不完整标注 + 两行诚实说明（PRD §6.4）。 */
@Composable
private fun ReadyInstallContent(
    summary: com.applens.core.model.ApkSummaryInfo,
    viewModel: AppListViewModel,
    copyText: (String) -> Unit,
) {
    val tokens = LocalSmartisanTokens.current
    val dims = LocalSmartisanDims.current
    val iconBitmap by produceState<ImageBitmap?>(initialValue = null, key1 = summary.apkPath) {
        value = viewModel.loadArchiveIcon(summary.apkPath)?.let { BitmapBridge.toBitmap(it).asImageBitmap() }
    }
    if (!summary.isComplete) {
        SmartisanText(
            text = stringResource(R.string.install_dialog_incomplete_warning),
            marquee = false,
            style = TextStyle(fontSize = 11.sp, color = tokens.red),
        )
        Spacer(Modifier.height(8.dp))
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        val bitmap = iconBitmap
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = summary.appName,
                modifier = Modifier.size(dims.AppRowIconSize),
            )
        } else {
            SmartisanIcon(
                kind = SmartisanIconKind.ANDROID,
                tint = tokens.textTertiary,
                modifier = Modifier.size(dims.AppRowIconSize),
            )
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            SmartisanText(
                text = summary.appName
                    ?: stringResource(R.string.common_unavailable_format, stringResource(R.string.detail_label_app_name)),
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                style = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Medium, color = tokens.textEmphasis),
            )
            SmartisanText(
                text = summary.packageName
                    ?: stringResource(R.string.common_unavailable_format, stringResource(R.string.detail_label_package)),
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                style = TextStyle(
                    fontSize = dims.AppRowPackageSize,
                    fontFamily = FontFamily.Monospace,
                    color = tokens.textSecondary,
                ),
            )
            val versionLine = when {
                summary.versionName != null && summary.versionCode != null ->
                    stringResource(R.string.install_dialog_field_version_format, summary.versionName!!, summary.versionCode!!)
                summary.versionName != null -> summary.versionName!!
                else -> stringResource(R.string.common_none)
            }
            SmartisanText(
                text = versionLine,
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                style = TextStyle(fontSize = dims.ListRowSubtitleSize, color = tokens.textSecondary),
            )
        }
    }
    Spacer(Modifier.height(12.dp))
    // 签名 SHA-256（REQ-009 关键字段；读取失败如实显示，不用空白或猜测值）
    InstallField(
        label = stringResource(R.string.detail_label_sha256),
        value = summary.sha256Fingerprint
            ?: stringResource(R.string.install_dialog_signature_unreadable),
        valueColor = if (summary.sha256Fingerprint != null) tokens.textPrimary else tokens.red,
        mono = true,
        onClick = summary.sha256Fingerprint?.let { { copyText(it) } },
    )
    if (summary.md5Fingerprint != null) {
        InstallField(
            label = stringResource(R.string.detail_label_md5),
            value = summary.md5Fingerprint!!,
            mono = true,
            onClick = { copyText(summary.md5Fingerprint!!) },
        )
    }
    val schemeLabels = summary.signatureSchemes.joinToString(" + ").ifEmpty { stringResource(R.string.common_none) }
    InstallField(
        label = stringResource(R.string.detail_label_signature_scheme),
        value = stringResource(R.string.install_dialog_field_scheme_format, schemeLabels),
        mono = false,
    )
    InstallField(
        label = stringResource(R.string.detail_label_apk_size),
        value = stringResource(R.string.install_dialog_field_size_format, AppListFormat.formatSize(summary.sizeBytes)),
        mono = false,
    )
    InstallField(
        label = stringResource(R.string.detail_label_source_dir),
        value = stringResource(R.string.install_dialog_field_path_format, summary.sourcePath),
        mono = true,
        onClick = { copyText(summary.sourcePath) },
    )
    Spacer(Modifier.height(10.dp))
    SmartisanText(
        text = stringResource(R.string.install_dialog_grant_note),
        marquee = false,
        maxLines = 6,
        overflow = androidx.compose.ui.text.style.TextOverflow.Visible,
        style = TextStyle(fontSize = 11.sp, color = tokens.textSecondary, lineHeight = 16.sp),
    )
    Spacer(Modifier.height(4.dp))
    SmartisanText(
        text = stringResource(R.string.install_dialog_system_note),
        marquee = false,
        maxLines = 6,
        overflow = androidx.compose.ui.text.style.TextOverflow.Visible,
        style = TextStyle(fontSize = 11.sp, color = tokens.textSecondary, lineHeight = 16.sp),
    )
}

/** 弹窗内字段行（复用 InfoLine 语义）：标签 12sp 灰 + 值 13sp；onClick 非空时点击复制（REQ-020）。 */
@Composable
private fun InstallField(
    label: String,
    value: String,
    valueColor: Color = LocalSmartisanTokens.current.textPrimary,
    mono: Boolean,
    onClick: (() -> Unit)? = null,
) {
    val tokens = LocalSmartisanTokens.current
    val dims = LocalSmartisanDims.current
    val modifier = if (onClick != null) {
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(dims.ButtonCorner))
            .clickable { onClick() }
    } else {
        Modifier.fillMaxWidth()
    }
    Column(modifier.padding(vertical = 3.dp)) {
        SmartisanText(
            text = label,
            marquee = false,
            style = TextStyle(fontSize = 12.sp, color = tokens.textSecondary),
        )
        SmartisanText(
            text = value,
            marquee = false,
            maxLines = 3,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
            style = TextStyle(
                fontSize = dims.CenterDialogBodySize,
                color = valueColor,
                lineHeight = dims.CenterDialogBodyLineHeight,
                fontFamily = if (mono) FontFamily.Monospace else FontFamily.SansSerif,
            ),
        )
    }
}
