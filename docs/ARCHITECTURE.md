# AppLens 系统架构设计与任务分解

| 项 | 内容 |
|---|---|
| 文档版本 | v1.0 |
| 架构师 | 高见远（Gao）· 架构师 |
| 输入依据 | `docs/PRD.md`（18 条需求、6 组字段、7 项待确认）、`docs/UI-REFERENCE.md`（锤子风格源码级规范） |
| 包名 | `com.applens`（应用 ID `com.applens`），纯 Kotlin 核心模块 `com.applens.core` |
| 目标平台 | Android 8.0（API 26）– Android 15（API 35） |
| 约束 | 全链路默认离线；禁止 Material 3 默认配色 / Monet 动态取色；核心算法位于无 Android Framework 依赖的纯 Kotlin 层 |

---

## 1. 实现方案与技术选型

### 1.1 PRD 阻塞项拍板（Q2 / Q7 及全部待确认项）

| # | 问题 | 结论 | 理由 / 验收影响 |
|---|---|---|---|
| **Q7** | SDK 版本 | `minSdk = 26`、`targetSdk = 35`、`compileSdk = 35`；AGP `8.7.3`、Kotlin `2.0.21`、Gradle `8.10.2`、JDK `17` | 与 PRD 一致；minSdk 26 必须保留 API 26–27 的 `GET_SIGNATURES` 兼容分支；targetSdk 35 适用 `MediaStore` + SAF，无需 WRITE_EXTERNAL_STORAGE（Android 10+ 分区存储），Android 13+ 分享用 `FileProvider` + `ACTION_SEND` |
| **Q2** | 签名版本 v1/v2/v3 判定口径 | **精确解析，不做特征猜测**：`core` 中以纯 Kotlin 解析 APK 的 ZIP Central Directory（检测 `META-INF/*.SF` + `*.RSA/.DSA/.EC` → v1）与 APK Signing Block（尾部魔数 `APK Sig Block 42`，ID `0x7109871a` → v2、`0xf05368c0` → v3、`0x1b93ad61` → v3.1）；结果输出**已检出的方案集合 + 每方案证据**；APK 不可读时明确显示 `不可用（无法读取 APK 签名块）`，绝不臆断 | 使 REQ-004 可客观验收（与 `apksigner verify -v` 对齐）；解析逻辑在 JVM 纯 Kotlin 层，可用合成 APK 夹具做单元测试，不依赖真机 |
| **Q3** | 首版是否含 AI 超分 | **不含**。首版仅 `Lanczos3/Bicubic + USM` 离线增强；`Enhancer` 接口预留 `NcnnAiEnhancer` 实现位（REQ-012 排入 P1，按需下载模型） | 模型数十 MB 影响包体、低端机 OOM 与 ≤3s 目标；用户原始需求核心是「放大到 512×512 并变清晰 + 选格式 + 矢量图」，本地高质量方案已满足且零隐私风险 |
| **Q4** | 非正方形图标策略 | **长边适配 512 + 居中透明补齐**（`SurfaceFit.FIT_CENTER_TRANSPARENT`），输出恒为 512×512，不裁切、不拉伸 | 满足 REQ-007「与原图对比无拉伸变形」与 REQ-006「不裁切」；透明补齐对 PNG/WebP/ICO 保真，JPEG 按 REQ-008 填白并提示 |
| **Q1** | 分发渠道与权限声明 | 非开发阻塞；manifest 声明 `QUERY_ALL_PACKAGES` 并配 `<queries><intent>` 兜底；权限说明文案集中在 `strings.xml` 与 P5 设置页，供产品/法务后续替换 | Android 14+ `targetSdk>=31` 查询全量应用需此权限；Play 上架需用途声明，国内渠道可能无需，故文案可配置 |
| **Q5** | 受限字段统一文案 | 统一 `FieldValue.Unavailable(reason)` → 展示 `不可用（原因）` / `系统未提供`；无主入口 Activity 显示 `无`；权限保护级别失败显示 `未知` | 从模型层杜绝把受限字段渲染成 `0`、空串或 `null` |
| **Q6** | SVG 描摹可量化阈值 | 首版阈值固定并在 UI 可调：`maxColors = 8`（2–32）、`threshold = 128`（64–192）、`minRegionPixels = 16`、`simplifyEpsilon = 1.2px`；验收以**结构正确性 + 色块数一致性 + 扁平测试图标轮廓还原率 ≥90%**为准（见 §10） | 扁平 logo 与复杂照片效果差异大，须在 P3/P4 明示「扁平图标效果最佳」；量化阈值可在底部弹层调整 |

### 1.2 核心技术难点与选型

1. **无 SDK 环境可验证性（最高优先级约束）**
   - 采用 **双模块架构**：`:core` 为 `kotlin("jvm")` 纯 Kotlin 模块（零 `android.*` 依赖，仅用 JDK `java.util.zip` / `java.io`），`:app` 为 AGP Application 模块。
   - `:core` 以 `RgbaImage(IntArray, width, height)`（ARGB_8888）作为图像中间表示，所有重采样、USM、方形适配、PNG/ICO 封装、SVG 描摹、指纹格式化、APK 签名块解析均为纯函数。
   - `settings.gradle.kts` 依据 `ANDROID_HOME` / `local.properties` 的 `sdk.dir` 或 `-PwithAndroid=true` **条件包含 `:app`**：无 SDK 沙箱执行 `./gradlew :core:test` 可完整编译并跑 JUnit5 单元测试；装有 SDK 的机器自动包含 `:app`，直接 `./gradlew assembleDebug`。
   - Android 侧仅做 `Bitmap ↔ RgbaImage` 桥接（`BitmapBridge`）、`Bitmap.compress` 的 WebP/JPEG 编码与系统 API 调用。

2. **图标放大与清晰度增强（REQ-007 / REQ-009）**
   - `Resampler`：分离式 Lanczos3（a=3，2 lobe 采样窗）与 Bicubic（Catmull-Rom）卷积，支持水平/垂直两遍缩放，预计算权重表保证性能；边缘钳制采样，透明像素按 premultiplied alpha 插值避免黑边。
   - `SquareFit`：先按长边缩放到 512 内（保持宽高比），再居中写入 512×512 全透明画布；原图已是 512×512 时仍执行 USM（满足 REQ-007 边场景）。
   - `UnsharpMask`：高斯模糊（3 通道可分离卷积）→ `out = clamp(src + amount * (src - blur))`，默认 `radius = 1.2px, amount = 0.65`，参数 P1 可调。
   - 文案边界统一由 `strings.xml` 的 `boundary_*` 常量提供，禁止出现「无损放大还原细节」。

3. **多格式输出（REQ-008 / REQ-011 / REQ-010）**
   - PNG：`:core` 自研 `PngEncoder`（IHDR/IDAT/IEND + CRC32 + `Deflater`，RGBA8），保证无 SDK 可测、ICO 内嵌帧可直接复用、输出确定。
   - WebP / JPEG：Android `Bitmap.compress`；JPEG 先与白色画布合成并弹提示。
   - ICO：`ICONDIR(6B, type=1, count=1) + ICONDIRENTRY(16B, 512×512 记为 0, PNG 帧长度/偏移) + PNG 帧`，文件头 `00 00 01 00`。
   - SVG：见下条。

