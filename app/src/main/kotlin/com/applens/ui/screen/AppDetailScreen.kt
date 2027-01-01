package com.applens.ui.screen

import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.applens.R
import com.applens.core.model.AppInfo
import com.applens.core.model.ComponentEntry
import com.applens.core.model.ComponentType
import com.applens.core.model.FieldValue
import com.applens.core.model.PermissionEntry
import com.applens.core.model.PermissionGlossary
import com.applens.core.model.SignerCertificate
import com.applens.core.model.unavailableReasonOrNull
import com.applens.core.model.valueOrNull
import com.applens.ui.components.AppMessageOverlay
import com.applens.ui.components.GroupPosition
import com.applens.ui.components.SmartisanAnimatedSheet
import com.applens.ui.components.SmartisanButton
import com.applens.ui.components.SmartisanButtonStyle
import com.applens.ui.components.SmartisanCenterDialog
import com.applens.ui.components.SmartisanGroupRow
import com.applens.ui.components.SmartisanIconKind
import com.applens.ui.components.SmartisanListRow
import com.applens.ui.components.SmartisanSectionTitle
import com.applens.ui.components.SmartisanText
import com.applens.ui.components.SmartisanTopBar
import com.applens.ui.components.rememberCopyText
import com.applens.ui.components.groupPositionOf
import com.applens.ui.components.verticalStripeBackground
import com.applens.ui.theme.LocalSmartisanDims
import com.applens.ui.theme.LocalSmartisanTokens
import com.applens.util.AppLogger
import com.applens.util.TimeFormatter
import com.applens.viewmodel.AppDetailViewModel
import kotlinx.coroutines.delay

