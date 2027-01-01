# 应用洞察 AppLens

一款原生 Android 应用信息查看工具：查看已安装应用与本机 APK 安装包的包名、版本、签名、权限、四大组件、ABI、大小与更新时间；支持在详情页发起卸载（经系统卸载界面二次确认）、在安装包列表安装本机 APK（安装前完整展示应用名 / 包名 / 版本 / 签名指纹等信息并经系统安装器确认）；内置图标工作台，可提取应用图标、高清放大到 512×512、选择导出格式，并转换为 SVG 矢量图。

界面采用锤子风格（Smartisan OS）的设计语言：日间 / 夜间双主题、竖向纹理底纹、极淡的圆角卡片投影、按下变蓝的列表行、顶栏与底栏同色并各带 14dp 渐隐阴影（剖面照锤子音乐 9-patch 实测，贴边 13.3% → 中段约 5.5% → 远端 0，非线性）、长按气泡提示与居中说明弹窗。

<p align="center">
  <img src="docs/icon-512.png" width="112" alt="应用洞察图标">
</p>
<p align="center"><sub>图标（v1.2.4，T120 规范裁切版）：仅裁掉最外圈淡尾，内圈光晕与盘缘衔接完全保持 V0 原样，实心圆盘 90.46%、含光晕 98.78%，四角透明；白底 / 棋盘格 / 黑底均无蓝色硬边、无青色或彩色噪点；同步为 T120 衔接修复版：修复盘缘–光晕衔接带 alpha 凹陷再反弹造成的透色空隙与细亮边，改为单调平滑过渡，其余半径保持 T120 原样，512 文档图与 10 张 mipmap 同步替换</sub></p>

---

## 功能特性

### 应用洞察（信息查看）

- **两类来源**：已安装应用（全部 / 用户 / 系统）与本机 APK 安装包（授权后自动扫描，可手动补充选择）
- **列表信息密度**：应用名、包名、ABI 徽章（`64位 ARM` / `32位 ARM` / `64位 x86` / `32位 x86`）、按当前排序字段联动的主指标（版本 / 更新时间 / 大小）与副指标
- **排序**：名称、更新时间、大小；点击当前排序方式切换升降序
- **详情分组**：应用基本信息、应用数据信息、安装与升级信息、签名信息、权限、四大组件
  - 签名证书 MD5 / SHA-1 / SHA-256 指纹、证书主体与颁发者、序列号、算法、有效期
  - 精确解析 APK Signing Block，判定 v1 / v2 / v3 / v3.1 签名方案
  - 权限逐条显示保护级别与是否授予；点击可查看中文名与用途说明
  - Activity / Service / BroadcastReceiver / ContentProvider 显示 exported、enabled、permission 与 intent-filter 摘要；点击可查看组件类型说明
- **诚实降级**：受限字段统一显示「不可用（原因）」，不伪造 0 或空值
- **长按复制**：任意信息项、权限名、组件名、包名均可长按复制，复制后显示文字提示（不再叠加长按气泡）
- **导出**：详情页可导出 JSON / TXT（写入公共 `Download/AppLens/`）
- **提取 APK**（1.2.5）：详情页操作浮层可提取已安装应用 APK 到公共 `Download/AppLens/`；Split APK 打包为 ZIP（含 `base.apk` 与全部分包），无分包直接保存 `.apk`；安装包详情页直接复制该安装包
- **卸载应用**（1.2.7）：已安装应用详情页操作浮层内红色「卸载应用」入口；二次确认弹窗明示数据将被删除且无法恢复、系统应用通常会拒绝卸载；最终由系统卸载界面执行，结果以卸载后包存在性复核为准，成功后详情页显示「已卸载」空态
- **安装本地 APK**（1.2.7）：安装包列表每行行尾「安装」按钮 → APK 信息确认弹窗（应用名 / 包名 / 版本 / versionCode / 签名指纹 / 签名方案 / 大小 / 路径）→ 系统安装器确认安装；任意路径 APK 均可装（未覆盖路径自动走应用私有目录临时副本），全程本地、不联网，需「允许安装未知应用」授权

### 图标工作台

- **页内选择应用**：直接进入即可搜索并选择已安装应用或安装包，无需先去列表；编辑态顶栏返回可回到选择器，已选应用后可随时「更换应用」；离开工作台 Tab 后再回来回到选择器
- **图标提取**：取 launcher 图标，展示原始尺寸与密度信息
- **512×512 高清放大**：Lanczos3 / Bicubic 重采样，非正方形图标居中透明补齐、不拉伸不裁切
- **清晰度增强**：可开关的 USM 锐化，强度可调
- **导出格式**：PNG / WebP / JPEG / ICO（ICO 内嵌 PNG 帧）
- **SVG 矢量转换**：量化 → 轮廓提取 → RDP 与贝塞尔拟合 → 序列化，四阶段可调参数；对扁平图标效果最佳
- **预览与分享**：全屏对比预览、保存到相册/下载、系统分享

