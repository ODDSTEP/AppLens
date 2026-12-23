# AppLens UI 整改规范 R3（照抄锤子音乐 / 色彩工坊 / 歌词工坊）

用户验收 R2 后的反馈（2026-12-23）：阴影丑陋、状态栏不沉浸、组标题间距错、安装包要手动一个个选、空态/步骤提示做成带阴影的小卡片、长按图标按钮不显示说明气泡、底部 Tab 切换动画诡异。

**取证来源**：`/tmp/sm2repo`（ODDSTEP/SmartisanMusic-Revived 稀疏克隆）中的 `SmartisanDrawablePainter.kt`、`ShadowDrawable.kt`、`SettingsRow.kt`、`SettingsComponents.kt`、`ThemeSettingsPage.kt`、`SmartisanTitleBar.kt`、`MainTitleBar.kt`、`IconNameHint.kt`、`MusicTabContent.kt`、`res/drawable-xxhdpi/list_content_item_*_shadow.9.png`、`group_list_*.9.png`、`res/values/smartisan_tokens.xml`，以及 `/root/.codebuddy/artifact/.../ref/ColorStudio/src/com/example/colorstudio/IconHint.java`。

**冲突处理**：与 R2 规范冲突处，以本文件为准。实施后更新 `docs/UI-REVAMP.md` 末尾追加「R3 修订」。
**铁律**：先读参考源码与素材再改；不要发明视觉，全部照参考数值；改完自查所有页面的卡片/阴影/间距/提示/沉浸。

---

## 1. 顶栏 / 状态栏 / 底栏：真沉浸

参考实现（`SmartisanTitleBar.kt`）：
```kotlin
Column(background(titleBarBackground)) {
    Spacer(Modifier.fillMaxWidth().windowInsetsTopHeight(WindowInsets.statusBars))
    Box(Modifier.fillMaxWidth().height(50.dp)) { ...标题 + 图标... }
    // 不再画 14dp 阴影带
}
```
`MainActivity`：`enableEdgeToEdge()`；`window.isNavigationBarContrastEnforced = false`（Q+）；
`WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !isDark`、`isAppearanceLightNavigationBars = !isDark`（随主题变化更新，日夜切换时也要更新）。

要求：
- **状态栏区域背景必须与顶栏同色**（日间 `#FFFFFF`，夜间 `#292C31`）：顶栏用 `Column(background(titleBar)) { Spacer(windowInsetsTopHeight(statusBars)); Row(height=50dp) }`。现有 `Row.windowInsetsPadding(statusBars).height().background()` 写法背景覆盖不到状态栏，必须改。
- 顶栏内容高度 50dp；标题 20sp、**粗体**、颜色 `#99000000`（夜间 `#F2F2F2`，约 90% 白）；居中。
- 左右图标 36dp 热区，图标尺寸约 22dp，距屏幕边缘 6dp；左右两侧数量不对称时标题仍居中。
- 顶栏底部只允许 0.5dp 分隔线 `tokens.divider`（或极淡 1–2dp 阴影，alpha≤0.03），**禁止再出现 14dp 灰带/任何渐变条**。
- 底栏：`Column(background(tokens.bar)) { 顶部分隔线 0.5dp; Row(height=61dp); Spacer(windowInsetsBottomHeight(navigationBars)) }`——导航栏区域同色延伸。`tokens.bar` 日间改 `#F7F7F7`、夜间 `#292C31`。Tab 图标 26dp，文字 11sp；选中 accent，未选中 `#999999`。
- 所有 4 个页面（列表/详情/工作台/设置）共用这两个 bar 组件，必须全部沉浸。

## 2. 卡片与阴影：按锤子音乐 9-patch 实测重写

实测（素材为 xxhdpi，1dp=3px）：
- 卡片背景 `group_list_*.9.png`：白色 `#FFFFFF`，圆角实测 26px ≈ **9–10dp**；行间分隔线在背景底部、颜色 **#F0F0F0**、2px ≈ 0.67dp、**通栏（不缩进）**。
- 阴影 `list_content_item_{top,middle,bottom,single}_shadow.9.png`（122×158px）：卡片内容区四周留白 25px≈8.3dp（左右）/43px≈14.3dp（上下）；**可见阴影极淡**：
  - 水平两侧：边缘 alpha ≈ 5/255（≈2%），向外 8dp 衰减到 0；
  - 顶部（top/single）：边缘 alpha ≈ 2/255，向上衰减；
  - 底部（bottom/single）：边缘 alpha ≈ 14/255（≈5.5%），向下 ~14dp 衰减到 0，峰值 24/255（≈9%）仅在卡片正下方 1–2dp；
  - 卡片边缘有 1px 稍深轮廓（alpha≈18/255）。