/** P2 应用详情页（R2）：每个 section 一组卡片；展开的组件详情同属一组；提取图标为组内整宽行。 */
@Composable
fun AppDetailScreen(
    packageName: String,
    apkPath: String?,
    viewModel: AppDetailViewModel,
    onBack: () -> Unit,
    onToggleTheme: () -> Unit,
    onHelp: () -> Unit,
    isDark: Boolean,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val tokens = LocalSmartisanTokens.current
    val dims = LocalSmartisanDims.current
    val copyText = rememberCopyText()
    // R8：详情页显式持有可保存滚动状态（外部返回 / 细节页跳转不丢位置）
    val detailListState = rememberLazyListState()
    var showExportSheet by remember { mutableStateOf(false) }
    var showUninstallDialog by remember { mutableStateOf(false) }
    var permissionDialog by remember { mutableStateOf<PermissionEntry?>(null) }
    var componentDialog by remember { mutableStateOf<Pair<ComponentEntry, String>?>(null) }

    // 1.2.7 卸载 launcher（REQ-003/004）：必须在 Composable 顶层注册；结果全靠包存在性复核
    val uninstallLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        AppLogger.i("DETAIL_UI", "卸载返回 packageName=$packageName resultCode=${result.resultCode}")
        viewModel.onUninstallResult(context, result.resultCode, packageName)
    }

    LaunchedEffect(packageName, apkPath) { viewModel.load(packageName, apkPath) }
    // 1.2.6：根层底部浮窗提示显示 4 秒（无论列表多长、滚动到何处均可见）
    LaunchedEffect(state.message) {
        if (state.message != null) {
            delay(4000L)
            viewModel.consumeMessage()
        }
    }

    val info = state.appInfo
    val title = info?.basic?.valueOrNull()?.appName?.valueOrNull() ?: packageName

    Box(modifier = Modifier.fillMaxSize()) {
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
            onBack = onBack,
            isDark = isDark,
            onAction = {
                AppLogger.i("DETAIL_UI", "打开操作浮层 packageName=$packageName apkPath=$apkPath")
                showExportSheet = true
            },
            actionIcon = SmartisanIconKind.EXPORT,
            actionTooltip = stringResource(R.string.tooltip_export),
            backTooltip = stringResource(R.string.tooltip_back),
            themeTooltip = stringResource(R.string.tooltip_theme),
            helpTooltip = stringResource(R.string.tooltip_help),
        )
        if (state.isLoading || info == null) {
            SmartisanText(
                text = stringResource(R.string.common_loading),
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
                style = TextStyle(fontSize = 14.sp, color = tokens.textSecondary),
            )
        } else if (state.uninstalled) {
            // 1.2.7 拍板决策 2：卸载成功后留在详情页，显示「已卸载」空态（应用名 + 状态 + 返回按钮）
            UninstalledEmptyContent(appName = title, onBack = onBack)
        } else {
            LazyColumn(state = detailListState, modifier = Modifier.fillMaxSize()) {
                item {
                    SmartisanSectionTitle(stringResource(R.string.detail_section_basic))
                    DetailGroup(basicRows(info), copyText)

                    SmartisanSectionTitle(stringResource(R.string.detail_section_install))
                    DetailGroup(installRows(info), copyText)

                    SmartisanSectionTitle(stringResource(R.string.detail_section_data))
                    DetailGroup(dataRows(info), copyText)

                    SmartisanSectionTitle(stringResource(R.string.detail_section_signature))
                    DetailGroup(signatureRows(info), copyText)

                    SmartisanSectionTitle(stringResource(R.string.detail_section_permissions))
                    DetailGroup(
                        permissionRows(
                            info = info,
                            onShowPermission = {
                                AppLogger.i("DETAIL_UI", "打开权限说明弹窗 name=${it.name}")
                                permissionDialog = it
                            },
                            onCopyName = copyText,
                        ),
                        copyText,
                    )

                    SmartisanSectionTitle(stringResource(R.string.detail_section_components))
                    DetailGroup(
                        componentRows(
                            info = info,
                            onShowComponent = { component, typeTitle ->
                                AppLogger.i("DETAIL_UI", "打开组件说明弹窗 name=${component.name} type=$typeTitle")
                                componentDialog = component to typeTitle
                            },
                            onCopy = copyText,
                        ),
                        copyText,
                    )

                    // R7-A：应用洞察页只做查看信息，不再有「提取图标 → 图标工作台」入口。
                    // 详情页无底栏：底部留出导航栏高度，避免末行被手势条遮挡
                    Spacer(Modifier.fillMaxWidth().windowInsetsBottomHeight(WindowInsets.navigationBars))
                    Spacer(Modifier.height(16.dp))
                }
            }
        }
    }
    // 根层底部浮窗提示：覆盖在详情页之上，不参与滚动、不拦截触摸、不获取焦点
    AppMessageOverlay(message = state.message, isError = state.messageIsError)
    }

    // R7-A：权限 / 组件说明弹窗（居中，照锤子音乐 NewEngineRiskDialog）
    permissionDialog?.let { entry ->
        PermissionInfoDialog(
            entry = entry,
            onCopy = {
                AppLogger.i("DETAIL_UI", "复制权限名=${entry.name}")
                copyText(entry.name)
            },
            onDismiss = {
                AppLogger.d("DETAIL_UI", "关闭权限说明弹窗 name=${entry.name}")
                permissionDialog = null
            },
        )
    }
    componentDialog?.let { (component, typeTitle) ->
        ComponentInfoDialog(
            component = component,
            typeTitle = typeTitle,
            onCopy = {
                AppLogger.i("DETAIL_UI", "复制组件名=${component.name}")
                copyText(component.name)
            },
            onDismiss = {
                AppLogger.d("DETAIL_UI", "关闭组件说明弹窗 name=${component.name}")
                componentDialog = null
            },
        )
    }

    // 1.2.7 卸载二次确认弹窗（REQ-002）：应用名 + 包名 + 不可恢复提示；系统应用红字风险行只告知不禁用
    if (showUninstallDialog && info != null) {
        UninstallConfirmDialog(
            appName = title,
            packageName = packageName,
            isSystemApp = info.basic.valueOrNull()?.isSystemApp == true,
            isSelf = packageName == context.packageName,
            onConfirm = {
                AppLogger.i("DETAIL_UI", "确认卸载 packageName=$packageName")
                showUninstallDialog = false
                val intent = viewModel.confirmUninstall(context)
                if (intent != null) {
                    uninstallLauncher.launch(intent)
                }
            },
            onDismiss = {
                AppLogger.d("DETAIL_UI", "取消卸载 packageName=$packageName")
                showUninstallDialog = false
            },
        )
    }

    SmartisanAnimatedSheet(
        visible = showExportSheet,
        onDismiss = {
            AppLogger.d("DETAIL_UI", "关闭操作浮层 packageName=$packageName")
            showExportSheet = false
        },
    ) {
        SmartisanText(
            text = stringResource(R.string.detail_section_actions),
            style = TextStyle(fontSize = 17.sp, fontWeight = FontWeight.Bold, color = tokens.textEmphasis),
        )
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SmartisanButton(
                text = stringResource(R.string.detail_export_json),
                onClick = {
                    viewModel.exportJson(context)
                    showExportSheet = false
                },
                modifier = Modifier.weight(1f),
            )
            SmartisanButton(
                text = stringResource(R.string.detail_export_txt),
                style = SmartisanButtonStyle.SECONDARY,
                onClick = {
                    viewModel.exportTxt(context)
                    showExportSheet = false
                },
                modifier = Modifier.weight(1f),
            )
        }
        val splitCount = if (apkPath == null) info?.data?.valueOrNull()?.splits?.size ?: 0 else 0
        if (splitCount > 0) {
            Spacer(Modifier.height(6.dp))
            SmartisanText(
                text = stringResource(R.string.detail_apk_extract_splits_hint, splitCount),
                marquee = false,
                style = TextStyle(fontSize = 12.sp, color = tokens.textSecondary),
            )
        }
        Spacer(Modifier.height(8.dp))
        SmartisanButton(
            text = stringResource(R.string.detail_extract_apk),
            style = SmartisanButtonStyle.SECONDARY,
            onClick = {
                AppLogger.i("DETAIL_UI", "点击提取 APK packageName=$packageName apkPath=$apkPath")
                viewModel.exportApk(context)
                showExportSheet = false
            },
            modifier = Modifier.fillMaxWidth(),
        )
        // 1.2.7 卸载入口（REQ-001）：仅已安装应用详情页显示；安装包详情页整行不出现、不留占位
        if (apkPath == null) {
            Spacer(Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(dims.Divider)
                    .background(tokens.divider),
            )
            Spacer(Modifier.height(8.dp))
            SmartisanButton(
                text = stringResource(R.string.uninstall_action),
                style = SmartisanButtonStyle.TEXT,
                textColorOverride = tokens.red,
                onClick = {
                    AppLogger.i("DETAIL_UI", "点击卸载应用 packageName=$packageName")
                    showExportSheet = false
                    showUninstallDialog = true
                },
                modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp),
            )
        }
        Spacer(Modifier.height(8.dp))
    }
}