4. **位图转 SVG 矢量（REQ-010，首版必做，非可选项）**
   - 纯 Kotlin `BitmapVectorTracer` 四阶段：
     1. `ColorQuantizer`：中位切分（Median Cut）将像素量化为 `maxColors` 个代表色（含透明色单独处理）；
     2. `ContourTracer`：对每个色类生成二值掩膜，用 Moore 邻域边界跟踪提取闭合像素轮廓（4-邻接，跳过面积 `< minRegionPixels` 的噪点）；
     3. `PathSimplifier`：Ramer-Douglas-Peucker 按 `simplifyEpsilon` 简化折线，再以二次贝塞尔（Midpoint Smoothing）拟合角点，生成紧凑 `<path d="M... Q... Z">`；
     4. `SvgSerializer`：输出 `viewBox="0 0 512 512"`、按面积降序排列的 `<path fill="#RRGGBB" fill-opacity="..."/>` 合法 SVG 文本。
   - 复杂度控制在 `O(N · maxColors + P log P)`，512×512 扁平图标 ≤1s；设 10s 协作式超时检查（REQ-010 异场景）。

5. **签名读取与 APK 签名方案检测（REQ-004）**
   - API 28+：`PackageInfo.signingInfo.apkContentsSigners`（当前 APK 内容签名者）；旋转密钥历史用 `signingCertificateHistory`。API 26–27：`GET_SIGNATURES` 兼容分支。
   - `X509Certificate` → `FingerprintFormatter` 得 MD5(32)/SHA-1(40)/SHA-256(64) 十六进制、冒号分组、Owner/Subject、序列号、sigAlgName、notBefore/notAfter、公钥算法与位数。
   - `ApkSigningBlockParser`：从 `sourceDir` / `splitSourceDirs` 的顺序读取尾部 64KB 定位 EOCD → Central Directory（v1 证据）→ ZIP64 偏移跳转 → APK Signing Block（v2/v3 证据）。全流程在 `:core`，JVM 可测。

6. **架构模式**
   - MVVM + 单向数据流（Compose `StateFlow` / `collectAsStateWithLifecycle`），Repository 隔离 `PackageManager` 与文件 I/O；流水线采用无状态阶段对象（全函数式输入输出），UI 状态在 ViewModel 中持有，确保主题切换、旋转时不重载。

### 1.3 架构分层图

```mermaid
flowchart TB
    subgraph UI["UI 层（Compose，锤子风格设计系统）"]
        S1["P1 应用列表"] & S2["P2 应用详情"] & S3["P3 图标工作台"] & S4["P4 导出弹层"] & S5["P5 设置关于"]
        DS["SmartisanTheme + 令牌 + 通用组件"]
        VM["ViewModels（StateFlow）"]
    end
    subgraph DOMAIN["平台适配层（:app，Android Framework）"]
        REPO["AppInfoRepository / IconWorkbenchRepository / ExportRepository / SettingsRepository"]
        SRC["PackageDataSource / SignatureDataSource / ApkFileDataSource / IconExtractor"]
        BR["BitmapBridge / Bitmap.compress / MediaStore / SAF / FileProvider"]
    end
    subgraph CORE["纯 Kotlin 核心层（:core，零 Android 依赖，JVM 可测）"]
        IMG["RgbaImage / Resampler / UnsharpMask / SquareFit / IconPipeline"]
        FMT["PngEncoder / IcoEncoder / SvgSerializer"]
        VEC["ColorQuantizer / ContourTracer / PathSimplifier / BitmapVectorTracer"]
        CRY["FingerprintFormatter / ApkSigningBlockParser"]
        MOD["FieldValue / AppInfo / IconModels / AppError"]
    end
    S1 & S2 & S3 & S4 & S5 --> DS
    S1 & S2 & S3 & S4 & S5 --> VM
    VM --> REPO
    REPO --> SRC & BR
    SRC & BR --> CORE
    IMG --> FMT & VEC
    CORE --> MOD
```

---

## 2. UI 实现策略（严格复刻锤子风格）

### 2.1 技术选型：Jetpack Compose + 自建主题系统

选择 **Jetpack Compose**，理由：`UI-REFERENCE.md` 本身源自 `SmartisanMusic-Revived` / `LyricForge` 的 Compose 锤子设计系统；Compose 的 `CompositionLocal`、自定义 `DrawModifier`、`InteractionSource` 能精确还原令牌与交互，且状态提升后主题切换仅触发重组、不重建页面。

**为何不用 M3 默认主题**：`MaterialTheme` 的默认色板、28dp 大圆角、 elevation 阴影、Monet 动态取色与锤子风格的固定双主题、`10dp` 圆角 + `0.5dp` 描边 + 九宫格投影、`50dp/61dp` 同色栏、`13.5sp` 静态灰字分组标题、按下变蓝列表行直接冲突（UI-REFERENCE §1、§5）。本项目 **完全不调用 `MaterialTheme` / `dynamicColor` / `rememberModalBottomSheetState`**；仅可选引用 `androidx.compose.material:material-icons-core` 的图标字形（不引入其主题或组件），其余组件全部自建于 `ui/components/`。

### 2.2 令牌对象与主题切换保状态

```kotlin
// ui/theme/SmartisanTokens.kt
data class SmartisanTokens(
    val page: Color, val titleBar: Color, val bar: Color, val card: Color,
    val raised: Color, val raisedPressed: Color, val divider: Color, val border: Color,
    val textPrimary: Color, val textEmphasis: Color, val textSecondary: Color,
    val textTertiary: Color, val sectionText: Color, val textDisabled: Color,
    val accent: Color, val accentPressed: Color, val accentSoft: Color,
    val red: Color, val onAccent: Color, val shadow: Color,
    val stripeColors: List<Color>, // 4 色，周期 16/3dp，宽度比 7:1:7:1
)
object SmartisanDims {
    val TopBarHeight = 50.dp; val BottomBarHeight = 61.dp
    val CardCorner = 10.dp; val CardEdgeMargin = 12.dp; val OuterMargin = 4.dp
    val CardShadowExtents = Rect(8.dp, 6.dp, 8.33.dp, 4.dp)
    val CardBorder = 0.5.dp; val Divider = 0.67.dp
    val SectionTitleSize = 13.5.sp; val SectionTitleStart = 30.dp; val SectionTitleTop = 3.dp
    val IconHotspot = 36.dp; val TabIcon = 24.dp; val TabText = 11.sp
    val DividerIndentWithIcon = 60.dp; val DividerIndentValue = 18.dp
    val TooltipRadius = 6.dp; val TooltipTextSize = 12.sp; val TooltipOffsetY = 6.dp
    val ButtonCorner = 8.dp; val SliderTrackHeight = 8.dp; val SliderThumb = 20.dp
}
val LocalSmartisanTokens = staticCompositionLocalOf { LightSmartisanTokens }
```

- `ThemeMode`（`-1` 跟随系统 / `0` 日间 / `1` 夜间）保存在 `SettingsRepository`（DataStore Preferences），`SettingsViewModel` 暴露 `StateFlow<ThemeMode>`。
- `SmartisanTheme(mode, content)` 通过 `CompositionLocalProvider(LocalSmartisanTokens provides resolvedTokens)` 提供色板，并同步 `WindowInsetsControllerCompat` 状态栏/导航栏明暗；**不重建 Activity、不动 NavController 返回栈、不重置 ViewModel**。
- `MainActivity` 在 manifest 声明 `android:configChanges="uiMode|screenLayout|screenSize|orientation|keyboardHidden|locale"`，系统主题变更亦不重建 Activity，页面状态（Tab、滚动位置、已选 App、已载入图标、处理参数、撤销记录）全部保留。
- 色板 20 个色值与竖纹 4 色严格照抄 `UI-REFERENCE.md` §2、§1（日间 `#F4F4F6/#FFFFFF/.../#14000000`，夜间 `#25282D/#292C31/.../#55000000`）。

### 2.3 关键组件实现映射

