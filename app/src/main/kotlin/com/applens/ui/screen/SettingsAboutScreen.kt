package com.applens.ui.screen

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.applens.BuildConfig
import com.applens.R
import com.applens.ui.components.GroupPosition
import com.applens.ui.components.SmartisanGroupRow
import com.applens.ui.components.SmartisanIcon
import com.applens.ui.components.SmartisanIconKind
import com.applens.ui.components.SmartisanListRow
import com.applens.ui.components.SmartisanSectionTitle
import com.applens.ui.components.SmartisanCenterDialog
import com.applens.ui.components.SmartisanSwitch
import com.applens.ui.components.SmartisanTopBar
import com.applens.ui.components.groupPositionOf
import com.applens.ui.components.verticalStripeBackground
import com.applens.ui.theme.LocalSmartisanDims
import com.applens.ui.theme.LocalSmartisanTokens
import com.applens.update.UpdateChecker
import com.applens.update.UpdateState
import com.applens.update.UpdateViewModel
import com.applens.update.VersionHighlights
import com.applens.util.PermissionHelper
import com.applens.viewmodel.CrashExportResult
import com.applens.viewmodel.SettingsViewModel
import kotlinx.coroutines.launch
import com.applens.ui.components.SmartisanText

/** 设置页内部页面：根页 + 5 个二级页，页面内切换 + BackHandler + 顶栏返回。 */
private enum class SettingsPage { ROOT, THEME, BOUNDARY, PRIVACY, CRASH, SUPPORT }

/** 关于页居中弹窗种类（R7-B）。 */
private enum class UpdateDialog { VERSION, UP_TO_DATE, AVAILABLE, READY, ERROR }

