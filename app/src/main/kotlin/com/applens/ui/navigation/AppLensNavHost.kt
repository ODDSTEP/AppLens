package com.applens.ui.navigation

import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import android.app.Application
import android.net.Uri
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.CompositionLocalProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.applens.R
import com.applens.data.repository.AndroidApkExtractRepository
import com.applens.data.repository.AndroidAppInfoRepository
import com.applens.data.repository.AndroidExportRepository
import com.applens.data.repository.ApkExtractRepository
import com.applens.data.repository.AndroidIconWorkbenchRepository
import com.applens.data.repository.DataStoreSettingsRepository
import com.applens.data.repository.ExportRepository
import com.applens.data.repository.SettingsRepository
import com.applens.data.source.AndroidIconExtractor
import com.applens.data.source.ApkFileDataSource
import com.applens.data.source.ArchiveApkDataSource
import com.applens.data.source.PackageDataSource
import com.applens.data.source.SignatureDataSource
import com.applens.ui.components.BottomTabItem
import com.applens.ui.components.CopyToastController
import com.applens.ui.components.CopyToastHost
import com.applens.ui.components.CrashLogDialog
import com.applens.ui.components.IconHintController
import com.applens.ui.components.IconHintLayer
import com.applens.ui.components.LocalCopyToastController
import com.applens.ui.components.LocalMarqueeEnabled
import com.applens.ui.components.LocalSheetController
import com.applens.ui.components.SheetController
import com.applens.ui.components.SheetHost
import com.applens.ui.components.LocalIconHintController
import com.applens.ui.components.SmartisanAnimatedSheet
import com.applens.ui.components.SmartisanBottomBar
import com.applens.ui.components.SmartisanButton
import com.applens.ui.components.SmartisanIconKind
import com.applens.ui.components.SmartisanButtonStyle
import com.applens.ui.screen.AppDetailScreen
import com.applens.ui.screen.AppListScreen
import com.applens.ui.screen.IconWorkbenchScreen
import com.applens.ui.screen.SettingsAboutScreen
import com.applens.ui.theme.BarShadowProfile
import com.applens.ui.theme.LocalSmartisanDims
import com.applens.ui.theme.LocalSmartisanTokens
import com.applens.ui.theme.SmartisanTheme
import com.applens.update.UpdateViewModel
import com.applens.viewmodel.AppDetailViewModel
import com.applens.viewmodel.AppListViewModel
import com.applens.viewmodel.CrashExportResult
import com.applens.viewmodel.IconWorkbenchViewModel
import com.applens.viewmodel.SettingsViewModel
import com.applens.util.AppLogger
import kotlinx.coroutines.launch
import com.applens.ui.components.SmartisanText

private class AppRepositories(application: Application) {
    private val packageDataSource = PackageDataSource(application)
    private val signatureDataSource = SignatureDataSource(application)
    private val apkFileDataSource = ApkFileDataSource(application)
    private val iconExtractor = AndroidIconExtractor(application)
    private val archiveDataSource = ArchiveApkDataSource(application)

    val appInfo = AndroidAppInfoRepository(
        packageDataSource, signatureDataSource, apkFileDataSource, iconExtractor, archiveDataSource
    )
    val workbench = AndroidIconWorkbenchRepository(iconExtractor)
    val export: ExportRepository = AndroidExportRepository(application)
    val apkExtract: ApkExtractRepository = AndroidApkExtractRepository(application)
    val settings: SettingsRepository = DataStoreSettingsRepository(application)
}

private fun <VM : ViewModel> factoryOf(create: () -> VM): ViewModelProvider.Factory =
    object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = create() as T
    }