| 规范条目 | 组件文件 | 实现要点 |
|---|---|---|
| 空白区竖纹底纹 | `VerticalStripeBackground.kt` | `Modifier.drawBehind` 按周期 `16/3 dp`、段宽 `7/3 : 1/3 : 7/3 : 1/3 dp` 循环绘制 `stripeColors`，叠加在 `tokens.page` 上 |
| 10dp 圆角阴影卡片 | `SmartisanCard.kt` | 外边距 4dp + 卡片边距 8dp = 左右距屏 12dp；`drawBehind` 多层渐隐圆角矩形模拟九宫格投影（外扩 left 8 / top 6 / right 8.33 / bottom 4 dp，下方略重）；本体 `clip(10dp)` + `drawRoundRect(Stroke(0.5.dp), tokens.border)` |
| 50dp 顶栏 / 61dp 底栏 | `SmartisanBars.kt` | 栏体 `tokens.titleBar`（与 `bar` 同色）；顶栏向下、底栏向上 14dp 渐隐阴影（`verticalGradient` + `drawBehind`）；顶栏标题居中 `20sp sans-serif-medium`，左日/夜切换、右帮助；底栏 3 Tab：24dp 图标 + 11sp 文字，选中 `accent` |
| 静态分组标题 | `SmartisanSectionTitle.kt` | `13.5sp` 加粗、`tokens.sectionText`、`padding(start=30.dp, top=3.dp)`，**无点击态、无三角、不折叠** |
| 按下变蓝列表行 | `SmartisanListRow.kt` | `InteractionSource.collectIsPressedAsState()` → 按下底 `accent` + 白字；`0.67dp` 分割线按行型缩进 60dp/18dp；值文本 `fontFamily = Monospace` 右对齐，支持长按复制；按下态至少保持 `ViewConfiguration.getPressedStateDuration()`（防同帧按下释放无反馈） |
| 图标按钮 / 按钮 / 滑块 | `SmartisanControls.kt` | 图标按钮 36dp 热区 + 按下 1.12x（90ms/120ms）+ `accentSoft` 18dp 圆角底；主/次/文字按钮 15sp 粗体、8dp 圆角、14dp/10dp 内边距；滑块 8dp 渐变轨道 + 20dp 白 thumb + 2dp accent 描边 |
| 长按提示气泡 | `SmartisanTooltip.kt` | `pointerInput` 长按（≥500ms）触发 `HapticFeedbackConstants.LONG_PRESS`，`#F2333333` 圆角 6dp 气泡、12sp 白字、控件下方 6dp、水平居中并钳制在 `[8dp, width-8dp]`，120ms 淡入、2.2s 自动消失；挂载于所有图标、按钮及信息值行 |
| 底部弹层 | `SmartisanAnimatedSheet.kt` | 自实现 `Dialog` + `Animatable`：300ms 上滑 + 淡入，缓动 `1-(1-t)^2`，遮罩 `#99000000`，返回键关闭；用于格式选择、SVG 参数、导出结果、崩溃日志 |
| 全屏预览 | `SmartisanControls.kt`（`SmartisanFullscreenPreview`） | 沉浸式铺满整屏，按背景感知亮度（阈值 `0.62`）设置状态栏/导航栏图标明暗，点击任意处关闭；用于图标工作台原图/结果/对比 |
| 页面切换 | `AppLensNavHost.kt` | 层级返回固定标题、分阶段切换图标并横移内容；三 Tab 主壳（应用列表 / 图标工作台 / 设置关于）+ 详情页 + 导出弹层 |

---

## 3. 文件列表及相对路径

> 职责标注遵循「一文件一职责」；`:core` 全部文件零 Android 依赖。

### 3.1 根工程与构建

| 路径 | 职责 |
|---|---|
| `settings.gradle.kts` | 仓库声明；按 SDK 存在性条件 `include(":app")`，恒定 `include(":core")` |
| `build.gradle.kts` | 根级插件版本声明（`apply false`） |
| `gradle.properties` | `org.gradle.jvmargs`、AndroidX、Kotlin 代码风格、`android.useAndroidX=true` |
| `gradle/libs.versions.toml` | 版本目录，固化 AGP/Kotlin/Compose/依赖版本 |
| `gradle/wrapper/gradle-wrapper.properties` | Gradle 8.10.2 分发地址 |
| `gradlew`, `gradlew.bat`, `gradle/wrapper/gradle-wrapper.jar` | Gradle 包装器 |
| `.gitignore` | 忽略 `.gradle/`、`build/`、`local.properties`、`*.apk` |
| `local.properties.example` | SDK 路径示例（不提交真实 `local.properties`） |

### 3.2 `:core` 纯 Kotlin 模块（零 Android Framework 依赖）

| 路径 | 职责 |
|---|---|
| `core/build.gradle.kts` | `kotlin("jvm")`、JDK 17 目标、JUnit5 测试依赖 |
| `core/src/main/kotlin/com/applens/core/model/FieldValue.kt` | `FieldValue<out T>`（`Available` / `Unavailable`）、受限原因常量与文案边界 |
| `core/src/main/kotlin/com/applens/core/model/AppInfo.kt` | §3 全字段数据模型：`AppInfo`、`BasicInfo`、`DataInfo`、`InstallInfo`、`SignatureInfo`、`SignerCertificate`、`PermissionEntry`、`ComponentEntry`、`IntentFilterInfo`、`IconMeta`、`SignatureScheme` |
| `core/src/main/kotlin/com/applens/core/model/IconModels.kt` | `RgbaImage`、`OutputFormat`、`EnhancerMode`、`AdaptiveLayer`、`SurfaceFit`、`IconProcessingParams`、`IconProcessingResult`、`SvgTraceParams`、`SvgTraceResult`、`ExportRequest`、`ExportResult` |
| `core/src/main/kotlin/com/applens/core/error/AppError.kt` | 统一错误模型 `AppError`（数据读取 / 签名 / 图像 / 编码 / 导出 / 取消） |
| `core/src/main/kotlin/com/applens/core/image/RgbaImage.kt` | ARGB_8888 `IntArray` 封装、边界安全像素读写、裁剪、合成、alpha 预乘辅助 |
| `core/src/main/kotlin/com/applens/core/image/Resampler.kt` | Lanczos3 / Bicubic 两遍分离卷积、权重预计算、边缘钳制 |
| `core/src/main/kotlin/com/applens/core/image/SquareFit.kt` | 长边适配 512 + 居中透明补齐、JPEG 白底合成 |
| `core/src/main/kotlin/com/applens/core/image/UnsharpMask.kt` | 可分离高斯模糊 + USM 锐化，参数化强度/半径 |
| `core/src/main/kotlin/com/applens/core/image/IconPipeline.kt` | 无状态流水线 `process(input, params): IconProcessingResult`；支持「原图 / 放大 / 增强」阶段快照供 REQ-015 对比 |
| `core/src/main/kotlin/com/applens/core/format/PngEncoder.kt` | 纯 Kotlin RGBA8 PNG 编码（CRC32 + Deflater） |
| `core/src/main/kotlin/com/applens/core/format/IcoEncoder.kt` | ICONDIR + ICONDIRENTRY + 512×512 PNG 帧封装 |
| `core/src/main/kotlin/com/applens/core/format/SvgSerializer.kt` | SVG 文档序列化（`<svg viewBox>` + 有序 `<path>`） |
| `core/src/main/kotlin/com/applens/core/svg/ColorQuantizer.kt` | 中位切分色彩量化，输出调色板与索引掩膜 |
| `core/src/main/kotlin/com/applens/core/svg/ContourTracer.kt` | Moore 邻域闭合轮廓提取 + 噪点区域过滤 |
| `core/src/main/kotlin/com/applens/core/svg/PathSimplifier.kt` | RDP 折线简化 + 二次贝塞尔平滑拟合 |
| `core/src/main/kotlin/com/applens/core/svg/BitmapVectorTracer.kt` | 描摹总编排、10s 协作式超时检查、量化阈值封装 |
| `core/src/main/kotlin/com/applens/core/crypto/FingerprintFormatter.kt` | MD5/SHA-1/SHA-256 指纹、序列号、有效期、Owner/Subject 格式化 |
| `core/src/main/kotlin/com/applens/core/crypto/ApkSigningBlockParser.kt` | ZIP Central Directory + APK Signing Block 解析 → `SignatureSchemeResult`（v1/v2/v3） |
| `core/src/test/kotlin/com/applens/core/fixtures/ApkFixtureBuilder.kt` | 合成 ZIP / Signing Block 测试夹具 |
| `core/src/test/kotlin/com/applens/core/image/ResamplerTest.kt` | 512×512 输出尺寸、方形适配、无拉伸、性能基线 |
| `core/src/test/kotlin/com/applens/core/image/UnsharpMaskTest.kt` | 强度变化导致像素变化、确定性、OOM 边界 |
| `core/src/test/kotlin/com/applens/core/format/ImageFormatEncoderTest.kt` | PNG 头/IHDR 尺寸、ICO 头 `00 00 01 00` + PNG 帧 |
| `core/src/test/kotlin/com/applens/core/svg/BitmapVectorTracerTest.kt` | 扁平测试图 path 数/颜色数一致、SVG 合法结构、超时 |
| `core/src/test/kotlin/com/applens/core/crypto/SignatureParserTest.kt` | 指纹格式化、v1/v2/v3 组合检测、损坏文件不崩溃 |

