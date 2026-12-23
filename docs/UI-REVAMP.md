# AppLens UI 改造规范（增量 R2）

用户反馈（2026-12-23）与参考来源：用户自有仓库 `ODDSTEP/SmartisanMusic-Revived` 源码级取证（`ui/components/ShadowDrawable.kt`、`ui/settings/SettingsComponents.kt`、`ui/settings/ThemeSettingsPage.kt`、`ui/songs/SmartisanSongsSortHeader.kt`、`res/drawable-xxhdpi/filter_btn_*.9.png`、`list_content_item_*_shadow.9.png`）。

**冲突处理**：本文件与 `UI-REFERENCE.md` 冲突处，以本文件为准；实施后需在 UI-REFERENCE.md 追加「§10 修订」。

---

## 1. 顶栏/底栏空白带（必须修）

现象（用户截图）：上下滚动时，靠近顶栏/底栏会出现一条空白横带，把滚动内容粗暴截断。

根因：`SmartisanBars.kt` 在顶栏下方、底栏上方各画了 14dp（`BarShadowHeight`）的 `Brush.verticalGradient` 阴影带，它占据布局高度并截断列表。

要求：
- 删除顶栏下方、底栏上方的 14dp 渐变带（含 `Brush.verticalGradient` 及对应 Box），顶栏/底栏与内容区直接相接。
- 内容区（LazyColumn）滚动到顶栏/底栏边缘即可，不允许任何渐变遮罩、遮罩 padding、占位条；列表末尾只保留 12dp 底部留白。
- 自检：`grep -rn "BarShadowHeight\|verticalGradient" app/src/main/kotlin` 应无相关残留（浮动层的阴影除外）。

## 2. 卡片/阴影规范（学习锤子音乐）

锤子音乐的事实模型：
- **一组行 = 一张卡片**；卡片内相邻行之间只有一条内缩分割线（左缩进 18dp，带图标行 60dp）。
- **阴影只出现在整组卡片的顶部与底部**（`list_content_item_top_shadow` / `bottom_shadow`），中间行没有阴影、没有圆角；左右两侧不画阴影。
- 组首行：顶部 10dp 圆角 + 卡片上方阴影；组尾行：底部 10dp 圆角 + 卡片下方阴影；单行组：上下都圆角 + 上下阴影；中间行：直角、白底、无阴影。
- 组与组之间间距 12dp；组标题在卡片外上方（13.5sp 灰字，左缩进 18dp），标题与卡片间 6dp。
- 卡片左右距屏幕 12dp；卡片色 `tokens.card`，组首/尾行需要 `clip` 到圆角，按下变蓝时不能溢出圆角。
- 禁止：每行独立圆角 + 四周阴影；卡片套卡片；卡片内再放带阴影的子卡片。

实现（Compose，自定义，不用 Material）：
- 新增 `SmartisanGroupRow(position: GroupPosition, modifier, content)`（`GroupPosition = SINGLE | TOP | MIDDLE | BOTTOM`），或等价组件：由 position 决定圆角、顶部/底部阴影、以及是否画底部分割线（非组尾才画，缩进按是否带图标决定）。
- 阴影实现建议：组首行用 `drawBehind` 在卡片上方画 6dp 垂直渐隐（多层圆角矩形或 `Brush.verticalGradient` 裁剪到圆角上方），底部 4dp 略重（峰值约 0.14 黑）；仅垂直方向，不扩左右。用 `tokens.shadow` 令牌。
- 现有 `SmartisanCard` 若继续保留，只用于「单张独立卡片」，必须改为上述阴影模型；优先迁移到 `SmartisanGroupRow`。

改造范围：
- **应用列表**：`LazyColumn` 内按 section 直接逐行渲染（保持懒加载与滚动性能），同一 section 首行 `TOP`、末行 `BOTTOM`、其余 `MIDDLE`、只有一行用 `SINGLE`；用户应用、系统应用、本地安装包各为一个组。行与行之间没有垂直间距（连续白块）。
- **详情页**：每个 section 的所有行放进同一组卡片（首/中/尾），展开的组件详情行也属于该组；section 之间 12dp。
- **设置页**：见 §5。
- **图标工作台**：逐张卡片改为组卡片模型（每张卡片内部多行时只有首尾阴影）；算法/格式按钮改分段控件（见 §3），缩写视觉噪音。
- 空态/加载/错误/权限受限提示：不要用带重阴影的卡片，改为居中/左对齐灰字说明 + 按钮（可保留一张无阴影的浅色容器或纯文字区）。