/** 1.2.7「已卸载」空态（拍板决策 2）：应用名 + 状态 + 说明 + 返回列表；不自动返回。 */
@Composable
private fun UninstalledEmptyContent(appName: String, onBack: () -> Unit) {
    val tokens = LocalSmartisanTokens.current
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        SmartisanText(
            text = appName,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            style = TextStyle(
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = tokens.textEmphasis,
                textAlign = TextAlign.Center,
            ),
        )
        Spacer(Modifier.height(8.dp))
        SmartisanText(
            text = stringResource(R.string.uninstall_empty_status),
            style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Medium, color = tokens.red),
        )
        Spacer(Modifier.height(12.dp))
        SmartisanText(
            text = stringResource(R.string.uninstall_empty_body_format, appName),
            marquee = false,
            maxLines = 6,
            overflow = TextOverflow.Visible,
            style = TextStyle(
                fontSize = 13.sp,
                color = tokens.textSecondary,
                lineHeight = 21.sp,
                textAlign = TextAlign.Center,
            ),
        )
        Spacer(Modifier.height(20.dp))
        SmartisanButton(
            text = stringResource(R.string.uninstall_empty_back),
            onClick = {
                AppLogger.i("DETAIL_UI", "已卸载空态点击返回列表")
                onBack()
            },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** 1.2.7 卸载二次确认弹窗（REQ-002 / PRD §6.3）：普通 / 系统应用 / 自卸载三套文案。 */
@Composable
private fun UninstallConfirmDialog(
    appName: String,
    packageName: String,
    isSystemApp: Boolean,
    isSelf: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val tokens = LocalSmartisanTokens.current
    val dims = LocalSmartisanDims.current
    SmartisanCenterDialog(
        visible = true,
        title = stringResource(R.string.uninstall_dialog_title),
        onDismiss = onDismiss,
        primaryText = stringResource(R.string.uninstall_dialog_confirm),
        onPrimary = onConfirm,
        secondaryText = stringResource(R.string.uninstall_dialog_cancel),
        onSecondary = onDismiss,
    ) {
        SmartisanText(
            text = stringResource(R.string.uninstall_dialog_body_format, appName, packageName),
            marquee = false,
            maxLines = 4,
            overflow = TextOverflow.Visible,
            style = TextStyle(
                fontSize = dims.CenterDialogBodySize,
                color = tokens.textPrimary,
                lineHeight = dims.CenterDialogBodyLineHeight,
            ),
        )
        Spacer(Modifier.height(10.dp))
        if (isSelf) {
            // 自卸载（REQ-006）：专属文案替换普通不可恢复提示行，三要素齐全
            SmartisanText(
                text = stringResource(R.string.uninstall_dialog_self_warning),
                marquee = false,
                maxLines = 10,
                overflow = TextOverflow.Visible,
                style = TextStyle(fontSize = 12.sp, color = tokens.red, lineHeight = 18.sp),
            )
        } else {
            SmartisanText(
                text = stringResource(R.string.uninstall_dialog_irreversible),
                marquee = false,
                maxLines = 4,
                overflow = TextOverflow.Visible,
                style = TextStyle(
                    fontSize = dims.CenterDialogBodySize,
                    color = tokens.textPrimary,
                    lineHeight = dims.CenterDialogBodyLineHeight,
                ),
            )
            if (isSystemApp) {
                Spacer(Modifier.height(8.dp))
                // 系统应用风险行：只告知不禁用，「卸载」按钮仍可点（决策 2 / QA-U-04）
                SmartisanText(
                    text = stringResource(R.string.uninstall_dialog_system_app_warning),
                    marquee = false,
                    style = TextStyle(fontSize = 11.sp, color = tokens.red, lineHeight = 16.sp),
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        // 1.2.7（D-32-2）：明示「最终由系统卸载界面执行」（QA-C-04，与安装弹窗同款式）
        SmartisanText(
            text = stringResource(R.string.uninstall_dialog_system_hint),
            marquee = false,
            maxLines = 6,
            overflow = TextOverflow.Visible,
            style = TextStyle(fontSize = 11.sp, color = tokens.textSecondary, lineHeight = 16.sp),
        )
    }
}

private data class DetailRow(
    val label: String,
    val value: String? = null,
    val monoValue: Boolean = true,
    val subtitle: String? = null,
    val tooltip: String? = null,
    val onClick: (() -> Unit)? = null,
    val onLongClick: (() -> Unit)? = null,
    val heading: Boolean = false,
)

@Composable
private fun DetailGroup(rows: List<DetailRow>, copyText: (String) -> Unit) {
    val tokens = LocalSmartisanTokens.current
    val dims = LocalSmartisanDims.current
    rows.forEachIndexed { index, row ->
        val position = groupPositionOf(index, rows.size)
        val divider = position == GroupPosition.TOP || position == GroupPosition.MIDDLE
        SmartisanGroupRow(position) {
            if (row.heading) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = dims.RowHorizontalPadding, vertical = dims.RowVerticalPadding),
                ) {
                    SmartisanText(
                        text = row.label,
                        style = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Medium, color = tokens.textSecondary),
                    )
                }
            } else {
                SmartisanListRow(
                    label = row.label,
                    value = row.value,
                    subtitle = row.subtitle,
                    monoValue = row.monoValue,
                    tooltip = row.tooltip,
                    onClick = row.onClick,
                    // R7-A：所有信息行长按复制对应值 + 弹出「已复制」提示
                    onLongClick = row.onLongClick ?: row.value?.let { v -> { copyText(v) } },
                    showDivider = divider,
                )
            }
        }
    }
}