### 3.3 `:app` Android 模块 — 配置与资源

| 路径 | 职责 |
|---|---|
| `app/build.gradle.kts` | AGP application、Compose 编译插件、依赖 `:core`、签名与 `buildFeatures.compose` |
| `app/src/main/AndroidManifest.xml` | `QUERY_ALL_PACKAGES`、`<queries>`、`FileProvider`、MainActivity `configChanges` |
| `app/src/main/res/xml/file_paths.xml` | FileProvider 共享目录（cache/external-files） |
| `app/src/main/res/values/strings.xml` | 全量中文文案、受限文案、`boundary_*` 诚实说明、权限引导 |
| `app/src/main/res/values/themes.xml` | 无 Material 的基准 `Theme.AppLens`（`windowNoTitle`、透明系统栏） |
| `app/src/main/res/drawable/ic_app_lens.xml` | 应用自适应图标矢量前景 |
| `app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml` | 自适应 launcher 图标入口 |
| `app/src/main/kotlin/com/applens/AppLensApplication.kt` | 全局崩溃日志捕获（供下次启动弹层）、初始化 |
| `app/src/main/kotlin/com/applens/MainActivity.kt` | Compose 宿主、`setContent { AppLensRoot() }`、系统栏配色与 insets |

### 3.4 `:app` — 数据层与平台适配

| 路径 | 职责 |
|---|---|
| `app/src/main/kotlin/com/applens/data/source/PackageDataSource.kt` | `PackageManager` 查询应用列表、§3 第 1/2/3/5 组字段、权限保护级别与授予状态 |
| `app/src/main/kotlin/com/applens/data/source/SignatureDataSource.kt` | `GET_SIGNING_CERTIFICATES`（API 28+）/ `GET_SIGNATURES`（26–27）兼容、X509 证书解析 |
| `app/src/main/kotlin/com/applens/data/source/ApkFileDataSource.kt` | APK / split APK 大小与 SHA-256、调用 `ApkSigningBlockParser` 判定签名方案 |
| `app/src/main/kotlin/com/applens/data/source/IconExtractor.kt` | launcher 图标提取、原始尺寸/密度/来源类型、`AdaptiveIconDrawable` 前景/背景/合成（REQ-013） |
| `app/src/main/kotlin/com/applens/data/bridge/BitmapBridge.kt` | `Bitmap ↔ RgbaImage`、WebP/JPEG `Bitmap.compress`、JPEG 白底合成 |
| `app/src/main/kotlin/com/applens/data/repository/AppInfoRepository.kt` | 聚合 4 个数据源，输出统一 `AppInfo`（含 `FieldValue.Unavailable`） |
| `app/src/main/kotlin/com/applens/data/repository/IconWorkbenchRepository.kt` | 串联提取→放大→增强→编码→SVG 描摹，缓存阶段快照与参数（支持 REQ-015 对比与重置） |
| `app/src/main/kotlin/com/applens/data/repository/ExportRepository.kt` | MediaStore（相册/下载）、SAF、FileProvider + `ACTION_SEND` 分享、导出结果反馈 |
| `app/src/main/kotlin/com/applens/data/repository/SettingsRepository.kt` | DataStore Preferences：主题模式、排序/筛选偏好、P1 模型开关预留 |
| `app/src/main/kotlin/com/applens/util/ClipboardHelper.kt` | `ClipboardManager` 复制（指纹、包名、任意字段值） |
| `app/src/main/kotlin/com/applens/util/TimeFormatter.kt` | 安装/更新时间、证书有效期本地化格式化 |
| `app/src/main/kotlin/com/applens/util/PermissionHelper.kt` | 列表可见性检测、存储写入/分享权限引导文案 |

### 3.5 `:app` — 锤子风格 UI 层与 ViewModel

| 路径 | 职责 |
|---|---|
| `app/src/main/kotlin/com/applens/ui/theme/SmartisanTokens.kt` | 20 色令牌、竖纹色组、`SmartisanDims` 尺寸常量 |
| `app/src/main/kotlin/com/applens/ui/theme/SmartisanTheme.kt` | `LocalSmartisanTokens`、日夜解析、系统栏明暗同步 |
| `app/src/main/kotlin/com/applens/ui/components/VerticalStripeBackground.kt` | 16/3dp 周期、7:1:7:1 竖纹 `DrawModifier` |
| `app/src/main/kotlin/com/applens/ui/components/SmartisanCard.kt` | 10dp 圆角 + 0.5dp 描边 + 九宫格投影卡片 |
| `app/src/main/kotlin/com/applens/ui/components/SmartisanBars.kt` | 50dp 顶栏、61dp 底栏、14dp 渐隐分层阴影 |
| `app/src/main/kotlin/com/applens/ui/components/SmartisanSectionTitle.kt` | 13.5sp 静态灰字分组标题 |
| `app/src/main/kotlin/com/applens/ui/components/SmartisanListRow.kt` | 按下变蓝行、缩进分割线、等宽值文本、长按复制 |
| `app/src/main/kotlin/com/applens/ui/components/SmartisanTooltip.kt` | 长按提示气泡（震动、120ms 淡入、2.2s 自动消失、屏内钳制） |
| `app/src/main/kotlin/com/applens/ui/components/SmartisanAnimatedSheet.kt` | 300ms 上滑 + 淡入底部弹层与遮罩 |
| `app/src/main/kotlin/com/applens/ui/components/SmartisanControls.kt` | 图标按钮、主/次/文字按钮、滑块、全屏预览 |
| `app/src/main/kotlin/com/applens/ui/components/CrashLogDialog.kt` | 下次启动崩溃日志提示（复制 / 导出到 `Download/AppLens/` / 进入） |
| `app/src/main/kotlin/com/applens/ui/navigation/AppLensNavHost.kt` | 三 Tab 主壳 + 详情/工作台/设置路由，主题切换保状态 |
| `app/src/main/kotlin/com/applens/ui/screen/AppListScreen.kt` | P1 应用列表页（搜索、筛选、排序、空态、权限受限引导、长按进工作台） |
| `app/src/main/kotlin/com/applens/ui/screen/AppDetailScreen.kt` | P2 应用详情页（5 类信息卡片、长按复制、JSON/TXT 导出、提取图标按钮） |
| `app/src/main/kotlin/com/applens/ui/screen/IconWorkbenchScreen.kt` | P3 图标工作台（步骤条、对比预览、参数区、SVG 转换、主按钮） |
| `app/src/main/kotlin/com/applens/ui/screen/ExportSheet.kt` | P4 导出/分享弹窗（格式、尺寸、预估体积、边界说明、保存/分享） |
| `app/src/main/kotlin/com/applens/ui/screen/SettingsAboutScreen.kt` | P5 设置与关于（权限状态、诚实说明、隐私声明、P1 模型管理预留） |
| `app/src/main/kotlin/com/applens/viewmodel/AppListViewModel.kt` | 列表加载、搜索/筛选/排序状态 |
| `app/src/main/kotlin/com/applens/viewmodel/AppDetailViewModel.kt` | 单应用详情加载、JSON/TXT 导出 |
| `app/src/main/kotlin/com/applens/viewmodel/IconWorkbenchViewModel.kt` | 图标提取、512 生成、参数调节、SVG 描摹、导出状态（含取消/超时） |
| `app/src/main/kotlin/com/applens/viewmodel/SettingsViewModel.kt` | 主题模式、权限状态、崩溃日志提示状态 |