**R2 的问题**：5 层硬边圆角矩形、峰值 14% 且上下各 6/4dp 均强，形成明显灰带与硬边；设置页每张单卡上下都有灰条；看起来像廉价阴影。必须重做：

实现 `SmartisanGroupRow` 阴影：
- 禁止用 5 层高 alpha 的 band；改为**极淡多层软阴影**（建议 ≥12 层、单层 alpha ≤0.008，累计峰值 ≤0.06–0.07），或等价的垂直渐变：
  - 底部：卡片下方约 10–12dp，质量集中在下 1–3dp，向下平滑衰减到 0；
  - 左右：仅 2dp 左右的极淡扩散（alpha≤0.02）；
  - 顶部：几乎不可见（0–3dp，alpha≤0.015）；
  - 外缘绝不能有硬边。
- 卡片轮廓加 0.5dp 细边（`tokens.border`，日间 #E2E2E2；夜间 #404348 或更淡），圆角 10dp，只在组首/组尾圆角。
- 行内分隔线：非组尾行画 0.67dp `#F0F0F0`（夜间 `tokens.divider`）通栏线；组尾不画。
- 组内行与行之间零间距；组卡片左右距屏 12dp。
- 中间行不画上下阴影。

通用禁令（全应用自查）：
- 空态提示、说明文字、步骤提示、权限提示、页内小贴士：**一律不用卡片、阴影**，用无背景正文（见 §3、§5）。
- 卡片内不得再套带阴影卡片/独立阴影按钮。
- 卡片内按钮若必须出现，用无阴影的文字按钮/整行操作。

## 3. 间距与字体（照 smartisan_tokens.xml）

参考数值：
- `list_item_left_right_margin` 12dp（卡片左右边距）
- `list_item_min_height` 60dp（设置行/列表行最小高度）
- `primary_text_size` 17sp（设置行标题）
- `settings_item_tips_text_size` 13.5sp（组标题/摘要）
- `settings_row_content_margin_start` 18dp、`settings_row_accessory_margin_end` 8dp
- `settings_row_title_accessory_gap` 12dp
- 组标题（`SettingsSection`）：**上方 7dp、下方 7dp**，左缩进 18dp，13.5sp **Bold**，颜色 `#80000000`（夜间约 60% 白）。组与组之间无额外 Spacer。
- 卡片第一组紧接顶栏后：只留 7dp 再显示组标题（不要额外 6dp/12dp）。
- 列表行（应用列表/安装包列表）：最小高度 60dp，图标 48dp，标题 16sp `#353539`（夜间 `#F2F2F2`），副标题 12.5sp `#80000000`，右侧版本 12.5sp `#80000000`；行内边距水平 12dp；行间分割线 0.67dp 缩进到文字起点（≈72dp）。
- 设置行：高度 60dp；标题 17sp `#353539`；右侧值 13.5sp、颜色 accent（蓝）并带 8–10dp 灰色 chevron；无箭头信息行的值用 `#80000000`。
- 全应用移除旧的 `SectionTitleStart=30dp / Top=12dp / Bottom=6dp / 13.5sp Bold`，改为 `Start=18dp / Top=7dp / Bottom=7dp`。

## 4. 应用列表页（R3 修正）

- 搜索框：无阴影；白底、10dp 圆角、0.5dp 细边、高约 36dp；与顶栏间 7dp；与下方分段控件间 8dp。
- 分段控件维持 R2（4 段、30dp 高、白底/选中灰），与卡片左右边距对齐 12dp。
- 分段行与第一个组标题之间 7dp。
- 排序浮层：圆角 8dp、内边距上下 6dp、行高 44dp、文字 15sp、左右 16dp；阴影极淡（同 §2 规则，仅底部 6dp），不要 R2 的大阴影；状态与交互保持 R2。
- 列表行按 §3 尺寸重排（图标 48dp、行高 60dp）。
- 空态/权限提示：纯文字 + 文字按钮（见 §5），无卡片。

## 5. 安装包：自动扫描本机全部 APK（重做）

用户要求：进入「安装包」自动扫描手机存储里的所有安装包，不要一个个手动选。

权限与扫描：
- `AndroidManifest.xml` 增加：
  ```xml
  <uses-permission android:name="android.permission.READ_EXTERNAL_STORAGE" android:maxSdkVersion="32" />
  <uses-permission android:name="android.permission.MANAGE_EXTERNAL_STORAGE" tools:ignore="ScopedStorage" />
  ```
  （仍不申请 INTERNET。）