### 界面与体验

- **长文字滚动显示**：设置内全局开关（默认开启），单行文本溢出时自动跑马灯，开关关闭则省略号截断
- **顶栏 / 底栏阴影**：14dp 覆盖层（不占布局、不拦截触摸），剖面照锤子音乐 9-patch 逐行实测：贴边 34/255≈13.3%、t=0.2 为 5.5%、t=0.5 为 2.2%、t=0.8 为 0.8%、远端 0，中段不再偏重；日夜主题同一剖面
- **日夜主题**：实时切换、不重载页面；状态栏与导航栏图标深浅跟随主题，选择会被记住
- **长按气泡**：图标按钮与列表行长按显示名称/提示（400ms 长按、2.2s 自动消失）
- **居中说明弹窗**：权限与组件说明、版本更新说明、更新结果提示
- **顶栏图标**：「切换应用主题」与「帮助与能力说明」统一 24dp 等比显示，沿用官方 24dp 矢量、无变形
- **底部弹层**：根层 overlay 实现，内容过长可滚动，底部按钮始终可见
- **崩溃日志**：崩溃后下次启动提示，可复制、导出到 `Download/AppLens/`

### 关于与更新

- **版本说明**：关于页「应用洞察」行可点击，弹窗显示当前版本、构建日期、本版更新与建议验收点
- **检查更新**：请求 GitHub Releases API 比较版本；发现新版本后弹窗内「下载并安装」，下载完成后调起系统安装器（失败自动回退 gh-proxy 镜像并校验 APK）
- **GitHub 仓库**：跳转本项目主页
- **联系作者**：跳转酷安作者主页
- **支持开发者**：「关于」卡片内的入口，展示公开开发数据（本地快照打底、进入时只读拉取远端）、微信支付 / 支付宝收款码；「不再显示这个页面」二次确认后永久隐藏入口。仅在主动打开该页时联网，不上传任何用户数据
- **放大能力与文案边界 / 隐私与离线 / 崩溃日志**：二级说明页

## 权限说明

| 权限 | 用途 |
| --- | --- |
| `QUERY_ALL_PACKAGES` | 读取已安装应用列表与信息 |
| `READ_EXTERNAL_STORAGE`（≤ Android 12） / `MANAGE_EXTERNAL_STORAGE` | 扫描本机 APK 安装包（可在应用洞察 → 安装包中授权） |
| `INTERNET` | 仅在主动检查更新（GitHub 及 gh-proxy 镜像）或打开「支持开发者」页获取公开开发数据时只读联网 |
| `REQUEST_INSTALL_PACKAGES` | 安装下载的更新 APK 与本机安装包 APK（均由系统安装器再次确认） |
| `REQUEST_DELETE_PACKAGES` | 在应用详情页发起卸载（由系统卸载界面二次确认后执行） |

除上述主动联网行为外，应用不联网、不上传应用列表、包名、签名、图标或任何用户数据。

## 技术栈与结构

- Kotlin + Jetpack Compose（Material 3 主题未使用，全部为自建锤子风格设计系统）、Navigation Compose、Coil（图标加载）
- 双模块：
  - `:core` —— 纯 Kotlin 算法层（零 Android 依赖）：Lanczos3 / Bicubic 重采样、USM 锐化、PNG / ICO 封装、SVG 描摹、签名指纹格式化、APK Signing Block 解析、应用排序与列表格式化、权限词典、版本比较
  - `:app` —— 数据层（PackageManager / APK 解析）、图标流水线、锤子风格设计系统与组件、五个页面、更新模块

```
├── app/                       # Android 应用模块
│   └── src/main/kotlin/com/applens/
│       ├── data/              # 数据源、仓库、桥接
│       ├── ui/                # theme / components / screen / navigation
│       ├── update/            # 更新检查、下载、安装
│       ├── viewmodel/
│       └── util/
├── core/                      # 纯 Kotlin 核心算法与模型（可 JVM 单测）
├── docs/                      # 需求、架构、UI 规范、QA 报告
└── gradle/                    # 版本目录与 wrapper
```

## 构建

需要 JDK 17+ 与 Android SDK（Platform 35、Build-Tools 35）。

```bash
# 1. 配置 SDK 路径
cp local.properties.example local.properties   # 写入 sdk.dir=/path/to/android-sdk

# 2. 运行核心单元测试并构建 Debug APK
./gradlew :core:test :app:testDebugUnitTest assembleDebug
```

产物位于 `app/build/outputs/apk/debug/app-debug.apk`。

测试：`:core` 84 项（重采样、锐化、格式编码、签名解析、SVG 描摹、排序、权限词典、版本比较、卸载结果判定矩阵、安装包摘要模型、列表刷新门禁等）+ `:app` 21 项（APK 提取与文件名清理 10 项、运行日志 8 项、版本说明契约测试 2 项、开发数据快照解析回归 1 项），共 105 项。当前版本 1.2.7（versionCode 17），主代码 15,121 行（`app/src/main` + `core/src/main` 下 Kotlin 源文件），版本迭代 15 个。