---

## 4. 数据结构与接口

### 4.1 核心类图（纯 Kotlin `:core` + `:app` 接口）

```mermaid
classDiagram
    direction TB

    class FieldValue~T~ {
        <<sealed interface>>
    }
    class Available~T~ {
        +T value
    }
    class Unavailable {
        +String reason
    }
    FieldValue <|.. Available
    FieldValue <|.. Unavailable

    class AppInfo {
        +String packageName
        +FieldValue~BasicInfo~ basic
        +FieldValue~DataInfo~ data
        +FieldValue~InstallInfo~ install
        +FieldValue~SignatureInfo~ signature
        +FieldValue~List~PermissionEntry~~ permissions
        +FieldValue~ComponentBundle~ components
        +FieldValue~IconMeta~ icon
    }
    class BasicInfo {
        +FieldValue~String~ appName
        +String versionName
        +Long versionCode
        +FieldValue~Int~ minSdk
        +FieldValue~Int~ targetSdk
        +FieldValue~Int~ uid
        +Boolean isSystemApp
        +FieldValue~String~ mainActivity
        +FieldValue~String~ applicationClassName
        +FieldValue~String~ primaryAbi
        +FieldValue~String~ installSource
        +FieldValue~Int~ compileSdk
    }
    class DataInfo {
        +FieldValue~String~ sourceDir
        +FieldValue~Long~ apkSize
        +FieldValue~String~ nativeLibraryDir
        +FieldValue~String~ dataDir
        +List~SplitApkInfo~ splits
        +FieldValue~String~ apkSha256
    }
    class InstallInfo {
        +FieldValue~Long~ firstInstallTime
        +FieldValue~Long~ lastUpdateTime
    }
    class SignatureInfo {
        +List~SignerCertificate~ signers
        +FieldValue~SignatureSchemeResult~ scheme
        +String signingInfoApi
    }
    class SignerCertificate {
        +Int index
        +String md5
        +String sha1
        +String sha256
        +String owner
        +String subject
        +String serialNumber
        +String sigAlgName
        +String notBefore
        +String notAfter
        +FieldValue~String~ publicKeyInfo
    }
    class SignatureSchemeResult {
        +Set~SignatureScheme~ detected
        +Map~SignatureScheme,String~ evidence
        +FieldValue~String~ unreadableReason
    }
    class PermissionEntry {
        +String name
        +FieldValue~String~ protectionLevel
        +FieldValue~Boolean~ granted
    }
    class ComponentEntry {
        +String name
        +ComponentType type
        +FieldValue~Boolean~ exported
        +FieldValue~Boolean~ enabled
        +FieldValue~String~ permission
        +FieldValue~String~ launchMode
        +List~IntentFilterInfo~ intentFilters
    }
    class IconMeta {
        +Int originalWidth
        +Int originalHeight
        +FieldValue~Int~ density
        +IconSourceType sourceType
    }

    AppInfo *-- BasicInfo
    AppInfo *-- DataInfo
    AppInfo *-- InstallInfo
    AppInfo *-- SignatureInfo
    AppInfo o-- PermissionEntry
    AppInfo o-- ComponentEntry
    AppInfo *-- IconMeta
    SignatureInfo *-- SignerCertificate
    SignatureInfo *-- SignatureSchemeResult
    BasicInfo o-- FieldValue
    DataInfo o-- FieldValue
    InstallInfo o-- FieldValue
```

```mermaid
classDiagram
    direction TB

    class RgbaImage {
        +Int width
        +Int height
        +IntArray pixels
        +get(x,y) Int
        +set(x,y,color) Unit
        +crop(rect) RgbaImage
        +compositeOver(bg) RgbaImage
        +companion fromArgb
    }
    class IconProcessingParams {
        +ResampleAlgorithm algorithm
        +Int targetSize
        +SurfaceFit fit
        +Boolean unsharpEnabled
        +Float usmAmount
        +Float usmRadius
        +OutputFormat format
        +Int jpegQuality
        +AdaptiveLayer layer
        +EnhancerMode enhancer
    }
    class IconProcessingResult {
        +RgbaImage original
        +RgbaImage scaled
        +RgbaImage enhanced
        +IconMeta meta
        +Long durationMs
        +FieldValue~String~ warning
    }
    class SvgTraceParams {
        +Int maxColors
        +Int threshold
        +Int minRegionPixels
        +Float simplifyEpsilon
        +Int timeoutMs
    }
    class SvgTraceResult {
        +String svgText
        +Int pathCount
        +Int colorCount
        +Long durationMs
    }
    class ExportRequest {
        +String fileName
        +OutputFormat format
        +ByteArray bytes
        +ExportTarget target
    }
    class ExportResult {
        +String displayName
        +String uri
        +Long byteCount
        +OutputFormat format
    }
    class AppError {
        <<sealed class>>
    }

    class IconPipeline {
        +process(RgbaImage, IconProcessingParams) IconProcessingResult
        +encode(RgbaImage, OutputFormat, Int) ByteArray
    }
    class Resampler {
        +resize(RgbaImage, Int, Int, ResampleAlgorithm) RgbaImage
    }
    class SquareFit {
        +fit(RgbaImage, Int, SurfaceFit) RgbaImage
    }
    class UnsharpMask {
        +sharpen(RgbaImage, Float, Float) RgbaImage
    }
    class PngEncoder {
        +encode(RgbaImage) ByteArray
    }
    class IcoEncoder {
        +encodePngFrame(ByteArray, Int, Int) ByteArray
    }
    class BitmapVectorTracer {
        +trace(RgbaImage, SvgTraceParams) SvgTraceResult
    }
    class ColorQuantizer {
        +quantize(RgbaImage, Int) PaletteResult
    }
    class ContourTracer {
        +traceMask(BooleanArray, Int, Int, Int) List~Contour~
    }
    class PathSimplifier {
        +simplify(Contour, Float) String
    }
    class FingerprintFormatter {
        +formatHex(ByteArray) String
        +formatColon(ByteArray) String
        +formatCertificate(CertificateLike) SignerCertificate
    }
    class ApkSigningBlockParser {
        +detect(File) SignatureSchemeResult
    }

    IconPipeline --> Resampler
    IconPipeline --> SquareFit
    IconPipeline --> UnsharpMask
    IconPipeline --> PngEncoder
    IconPipeline --> IcoEncoder
    BitmapVectorTracer --> ColorQuantizer
    BitmapVectorTracer --> ContourTracer
    BitmapVectorTracer --> PathSimplifier
    ApkSigningBlockParser ..> SignatureSchemeResult

    class AppInfoRepository {
        <<interface>>
        +getInstalledApps() Flow~List~AppInfo~~
        +getAppInfo(String) AppInfo
    }
    class IconExtractor {
        <<interface>>
        +extract(String) FieldValue~RgbaImage~
        +extractLayers(String) AdaptiveIconLayers
    }
    class Enhancer {
        <<interface>>
        +enhance(RgbaImage, IconProcessingParams) RgbaImage
    }
    class ExportRepository {
        <<interface>>
        +save(ExportRequest) ExportResult
        +share(ExportRequest) Result~Unit,AppError~
    }
    class SettingsRepository {
        <<interface>>
        +themeMode Flow~Int~
        +setThemeMode(Int) Unit
    }
    AppInfoRepository ..> AppInfo
    IconExtractor ..> RgbaImage
    Enhancer ..> IconProcessingParams
    ExportRepository ..> ExportRequest
    ExportRepository ..> ExportResult
```