/** P5 设置与关于（R2）：根页分组列表 + 二级页。 */
@Composable
fun SettingsAboutScreen(
    viewModel: SettingsViewModel,
    updateViewModel: UpdateViewModel,
    onToggleTheme: () -> Unit,
    onHelp: () -> Unit,
    isDark: Boolean,
) {
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val marqueeEnabled by viewModel.marqueeEnabled.collectAsStateWithLifecycle()
    val supportHidden by viewModel.supportHidden.collectAsStateWithLifecycle()
    val crashLog by viewModel.crashLog.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val tokens = LocalSmartisanTokens.current
    val dims = LocalSmartisanDims.current
    val visible = remember { PermissionHelper.isAppListVisible(context) }
    // R8：设置根页显式持有可保存滚动状态（页面内切二级页/切 Tab/外部返回均保留）
    val rootListState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var page by rememberSaveable { mutableStateOf(SettingsPage.ROOT) }
    var crashExportStatus by remember { mutableStateOf<String?>(null) }
    // R7-B：更新状态机 → 弹窗驱动
    val updateState by updateViewModel.state.collectAsStateWithLifecycle()
    // D-R7-2：只有「尚未展示的一次性结果」(notice=true) 才自动弹窗；关闭后消费，重进页面不再反复弹
    val updateNotice by updateViewModel.notice.collectAsStateWithLifecycle()
    var updateDialog by remember { mutableStateOf<UpdateDialog?>(null) }
    var linkError by remember { mutableStateOf(false) }
    var showSupportHideDialog by remember { mutableStateOf(false) }
    LaunchedEffect(updateState, updateNotice) {
        if (!updateNotice) return@LaunchedEffect
        when (updateState) {
            is UpdateState.UpToDate -> updateDialog = UpdateDialog.UP_TO_DATE
            is UpdateState.Available -> updateDialog = UpdateDialog.AVAILABLE
            is UpdateState.ReadyToInstall -> updateDialog = UpdateDialog.READY
            is UpdateState.Error -> updateDialog = UpdateDialog.ERROR
            else -> Unit
        }
    }

    BackHandler(enabled = page != SettingsPage.ROOT) { page = SettingsPage.ROOT }

    val title = when (page) {
        SettingsPage.ROOT -> stringResource(R.string.settings_title)
        SettingsPage.THEME -> stringResource(R.string.settings_sub_theme)
        SettingsPage.BOUNDARY -> stringResource(R.string.settings_sub_boundary)
        SettingsPage.PRIVACY -> stringResource(R.string.settings_sub_privacy)
        SettingsPage.CRASH -> stringResource(R.string.settings_sub_crash)
        SettingsPage.SUPPORT -> stringResource(R.string.settings_sub_support)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(tokens.page)
            .verticalStripeBackground(),
    ) {
        SmartisanTopBar(
            title = title,
            onToggleTheme = onToggleTheme,
            onHelp = onHelp,
            onBack = if (page == SettingsPage.ROOT) null else ({ page = SettingsPage.ROOT }),
            isDark = isDark,
            themeTooltip = stringResource(R.string.tooltip_theme),
            helpTooltip = stringResource(R.string.tooltip_help),
            backTooltip = stringResource(R.string.tooltip_back),
        )
        when (page) {
            SettingsPage.ROOT -> SettingsRoot(
                themeMode = themeMode,
                marqueeEnabled = marqueeEnabled,
                onToggleMarquee = { viewModel.setMarqueeEnabled(!marqueeEnabled) },
                supportHidden = supportHidden,
                visible = visible,
                crashCount = viewModel.crashEntryCount(crashLog),
                updateStatus = updateStatusText(updateState),
                onOpenTheme = { page = SettingsPage.THEME },
                onOpenBoundary = { page = SettingsPage.BOUNDARY },
                onOpenPrivacy = { page = SettingsPage.PRIVACY },
                onOpenCrash = { page = SettingsPage.CRASH },
                onOpenSupport = { page = SettingsPage.SUPPORT },
                onOpenPermission = { PermissionHelper.openAppDetailsSettings(context) },
                onShowVersion = { updateDialog = UpdateDialog.VERSION },
                listState = rootListState,
                onCheckUpdate = {
                    when (val s = updateState) {
                        is UpdateState.Checking, is UpdateState.Downloading, is UpdateState.Installing -> Unit
                        is UpdateState.Available -> updateDialog = UpdateDialog.AVAILABLE
                        is UpdateState.ReadyToInstall -> updateDialog = UpdateDialog.READY
                        else -> updateViewModel.checkForUpdate(BuildConfig.VERSION_NAME)
                    }
                },
                onOpenGithub = {
                    // R8：跳外部页前清焦点，返回时不触发 focus bringIntoView 滚动
                    focusManager.clearFocus()
                    if (!openUri(context, UpdateChecker.REPO_URL)) linkError = true
                },
                onOpenAuthor = {
                    focusManager.clearFocus()
                    if (!openAuthorPage(context)) linkError = true
                },
            )
            SettingsPage.THEME -> ThemeSubPage(
                themeMode = themeMode,
                onSelect = viewModel::setThemeMode,
            )
            SettingsPage.BOUNDARY -> TextSubPage(
                first = stringResource(R.string.settings_boundary_1),
                second = stringResource(R.string.settings_boundary_2),
            )
            SettingsPage.PRIVACY -> TextSubPage(
                first = stringResource(R.string.settings_privacy_1),
                second = stringResource(R.string.settings_privacy_2),
                third = stringResource(R.string.settings_privacy_3),
            )
            SettingsPage.CRASH -> CrashSubPage(
                entryCount = viewModel.crashEntryCount(crashLog),
                status = crashExportStatus,
                onExport = {
                    scope.launch {
                        when (val result = viewModel.exportCrashLog()) {
                            is CrashExportResult.NoLog -> {
                                crashExportStatus = context.getString(R.string.crash_no_log)
                            }
                            is CrashExportResult.Success -> {
                                viewModel.dismissCrashLog()
                                crashExportStatus = context.getString(R.string.crash_export_success, result.fileName)
                            }
                            is CrashExportResult.Failed -> {
                                crashExportStatus = context.getString(R.string.crash_export_failed, result.reason)
                            }
                        }
                    }
                },
            )
            SettingsPage.SUPPORT -> SupportDeveloperScreen(
                onRequestHide = { showSupportHideDialog = true },
            )
        }
        Spacer(Modifier.height(dims.ListBottomPadding))
    }

    if (showSupportHideDialog) {
        SmartisanCenterDialog(
            visible = true,
            title = stringResource(R.string.support_hide_title),
            onDismiss = { showSupportHideDialog = false },
            primaryText = stringResource(R.string.common_ok),
            onPrimary = {
                showSupportHideDialog = false
                page = SettingsPage.ROOT
                viewModel.setSupportHidden(true)
            },
            secondaryText = stringResource(R.string.support_hide_cancel),
            onSecondary = { showSupportHideDialog = false },
        ) {
            SmartisanText(
                text = stringResource(R.string.support_hide_body),
                marquee = false,
                style = dialogBodyStyle(),
            )
        }
    }

    // R7-B：关于页居中弹窗
    when (updateDialog) {
        UpdateDialog.VERSION -> VersionInfoDialog(onDismiss = { updateDialog = null })
        UpdateDialog.UP_TO_DATE -> SmartisanCenterDialog(
            visible = true,
            title = stringResource(R.string.update_up_to_date_title),
            onDismiss = {
                updateDialog = null
                updateViewModel.consumeNotice()
            },
            primaryText = stringResource(R.string.dialog_known),
        ) {
            SmartisanText(
                text = stringResource(R.string.update_up_to_date_body, BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE),
                marquee = false,
                style = dialogBodyStyle(),
            )
        }
        UpdateDialog.AVAILABLE -> {
            val available = updateState as? UpdateState.Available
            if (available != null) {
                val notes = available.release.body.trim().ifEmpty { stringResource(R.string.update_no_notes) }
                SmartisanCenterDialog(
                    visible = true,
                    title = stringResource(
                        R.string.update_available_title,
                        available.release.version?.toString() ?: available.release.tag,
                    ),
                    onDismiss = {
                        updateDialog = null
                        updateViewModel.consumeNotice()
                    },
                    primaryText = stringResource(R.string.update_download_and_install),
                    onPrimary = {
                        updateDialog = null
                        updateViewModel.consumeNotice()
                        updateViewModel.downloadAvailable()
                    },
                    secondaryText = stringResource(R.string.update_later),
                    onSecondary = {
                        updateDialog = null
                        updateViewModel.consumeNotice()
                    },
                ) {
                    SmartisanText(text = notes, marquee = false, style = dialogBodyStyle())
                }
            }
        }
        UpdateDialog.READY -> {
            val ready = updateState as? UpdateState.ReadyToInstall
            if (ready != null) {
                SmartisanCenterDialog(
                    visible = true,
                    title = stringResource(R.string.update_ready_title),
                    onDismiss = {
                        updateDialog = null
                        updateViewModel.consumeNotice()
                    },
                    primaryText = stringResource(R.string.update_install_now),
                    onPrimary = {
                        updateDialog = null
                        updateViewModel.consumeNotice()
                        updateViewModel.installReady()
                    },
                    secondaryText = stringResource(R.string.update_later),
                    onSecondary = {
                        updateDialog = null
                        updateViewModel.consumeNotice()
                    },
                ) {
                    SmartisanText(
                        text = stringResource(R.string.update_ready_body, ready.tag),
                        marquee = false,
                        style = dialogBodyStyle(),
                    )
                    ready.hint?.let { hint ->
                        Spacer(Modifier.height(8.dp))
                        SmartisanText(
                            text = hint,
                            marquee = false,
                            style = TextStyle(
                                fontSize = 13.sp,
                                color = LocalSmartisanTokens.current.accent,
                                lineHeight = 21.sp,
                            ),
                        )
                    }
                }
            }
        }
        UpdateDialog.ERROR -> {
            val error = updateState as? UpdateState.Error
            if (error != null) {
                SmartisanCenterDialog(
                    visible = true,
                    title = stringResource(R.string.update_failed_title),
                    onDismiss = {
                        updateDialog = null
                        updateViewModel.consumeNotice()
                        updateViewModel.dismissError()
                    },
                    primaryText = stringResource(R.string.dialog_known),
                ) {
                    SmartisanText(
                        text = stringResource(R.string.update_failed_body, error.reason),
                        marquee = false,
                        style = dialogBodyStyle(),
                    )
                }
            }
        }
        null -> Unit
    }

    if (linkError) {
        SmartisanCenterDialog(
            visible = true,
            title = stringResource(R.string.update_failed_title),
            onDismiss = { linkError = false },
            primaryText = stringResource(R.string.dialog_known),
        ) {
            SmartisanText(
                text = stringResource(R.string.link_open_failed),
                marquee = false,
                style = dialogBodyStyle(),
            )
        }
    }
}