- 新增 `data/source/ApkScanner.kt`：
  - `scan(roots): List<ScannedApk(path, sizeBytes, modifiedAt)>`，在 `Dispatchers.IO` 执行；遍历 `Environment.getExternalStorageDirectory()`（以及 `context.getExternalFilesDirs(null)` 相关？不需要）；
  - 跳过目录：隐藏目录（`.` 开头）、`Android/data`、`Android/obb`、`Android/media` 下的缓存目录；跳过符号链接；限制深度 ≤ 10、文件总数上限 3000；捕获 `SecurityException`/IO 异常继续；
  - 只收 `.apk`（忽略大小写）且大小 > 0；按 `modifiedAt` 倒序；按 canonicalPath 去重。
- 权限判定：`Environment.isExternalStorageManager()`（API 30+）；API ≤29 用 `READ_EXTERNAL_STORAGE` 运行时权限。新增 `PermissionHelper.hasAllFilesAccess(context)` / `openAllFilesAccessSettings(context)`（API 30+ 用 `Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION` + package uri，异常回退 `ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION`；≤29 走原有运行时请求）。
- 自动流程：ViewModel 增加 `archivePermissionGranted / archiveScanning / archiveScanned / archiveScanTruncated / archiveMessage` 与 `onArchiveTabEntered()`、`rescanArchives()`；列表页在 `filter == ARCHIVE` 时调用；并用 `LifecycleEventObserver(ON_RESUME)` 在从系统设置返回时自动 `onArchiveTabEntered()`（重新判权限→自动扫描，无需用户再点）。
- 解析：扫描得到路径后，在 IO 上批量 `getPackageArchiveInfo(path, 0)` 得到名称/包名/版本作为列表摘要；解析失败的文件跳过并计数提示「已跳过 N 个无法解析的文件」。**图标按需懒加载**：每行进入视野时异步取（`produceState` + `ArchiveApkDataSource.loadIcon(path)` + 内存 LRU 缓存），不要扫描阶段全量解码大图标。详情页点击仍走 `detail/{packageName}?apk={encodedPath}` 全量解析（已有链路）。
- 保留「手动选择」作为次要兜底：手动选择的 URI 仍复制进 `filesDir/selected_apks/` 并合并进列表（扫描时把这个目录也纳入），但入口降级为小号文字按钮，不再是主路径。
- 安装包页 UI（无卡片提示）：
  - 扫描行/操作行：左侧 12.5sp 灰字「已扫描到 N 个安装包」（或「正在扫描本机安装包…」），右侧蓝色文字按钮「重新扫描」；水平 18dp，位于分段控件下方 8dp。
  - 未授权：居中纯文本 14sp `#80000000`：
    「需要「所有文件访问权限」才能自动扫描本机安装包」
    下方蓝色文字按钮「开启权限」；再下方 12.5sp 灰字按钮「手动选择安装包」。无卡片无阴影。
  - 已授权但无结果：居中「未找到安装包」+「重新扫描」+「手动选择安装包」。
  - 列表：按 §3 行样式组成一个组卡片；点击进详情；长按复制 APK 路径（沿用气泡）。
  - 搜索/排序对扫描结果同样生效。
- 详情页/工作台对扫描 APK 的链路保持可用（R2 已通）。

## 6. 设置页（照锤子音乐重排）

- 根页结构（每组：7dp 上空隙 + 13.5sp Bold 组标题（左 18dp、下 7dp）+ 组卡片）：
  - 外观：周期主题行（60dp、17sp 标题、右侧值 13.5sp 蓝色 + 箭头）→ 主题模式二级页。
  - 权限：应用列表访问权限（值「可读取/受限」蓝色 + 箭头）→ 点击直接跳系统设置。
  - 关于：应用洞察 AppLens（值 `1.0.0 (build 1)` 灰、无箭头不可点）；放大能力与文案边界（箭头）；隐私与离线（箭头）；崩溃日志（值「无记录/有 N 条」蓝 + 箭头）。
- 行内左右边距：start 18dp、end 8dp；行间分隔线通栏 #F0F0F0（0.67dp）；按下整行变蓝（`tokens.accent`，白字）且被圆角裁剪。
- 二级页（主题模式/文案边界/隐私/崩溃日志）：顶栏同样沉浸、带返回；内容沿用组卡片；主题模式三行 60dp、17sp、右侧 28dp 蓝色对勾；主题切换即时生效。
- 崩溃日志页：状态 + 「导出到下载」文字/按钮 + 12sp 反馈；保持 R2 的 D-1 修复（IO 线程 + Download/AppLens/ + 三态）。
- 不再保留任何「卡片里塞按钮组」的旧样式；清理无用按钮/字符串。

## 7. 图标工作台：空态与步骤提示去卡片化