### 4.2 关键枚举

```kotlin
enum class OutputFormat(val mime: String, val ext: String) {
    PNG("image/png", "png"), WEBP("image/webp", "webp"),
    JPEG("image/jpeg", "jpg"), ICO("image/x-icon", "ico"), SVG("image/svg+xml", "svg");
}
enum class SignatureScheme { V1, V2, V3, V3_1 }
enum class ResampleAlgorithm { LANCZOS3, BICUBIC }
enum class SurfaceFit { FIT_CENTER_TRANSPARENT, FIT_CENTER_WHITE }
enum class EnhancerMode { LOCAL_LANCZOS_USM, AI_NCNN /* P1 预留 */ }
enum class AdaptiveLayer { FOREGROUND, BACKGROUND, COMPOSITE }
enum class ComponentType { ACTIVITY, SERVICE, RECEIVER, PROVIDER }
enum class IconSourceType { NORMAL, ADAPTIVE }
enum class ExportTarget { GALLERY, DOWNLOADS, SHARE }
enum class AppFilter { ALL, USER, SYSTEM }
```

---

## 5. 程序调用流程

### 5.1 应用信息加载（含签名方案判定）

```mermaid
sequenceDiagram
    actor U as 用户
    participant UI as AppListScreen / AppDetailScreen
    participant VM as AppListViewModel / AppDetailViewModel
    participant Repo as AppInfoRepository
    participant Pkg as PackageDataSource
    participant Sig as SignatureDataSource
    participant Apk as ApkFileDataSource
    participant Core as ApkSigningBlockParser (core)
    participant PM as Android PackageManager

    U->>UI: 打开应用列表 / 点击某应用
    UI->>VM: load() / select(packageName)
    VM->>Repo: getInstalledApps() / getAppInfo(pkg)
    par 基本信息 + 数据 + 安装 + 权限组件
        Repo->>Pkg: queryApps / queryBasic / queryData / queryPermissionsAndComponents
        Pkg->>PM: getInstalledPackages(GET_SIGNING_CERTIFICATES 等)
        PM-->>Pkg: List<PackageInfo> / ApplicationInfo
        Pkg-->>Repo: FieldValue 包装结果（缺失→Unavailable(reason)）
    and 签名证书
        Repo->>Sig: readSignatures(pkg, apiLevel)
        alt API >= 28
            Sig->>PM: getPackageInfo(pkg, GET_SIGNING_CERTIFICATES)
        else API 26-27
            Sig->>PM: getPackageInfo(pkg, GET_SIGNATURES)
        end
        PM-->>Sig: SigningInfo / Signature[]
        Sig->>Sig: X509Certificate 解析 → FingerprintFormatter
        Sig-->>Repo: List<SignerCertificate>
    and APK 文件信息 + 签名方案
        Repo->>Apk: analyzeApk(sourceDir, splitSourceDirs)
        Apk->>Apk: 文件流 SHA-256 + 大小
        Apk->>Core: detect(apkFile)
        Core->>Core: EOCD → Central Directory(v1) → Signing Block(v2/v3)
        Core-->>Apk: SignatureSchemeResult
        Apk-->>Repo: DataInfo + SignatureSchemeResult
    end
    Repo-->>VM: AppInfo
    VM-->>UI: StateFlow<UiState.Success(AppInfo)>
    UI->>U: 锤子卡片展示；受限字段显示「不可用（原因）」
```

### 5.2 图标提取与 512×512 处理流水线

```mermaid
sequenceDiagram
    actor U as 用户
    participant UI as IconWorkbenchScreen
    participant VM as IconWorkbenchViewModel
    participant Repo as IconWorkbenchRepository
    participant Ext as IconExtractor
    participant Bridge as BitmapBridge
    participant Pipe as IconPipeline (core)
    participant Res as Resampler / SquareFit / UnsharpMask
    participant Enc as PngEncoder / IcoEncoder / Bitmap.compress

    U->>UI: 长按列表项 / 点击「提取图标」
    UI->>VM: init(packageName)
    VM->>Repo: extract(packageName)
    Repo->>Ext: extract(packageName)
    Ext->>Ext: PackageManager.getApplicationIcon / AdaptiveIconDrawable 合成
    Ext-->>Repo: Drawable + IconMeta(宽高/density/来源)
    Repo->>Bridge: toRgbaImage(drawable)
    Bridge-->>Repo: RgbaImage(原始)
    Repo-->>VM: IconProcessingResult(original)
    VM-->>UI: 展示原图 +「原始 W×H px / density / 类型」

    U->>UI: 点击「生成 512×512 高清图标」
    UI->>VM: generate(params)
    VM->>Repo: process(original, params)
    Repo->>Pipe: process(RgbaImage, params)
    Pipe->>Res: SquareFit.fit(original, 512, FIT_CENTER_TRANSPARENT)
    Res-->>Pipe: scaled(RgbaImage 512×512)
    Pipe->>Res: Resampler.resize(scaled, 512, 512, LANCZOS3)
    Pipe->>Res: UnsharpMask.sharpen(resized, amount, radius)
    Res-->>Pipe: enhanced(RgbaImage 512×512)
    Pipe-->>Repo: IconProcessingResult(original, scaled, enhanced, durationMs)
    Repo-->>VM: result（保留阶段快照供对比/重置）
    VM-->>UI: 展示结果 +「高质量超分/锐化放大，不恢复不存在的细节」

    U->>UI: 选择格式并导出
    UI->>VM: encode(format, quality)
    VM->>Repo: encode(enhanced, format, quality)
    alt PNG
        Repo->>Enc: PngEncoder.encode(RgbaImage)
    else ICO
        Repo->>Enc: PngEncoder.encode → IcoEncoder.encodePngFrame
    else WebP / JPEG
        Repo->>Bridge: toBitmap → Bitmap.compress(JPEG 先白底合成)
    end
    Enc-->>Repo: ByteArray
    Repo-->>VM: ExportRequest(fileName, format, bytes)
```

### 5.3 SVG 矢量描摹与导出/分享