## 3. 应用列表页

### 3.1 搜索框
白色 10dp 圆角、0.5dp 细边、**无外扩阴影**；其余交互（清除按钮等）不变。

### 3.2 筛选分段控件（仿锤子音乐 filter_btn_*）
锤子事实：`filter_btn_left/middle/right.9.png` 拼成一条 4 段联动控件：白底 + 浅灰细边；选中/按下段为灰色填充（#B0B0B0 附近）+ 白色文字；整体圆角约 5dp，段间有 1dp 分隔线。

要求：
- 分段项：**全部 / 用户 / 系统 / 安装包**（4 段等宽），高度 30dp，整行宽（左右 12dp margin），**不要**再用蓝色胶囊按钮。
- 令牌（加到 SmartisanTokens，日/夜两套）：
  - day：轨道底 `#FFFFFF`、边框 `#D9D9D9`、未选中文字 `#4A4A4A`、选中底 `#B3B3B3`、选中文字 `#FFFFFF`
  - night：轨道底 `#34373C`、边框 `#4A4D52`、未选中文字 `#D2D3D5`、选中底 `#5C6066`、选中文字 `#FFFFFF`
- 选中段文字 13.5sp Medium；未选中 13.5sp Regular；段内文字单行居中。
- 按下态 = 选中底（略深 8%），不做涟漪。
- 右侧排序图标按钮保持 36dp 热区，位于同一行；两者之间留 4dp。
- 列表切换筛选时收起排序浮层。

### 3.3 排序浮层
- 点击排序图标，在按钮下方右对齐展开小浮层（`androidx.compose.ui.window.Popup`，`focusable = true`, `dismissOnClickOutside = true`；不要用 Material3 DropdownMenu）。
- 浮层宽约 172dp，白底/夜间 `tokens.card`、10dp 圆角、0.5dp 细边、仅底部阴影（同卡片规范）；内有 3 行（高 44dp）：**名称 / 更新时间 / 大小**，左侧 15sp 文字，右侧选中项显示蓝色对勾，当前排序项文字为蓝色并带方向箭头 `↑` / `↓`。
- 行为：
  - 点击**当前**排序方式 → 切换升序/降序，浮层保持展开，箭头即时翻转。
  - 点击**其他**排序方式 → 切换到该项的默认方向（名称默认升序；更新时间、大小默认降序），浮层保持展开。
  - 点击浮层外的页面任意区域 / 切换筛选 / 滚动列表 → 收起。
  - 点击排序图标本身可切换展开/收起。
- 状态持久化：`SettingsRepository` 由 `sortMode: Int` 升级为 `sortKey: Int`（0 名称 / 1 更新时间 / 2 大小）+ `sortAscending: Boolean`；`AppListViewModel` 输出 `sortKey`、`sortAscending`、`sortOpen` 与对应事件；排序比较逻辑抽到 `:core` 纯函数（如 `AppSorting.sortKeyOf` / comparator）并补 JVM 单测（升/降序、缺失字段排序稳定性）。
- 排序/搜索对安装包列表同样生效。

### 3.4 「安装包」筛选（新功能）

目标：不只是已安装应用，本地文件里的 APK 安装包也能读取信息并进入详情。