- 删除顶部步骤提示的 `SmartisanCard`（截图 3：文字被卡片/阴影截断）。改为**无背景纯文字**：12sp `#80000000`，左右 18dp，上 7dp；内容「提取 → 512×512 高清放大 → 清晰度增强 → 格式选择 → SVG 矢量 → 导出分享」允许自然换行（`Text`/`BasicText` 默认换行），不能截断。
- 未选择应用空态：居中的纯文字 14sp 灰字 + 蓝色文字按钮「去应用列表选择」（点击切到 apps tab）；**不要卡片、不要阴影**。
- 各 section 标题按 §3（18dp 左、7/7dp、13.5sp bold）；各内容卡片按组卡片规范（单一弱阴影、无嵌套）；卡片内左右内边距统一 18dp（图片预览可 12dp）。
- 把「参数/滑块/按钮」整理成组内行：不再出现一个卡片里堆一串按钮；算法/格式分段控件保留；USM 开关/滑块作为组卡片内的行（行高 ≥50dp）；未选择时只显示提示，不显示空卡片。
- 所有 icon-only 按钮接入 §8 的长按提示。

## 8. 长按图标按钮提示（照 IconNameHint / IconHint）

参考实现：`/tmp/sm2repo/.../ui/components/IconNameHint.kt` 与 `ColorStudio/.../IconHint.java`：
- 气泡：底色 `#F2333333`，圆角 6dp，12sp 白字，内边距 10dp×5dp（左右/上下），定位在按钮**下方 6dp**、水平居中于按钮、自动钳制在屏幕左右各 8dp 内；显示 2.2s，120ms 淡入；触发时轻震（LongPress）。
- 触发：按住 400ms 且位移 < 12dp；长按后消费本次手势剩余事件，松手不得触发点击；普通点击/滚动不受影响。
- 实现：在 `AppLensNavHost` 根层放置 `IconHintLayer(controller)`（`Popup`，`focusable=false, dismissOnBackPress=false, dismissOnClickOutside=false`），`Modifier.iconHint(label)` 挂在按钮上（不得被 clip/scale 影响）。
- 覆盖范围：顶栏（主题、帮助、返回、导出）、列表排序按钮、搜索清除按钮、工作台所有图标按钮、导出弹层关闭等**所有 icon-only 按钮**；文案用已有 `tooltip_*` 字符串（如缺则补）。
- 修复现有 `SmartisanIconButton` 的 tooltip 不显示问题（旧实现 drawBehind 画在 clip 内被裁掉）；行内长按复制气泡保留原功能，但视觉用同一套气泡样式。

## 9. 底部 Tab 切换：无动画、保留现场

参考 `MusicTabContent.kt`：各 Tab 页面常驻/直接切换，无过渡动画，滚动位置等现场保留。
- `NavHost` 设置 `enterTransition = { EnterTransition.None }`、`exitTransition = { ExitTransition.None }`、`popEnterTransition = { EnterTransition.None }`、`popExitTransition = { ExitTransition.None }`；如底部 Tab 间仍出现缩放/淡入，彻底查 NavHost/AnimatedContent/Crossfade 并移除。
- 底部 Tab 跳转：`navigate(target) { popUpTo(navController.graph.findStartDestination().id) { saveState = true }; launchSingleTop = true; restoreState = true }`，切回时恢复滚动位置；点击当前 Tab 不重建页面。
- 顶栏/底栏的按下缩放等微交互保留但不做页面过渡。

## 10. 自查与验证

- 自查清单（写进回复，逐项给证据）：
  1. 所有页面状态栏/导航栏区域与顶栏/底栏同色、无灰带；
  2. 全仓无 5 层高 alpha 阴影实现；卡片阴影峰值 ≤0.07、只有组首/组尾；
  3. 全仓无「空态/提示/步骤」卡片；
  4. 组标题上下 7dp、左 18dp；设置行 60dp、标题 17sp；
  5. 安装包页自动扫描 + 权限引导 + 返回自动刷新；
  6. icon-only 按钮全部有长按气泡且不被裁剪；
  7. 底部 Tab 无过渡动画、保留滚动位置；
  8. 无 Material3/Monet；`:core` 零 android import；新增文案进 `strings.xml`。
- 真实构建：`cd /workspace/AppLens && printf 'sdk.dir=/tmp/android-sdk' > local.properties && export ANDROID_HOME=/tmp/android-sdk GRADLE_USER_HOME=/tmp/applens-gradle && ./gradlew :core:test assembleDebug --no-daemon` → BUILD SUCCESSFUL；48 项测试全过（新增排序等不回归）。
- 复制 APK 到 `/workspace/AppLens/AppLens-debug.apk`，清理 `local.properties` 与 build 目录；更新 `docs/UI-REVAMP.md` 追加 R3 修订。