```mermaid
sequenceDiagram
    actor U as 用户
    participant UI as IconWorkbenchScreen / ExportSheet
    participant VM as IconWorkbenchViewModel
    participant Repo as IconWorkbenchRepository
    participant Tracer as BitmapVectorTracer (core)
    participant Q as ColorQuantizer
    participant C as ContourTracer
    participant P as PathSimplifier
    participant Exp as ExportRepository
    participant OS as MediaStore / SAF / ShareSheet

    U->>UI: 点击「转 SVG」并调整阈值/色彩数
    UI->>VM: traceSvg(SvgTraceParams)
    VM->>Repo: traceSvg(enhanced, params)
    Repo->>Tracer: trace(RgbaImage, params)
    Tracer->>Q: quantize(image, maxColors)
    Q-->>Tracer: palette + 色类掩膜
    loop 每个色类（含 10s 超时检查）
        Tracer->>C: traceMask(mask, w, h, minRegionPixels)
        C-->>Tracer: List<Contour>
        Tracer->>P: simplify(contour, simplifyEpsilon)
        P-->>Tracer: path d 字符串（RDP + 贝塞尔）
    end
    Tracer-->>Repo: SvgTraceResult(svgText, pathCount, colorCount)
    Repo-->>VM: result
    VM-->>UI: SVG 预览 +「扁平图标效果最佳，复杂照片/渐变效果有限」

    U->>UI: 在 P4 弹层选择「保存相册 / 下载目录 / 分享」
    UI->>Exp: save(ExportRequest) / share(ExportRequest)
    alt 保存到相册 / 下载
        Exp->>OS: MediaStore(API>=29) 或 写公共目录 + MediaScanner(26-28)
        OS-->>Exp: Uri + displayName + byteCount
    else SAF 自定义目录
        Exp->>OS: ACTION_OPEN_DOCUMENT_TREE → DocumentFile.createFile
        OS-->>Exp: Uri
    else 系统分享
        Exp->>OS: FileProvider.getUriForFile → ACTION_SEND + FLAG_GRANT_READ_URI_PERMISSION
        OS-->>Exp: 分享面板已弹出
    end
    Exp-->>VM: ExportResult / AppError
    VM-->>UI: 成功路径与文件名 / 可重试失败提示
```

---

## 6. 依赖包列表（版本固定）

`:core`（纯 Kotlin JVM，JUnit5）：

```
- org.jetbrains.kotlin:kotlin-stdlib:2.0.21               # 标准库
- org.junit.jupiter:junit-jupiter-api:5.11.3             # JVM 单元测试
- org.junit.jupiter:junit-jupiter-engine:5.11.3          # 测试运行器
```

`:app`（Android，版本目录 `gradle/libs.versions.toml`）：

```
- com.android.tools.build:gradle (AGP):8.7.3             # Android 构建
- org.jetbrains.kotlin:kotlin-gradle-plugin:2.0.21       # Kotlin 编译
- org.jetbrains.kotlin.plugin.compose:2.0.21             # Compose 编译器插件（Kotlin 2.0 必需）
- androidx.core:core-ktx:1.15.0                          # WindowInsetsControllerCompat、ContextCompat
- androidx.activity:activity-compose:1.9.3               # ComponentActivity + setContent
- androidx.compose:compose-bom:2024.10.01                # Compose 版本对齐（实际 1.7.3）
- androidx.compose.ui:ui:                                # 基础 UI、Canvas、drawBehind
- androidx.compose.ui:ui-tooling-preview:                # 预览
- androidx.compose.foundation:foundation:                # 手势、滚动、交互
- androidx.compose.runtime:runtime / runtime-livedata:   # CompositionLocal、状态
- androidx.compose.material:material-icons-core:         # 仅图标字形，不使用 MaterialTheme
- androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7   # ViewModel 与 Compose 集成
- androidx.lifecycle:lifecycle-runtime-compose:2.8.7     # collectAsStateWithLifecycle
- androidx.navigation:navigation-compose:2.8.3           # 页面导航与返回栈保留
- androidx.datastore:datastore-preferences:1.1.1         # 主题模式等偏好持久化
- androidx.documentfile:documentfile:1.0.1               # SAF 目录导出
- androidx.appcompat:appcompat-resources:1.7.0           # 仅资源/矢量兼容（不启用 AppCompat 主题）
- org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0 # 后台线程调度
- org.jetbrains.kotlinx:kotlinx-serialization-json:1.7.3 # 应用信息 JSON/TXT 导出（REQ-014）
- io.coil-kt:coil-compose:2.7.0                          # 应用图标异步加载与内存缓存
- junit:junit:4.13.2                                     # :app JVM 单元测试（可选）
```

> Gradle 包装器：`8.10.2`；JDK `17`。未引入 Material 3 依赖，从依赖层面杜绝 M3 默认配色 / Monet。

---

## 7. 任务列表（按依赖顺序，≤5 个任务）

**首版范围（P0 + 用户明确要求的矢量转换与格式选择）**：REQ-001~009 + REQ-010（SVG）+ REQ-011（ICO）；REQ-012~018 预留接口，不阻塞首版。

| 任务 | 名称 | 源文件 | 依赖 | 优先级 | 首版 |
|---|---|---|---|---|---|
| **T01** | 项目基础设施与双模块构建骨架 | `settings.gradle.kts`, `build.gradle.kts`, `gradle.properties`, `gradle/libs.versions.toml`, `gradle/wrapper/gradle-wrapper.properties`, `gradlew`, `gradlew.bat`, `.gitignore`, `local.properties.example`, `core/build.gradle.kts`, `app/build.gradle.kts`, `app/src/main/AndroidManifest.xml`, `app/src/main/res/xml/file_paths.xml`, `app/src/main/res/values/strings.xml`, `app/src/main/res/values/themes.xml`, `app/src/main/res/drawable/ic_app_lens.xml`, `app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml`, `app/src/main/kotlin/com/applens/AppLensApplication.kt`, `app/src/main/kotlin/com/applens/MainActivity.kt` | — | P0 | ✅ |
| **T02** | 纯 Kotlin 核心算法层与 JVM 单元测试 | `core/src/main/kotlin/com/applens/core/model/{FieldValue,AppInfo,IconModels}.kt`, `core/.../error/AppError.kt`, `core/.../image/{RgbaImage,Resampler,SquareFit,UnsharpMask,IconPipeline}.kt`, `core/.../format/{PngEncoder,IcoEncoder,SvgSerializer}.kt`, `core/.../svg/{ColorQuantizer,ContourTracer,PathSimplifier,BitmapVectorTracer}.kt`, `core/.../crypto/{FingerprintFormatter,ApkSigningBlockParser}.kt`, `core/src/test/kotlin/com/applens/core/{fixtures/ApkFixtureBuilder,image/ResamplerTest,image/UnsharpMaskTest,format/ImageFormatEncoderTest,svg/BitmapVectorTracerTest,crypto/SignatureParserTest}.kt` | T01 | P0 | ✅ |
| **T03** | Android 数据层、图标流水线与导出适配 | `app/src/main/kotlin/com/applens/data/source/{PackageDataSource,SignatureDataSource,ApkFileDataSource,IconExtractor}.kt`, `app/.../data/bridge/BitmapBridge.kt`, `app/.../data/repository/{AppInfoRepository,IconWorkbenchRepository,ExportRepository,SettingsRepository}.kt`, `app/.../util/{ClipboardHelper,TimeFormatter,PermissionHelper}.kt` | T01, T02 | P0 | ✅ |
| **T04** | 锤子风格设计系统与通用组件 | `app/src/main/kotlin/com/applens/ui/theme/{SmartisanTokens,SmartisanTheme}.kt`, `app/.../ui/components/{VerticalStripeBackground,SmartisanCard,SmartisanBars,SmartisanSectionTitle,SmartisanListRow,SmartisanTooltip,SmartisanAnimatedSheet,SmartisanControls,CrashLogDialog}.kt` | T01 | P0 | ✅ |
| **T05** | 五个页面、ViewModel 与端到端集成 | `app/src/main/kotlin/com/applens/ui/navigation/AppLensNavHost.kt`, `app/.../ui/screen/{AppListScreen,AppDetailScreen,IconWorkbenchScreen,ExportSheet,SettingsAboutScreen}.kt`, `app/.../viewmodel/{AppListViewModel,AppDetailViewModel,IconWorkbenchViewModel,SettingsViewModel}.kt` | T03, T04 | P0 | ✅ |