@Composable
private fun <T> formatField(field: FieldValue<T>, format: @Composable (T) -> String): String = when (field) {
    is FieldValue.Available -> format(field.value)
    is FieldValue.Unavailable -> stringResource(R.string.common_unavailable_format, field.reason)
}

@Composable
private fun basicRows(info: AppInfo): List<DetailRow> {
    val b = info.basic.valueOrNull()
    if (b == null) {
        return listOf(
            DetailRow(
                label = stringResource(R.string.detail_section_basic),
                value = stringResource(R.string.common_unavailable_format, info.basic.unavailableReasonOrNull().orEmpty()),
            )
        )
    }
    return listOf(
        DetailRow(
            label = stringResource(R.string.detail_label_app_name),
            value = b.appName.valueOrNull() ?: stringResource(
                R.string.common_unavailable_format, b.appName.unavailableReasonOrNull().orEmpty()
            ),
        ),
        DetailRow(stringResource(R.string.detail_label_package), info.packageName),
        DetailRow(stringResource(R.string.detail_label_version_name), formatField(b.versionName) { it }),
        DetailRow(
            stringResource(R.string.detail_label_version_code),
            b.versionCode.valueOrNull()?.toString() ?: stringResource(R.string.common_none),
        ),
        DetailRow(stringResource(R.string.detail_label_min_sdk), formatField(b.minSdk) { it.toString() }),
        DetailRow(stringResource(R.string.detail_label_target_sdk), formatField(b.targetSdk) { it.toString() }),
        DetailRow(stringResource(R.string.detail_label_uid), formatField(b.uid) { it.toString() }),
        DetailRow(
            stringResource(R.string.detail_label_system_app),
            if (b.isSystemApp) stringResource(R.string.common_yes) else stringResource(R.string.common_no),
        ),
        DetailRow(
            stringResource(R.string.detail_label_main_activity),
            b.mainActivity.valueOrNull() ?: stringResource(R.string.common_none),
        ),
        DetailRow(stringResource(R.string.detail_label_application_class), formatField(b.applicationClassName) { it }),
        DetailRow(stringResource(R.string.detail_label_primary_abi), formatField(b.primaryAbi) { it }),
        DetailRow(stringResource(R.string.detail_label_install_source), formatField(b.installSource) { it }),
        DetailRow(stringResource(R.string.detail_label_compile_sdk), formatField(b.compileSdk) { it.toString() }),
    )
}