数据层：
- `AppFilter` 增加 `ARCHIVE`；`SettingsRepository` 持久化映射（3）。
- 新建 `ArchiveApkDataSource`（或扩展 ApkFileDataSource）：
  - `import(uri: Uri): ImportResult`：用 `contentResolver.openInputStream` 复制到 `context.filesDir/selected_apks/<sha256前12位>-<sanitized 原文件名>.apk`（重名覆盖/跳过）；随后解析。
  - `parse(apkFile: File): FieldValue<AppInfo>`：
    - `pm.getPackageArchiveInfo(path, flags)`，flags 含 ACTIVITIES/SERVICES/RECEIVERS/PROVIDERS/PERMISSIONS，API 28+ 加 `GET_SIGNING_CERTIFICATES`（并可加 `GET_SIGNATURES` 以兼容）；解析失败返回 `Unavailable(READ_FAILED)`，不能抛崩溃。
    - 设置 `appInfo.sourceDir = path; appInfo.publicSourceDir = path` 后再取 label / icon。
    - basic：appName（loadLabel，失败降级 packageName）、versionName/versionCode、minSdk/targetSdk、isSystemApp（按 flags）、applicationClassName、mainActivity（从 activities 中找 MAIN+LAUNCHER，找不到为「无」）、primaryAbi（有则用，否则 `Unavailable`）、compileSdk（>0 才用）、installSource、uid → `Unavailable(ARCHIVE_NOT_APPLICABLE)`。
    - data：sourceDir = 缓存 apk 绝对路径；apkSize = 文件字节数；apkSha256 = 文件 SHA-256；nativeLibraryDir / dataDir → `Unavailable(ARCHIVE_NOT_APPLICABLE)`；splits 为空。
    - install：两项 → `Unavailable(ARCHIVE_NOT_APPLICABLE)`。
    - signature：从 `signingInfo`（API 28+）或 `@Suppress("DEPRECATION") signatures` 取 X509 证书，复用现有 `SignatureDataSource` 的证书→`SignerCertificate` 映射（重构抽取为可复用函数）；签名方案用 `ApkSigningBlockParser.detect(apkFile)`；两者都取不到时 signers 为空且 scheme 标记「无签名」，不编造。
    - permissions：requestedPermissions + protectionLevel（`pm.getPermissionInfo`）；`granted` → `Unavailable(ARCHIVE_NOT_APPLICABLE)`。
    - components：复用 `PackageDataSource` 的组件映射（重构为共享函数/类，避免复制两份）。
    - icon：`pm.getResourcesForApplication(appInfo)` 取 `appInfo.icon` Drawable（失败再尝试其他方式），成功则转 `RgbaImage`，失败 `Unavailable(ICON_EXTRACT_FAILED)`。
  - `listImported(): List<ImportedApk>`：扫描 `selected_apks/*.apk` 重建摘要（重启后仍在）。
- 新增 `FieldReasons.ARCHIVE_NOT_APPLICABLE = "安装包文件不提供"`；确认详情页展示为「不可用（安装包文件不提供）」。
- `AndroidAppInfoRepository` 增加 `getArchiveInfo(apkPath: String): AppInfo`（全字段组装，可复用现有安装版详情组装逻辑）。

UI：
- 筛选切到「安装包」：
  - 列表上方一行右对齐的小按钮/文字按钮「＋ 选择安装包」（13.5sp 蓝色）；点击启动 `ActivityResultContracts.OpenMultipleDocuments`，MIME 用 `arrayOf("*/*")` 保证各家文件管理器可选到 .apk；对每个 URI 调用导入，解析失败/非 APK 以轻提示（snackbar 式文字条或页内提示）如实告知「已跳过 N 个非 APK 文件」。
  - 列表展示已导入 APK：图标（解析出的图标，失败用占位）、应用名、包名副标题、右侧 `版本 x.y`；点击进详情；长按复制 APK 路径（沿用长按提示气泡）。空态：居中灰字「还没有选择本地安装包」+ 蓝字按钮「选择安装包」。
  - 导入过程显示加载中（列表内「正在读取安装包…」轻提示），不阻塞主线程（IO 协程）。
- 详情页路由：`detail/{packageName}?apk={apkPathEncoded}`（Navigation 参数 `apk` 默认空串；路径用 `Uri.encode` 编解码）。`AppDetailViewModel.load(packageName, apkPath)`：apk 非空走 `getArchiveInfo`，否则走原逻辑。安装在装应用路由保持不变。
- 详情页「提取图标」：安装包也能进入图标工作台。扩展 `IconWorkbenchViewModel.selectApp(packageName, appName, apkPath: String? = null)` 与 `IconExtractor`/`IconWorkbenchRepository`（增加带 `apkPath` 的重载/可选参数，提取逻辑与 §archive icon 共用）。工作台的「自适应分层」对安装包不可用 → 如实标注不可用，不崩溃。
- 导出 JSON/TXT 对安装包同样可用（走现有 AppInfo → JSON 构建）。

## 4. 详情页
- 组卡片化（见 §2），section 标题不变。基本信息、安装升级、数据、签名、权限、组件各为一组。
- 组件列表展开的详情行作为同组内后续行（分割线保留，不另起卡片）。
- 「提取图标」：改为组内一行整宽蓝色按钮/行（无嵌套卡片、无额外阴影）。
- 导出、长按复制、气泡等保持不变。