**任务依赖图**：

```mermaid
graph LR
    T01["T01 项目基础设施<br/>Gradle + Manifest + 入口"] --> T02["T02 纯 Kotlin 核心算法<br/>缩放/USM/PNG/ICO/SVG/签名解析 + JVM 测试"]
    T01 --> T03["T03 数据层与平台适配<br/>PackageManager/图标/导出"]
    T01 --> T04["T04 锤子风格设计系统<br/>令牌/竖纹/卡片/交互组件"]
    T02 --> T03
    T03 --> T05["T05 五页面 + ViewModel<br/>导航 + 主题保状态 + 集成"]
    T04 --> T05
```

> T04 与 T02/T03 可并行开发，仅共同依赖 T01，依赖链最短。

---

## 8. 共享知识（跨文件约定）

1. **包名与模块**：应用 ID `com.applens`；纯核心库 `com.applens.core.*`，严禁在 `:core` 中出现任何 `android.*` 或 `androidx.*` import。
2. **受限字段建模**：所有可能被系统限制/缺失的字段一律 `FieldValue<T>`（`Available(value)` / `Unavailable(reason)`）；UI 统一渲染 `不可用（原因）` 或 `系统未提供`，**禁止 `0` / 空串 / `null` 代替**；无主入口 Activity 显示 `无`，权限保护级别失败显示 `未知`。
3. **线程约定**：`Dispatchers.Default` 执行 :core CPU 密集计算（重采样、USM、PNG/ICO 编码、SVG 描摹、APK 解析）；`Dispatchers.IO` 执行 PackageManager/文件/MediaStore；结果切回 `Dispatchers.Main` 更新 `StateFlow`；SVG 描摹与 AI 超分（P1）支持 `CoroutineScope` 取消（10s 超时）。
4. **错误模型**：`:core` 抛出/返回 `AppError`（`DataRead`, `SignatureRead`, `ImageDecode`, `EncodeFailed`, `ExportDenied`, `Cancelled`, `OutOfMemory`）；UI 只显示 `AppError.userMessage`，禁止暴露堆栈；OOM 捕获后提示「图片过大，请重试或降低增强强度」。
5. **权限与隐私**：`QUERY_ALL_PACKAGES` + `<queries>`；API 26–27 `GET_SIGNATURES` / API 28+ `GET_SIGNING_CERTIFICATES`；导出走 MediaStore（API 29+）/ 公共目录 + MediaScanner（26–28）/ SAF / FileProvider；**默认无任何网络请求**，P1 模型下载须用户主动触发并同意；不访问目标应用私有目录内容。
6. **文案边界（硬约束）**：全局统一「高清放大 / 智能超分增强」，禁止「无损放大还原细节」；工作台、导出弹窗、关于页三处常驻「输出固定 512×512 px；PNG 为无损保存格式，放大为高质量重采样/超分重建，不代表数学意义无损恢复原始细节」；JPEG 透明填白提示、SVG「扁平图标效果最佳，复杂照片/渐变效果有限」提示。所有文案集中在 `strings.xml`，不硬编码。
7. **图像约定**：内部统一 ARGB_8888 `IntArray`（`0xAARRGGBB`）；输出固定 512×512；非正方形长边适配 + 居中透明补齐（JPEG 填白）；所有操作在内存副本上进行，提供「重置」回原图。
8. **主题约定**：仅 `LocalSmartisanTokens` 供色，`LocalSmartisanDims` 供尺寸；禁止 `MaterialTheme`、`dynamicColor`、可折叠分组标题；主题切换只改变 `ThemeMode` 状态，不重建 Activity / ViewModel / 导航栈。
9. **构建与验证约定**：`settings.gradle.kts` 检测 `ANDROID_HOME` 或 `local.properties` 中 `sdk.dir` 决定是否 `include(":app")`；无 SDK 环境用 `./gradlew :core:test` 验证核心算法，装有 SDK 才能 `./gradlew assembleDebug`。

---

## 9. 沙箱可验证性与真实性边界

| 验证项 | 沙箱（JDK 20 + Gradle 9.8.2，无 Android SDK） | 装有 Android SDK / 真机 |
|---|---|---|
| `:core` 纯 Kotlin 编译与 JUnit5 单元测试（512×512 尺寸、USM 确定性、PNG/ICO 文件头、SVG 结构、指纹格式化、合成 APK 的 v1/v2/v3 检测） | ✅ **可执行**（Gradle 从 Maven Central 拉取 Kotlin 2.0.21 编译器与 JUnit5；当前沙箱 Maven Central 可达；kotlinc 未预装但不需要） | ✅ |
| `settings.gradle.kts` / `libs.versions.toml` 语法与依赖坐标静态检查 | ✅ | ✅ |
| `AndroidManifest.xml`、资源 XML 良构性检查 | ✅（XML 解析） | ✅ |
| `./gradlew assembleDebug`、Compose 编译、R8/DEX | ❌ **不可执行**（缺 Android SDK / platform / build-tools，不虚报） | ✅ |
| 真实 `PackageManager`、`GET_SIGNING_CERTIFICATES`、自适应图标提取、MediaStore/SAF/分享面板 | ❌ | ✅ 需真机或模拟器 |
| UI 锤子风格视觉保真、主题切换不重载、交互时长（300ms / 2.2s / 120ms）、处理耗时 ≤3s / ≤10s | ❌ | ✅ 需真机走查与性能实测 |
| 与 `apksigner verify -v` 对签名版本的交叉验证 | ❌（无 APK 真机样本时可做合成夹具，真机样本需 SDK） | ✅ |

---

## 10. 待明确事项

| # | 事项 | 责任人 | 影响 / 处置 |
|---|---|---|---|
| Q1 | Google Play 上架时 `QUERY_ALL_PACKAGES` 用途声明与国内渠道替代文案 | 产品 + 法务 | 不阻塞开发；仅替换 `strings.xml` 权限引导与 P5 说明 |
| Q6 | SVG 描摹量化验收：扁平图标测试集与「轮廓还原率 ≥90%」的判定方法 | 设计 + 测试 | 不阻塞开发；T02 先固定默认阈值，待测试补充 10 张扁平图标基准集后回归 |
| A1 | `:core` 的 `FingerprintFormatter.formatCertificate` 不依赖 `java.security.cert.X509Certificate`（避免 JDK 加密策略差异），采用等价 `CertificateLike` 数据接口，由 `SignatureDataSource` 填充 | 架构师（本设计已定） | 保证 `:core` 纯 JVM 可测；Android 侧做一次证书字段映射 |
| A2 | P1 `NcnnAiEnhancer` / 自适应分层提取 / JSON 导出 / 对比滑块的接口已在 `Enhancer`、`AdaptiveLayer`、`IconProcessingResult` 中预留，首版不实现具体逻辑 | 产品 + 研发（后续迭代） | 首版不阻塞；接口稳定后 P1 仅增实现类与 UI 控件 |
| A3 | 崩溃日志上次启动提示（`CrashLogDialog`）在 T04 提供组件，T01 的 `AppLensApplication` 提供 `Thread.UncaughtExceptionHandler` 落盘，T05 接入弹层 | 研发 | 属 UI-REFERENCE §3 规范，纳入首版 |