@Composable
private fun SettingsRoot(
    themeMode: Int,
    marqueeEnabled: Boolean,
    onToggleMarquee: () -> Unit,
    supportHidden: Boolean,
    visible: Boolean,
    crashCount: Int,
    updateStatus: String,
    listState: LazyListState,
    onOpenTheme: () -> Unit,
    onOpenBoundary: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenCrash: () -> Unit,
    onOpenSupport: () -> Unit,
    onOpenPermission: () -> Unit,
    onShowVersion: () -> Unit,
    onCheckUpdate: () -> Unit,
    onOpenGithub: () -> Unit,
    onOpenAuthor: () -> Unit,
) {
    val themeText = stringResource(
        when (themeMode) {
            1 -> R.string.theme_night
            0 -> R.string.theme_day
            else -> R.string.theme_follow_system
        }
    )
    val crashText = if (crashCount == 0) {
        stringResource(R.string.settings_crash_state_none)
    } else {
        stringResource(R.string.settings_crash_state_count, crashCount)
    }
    LazyColumn(state = listState, modifier = Modifier.fillMaxSize()) {
        item {
            SmartisanSectionTitle(stringResource(R.string.settings_section_appearance))
            SettingsValueRow(
                label = stringResource(R.string.settings_theme_mode),
                value = themeText,
                showChevron = true,
                position = GroupPosition.TOP,
                onClick = onOpenTheme,
            )
            // R7-A：全局「长文字滚动显示」开关（锤子风格开关，仅点击切换）
            SettingsSwitchRow(
                label = stringResource(R.string.settings_marquee),
                checked = marqueeEnabled,
                position = GroupPosition.BOTTOM,
                onClick = onToggleMarquee,
            )

            SmartisanSectionTitle(stringResource(R.string.settings_group_permission))
            SettingsValueRow(
                label = stringResource(R.string.settings_row_permission),
                value = stringResource(
                    if (visible) R.string.settings_permission_value_granted else R.string.settings_permission_value_denied
                ),
                showChevron = true,
                position = GroupPosition.SINGLE,
                onClick = onOpenPermission,
            )

            // R7-B：关于组重构（照锤子音乐关于卡片：60dp 行 / 17sp 标题 / 蓝色值 + chevron）
            SmartisanSectionTitle(stringResource(R.string.settings_section_about))
            SettingsValueRow(
                label = stringResource(R.string.app_name),
                value = stringResource(
                    R.string.settings_version_value,
                    BuildConfig.VERSION_NAME,
                    BuildConfig.VERSION_CODE,
                ),
                showChevron = true,
                position = GroupPosition.TOP,
                onClick = onShowVersion,
            )
            SettingsValueRow(
                label = stringResource(R.string.settings_update_check),
                value = updateStatus,
                showChevron = true,
                position = GroupPosition.MIDDLE,
                onClick = onCheckUpdate,
            )
            SettingsValueRow(
                label = stringResource(R.string.settings_row_github),
                value = stringResource(R.string.update_value_github),
                showChevron = true,
                position = GroupPosition.MIDDLE,
                onClick = onOpenGithub,
            )
            SettingsValueRow(
                label = stringResource(R.string.settings_row_author),
                value = stringResource(R.string.update_value_author),
                showChevron = true,
                position = GroupPosition.MIDDLE,
                onClick = onOpenAuthor,
            )
            SettingsValueRow(
                label = stringResource(R.string.settings_row_boundary),
                value = null,
                showChevron = true,
                position = GroupPosition.MIDDLE,
                onClick = onOpenBoundary,
            )
            SettingsValueRow(
                label = stringResource(R.string.settings_row_privacy),
                value = null,
                showChevron = true,
                position = GroupPosition.MIDDLE,
                onClick = onOpenPrivacy,
            )
            if (!supportHidden) {
                SettingsValueRow(
                    label = stringResource(R.string.settings_row_support),
                    value = null,
                    showChevron = true,
                    position = GroupPosition.MIDDLE,
                    onClick = onOpenSupport,
                )
            }
            SettingsValueRow(
                label = stringResource(R.string.settings_row_crash),
                value = crashText,
                showChevron = true,
                position = GroupPosition.BOTTOM,
                onClick = onOpenCrash,
            )
            Spacer(Modifier.height(16.dp))
        }
    }
}