## 文档

- [产品需求文档](docs/PRD.md)
- [架构设计](docs/ARCHITECTURE.md)
- [界面参考与规范](docs/UI-REFERENCE.md)
- [界面改造规范 R2](docs/UI-REVAMP.md) / [R3](docs/UI-REVAMP-R3.md)
- [测试报告](docs/QA-REPORT.md)
- [更新日志](CHANGELOG.md)

开发数据可视化：[AppLens-dev-stats](https://github.com/ODDSTEP/AppLens-dev-stats)（[在线数据页](https://oddstep.github.io/AppLens-dev-stats/)）

## 已知边界

- 「高清放大」为高质量重采样/锐化增强，输出固定 512×512，**不代表数学意义上的无损恢复原始细节**
- SVG 矢量化对扁平图标、logo 效果好，对复杂照片只能得到近似色块
- 少数机型读取不到 `primaryCpuAbi` 时不显示 ABI 徽章（诚实降级）
- 未做真机自动化测试，运行时行为以手动验证为准（详见 `docs/QA-REPORT.md`）

## 许可

[MIT](LICENSE)

## 1.2.5 新增：提取 APK 并保存（2026-12-28）

- 入口：应用详情 → 顶栏「导出信息」操作浮层 → 「提取 APK」（与「导出 JSON」「导出 TXT」同浮层，整行宽度，点击后关闭浮层）。
- 保存位置：公共 `Download/AppLens/`；API 29+ 使用 MediaStore `MediaStore.Downloads`（`RELATIVE_PATH = "Download/AppLens/"` + `IS_PENDING`），API 26–28 写公共 Download/AppLens 并 MediaScanner 扫描（无写权限时回退到应用外部 Download/AppLens 并扫描）。
- Split APK：存在分包时以 ZIP 打包 `base.apk` 与 `split-1.apk`、`split-2.apk` … 全部分包；无分包时直接流式复制主 APK 为 `.apk`。安装包详情页直接复制该 `.apk`，不查询 PackageManager。
- 命名与安全：`<应用名>-<包名>-<versionName>`，过滤 `/\?%*:|"<>` 等非法路径字符并限制长度，同名自动追加序号；仅读取 PackageManager 提供的公开 APK 路径，不访问应用私有数据目录，64KB 缓冲区流式复制，源文件不可读或写入异常时清理已创建目标，不留 0 字节或损坏文件；全程 `Dispatchers.IO`，不联网、不上传任何数据。
- 版本：1.2.5（versionCode 15）。新增 4 项 JVM 单测覆盖文件名清理、ZIP 条目命名、冲突文件名与流式复制，测试总数由 62 项增至 66 项。

## 1.2.6 新增：提取 APK 修复 + 实时详细运行日志（2026-12-28）

- 提取 APK 修复：点击后立即在根层底部浮窗显示「正在提取 APK…」，成功/失败文案显示 4 秒（不随列表滚动隐藏），失败以醒目红色浮窗展示完整原因；写盘改为多策略兜底（API 29+ 先 MediaStore `openOutputStream(uri)` + `IS_PENDING`，失败回退 `Download/AppLens/` 公共目录直写 + MediaScanner；API 26–28 先公共目录直写 + MediaScanner，失败回退应用外部目录），每步记日志，失败清理半成品与 pending 条目；`validateSource` 拒绝应用私有目录并给出具体不可读原因，安装包详情页 `currentApkPath` 直接复制该 APK。
- 实时详细运行日志：`AppLogger` 同步追加写入 `filesDir/logs/applens-runtime.log`，格式 `yyyy-MM-dd HH:mm:ss.SSS | LEVEL | [thread] | tag | message` + 完整异常堆栈，每次 flush；单文件 2MB 滚动为 `.1.log`（最多 2 个文件），启动写分隔行与版本/SDK/机型信息；全局未捕获异常链到原 handler 并以 `E/CRASH` 写堆栈，下次启动提示「上次运行出现异常，完整运行日志已记录」。
- 设置 → 关于 →「运行日志」：开关「实时记录日志」（`log_enabled` 默认开启并持久化）、显示条数/文件大小/最近写入时间、导出 `AppLens-log-<时间戳>.log` 到 `Download/AppLens/`、复制日志、清空日志；覆盖启动、导航、列表与安装包扫描、详情与字段不可用统计、复制、弹窗、JSON/TXT/APK 导出、图标工作台、设置与检查更新、支持开发者等全链路埋点。
- 隐私：运行日志仅存应用私有目录，不自动上传；仅在用户主动复制或导出时离开本应用，日志中不打印任何令牌。版本 1.2.6（versionCode 16）。