## 5. 设置页（参考锤子音乐）
参考事实：`SettingsSection` = 组标题（小字）+ 一张组卡片；行类型：`SettingsValueRow`（标题 + 右侧值 + 可选箭头 → 进二级页）、`SettingsSwitchRow`（开关）、`SettingsChoiceRow`（二级页内单选，右侧勾选标记）；二级页用返回箭头 + 居中标题。

根页：
- 外观组：行「日夜主题」值「跟随系统 / 日间 / 夜间」+ 箭头 → 二级页「主题模式」。
- 权限组：行「应用列表访问权限」值「可读取 / 受限」+ 箭头 → 直接打开系统应用详情设置（点击整行触发）。
- 关于组：
  - 行「应用洞察 AppLens」值「1.0.0 (build 1)」，无箭头、不可点；
  - 行「放大能力与文案边界」+ 箭头 → 二级页（展示 `settings_boundary_1/2` 全文）；
  - 行「隐私与离线」+ 箭头 → 二级页（展示 `settings_privacy_1/2` 全文）；
  - 行「崩溃日志」值「无记录 / 有 N 条」+ 箭头 → 二级页（状态 + 「导出到下载」按钮；导出结果在页内以 12sp 文案反馈）。
- 组标题 13.5sp 灰字，行高 ≥50dp，标题 15sp，值 13sp 灰；箭头用自绘线形 chevron（`SmartisanIconKind` 新增 `CHEVRON`）。
- 二级页：页面内状态切换（`remember` + `BackHandler`），顶栏带返回箭头与对应标题；底栏保留；二级页内选项/内容同样用组卡片（主题模式三行，右侧蓝色对勾表示当前项，点击立即生效并保留勾选）。
- 移除现有按钮式主题选择与卡片内直接堆按钮的做法；删除不再使用的字符串（保留仍有用的）。
- 新增字符串：`settings_sub_theme`、`settings_theme_summary`（可复用 theme_*）、`settings_sub_boundary`、`settings_sub_privacy`、`settings_sub_crash`、`settings_crash_state_none`、`settings_crash_state_count`、`settings_crash_export` 等，全部进 `strings.xml`。

## 6. 图标（主理人已完成，不动代码）
- 最终图标：`/workspace/icon-preview/applens-icon-512.png`（512×512，244KB，主体占比 97.9%，四边 alpha≤3）与 `applens-icon-hd.png`（2048×2048），按 v0 光晕曲线。
- 启动图标资源已替换：`mipmap-{mdpi..xxxhdpi}/ic_launcher.png`、`ic_launcher_foreground.png`，`mipmap-anydpi-v26/ic_launcher.xml` 指向新前景，`colors.xml` 增加 `ic_launcher_background`。工程师不要覆盖这些资源。

## 7. 构建与验证
- 沙箱 Android SDK：`/tmp/android-sdk`（若不存在先确认；`local.properties` 写 `sdk.dir=/tmp/android-sdk`，`.gitignore` 已有则忽略，交付前删除 `local.properties` 与 build 目录）。
- 必须通过：`GRADLE_USER_HOME=/tmp/applens-gradle ./gradlew :core:test assembleDebug --no-daemon`。
- `:core` 仍有 43 项单测，另补排序相关单测（≥3 项）；报告实际数量。
- 用 `aapt2 dump badging` 核对启动图标与包信息；用 `unzip -l` 确认 mipmap 资源打包。
- 输出 `IS_PASS: YES/NO`，列改动文件、真实命令输出、未验证项（真机运行时）。

---

## R3 修订（2026-12，照抄锤子音乐 / 色彩工坊 / 歌词工坊）

> 本节与上文冲突处，以本节与 `docs/UI-REVAMP-R3.md` 为准；已按参考源码实测数值落实。