/** 设置页开关行（D-R7-1 修复）：与 [SettingsValueRow] 同等结构——套 [SmartisanGroupRow] 才有卡片/圆角/阴影/左右 12dp 边距。 */
@Composable
private fun SettingsSwitchRow(
    label: String,
    checked: Boolean,
    position: GroupPosition,
    onClick: () -> Unit,
) {
    val dims = LocalSmartisanDims.current
    val divider = position == GroupPosition.TOP || position == GroupPosition.MIDDLE
    SmartisanGroupRow(position) {
        SmartisanListRow(
            label = label,
            value = null,
            monoValue = false,
            labelSize = dims.SettingsTitleSize,
            valueSize = dims.SettingsValueSize,
            horizontalStart = dims.SettingsRowStart,
            horizontalEnd = dims.SettingsRowEnd,
            trailing = { SmartisanSwitch(checked = checked) },
            onClick = onClick,
            showDivider = divider,
        )
    }
}

@Composable
private fun SettingsValueRow(
    label: String,
    value: String?,
    showChevron: Boolean,
    position: GroupPosition,
    onClick: (() -> Unit)?,
) {
    val tokens = LocalSmartisanTokens.current
    val dims = LocalSmartisanDims.current
    val divider = position == GroupPosition.TOP || position == GroupPosition.MIDDLE
    SmartisanGroupRow(position) {
        SmartisanListRow(
            label = label,
            value = value,
            monoValue = false,
            labelSize = dims.SettingsTitleSize,
            valueSize = dims.SettingsValueSize,
            valueColor = if (showChevron) tokens.accent else tokens.listSubtitle,
            // 设置值均为单行，允许在全局开关开启时跑马灯
            valueMaxLines = 1,
            horizontalStart = dims.SettingsRowStart,
            horizontalEnd = dims.SettingsRowEnd,
            trailing = if (showChevron) {
                {
                    SmartisanIcon(
                        kind = SmartisanIconKind.CHEVRON,
                        tint = tokens.textTertiary,
                        modifier = Modifier.size(dims.ChevronSize),
                    )
                }
            } else {
                null
            },
            onClick = onClick,
            showDivider = divider,
        )
    }
}