@Composable
private fun installRows(info: AppInfo): List<DetailRow> {
    val i = info.install.valueOrNull()
    if (i == null) {
        return listOf(
            DetailRow(
                label = stringResource(R.string.detail_section_install),
                value = stringResource(R.string.common_unavailable_format, info.install.unavailableReasonOrNull().orEmpty()),
            )
        )
    }
    return listOf(
        DetailRow(
            stringResource(R.string.detail_label_first_install_time),
            formatField(i.firstInstallTime) { TimeFormatter.formatTimestamp(it) },
        ),
        DetailRow(
            stringResource(R.string.detail_label_last_update_time),
            formatField(i.lastUpdateTime) { TimeFormatter.formatTimestamp(it) },
        ),
    )
}

@Composable
private fun dataRows(info: AppInfo): List<DetailRow> {
    val context = LocalContext.current
    val d = info.data.valueOrNull()
    if (d == null) {
        return listOf(
            DetailRow(
                label = stringResource(R.string.detail_section_data),
                value = stringResource(R.string.common_unavailable_format, info.data.unavailableReasonOrNull().orEmpty()),
            )
        )
    }
    val rows = mutableListOf<DetailRow>()
    rows += DetailRow(stringResource(R.string.detail_label_source_dir), formatField(d.sourceDir) { it })
    rows += DetailRow(stringResource(R.string.detail_label_apk_size), formatField(d.apkSize) { TimeFormatter.formatBytes(context, it) })
    rows += DetailRow(stringResource(R.string.detail_label_native_lib_dir), formatField(d.nativeLibraryDir) { it })
    rows += DetailRow(stringResource(R.string.detail_label_data_dir), formatField(d.dataDir) { it })
    rows += DetailRow(stringResource(R.string.detail_label_apk_sha256), formatField(d.apkSha256) { it })
    if (d.splits.isEmpty()) {
        rows += DetailRow(stringResource(R.string.detail_label_split_apks), stringResource(R.string.common_none))
    } else {
        for (split in d.splits) {
            val size = formatField(split.size) { TimeFormatter.formatBytes(context, it) }
            rows += DetailRow(
                label = stringResource(R.string.detail_label_split_entry, split.path, size),
                value = formatField(split.sha256) { it },
            )
        }
    }
    return rows
}