- **真沉浸（§1）**：`MainActivity` 启用 `enableEdgeToEdge`（透明状态栏/导航栏 + `isNavigationBarContrastEnforced=false`）；`SmartisanTopBar` 改为 `Column(background=titleBar){ Spacer(statusBars); 50dp 内容行; 0.5dp divider }`，`SmartisanBottomBar` 为 `Column(background=bar){ 0.5dp divider; 61dp Tab 行; Spacer(navigationBars) }`；状态栏/导航栏区域与顶/底栏同色；顶栏标题 20sp Bold、左右 6dp 图标热区、绝对居中；底栏图标 26dp / 文字 11sp、未选中 `#999999`；`tokens.bar` 日间改 `#F7F7F7`。
- **卡片阴影重写（§2）**：删除旧 5 层高 alpha 灰带；`SmartisanGroupRow` 改为向外扩散不占布局的极淡阴影——底部 14 层 × 0.0047（延展 12dp，累计峰值 ≈0.066）、顶部 3 层 × 0.004（3dp，≈0.012）、左右 2 层 × 0.008（2dp，≈0.016）；仅组首/组尾有上下阴影；0.5dp `tokens.border` 只描组外轮廓；圆角 10dp 仅组首/组尾；行间 0.67dp `#F0F0F0`（`tokens.divider`）分隔线（带图标缩进 72dp、值行通栏），组尾不画。
- **间距/字体（§3）**：组标题 13.5sp Bold `#80000000`（夜 `0x99F2F2F2`），左 18dp、上 7dp、下 7dp；卡片左右 12dp；列表/设置行最小高度 60dp，图标 48dp；列表行标题 16sp `#353539`、副文/值 12.5sp `#80000000`；设置行 17sp / 值 13.5sp 蓝 + 10dp chevron（无箭头值为灰）；顶栏标题 `#99000000`（夜 `#F2F2F2`）。
- **应用列表（§4）**：搜索框无阴影（7dp 上距 / 8dp 下距）；排序浮层 8dp 圆角、上下 6dp 内边距、44dp 行、15sp、左右 16dp、仅底部 6dp 极淡阴影；空态/权限提示均为纯文字。
- **安装包自动扫描（§5）**：新增 `READ_EXTERNAL_STORAGE(maxSdk 32)` 与 `MANAGE_EXTERNAL_STORAGE`；`ApkScanner` 遍历外部存储（跳隐藏目录 / `Android/data|obb|media` / 符号链接，深度≤10、文件≤3000，异常跳过）找 `.apk`；`PermissionHelper.hasAllFilesAccess / openAllFilesAccessSettings` 判权限与跳转；ViewModel 提供 `archivePermissionGranted / archiveScanning / archiveScanned / archiveScanTruncated / archiveMessage`、`onArchiveTabEntered / rescanArchives`；进入「安装包」Tab 与 `ON_RESUME` 自动扫描；扫描仅取 `getPackageArchiveInfo(path, 0)` 摘要（失败跳过并计提示），图标按行 `produceState` 懒加载 + 64 张 LRU；无权限时纯文字引导「开启权限」；空态「未找到安装包」+「重新扫描」+「手动选择安装包」兜底；手动选择仍复制到 `selected_apks` 并合并。
- **设置页（§6）**：根页三组沿用组卡片并套用 60dp/17sp/蓝色值/10dp chevron；主题二级页 28dp 蓝色对勾；崩溃日志二级页保留 R2 三态与 `Download/AppLens/` 导出。
- **图标工作台（§7）**：步骤提示改纯文字（可换行）；未选应用空态为纯文字 + 蓝色文字按钮「去应用列表选择」；参数/操作改组内行（算法与格式保留分段控件、USM 开关与滑块为行、生成/重置/转 SVG/保存为整宽文字行）；卡片内左右内边距统一 18dp（图片预览 12dp）。
- **长按图标提示（§8）**：新增 `IconHint.kt`（`IconHintController` + 根层 `IconHintLayer`（Popup，不抢焦点）+ `rememberIconHint`），按 `IconNameHint/IconHint` 实现：`#F2333333`、6dp 圆角、12sp 白字、10×5dp 内边距、控件下方 6dp 居中并钳制 8dp、400ms 长按/12dp 位移阈值、轻震、2.2s 显示 + 120ms 淡入、触发后消费剩余手势防误触；所有 `SmartisanIconButton`、行内长按复制与滑块提示统一走根层气泡；删除旧 `drawBehind` 版 `SmartisanTooltip`（修复被 clip 裁剪不可见问题）。
- **底部 Tab（§9）**：`NavHost` 四类 transition 全部 `None`；Tab 跳转使用 `popUpTo(start){ saveState = true } + launchSingleTop + restoreState`，切回保留滚动位置；无 Crossfade/AnimatedContent 残留。
- **清理**：移除 `SmartisanTooltip.kt`、旧 `nineGridShadow`/`verticalGradient` 阴影实现与一批废字符串；`:core` 保持零 android import；未引入 Material3/Monet；未改动图标资源。