@Composable
private fun ThemeSubPage(
    themeMode: Int,
    onSelect: (Int) -> Unit,
) {
    val tokens = LocalSmartisanTokens.current
    val dims = LocalSmartisanDims.current
    val modes = listOf(
        -1 to R.string.theme_follow_system,
        0 to R.string.theme_day,
        1 to R.string.theme_night,
    )
    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Spacer(Modifier.height(dims.SectionTitleTop))
        modes.forEachIndexed { index, (mode, labelRes) ->
            val selected = themeMode == mode
            val position = groupPositionOf(index, modes.size)
            val divider = position == GroupPosition.TOP || position == GroupPosition.MIDDLE
            SmartisanGroupRow(position) {
                SmartisanListRow(
                    label = stringResource(labelRes),
                    value = null,
                    monoValue = false,
                    labelSize = dims.SettingsTitleSize,
                    horizontalStart = dims.SettingsRowStart,
                    horizontalEnd = dims.SettingsRowEnd,
                    trailing = if (selected) {
                        {
                            SmartisanIcon(
                                kind = SmartisanIconKind.CHECK,
                                tint = tokens.accent,
                                modifier = Modifier.size(28.dp),
                            )
                        }
                    } else {
                        null
                    },
                    onClick = { onSelect(mode) },
                    showDivider = divider,
                )
            }
        }
    }
}