@Composable
private fun signatureRows(info: AppInfo): List<DetailRow> {
    val s = info.signature.valueOrNull()
    if (s == null) {
        return listOf(
            DetailRow(
                label = stringResource(R.string.detail_section_signature),
                value = stringResource(R.string.common_unavailable_format, info.signature.unavailableReasonOrNull().orEmpty()),
            )
        )
    }
    val rows = mutableListOf<DetailRow>()
    rows += DetailRow(stringResource(R.string.detail_label_signing_api), s.signingInfoApi)
    val schemeValue = formatField(s.scheme) { it.toString() }
    val evidence = s.scheme.valueOrNull()?.evidence?.let { formatEvidence(it) }
    rows += DetailRow(stringResource(R.string.detail_label_signature_scheme), schemeValue, subtitle = evidence)
    if (s.signers.isEmpty()) {
        rows += DetailRow(stringResource(R.string.common_none), stringResource(R.string.reason_no_signature))
    } else {
        for (cert in s.signers) {
            rows += signerRows(cert)
        }
    }
    return rows
}

@Composable
private fun formatEvidence(evidence: Map<com.applens.core.model.SignatureScheme, String>): String {
    val lines = mutableListOf<String>()
    for ((scheme, text) in evidence) {
        lines.add(stringResource(R.string.detail_scheme_evidence, schemeLabel(scheme), text))
    }
    return lines.joinToString("\n")
}

@Composable
private fun schemeLabel(scheme: com.applens.core.model.SignatureScheme): String = when (scheme) {
    com.applens.core.model.SignatureScheme.V1 -> stringResource(R.string.detail_scheme_v1)
    com.applens.core.model.SignatureScheme.V2 -> stringResource(R.string.detail_scheme_v2)
    com.applens.core.model.SignatureScheme.V3 -> stringResource(R.string.detail_scheme_v3)
    com.applens.core.model.SignatureScheme.V3_1 -> stringResource(R.string.detail_scheme_v3_1)
}

@Composable
private fun signerRows(cert: SignerCertificate): List<DetailRow> = listOf(
    DetailRow(label = stringResource(R.string.detail_label_signer, cert.index), heading = true),
    DetailRow(stringResource(R.string.detail_label_md5), cert.md5),
    DetailRow(stringResource(R.string.detail_label_sha1), cert.sha1),
    DetailRow(stringResource(R.string.detail_label_sha256), cert.sha256),
    DetailRow(stringResource(R.string.detail_label_owner), cert.owner),
    DetailRow(stringResource(R.string.detail_label_subject), cert.subject),
    DetailRow(stringResource(R.string.detail_label_serial), cert.serialNumber),
    DetailRow(stringResource(R.string.detail_label_sig_alg), cert.sigAlgName),
    DetailRow(stringResource(R.string.detail_label_validity), "${cert.notBefore} ~ ${cert.notAfter}"),
    DetailRow(stringResource(R.string.detail_label_public_key), formatField(cert.publicKeyInfo) { it }),
)

@Composable
private fun permissionRows(
    info: AppInfo,
    onShowPermission: (PermissionEntry) -> Unit,
    onCopyName: (String) -> Unit,
): List<DetailRow> {
    val list = info.permissions.valueOrNull()
    if (list == null) {
        return listOf(
            DetailRow(
                label = stringResource(R.string.detail_section_permissions),
                value = stringResource(R.string.common_unavailable_format, info.permissions.unavailableReasonOrNull().orEmpty()),
            )
        )
    }
    if (list.isEmpty()) {
        return listOf(DetailRow(stringResource(R.string.detail_section_permissions), stringResource(R.string.common_none)))
    }
    return list.map { entry -> permissionRow(entry, onShowPermission, onCopyName) }
}