/** 应用根：主题切换仅重组色板，不重建 Activity / ViewModel / 导航栈。 */
@Composable
fun AppLensRoot() {
    val context = LocalContext.current
    val application = context.applicationContext as Application
    val repositories = remember(application) { AppRepositories(application) }

    val settingsVm = viewModel<SettingsViewModel>(
        factory = factoryOf { SettingsViewModel(application, repositories.settings, repositories.export) }
    )
    val listVm = viewModel<AppListViewModel>(
        factory = factoryOf { AppListViewModel(repositories.appInfo, repositories.settings, application) }
    )
    val detailVm = viewModel<AppDetailViewModel>(
        factory = factoryOf {
            AppDetailViewModel(repositories.appInfo, repositories.export, repositories.apkExtract)
        }
    )
    val workbenchVm = viewModel<IconWorkbenchViewModel>(
        factory = factoryOf { IconWorkbenchViewModel(repositories.workbench) }
    )
    val updateVm = viewModel<UpdateViewModel>(
        factory = factoryOf { UpdateViewModel(application) }
    )

    val themeMode by settingsVm.themeMode.collectAsStateWithLifecycle()
    val marqueeEnabled by settingsVm.marqueeEnabled.collectAsStateWithLifecycle()
    val hintController = remember { IconHintController() }
    val sheetController = remember { SheetController() }
    val copyToastController = remember { CopyToastController() }
    SmartisanTheme(themeMode) {
        CompositionLocalProvider(
            LocalIconHintController provides hintController,
            LocalSheetController provides sheetController,
            LocalCopyToastController provides copyToastController,
            LocalMarqueeEnabled provides marqueeEnabled,
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                AppLensNavHost(
                    listViewModel = listVm,
                    detailViewModel = detailVm,
                    workbenchViewModel = workbenchVm,
                    settingsViewModel = settingsVm,
                    updateViewModel = updateVm,
                    exportRepository = repositories.export,
                )
                // 根层 overlay 顺序：长按气泡 → 复制提示 → 底部弹层（最上层，遮罩盖住其它）
                IconHintLayer(controller = hintController)
                CopyToastHost(controller = copyToastController)
                SheetHost(controller = sheetController)
            }
        }
    }
}