@Composable
private fun TextSubPage(
    first: String,
    second: String,
    third: String? = null,
) {
    val tokens = LocalSmartisanTokens.current
    val dims = LocalSmartisanDims.current
    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Spacer(Modifier.height(dims.SectionTitleTop))
        SmartisanGroupRow(GroupPosition.SINGLE) {
            Column(Modifier.padding(dims.SubPagePadding)) {
                SmartisanText(
                    text = first,
            marquee = false,
                    style = TextStyle(fontSize = 14.sp, color = tokens.textPrimary, lineHeight = 22.sp),
                )
                Spacer(Modifier.height(10.dp))
                SmartisanText(
                    text = second,
            marquee = false,
                    style = TextStyle(fontSize = 13.sp, color = tokens.textSecondary, lineHeight = 20.sp),
                )
                if (third != null) {
                    Spacer(Modifier.height(10.dp))
                    SmartisanText(
                        text = third,
                        marquee = false,
                        style = TextStyle(fontSize = 13.sp, color = tokens.textSecondary, lineHeight = 20.sp),
                    )
                }
            }
        }
    }
}

@Composable
private fun CrashSubPage(
    entryCount: Int,
    status: String?,
    onExport: () -> Unit,
) {
    val tokens = LocalSmartisanTokens.current
    val dims = LocalSmartisanDims.current
    val stateText = if (entryCount == 0) {
        stringResource(R.string.settings_crash_state_none)
    } else {
        stringResource(R.string.settings_crash_state_count, entryCount)
    }
    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Spacer(Modifier.height(dims.SectionTitleTop))
        SmartisanGroupRow(GroupPosition.TOP) {
            SmartisanListRow(
                label = stringResource(R.string.settings_crash_state_label),
                value = stateText,
                monoValue = false,
                labelSize = dims.SettingsTitleSize,
                valueSize = dims.SettingsValueSize,
                valueColor = tokens.listSubtitle,
                horizontalStart = dims.SettingsRowStart,
                horizontalEnd = dims.SettingsRowEnd,
                showDivider = true,
            )
        }
        SmartisanGroupRow(GroupPosition.BOTTOM) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = dims.RowMinHeight)
                    .clickable { onExport() }
                    .padding(vertical = 15.dp),
                contentAlignment = Alignment.Center,
            ) {
                SmartisanText(
                    text = stringResource(R.string.settings_crash_export),
                    style = TextStyle(
                        fontSize = dims.ButtonTextSize,
                        fontWeight = FontWeight.Medium,
                        color = tokens.accent,
                    ),
                )
            }
        }
        status?.let {
            SmartisanText(
                text = it,
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                style = TextStyle(fontSize = 12.sp, color = tokens.textSecondary),
            )
        }
    }
}