@Composable
private fun permissionRow(
    entry: PermissionEntry,
    onShowPermission: (PermissionEntry) -> Unit,
    onCopyName: (String) -> Unit,
): DetailRow {
    val level = formatField(entry.protectionLevel) { it }
    val granted = formatField(entry.granted) {
        if (it) stringResource(R.string.common_yes) else stringResource(R.string.common_no)
    }
    return DetailRow(
        label = entry.name,
        value = "$level | $granted",
        monoValue = false,
        // R8.1（P3-4）：不用 tooltip（避免长按复制时同时弹气泡）；单击仍打开权限说明弹窗
        tooltip = null,
        // R7-A：单击打开权限说明弹窗；长按复制权限名（而非「级别 | 授予」拼接值）
        onClick = { onShowPermission(entry) },
        onLongClick = { onCopyName(entry.name) },
    )
}

@Composable
private fun componentRows(
    info: AppInfo,
    onShowComponent: (ComponentEntry, String) -> Unit,
    onCopy: (String) -> Unit,
): List<DetailRow> {
    val bundle = info.components.valueOrNull()
    if (bundle == null) {
        return listOf(
            DetailRow(
                label = stringResource(R.string.detail_section_components),
                value = stringResource(R.string.common_unavailable_format, info.components.unavailableReasonOrNull().orEmpty()),
            )
        )
    }
    val groups = listOf(
        stringResource(R.string.detail_label_activities) to bundle.activities,
        stringResource(R.string.detail_label_services) to bundle.services,
        stringResource(R.string.detail_label_receivers) to bundle.receivers,
        stringResource(R.string.detail_label_providers) to bundle.providers,
    )
    val rows = mutableListOf<DetailRow>()
    for ((title, list) in groups) {
        if (list.isEmpty()) {
            rows += DetailRow(label = title, value = stringResource(R.string.common_none), monoValue = false)
            continue
        }
        for (component in list) {
            rows += DetailRow(
                label = component.name,
                value = title,
                monoValue = false,
                // R8.1（P3-4）：不用 tooltip（避免长按复制时同时弹气泡）；单击仍打开组件说明弹窗
                tooltip = null,
                // R7-A：单击打开组件说明弹窗；长按复制组件类名并弹提示
                onClick = { onShowComponent(component, title) },
                onLongClick = { onCopy(component.name) },
            )
        }
    }
    return rows
}

/** 弹窗内一行说明：标签 12sp 灰 + 值 13sp（可多行换行，行高 21sp，不参与跑马灯）。 */
@Composable
private fun InfoLine(
    label: String,
    value: String,
    valueColor: Color = LocalSmartisanTokens.current.textPrimary,
    mono: Boolean = false,
    bold: Boolean = false,
) {
    val tokens = LocalSmartisanTokens.current
    val dims = LocalSmartisanDims.current
    Column(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
        SmartisanText(
            text = label,
            marquee = false,
            style = TextStyle(fontSize = 12.sp, color = tokens.textSecondary),
        )
        SmartisanText(
            text = value,
            marquee = false,
            style = TextStyle(
                fontSize = dims.CenterDialogBodySize,
                fontWeight = if (bold) FontWeight.Medium else FontWeight.Normal,
                color = valueColor,
                lineHeight = dims.CenterDialogBodyLineHeight,
                fontFamily = if (mono) FontFamily.Monospace else FontFamily.SansSerif,
            ),
        )
    }
}

/** 权限说明弹窗：全名 / 中文名 / 说明 / 保护级别 / 是否已授予；未收录权限给出诚实说明。 */
@Composable
private fun PermissionInfoDialog(
    entry: PermissionEntry,
    onCopy: () -> Unit,
    onDismiss: () -> Unit,
) {
    val tokens = LocalSmartisanTokens.current
    val glossary = remember(entry.name) { PermissionGlossary.find(entry.name) }
    val displayName = glossary?.displayName ?: stringResource(R.string.permission_unknown_name)
    val description = glossary?.description ?: stringResource(R.string.permission_unknown_desc)
    val levelText = formatField(entry.protectionLevel) { it }
    val grantedText = formatField(entry.granted) {
        if (it) stringResource(R.string.common_yes) else stringResource(R.string.common_no)
    }
    SmartisanCenterDialog(
        visible = true,
        title = stringResource(R.string.permission_dialog_title),
        onDismiss = onDismiss,
        primaryText = stringResource(R.string.dialog_known),
        secondaryText = stringResource(R.string.dialog_copy_permission),
        onSecondary = onCopy,
    ) {
        InfoLine(
            label = stringResource(R.string.label_permission_name),
            value = entry.name,
            valueColor = tokens.textPrimary,
            mono = true,
        )
        InfoLine(
            label = stringResource(R.string.label_display_name),
            value = displayName,
            valueColor = if (glossary != null) tokens.textEmphasis else tokens.red,
            bold = true,
        )
        InfoLine(
            label = stringResource(R.string.label_description),
            value = description,
            valueColor = tokens.textPrimary,
        )
        InfoLine(
            label = stringResource(R.string.label_protection_level),
            value = levelText,
            valueColor = tokens.textPrimary,
        )
        if (glossary != null) {
            InfoLine(
                label = stringResource(R.string.label_glossary_level),
                value = glossary.protectionLevel,
                valueColor = tokens.textSecondary,
            )
        }
        InfoLine(
            label = stringResource(R.string.label_granted),
            value = grantedText,
            valueColor = tokens.textPrimary,
        )
    }
}