@Composable
private fun AppLensNavHost(
    listViewModel: AppListViewModel,
    detailViewModel: AppDetailViewModel,
    workbenchViewModel: IconWorkbenchViewModel,
    settingsViewModel: SettingsViewModel,
    updateViewModel: UpdateViewModel,
    exportRepository: ExportRepository,
) {
    val context = LocalContext.current
    val tokens = LocalSmartisanTokens.current
    val scope = rememberCoroutineScope()
    val navController: NavHostController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val route = backStackEntry?.destination?.route.orEmpty()
    val isDark = when (settingsViewModel.themeMode.collectAsStateWithLifecycle().value) {
        1 -> true
        0 -> false
        else -> androidx.compose.foundation.isSystemInDarkTheme()
    }

    var showHelp by remember { mutableStateOf(false) }
    val crashLog by settingsViewModel.crashLog.collectAsStateWithLifecycle()
    val hintController = LocalIconHintController.current
    val copyToast = LocalCopyToastController.current
    // 路由变化（切 tab / 进详情）时收起可能残留的长按气泡
    // R8：离开工作台 Tab（切到应用洞察/设置）时清空工作台已选应用，再切回显示选择器
    LaunchedEffect(route) {
        AppLogger.i("NAV", "路由变化 route=$route")
        hintController?.hide()
        if (route != "workbench") workbenchViewModel.onLeaveTab()
    }

    val tabs = listOf(
        BottomTabItem(stringResource(R.string.nav_apps), SmartisanIconKind.APPS),
        BottomTabItem(stringResource(R.string.nav_workbench), SmartisanIconKind.IMAGE),
        BottomTabItem(stringResource(R.string.nav_settings), SmartisanIconKind.SETTINGS),
    )
    val showBottomBar = route == "apps" || route == "workbench" || route == "settings"
    val selectedTab = when (route) {
        "workbench" -> 1
        "settings" -> 2
        else -> 0
    }

    fun openDetail(packageName: String, apkPath: String?) {
        val route = if (apkPath.isNullOrBlank()) {
            "detail/$packageName"
        } else {
            "detail/$packageName?apk=${Uri.encode(apkPath)}"
        }
        AppLogger.i("NAV", "打开详情页 packageName=$packageName apkPath=$apkPath")
        navController.navigate(route)
    }

    fun switchTab(target: String) {
        AppLogger.i("NAV", "切换底部 Tab target=$target current=$route")
        hintController?.hide()
        val safeTarget = when (target) {
            "workbench" -> "workbench"
            "settings" -> "settings"
            else -> "apps"
        }
        // R7：标准底部导航写法（R3 §9 保留各 tab 滚动位置 + 任意栈一次切换）：
        // popUpTo(apps, inclusive=false, saveState=true) 只弹出 apps 之上的页面（detail / 其它 tab）并按各自
        // destination id 保存状态，apps 本身永不弹出；restoreState=true 在切回 tab 时恢复其保存状态。
        // 应用洞察/详情不再有跳工作台入口，工作台只从底栏进入；非 tab 页面只有 detail，
        // 其保存状态挂在 detail id 下，不会随 apps / workbench / settings 被恢复，因此不会出现「切 tab 不切换」。
        navController.navigate(safeTarget) {
            popUpTo(START_ROUTE) {
                inclusive = false
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val dims = LocalSmartisanDims.current
    val density = LocalDensity.current
    // 系统栏 inset 在组合阶段读取（WindowInsets.statusBars / navigationBars 为 @Composable getter）
    val topInsetPx = WindowInsets.statusBars.getTop(density).toFloat()
    val navInsetPx = WindowInsets.navigationBars.getBottom(density).toFloat()
    Box(modifier = Modifier.fillMaxSize()) {
    Column(modifier = Modifier.fillMaxSize()) {
        NavHost(
            navController = navController,
            startDestination = START_ROUTE,
            modifier = Modifier.weight(1f),
            enterTransition = { EnterTransition.None },
            exitTransition = { ExitTransition.None },
            popEnterTransition = { EnterTransition.None },
            popExitTransition = { ExitTransition.None },
        ) {
            composable("apps") {
                AppListScreen(
                    viewModel = listViewModel,
                    onOpenDetail = { pkg, apkPath -> openDetail(pkg, apkPath) },
                    onToggleTheme = settingsViewModel::toggleTheme,
                    onHelp = {
                        AppLogger.i("NAV", "打开帮助弹窗")
                        showHelp = true
                    },
                    isDark = isDark,
                )
            }
            composable(
                route = "detail/{packageName}?apk={apk}",
                arguments = listOf(
                    navArgument("packageName") { type = NavType.StringType },
                    navArgument("apk") {
                        type = NavType.StringType
                        defaultValue = ""
                    },
                ),
            ) { entry ->
                val pkg = entry.arguments?.getString("packageName").orEmpty()
                val rawApk = entry.arguments?.getString("apk").orEmpty()
                val apkPath = if (rawApk.isBlank()) null else Uri.decode(rawApk)
                AppDetailScreen(
                    packageName = pkg,
                    apkPath = apkPath,
                    viewModel = detailViewModel,
                    onBack = { navController.popBackStack() },
                    onToggleTheme = settingsViewModel::toggleTheme,
                    onHelp = { showHelp = true },
                    isDark = isDark,
                )
            }
            composable("workbench") {
                IconWorkbenchScreen(
                    viewModel = workbenchViewModel,
                    appListViewModel = listViewModel,
                    exportRepository = exportRepository,
                    onToggleTheme = settingsViewModel::toggleTheme,
                    onHelp = { showHelp = true },
                    onGoToApps = { switchTab("apps") },
                    isDark = isDark,
                )
            }
            composable("settings") {
                SettingsAboutScreen(
                    viewModel = settingsViewModel,
                    updateViewModel = updateViewModel,
                    onToggleTheme = settingsViewModel::toggleTheme,
                    onHelp = { showHelp = true },
                    isDark = isDark,
                )
            }
        }
        if (showBottomBar) {
            SmartisanBottomBar(
                tabs = tabs,
                selectedIndex = selectedTab,
                onSelect = { index ->
                    val target = when (index) {
                        1 -> "workbench"
                        2 -> "settings"
                        else -> "apps"
                    }
                    switchTab(target)
                },
            )
        }
    }
    // R7-B：顶/底栏 14dp 阴影覆盖层——按锤子音乐 9-patch 实测剖面绘制（BarShadowProfile，46 段 stop，
    // 不是 13.3%→0 的线性渐变）：贴边 34/255≈13.3% 只维持极短一段，t=0.044 即落到 20/255≈7.8%，
    // t=0.2 为 5.5%、t=0.5 为 2.2%、t=0.8 为 0.8%、末端 0，中段比线性渐变轻约 3 倍。
    // 仅 Canvas 绘制：不参与布局（matchParentSize）、无 pointerInput → 不拦截任何触摸。
    val topShadowStops = remember(tokens.barShadow) { BarShadowProfile.topStops(tokens.barShadow) }
    val bottomShadowStops = remember(tokens.barShadow) { BarShadowProfile.bottomStops(tokens.barShadow) }
    Canvas(modifier = Modifier.matchParentSize()) {
        val shadowHeight = dims.BarShadowHeight.toPx()
        val topEdge = topInsetPx + dims.TopBarHeight.toPx()
        drawRect(
            // 顶栏：startY=栏底边(t=0,最重) → endY=栏底边+14dp(t=1,透明)
            brush = Brush.verticalGradient(
                *topShadowStops.toTypedArray(),
                startY = topEdge,
                endY = topEdge + shadowHeight,
            ),
            topLeft = Offset(0f, topEdge),
            size = Size(size.width, shadowHeight),
        )
        if (showBottomBar) {
            val bottomEdge = size.height - navInsetPx - dims.BottomBarHeight.toPx()
            drawRect(
                // 底栏：startY=栏顶边-14dp(远端透明) → endY=栏顶边(贴栏最重)，时间轴与剖面相反
                brush = Brush.verticalGradient(
                    *bottomShadowStops.toTypedArray(),
                    startY = bottomEdge - shadowHeight,
                    endY = bottomEdge,
                ),
                topLeft = Offset(0f, bottomEdge - shadowHeight),
                size = Size(size.width, shadowHeight),
            )
        }
    }
    }

    SmartisanAnimatedSheet(visible = showHelp, onDismiss = {
        AppLogger.d("NAV", "关闭帮助弹窗")
        showHelp = false
    }) {
        SmartisanText(
            text = stringResource(R.string.help_title),
            style = TextStyle(fontSize = 17.sp, color = tokens.textEmphasis),
        )
        Spacer(Modifier.height(8.dp))
        SmartisanText(
            text = stringResource(R.string.help_body),
            marquee = false,
            style = TextStyle(fontSize = 13.sp, color = tokens.textPrimary, lineHeight = 20.sp),
        )
        Spacer(Modifier.height(8.dp))
        SmartisanText(
            text = stringResource(R.string.boundary_full),
            marquee = false,
            style = TextStyle(fontSize = 12.sp, color = tokens.textSecondary, lineHeight = 18.sp),
        )
        Spacer(Modifier.height(8.dp))
        SmartisanText(
            text = stringResource(R.string.boundary_offline),
            marquee = false,
            style = TextStyle(fontSize = 12.sp, color = tokens.textSecondary),
        )
        Spacer(Modifier.height(12.dp))
        SmartisanButton(
            text = stringResource(R.string.common_close),
            style = SmartisanButtonStyle.SECONDARY,
            onClick = { showHelp = false },
            modifier = Modifier.fillMaxWidth(),
        )
    }

    CrashLogDialog(
        visible = crashLog != null,
        title = stringResource(R.string.crash_title),
        message = stringResource(R.string.crash_message),
        logText = crashLog.orEmpty(),
        copyLabel = stringResource(R.string.crash_copy),
        exportLabel = stringResource(R.string.crash_export),
        enterLabel = stringResource(R.string.crash_enter),
        onCopy = {
            if (settingsViewModel.copyCrashLog()) {
                copyToast?.show(context.getString(R.string.copy_toast_format, context.getString(R.string.crash_copy)))
            }
        },
        onExport = {
            AppLogger.i("CRASH_UI", "点击崩溃提示弹窗导出运行日志")
            scope.launch {
                when (val result = settingsViewModel.exportCrashLog()) {
                    is CrashExportResult.Success ->
                        copyToast?.show(context.getString(R.string.log_export_success, result.fileName))
                    is CrashExportResult.Failed ->
                        copyToast?.show(context.getString(R.string.log_export_failed, result.reason))
                    CrashExportResult.NoLog ->
                        copyToast?.show(context.getString(R.string.log_no_content))
                }
            }
        },
        onEnter = { settingsViewModel.dismissCrashLog() },
    )
}

/** 起始页路由（底栏「应用列表」）。 */
private const val START_ROUTE = "apps"