/** 居中弹窗正文统一 13sp / 行高 21sp。 */
@Composable
private fun dialogBodyStyle(): TextStyle {
    val tokens = LocalSmartisanTokens.current
    val dims = LocalSmartisanDims.current
    return TextStyle(
        fontSize = dims.CenterDialogBodySize,
        color = tokens.textPrimary,
        lineHeight = dims.CenterDialogBodyLineHeight,
    )
}

/** 「当前版本」弹窗：标题 = 应用洞察 1.1.0 (build 8)，构建日期 + 本版更新 + 建议验收。 */
@Composable
private fun VersionInfoDialog(onDismiss: () -> Unit) {
    val tokens = LocalSmartisanTokens.current
    val body = dialogBodyStyle()
    val section = TextStyle(
        fontSize = 13.sp,
        fontWeight = FontWeight.Bold,
        color = tokens.textEmphasis,
        lineHeight = 21.sp,
    )
    SmartisanCenterDialog(
        visible = true,
        title = stringResource(
            R.string.version_dialog_title,
            stringResource(R.string.app_name),
            BuildConfig.VERSION_NAME,
            BuildConfig.VERSION_CODE,
        ),
        onDismiss = onDismiss,
        primaryText = stringResource(R.string.dialog_known),
    ) {
        SmartisanText(
            text = stringResource(R.string.version_build_date, VersionHighlights.buildDate),
            marquee = false,
            style = body,
        )
        Spacer(Modifier.height(10.dp))
        SmartisanText(
            text = stringResource(R.string.version_changes_title),
            marquee = false,
            style = section,
        )
        Spacer(Modifier.height(4.dp))
        VersionHighlights.changes.forEach { line ->
            SmartisanText(text = "· $line", marquee = false, style = body)
            Spacer(Modifier.height(2.dp))
        }
        Spacer(Modifier.height(10.dp))
        SmartisanText(
            text = stringResource(R.string.version_acceptance_title),
            marquee = false,
            style = section,
        )
        Spacer(Modifier.height(4.dp))
        VersionHighlights.acceptance.forEach { line ->
            SmartisanText(text = "· $line", marquee = false, style = body)
            Spacer(Modifier.height(2.dp))
        }
    }
}

/** 更新状态 → 「检查更新」行右侧值文案。 */
@Composable
private fun updateStatusText(state: UpdateState): String = when (state) {
    UpdateState.Idle -> stringResource(R.string.update_status_idle)
    UpdateState.Checking -> stringResource(R.string.update_status_checking)
    UpdateState.UpToDate -> stringResource(R.string.update_status_latest)
    is UpdateState.Available -> stringResource(
        R.string.update_status_available,
        state.release.version?.toString() ?: state.release.tag,
    )
    is UpdateState.Downloading -> stringResource(R.string.update_status_downloading, state.percent)
    is UpdateState.ReadyToInstall -> stringResource(R.string.update_status_ready)
    UpdateState.Installing -> stringResource(R.string.update_status_installing)
    is UpdateState.Error -> stringResource(R.string.update_status_error)
}

/** 打开外部链接（ACTION_VIEW）；无处理应用/异常返回 false，由调用方提示，不崩溃。 */
private fun openUri(context: Context, url: String): Boolean = runCatching {
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    context.startActivity(intent)
    true
}.getOrDefault(false)

/** 联系作者：优先用酷安 App 打开作者主页，否则回退系统浏览器 ACTION_VIEW。 */
private fun openAuthorPage(context: Context): Boolean {
    val url = COOLAPK_AUTHOR_URL
    val viaCoolapk = runCatching {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            setPackage("com.coolapk.market")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        true
    }.getOrDefault(false)
    return viaCoolapk || openUri(context, url)
}

private const val COOLAPK_AUTHOR_URL = "https://www.coolapk.com/u/2395658"