/** 组件说明弹窗：类名、类型中文 + 一句话作用、exported/enabled/permission、intent-filter 摘要。 */
@Composable
private fun ComponentInfoDialog(
    component: ComponentEntry,
    typeTitle: String,
    onCopy: () -> Unit,
    onDismiss: () -> Unit,
) {
    val tokens = LocalSmartisanTokens.current
    val typeDesc = when (component.type) {
        ComponentType.ACTIVITY -> stringResource(R.string.component_desc_activity)
        ComponentType.SERVICE -> stringResource(R.string.component_desc_service)
        ComponentType.RECEIVER -> stringResource(R.string.component_desc_receiver)
        ComponentType.PROVIDER -> stringResource(R.string.component_desc_provider)
    }
    val exportedText = formatField(component.exported) {
        if (it) stringResource(R.string.common_yes) else stringResource(R.string.common_no)
    }
    val enabledText = formatField(component.enabled) {
        if (it) stringResource(R.string.common_yes) else stringResource(R.string.common_no)
    }
    val permissionText = formatField(component.permission) { it }
    val launchModeText = formatField(component.launchMode) { it }
    val actionLabel = stringResource(R.string.detail_label_action)
    val categoryLabel = stringResource(R.string.detail_label_category)
    val filters = component.intentFilters
    val filterSummary = buildString {
        append(stringResource(R.string.component_filter_count, filters.size))
        if (filters.isNotEmpty()) {
            val actions = filters.flatMap { it.actions }.distinct()
            val categories = filters.flatMap { it.categories }.distinct()
            if (actions.isNotEmpty()) {
                append("\n").append(actionLabel).append(": ")
                append(actions.take(4).joinToString(", "))
                if (actions.size > 4) append(stringResource(R.string.component_filter_more, actions.size))
            }
            if (categories.isNotEmpty()) {
                append("\n").append(categoryLabel).append(": ")
                append(categories.take(4).joinToString(", "))
                if (categories.size > 4) append(stringResource(R.string.component_filter_more, categories.size))
            }
        }
    }
    SmartisanCenterDialog(
        visible = true,
        title = stringResource(R.string.component_dialog_title),
        onDismiss = onDismiss,
        primaryText = stringResource(R.string.dialog_known),
        secondaryText = stringResource(R.string.dialog_copy_component),
        onSecondary = onCopy,
    ) {
        InfoLine(
            label = stringResource(R.string.label_component_name),
            value = component.name,
            mono = true,
        )
        InfoLine(
            label = stringResource(R.string.label_component_type),
            value = "$typeTitle（$typeDesc）",
            valueColor = tokens.textEmphasis,
            bold = true,
        )
        InfoLine(
            label = stringResource(R.string.detail_label_exported),
            value = exportedText,
        )
        InfoLine(
            label = stringResource(R.string.detail_label_enabled),
            value = enabledText,
        )
        InfoLine(
            label = stringResource(R.string.detail_label_permission),
            value = permissionText,
        )
        if (component.type == ComponentType.ACTIVITY) {
            InfoLine(
                label = stringResource(R.string.detail_label_launch_mode),
                value = launchModeText,
            )
        }
        InfoLine(
            label = stringResource(R.string.detail_label_intent_filters),
            value = filterSummary,
        )
    }
}
