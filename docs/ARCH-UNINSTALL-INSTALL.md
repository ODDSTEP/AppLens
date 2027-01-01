# AppLens 卸载 / 安装功能 架构设计（ARCH-UNINSTALL-INSTALL）

| 项 | 内容 |
|---|---|
| 基于文档 | `docs/PRD-UNINSTALL-INSTALL.md`（1.2.7 / versionCode 17） |
| 基于代码 | 当前 `main` 分支（1.2.6 / versionCode 16），`:core` 纯 Kotlin + `:app` Android |
| 作者 | 架构师 高见远 |
| 状态 | 待评审 → 可直接实现 |

**已拍板决策（本文档按此实现，不再讨论方向）**：
1. **安装：任意路径 APK 都能装** → FileProvider 扩展 `<external-path name="external" path="."/>` 覆盖整个主外部存储；未覆盖路径（外置 SD 卡等）走「复制到应用私有目录 → 授权 → 安装 → 清理」临时副本兜底。暴露面与缓解见 §4。
2. **卸载成功后留在详情页** → 详情页切换「已卸载」空态，不自动返回列表。PRD §5.1 REQ-005、§9.1 QA-U-07 / QA-U-11 与该决策冲突，以本决策为准（冲突记录见 §10）。

---

## 1. 方案总览与流程图

### 1.1 总体架构

沿用既有分层，不引入新框架。核心原则（与 PRD §2.3 一致）：**AppLens 只做「展示信息 → 发起 → 交给系统 → 回来复核 → 如实反馈」**，自己不执行任何卸载/安装实质动作。

```
:core（纯 Kotlin，JVM 可测）
  ├─ InstallModels.kt      ApkSummaryInfo（安装确认弹窗数据模型）
  └─ UninstallOutcome.kt   卸载结果三态判定（纯函数，核心判定逻辑下沉此处）

:app（Android）
  ├─ update/PackageActionRunner.kt        卸载 Intent 构建 / 结果复核 / 安装调起（封装系统交互）
  ├─ data/repository/ApkInstallRepository.kt  FileProvider URI 解析 + 临时副本 + 清理
  ├─ data/repository/AppInfoRepository.kt     (+loadArchiveSummary) APK 摘要解析
  ├─ viewmodel/AppDetailViewModel.kt          (+卸载状态与结果接线)
  ├─ viewmodel/AppListViewModel.kt            (+安装确认状态机 + 安装动作 + 复核)
  └─ ui/…                                     (浮层按钮 / 确认弹窗 / 空态 / 行尾按钮 / 消息浮窗)
```

职责切分要点：
- **结果判定逻辑必须下沉 :core**：`resolveUninstallOutcome(resultCode, packageStillExists, selfUninstall)` 是本功能最关键的"如实反馈"逻辑，必须纯 JVM 单测覆盖（真机 ROM 返回码不可靠，单测是唯一能穷举的层面）。
- **Android 依赖（PackageManager / FileProvider / Intent）全部留在 :app**，且集中在 `PackageActionRunner` 与 `ApkInstallRepository` 两个类里，ViewModel 与 UI 不直接碰 Intent/FileProvider。
- APK 摘要解析复用 `ArchiveApkDataSource.parse()`（已含 versionCode、签名、`ApkSigningBlockParser.detect`），只新增「AppInfo → ApkSummaryInfo」映射，不重写签名解析。

### 1.2 卸载流程（时序图，含失败分支）

```mermaid
sequenceDiagram
    participant U as 用户
    participant DS as AppDetailScreen
    participant VM as AppDetailViewModel
    participant R as PackageActionRunner(:app)
    participant C as UninstallOutcome(:core)
    participant Sys as 系统卸载确认界面

    U->>DS: 点击操作浮层「卸载应用」（仅 apkPath==null 显示）
    DS->>DS: 显示卸载确认弹窗（应用名+包名+不可恢复提示；系统应用加红字风险行；自卸载换专属文案）
    alt 用户点「取消」/ 弹窗外
        DS->>DS: 关闭弹窗，不发起任何卸载
    else 用户点「卸载」
        DS->>VM: confirmUninstall(context)
        VM->>R: isPackageInstalled(pkg)
        alt 包不存在
            R-->>VM: false
            VM-->>DS: message=「应用不存在或已卸载」（红色，不拉起系统界面）
        else 包存在
            R-->>DS: Intent(ACTION_DELETE + package:pkg + EXTRA_RETURN_RESULT)
            DS->>Sys: uninstallLauncher.launch(intent)
            alt 用户在系统界面取消
                Sys-->>DS: RESULT_CANCELED
                DS->>VM: onUninstallResult(context, resultCode)
                VM->>R: evaluateUninstall(...)
                VM->>C: resolveUninstallOutcome(CANCELED, packageStillExists=true)
                C-->>VM: Cancelled
                VM-->>DS: message=「已取消卸载」（常规色，留详情页）
            else 用户确认，卸载成功
                Sys-->>DS: RESULT_OK
                DS->>VM: onUninstallResult(context, resultCode)
                VM->>R: evaluateUninstall(...)
                VM->>C: resolveUninstallOutcome(OK, packageStillExists=false)
                C-->>VM: Confirmed
                VM-->>DS: uninstalled=true + message=「已卸载 XX」
                DS->>DS: 切换「已卸载」空态（留详情页）
            else 用户确认但包仍存在（系统拒绝：系统应用/设备管理等）
                Sys-->>DS: RESULT_OK（或任意码）
                DS->>VM: onUninstallResult(context, resultCode)
                VM->>C: resolveUninstallOutcome(code, packageStillExists=true)
                C-->>VM: Failed(系统拒绝卸载：目标为系统应用或被设备管理策略限制)
                VM-->>DS: message=具体原因（红色，留详情页）
            else 自卸载（AppLens 自身）
                Note over Sys: AppLens 进程被系统结束，收不到结果回调，属预期，不判崩溃
            end
        end
    end
```

### 1.3 安装流程（时序图，含失败分支）

```mermaid
sequenceDiagram
    participant U as 用户
    participant LS as AppListScreen
    participant VM as AppListViewModel
    participant Repo as ApkInstallRepository(:app)
    participant Runner as PackageActionRunner(:app)
    participant Sys as 系统安装器

    U->>LS: 点击行尾「安装」（独立热区，不触发行点击/长按复制）
    LS->>VM: openInstallConfirm(apkPath)
    VM->>VM: IO 线程解析摘要（路径维度缓存）
    alt 解析失败（非 APK / 损坏）
        VM-->>LS: InstallConfirmState.Failed(原因) → 弹窗失败态，「继续安装」禁用
    else 解析成功
        VM-->>LS: InstallConfirmState.Ready(ApkSummaryInfo) → 弹窗展示 7 类字段
    end
    alt 用户点「取消」/ 弹窗外
        LS->>LS: 关闭弹窗，不调起系统安装器
    else 用户点「继续安装」
        LS->>VM: requestInstall()
        VM->>Runner: canRequestInstall(context)
        alt 未授权「允许安装未知应用」
            VM-->>LS: InstallConfirmState.NeedPermission → 引导弹窗「去设置」
            LS->>Sys: openUnknownSourcesSettings(context)
            Note over U,LS: 授权后返回，需用户再次点击「安装」，不自动续装
        else 已授权
            VM->>Repo: resolveInstallFile(apkPath)
            alt 路径被 FileProvider 覆盖（主外部存储 / files/selected_apks / cache）
                Repo-->>VM: Direct(apkFile)（零拷贝，直接装）
            else 路径未覆盖（外置 SD 卡等二级卷）
                Repo->>Repo: 复制到 cacheDir/install_staging/
                alt 复制失败（IO/空间不足）
                    Repo-->>VM: Failure(原因) → message 红色，不调起安装器
                else 复制成功
                    Repo-->>VM: Staged(tempFile)
                end
            end
            VM->>Runner: launchInstall(context, file)
            alt 调起成功
                Runner-->>VM: Launched
                VM-->>LS: message=「已打开系统安装器，请在系统界面确认安装」+ 关弹窗 + 记录 lastInstallTarget
            else 调起失败
                Runner-->>VM: Failure(原因) → message=「无法打开系统安装器：<原因>」（红色）
            end
        end
    end
    Note over LS,VM: ON_RESUME（返回 AppLens 时）：① 重扫安装包；② 复核 lastInstallTarget 是否已进入已安装列表 →「检测到 XX 已安装」或保持沉默；③ 清理 install_staging 临时副本
```

---

## 2. 文件清单与相对路径

### 2.1 新增文件

| # | 文件 | 职责 / 关键改动点 |
|---|---|---|
| N1 | `core/src/main/kotlin/com/applens/core/model/InstallModels.kt` | `ApkSummaryInfo` 数据类（安装确认弹窗唯一数据源）+ `signatureSchemeLabels()` 纯函数。字段与签名见 §3.1 |
| N2 | `core/src/main/kotlin/com/applens/core/model/UninstallOutcome.kt` | `sealed interface UninstallOutcome { Confirmed; Cancelled; Failed(reason) }` + 纯函数 `resolveUninstallOutcome(resultCode: Int, packageStillExists: Boolean, selfUninstall: Boolean): UninstallOutcome` + 失败原因常量（与 strings key 一一对应，见 §5.6） |
| N3 | `core/src/test/kotlin/com/applens/core/model/UninstallOutcomeTest.kt` | 判定矩阵单测（6 种 resultCode × 包存在/不存在 × 自卸载，§8.1） |
| N4 | `core/src/test/kotlin/com/applens/core/model/ApkSummaryInfoTest.kt` | `isComplete` / 签名方案标签 / 局部失败语义单测 |
| N5 | `app/src/main/kotlin/com/applens/update/PackageActionRunner.kt` | 卸载/安装的系统交互唯一入口（`object`）。签名见 §3.2 |
| N6 | `app/src/main/kotlin/com/applens/data/repository/ApkInstallRepository.kt` | FileProvider URI 解析、`install_staging` 临时副本复制/清理。签名见 §3.3 |
| N7 | `app/src/main/kotlin/com/applens/ui/components/AppMessageOverlay.kt` | 把 `AppDetailScreen` 私有的 `DetailMessageOverlay`（4 秒、红色失败底、最多 10 行）抽成公共 `AppMessageOverlay(message: String?, isError: Boolean)`，两个屏幕共用；`AppDetailScreen` 原私有实现删除改为调用本组件（视觉参数逐字保留，含 `0xFFE6B32626`） |

### 2.2 修改文件

| # | 文件 | 关键改动点 |
|---|---|---|
| M1 | `app/src/main/AndroidManifest.xml` | 新增 `<uses-permission android:name="android.permission.REQUEST_DELETE_PACKAGES" />`（仅此一项；带注释说明为安装时授予型、无需运行时申请） |
| M2 | `app/src/main/res/xml/file_paths.xml` | 新增 `<files-path name="files_selected_apks" path="selected_apks/" />`（覆盖手动导入目录）与 `<external-path name="external" path="." />`（覆盖整个主外部存储，含 Download/）。现有三条保持不变 |
| M3 | `app/src/main/res/values/strings.xml` | 追加 §5.6 全部 `uninstall_*` / `install_*` 文案 key（工程师照抄） |
| M4 | `app/src/main/kotlin/com/applens/data/repository/AppInfoRepository.kt` | 新增 `fun loadArchiveSummary(apkPath: String): ApkSummaryInfo?`：IO 线程，内部调 `archiveDataSource.parse(File(apkPath))` 并映射为 `ApkSummaryInfo`；结果以 `apkPath` 为 key 做内存缓存（失败同样缓存，模式对齐现有 `loadArchiveAbi`） |
| M5 | `app/src/main/kotlin/com/applens/viewmodel/AppDetailViewModel.kt` | `AppDetailUiState` 增 `uninstalled: Boolean = false`；新增 `confirmUninstall(context): Intent?`、`onUninstallResult(context, resultCode, packageName)`。见 §3.4 |
| M6 | `app/src/main/kotlin/com/applens/viewmodel/AppListViewModel.kt` | 新增 `InstallConfirmState` 状态机字段 + `openInstallConfirm / dismissInstallConfirm / requestInstall / onAppResumed`；`AppListUiState` 增 `actionMessage: String?`、`actionMessageIsError: Boolean`。见 §3.5 |
| M7 | `app/src/main/kotlin/com/applens/ui/components/AppListRow.kt` | 重构手势热区：`combinedClickable` 从整行收窄到「图标+文本+指标区」（weight(1f) 子 Row），新增 `trailing: (@Composable (active: Boolean) -> Unit)? = null` 参数，trailing 插槽置于热区外。见 §5.4 |
| M8 | `app/src/main/kotlin/com/applens/ui/screen/AppDetailScreen.kt` | ① 操作浮层（`showExportSheet`）底部新增 divider + 红色「卸载应用」按钮（仅 `apkPath == null` 渲染）；② 卸载确认弹窗（普通/系统应用/自卸载三套文案）；③ `rememberLauncherForActivityResult(StartActivityForResult)` 接线；④「已卸载」空态；⑤ `DetailMessageOverlay` 换用公共 `AppMessageOverlay` |
| M9 | `app/src/main/kotlin/com/applens/ui/screen/AppListScreen.kt` | ① `ArchiveRow` 传入行尾「安装」按钮；② 安装确认弹窗（加载/字段/失败三态 + 取消/继续安装）；③ 未授权引导弹窗（说明 + 去设置）；④ 根层接入 `AppMessageOverlay`（绑 `state.actionMessage`）；⑤ `ON_RESUME` 时机调用 `viewModel.onAppResumed()` |

不修改：`UpdateInstaller.kt`（更新链路保持原样，安装本地 APK 用新的 `PackageActionRunner`，二者共享 file_paths 的 `cache-path "."`）、`ArchiveApkDataSource.parse()`（只读复用）、`AppLensNavHost.kt`（无新增路由，弹窗全部页面内）、`SmartisanCenterDialog.kt` / `SmartisanButton` / tokens（零视觉改动）。

---

## 3. 数据结构与接口

### 3.1 `:core` — ApkSummaryInfo（N1）

```kotlin
package com.applens.core.model

/**
 * 安装确认弹窗的 APK 摘要（REQ-008/009）。
 * 诚实原则：任何字段解析失败必须给出失败原因，绝不空白或猜测。
 */
data class ApkSummaryInfo(
    val apkPath: String,
    val sourcePath: String,          // 来源路径（=apkPath，冗余字段便于 UI 直用）
    val sizeBytes: Long,
    /** 整包解析失败原因；非 null 时以下所有字段无效，UI 显示「无法解析该安装包：<reason>」 */
    val parseFailure: String? = null,
    val packageName: String? = null,
    val appName: String? = null,
    val versionName: String? = null,
    val versionCode: Long? = null,
    /** 签名证书 SHA-256（冒号分隔大写，与现有 SignerCertificate.sha256 同源）；解析失败为 null */
    val sha256Fingerprint: String? = null,
    val md5Fingerprint: String? = null,
    /** 签名块解析失败原因；非 null 时指纹不可用，UI 显示「读取失败」（REQ-008 边） */
    val signatureUnavailableReason: String? = null,
    /** ["v1 (JAR)","v2","v3"] 形式，来自 ApkSigningBlockParser.detect().detected */
    val signatureSchemes: List<String> = emptyList(),
) {
    /** REQ-009「异」：应用名/包名/签名三类关键信息任一缺失即为「信息不完整」，仍可继续但需标注 */
    val isComplete: Boolean
        get() = packageName != null && appName != null &&
            (sha256Fingerprint != null || signatureUnavailableReason == null)

    companion object {
        fun failed(apkPath: String, reason: String): ApkSummaryInfo =
            ApkSummaryInfo(apkPath = apkPath, sourcePath = apkPath, sizeBytes = 0, parseFailure = reason)
    }
}

/** SignatureScheme 集合 → 展示标签列表（与 SignatureSchemeResult.toString 同风格，供弹窗逐项展示）。 */
fun signatureSchemeLabels(schemes: Set<SignatureScheme>): List<String>
```

映射规则（M4 实现，含异常兜底）：`parseFailure` ← `ArchiveApkDataSource.parse()` 返回 `Unavailable` 或抛异常时的 reason；指纹 ← `signers.firstOrNull()`（`md5` / `sha256` 已是格式化串，直接透传）；`signatureUnavailableReason` ← `ApkSigningBlockParser.detect(file).unreadableReason` 或 `runCatching` 异常消息；多签名者时取第一个并如实只展示第一个（多签名 APK 极罕见，弹窗标注「签名者 #1」）。

### 3.2 `:core` — UninstallOutcome（N2）

```kotlin
package com.applens.core.model

sealed interface UninstallOutcome {
    data object Confirmed : UninstallOutcome   // 复核确认包已不存在
    data object Cancelled : UninstallOutcome   // 复核确认包仍在 + 用户取消
    data class Failed(val reason: String) : UninstallOutcome
}

object UninstallReasons {
    const val NOT_FOUND = "应用不存在或已卸载"
    const val SYSTEM_DENIED = "系统拒绝卸载：目标为系统应用或被设备管理策略限制"
    const val UNKNOWN = "卸载未完成，原因未知"
}

/**
 * 结果判定（REQ-004）：不依赖系统返回码单一来源，以「卸载后包存在性复核」为最终判据。
 * @param resultCode ActivityResult.resultCode 原值
 * @param packageStillExists 卸载后 getPackageInfo 复核结果
 */
fun resolveUninstallOutcome(
    resultCode: Int,
    packageStillExists: Boolean,
    selfUninstall: Boolean = false,
): UninstallOutcome
```

判定矩阵（单测 N3 按此表逐格断言；**存在性 > 返回码**）：

| resultCode | 包仍存在 | 结论 |
|---|---|---|
| RESULT_OK (-1) | false | Confirmed |
| RESULT_OK (-1) | true | Failed(SYSTEM_DENIED) |
| RESULT_CANCELED (0) | true | Cancelled |
| RESULT_CANCELED (0) | false | Confirmed（部分 ROM 取消也回 0，以复核为准） |
| RESULT_FIRST_USER (1) 及其他 | false | Confirmed |
| RESULT_FIRST_USER (1) 及其他 | true | Failed(UNKNOWN) |
| 任意 | selfUninstall=true（收不到回调，理论不可达） | Confirmed（防御分支） |

### 3.3 `:app` — PackageActionRunner（N5）

```kotlin
package com.applens.update

/** 卸载与安装的系统交互唯一入口（AppLens 不执行实质动作，只发起与复核）。 */
object PackageActionRunner {

    /** 卸载发起（REQ-003）。 */
    fun isPackageInstalled(context: Context, packageName: String): Boolean
    fun buildUninstallIntent(packageName: String): Intent
    // Intent 规格：ACTION_DELETE、data=Uri.parse("package:$packageName")、
    // putExtra(Intent.EXTRA_RETURN_RESULT, true)。不加 NEW_TASK（经 launcher 启动）。

    /** 卸载结果复核（REQ-004）：调用 resolveUninstallOutcome，reason 为常量原文。 */
    fun evaluateUninstall(context: Context, packageName: String, resultCode: Int): UninstallOutcome

    /** 安装授权与调起（REQ-010/011），复用 UpdateInstaller.canInstall/openUnknownSourcesSettings 语义。 */
    fun canRequestInstall(context: Context): Boolean          // canRequestPackageInstalls()
    fun openUnknownSourcesSettings(context: Context): Boolean // 失败返回 false，由 UI 提示「无法打开系统设置…」

    sealed interface InstallLaunchResult {
        /** tempCopyUsed=true 表示经过了临时副本（UI 无需特殊处理，仅日志与隐私说明用途） */
        data class Launched(val tempCopyUsed: Boolean) : InstallLaunchResult
        data class Failure(val reason: String) : InstallLaunchResult
    }

    /**
     * 调起系统安装器：ACTION_VIEW + content uri + application/vnd.android.package-archive
     * + FLAG_GRANT_READ_URI_PERMISSION。FileProvider 抛 IllegalArgumentException / 其它异常
     * 一律转 Failure(reason)，不崩溃、不静默失败。
     */
    fun launchInstall(context: Context, apkFile: File): InstallLaunchResult
}
```

### 3.4 `:app` — ApkInstallRepository（N6）

```kotlin
package com.applens.data.repository

sealed interface InstallFileResolution {
    data class Direct(val apkFile: File) : InstallFileResolution       // FileProvider 已覆盖，零拷贝
    data class Staged(val tempFile: File) : InstallFileResolution      // 走临时副本
    data class Failed(val reason: String) : InstallFileResolution
}

class ApkInstallRepository(context: Context) {
    /** 按 FileProvider 覆盖能力解析安装文件：Direct → 未覆盖时 Staged(复制到 cacheDir/install_staging/) → 复制失败 Failed。 */
    fun resolveInstallFile(apkPath: String): InstallFileResolution

    /** 复核安装结果（REQ-013）：目标包名是否已进入已安装列表（getPackageInfo，runCatching）。 */
    fun isPackageInstalled(packageName: String): Boolean

    /** 清理 install_staging 全部临时副本（幂等）。 */
    fun cleanupStaging()
}
```

实现要点：
- `resolveInstallFile` 先用 `FileProvider.getUriForFile` 探测（`runCatching`，成功即 Direct）；抛 `IllegalArgumentException` → 对主外部存储之外的路径执行 `copyToStaging`（`cacheDir/install_staging/<sha256 前 12 位>-<name>.apk`，复用 `ArchiveApkDataSource.import` 的复制+校验模式）；复制成功后再探测一次 URI（`cache-path "."` 必然覆盖）返回 Staged；任何 IO 异常转 `Failed(具体原因)`。
- 清理时机：① 安装调起成功后**不立即删**（系统安装器仍持有 URI）；② `AppListScreen` ON_RESUME 回来后调 `cleanupStaging()`；③ `AppLensApplication.onCreate` 兜底清理（防进程在安装器内被杀留下残留）。

### 3.5 `:app` — ViewModel 扩展签名

**AppDetailViewModel（M5）**：

```kotlin
data class AppDetailUiState(
    /* 既有字段不变 */ …,
    /** 卸载成功复核确认后为 true：详情页切换「已卸载」空态（appInfo 保留为卸载前快照） */
    val uninstalled: Boolean = false,
)

/** 发起卸载：包存在预检（不存在→返回 null 并置红色 message「应用不存在或已卸载」，不拉起系统界面）；存在→返回 Intent 供 Screen launch。 */
fun confirmUninstall(context: Context): Intent?

/** 结果接线（REQ-004/005 + 拍板决策 2）：evaluateUninstall → Confirmed: uninstalled=true + message「已卸载 XX」；Cancelled: message「已取消卸载」；Failed: message=reason（红色）。三种情况均留在详情页。 */
fun onUninstallResult(context: Context, resultCode: Int, packageName: String)
```

日志：沿用 tag `DETAIL`（VM）/ `DETAIL_UI`（Screen），如 `AppLogger.i("DETAIL", "卸载结果 packageName=$pkg resultCode=$code outcome=$outcome")`。

**AppListViewModel（M6）**：

```kotlin
sealed interface InstallConfirmState {
    data object Hidden : InstallConfirmState
    data object Loading : InstallConfirmState          // 正文「正在解析安装包信息…」，主按钮禁用
    data class Ready(val summary: ApkSummaryInfo) : InstallConfirmState
    data class Failed(val apkPath: String, val reason: String) : InstallConfirmState   // 「继续安装」禁用
    data object NeedPermission : InstallConfirmState   // 引导弹窗：说明 + 去设置
}

data class AppListUiState(
    /* 既有字段不变 */ …,
    val installConfirm: InstallConfirmState = InstallConfirmState.Hidden,
    /** 列表页根层消息浮窗（安装结果反馈），由 UI 以 AppMessageOverlay 展示 4 秒 */
    val actionMessage: String? = null,
    val actionMessageIsError: Boolean = false,
)

fun openInstallConfirm(apkPath: String)   // 置 Loading → IO 解析（经 repository.loadArchiveSummary，缓存）→ Ready/Failed
fun dismissInstallConfirm()               // Hidden
fun requestInstall(context: Context)      // 未授权→NeedPermission（不自动续装，REQ-011）；已授权→resolveInstallFile→launchInstall→Launched(关弹窗+message)/Failure(红色 message)
fun onInstallGrantedRetry()               // 从设置页返回后，用户再点「安装」时由 openInstallConfirm→requestInstall 正常流转
fun onAppResumed(context: Context)        // ① cleanupStaging()；② lastInstallTarget 复核：已安装→message「检测到 %1$s 已安装」（常规色）+ 清 target；未安装→不提示（不谎报，REQ-012）
fun consumeActionMessage()                // 供浮窗 4 秒后清除
```

`lastInstallTarget: Pair<String /*pkg*/, String /*appName*/>?` 为 VM 内部字段，`requestInstall` 成功调起时记录，`onAppResumed` 消费。日志 tag：新增 `INSTALL`（安装链路）/ 复用 `APP_LIST_UI`（弹窗交互）。

### 3.6 `:app` — UI 组件签名

```kotlin
// AppListRow.kt（M7）新增参数：
fun AppListRow(
    /* 既有参数不变 */ …,
    /** 行尾独立触控区（如「安装」按钮）；传入后 combinedClickable 热区收窄到 leading+文本+指标区。
     *  @param active 行体是否处于按压高亮态（安装按钮文字色随行反色，PRD §6.5）。 */
    trailing: (@Composable (active: Boolean) -> Unit)? = null,
)

// AppMessageOverlay.kt（N7）：
@Composable
fun AppMessageOverlay(message: String?, isError: Boolean)   // 4 秒自动消失由调用方 LaunchedEffect 驱动（现状一致）
```

`AppListRow` 重构具体改法（M7，REQ-007 关键）：

```
SmartisanGroupRow(position) {
  Column {
    Row(fillMaxWidth, heightIn(min=AppRowHeight), padding) {
      Row(weight(1f),                       // ← 热区收窄到这一层
          combinedClickable(onClick, onLongClick), background(if(active) accent),
          focusProperties { canFocus = false }) {
        leading 图标 / 文本 Column / 指标 Column      // 既有内容整体迁入
      }
      if (trailing != null) { Spacer(8.dp); trailing(active) }   // ← 热区外，独立触控
    }
    if (divider) Box(通栏分隔线)                    // 既有，不变
  }
}
```

- 长按气泡 `rememberIconHint` 的 modifier/longClick 只挂在热区 Row 上，长按「安装」按钮不会触发复制路径（QA-I-04）。
- 既有调用方（`InstalledAppRow`、图标工作台选择器等）`trailing = null` 时行为与现状逐像素一致，零回归。

---

## 4. 权限与 FileProvider 方案

### 4.1 Manifest 改动点（M1）

仅新增一项：`android.permission.REQUEST_DELETE_PACKAGES`（API 26+ 卸载界面调起必需，minSdk 26 全版本必需；安装时授予型，无需运行时申请，卸载入口不因此灰化——REQ-015）。其余权限全部复用现有声明，不新增。

### 4.2 file_paths.xml 最终内容（M2）

```xml
<?xml version="1.0" encoding="utf-8"?>
<paths xmlns:android="http://schemas.android.com/apk/res/android">
    <cache-path name="cache" path="." />
    <external-files-path name="external_files" path="." />
    <external-cache-path name="external_cache" path="." />
    <!-- 1.2.7 安装本地 APK：手动导入目录（filesDir/selected_apks/） -->
    <files-path name="files_selected_apks" path="selected_apks/" />
    <!-- 1.2.7 安装本地 APK（拍板决策 1）：覆盖整个主外部存储，任意扫描路径的 APK 均可直接授权安装 -->
    <external-path name="external" path="." />
</paths>
```

### 4.3 `<external-path path="."/>` 的暴露面与缓解（拍板决策 1 的落地说明）

**暴露面（如实陈述）**：该声明使 AppLens 的 FileProvider（`exported=false`）能够为**主外部存储上任意文件**生成 `content://` URI，并在 `ACTION_VIEW` 时向系统安装器授予临时读权限。被授权进程在权限存续期间可读该文件。风险受以下事实收敛：URI 仅由 App 主动逐个生成、仅附加在 `ACTION_VIEW(package-archive)` intent 上、`FLAG_GRANT_READ_URI_PERMISSION` 只授予目标进程且目标进程结束即失效；文件系统权限本身不变，其他 App 无法借此读文件。

**缓解措施（全部落地）**：
1. **按需授权**：URI 只在用户点「继续安装」时生成，App 内其他任何功能（导出、提取、图标、扫描）不使用 `external` 路径段生成 URI；不做预生成、不做 URI 缓存。
2. **只读最小授权**：只带 `FLAG_GRANT_READ_URI_PERMISSION`，无写授权；intent 明确限定 mime `application/vnd.android.package-archive`。
3. **临时副本兜底与清理**：仅 FileProvider 未覆盖的路径（外置 SD 卡等二级卷，`<external-path>` 只覆盖主卷）触发复制到 `cacheDir/install_staging/`（应用私有目录，非共享目录）；副本在用户返回 AppLens 的 ON_RESUME 与进程启动时清理（§3.4），不长期滞留。
4. **provider 不导出**：`exported=false`、`grantUriPermissions=true` 保持不变。
5. **卸载即失效**：AppLens 被卸载后 provider 与声明一并消失，无残留授权。

**UI 诚实告知**：安装确认弹窗底部固定一行 11sp `textSecondary` 说明（key `install_dialog_grant_note`，见 §5.6）：「安装时 AppLens 会临时向系统安装器授权读取该安装包文件；全程本地操作，不联网、不上传文件。」同时弹窗已有「最终安装由系统安装器完成，需你在系统界面再次确认。」——两行并存，能力边界完整。

**与 PRD §8 Q2 的关系**：PRD 默认「最小覆盖 + 降级」可推翻；用户已拍板全量覆盖，本设计按全量覆盖实现，但保留了与 PRD REQ-016 降级提示**同语义**的兜底链（Direct → Staged → Failed），因此 PRD QA-I-14 的「路径不可授权」场景从"提示复制"升级为"自动临时副本重试"，验收口径更新见 §8.3。

### 4.4 API 26–34 行为差异与 scoped storage 兼容要点

| API 段 | 卸载 | 安装 | 存储要点 |
|---|---|---|---|
| 26–28 | `REQUEST_DELETE_PACKAGES` 已必需（PRD §7.1）；部分 ROM 卸载确认页风格不同 | `REQUEST_INSTALL_PACKAGES` + `canRequestPackageInstalls()` | 旧版直读外部存储靠既有 `READ/WRITE_EXTERNAL_STORAGE`；`<external-path>` 正常 |
| 29–32 | 不变 | 不变 | scoped storage：读任意 APK 依赖既有 `MANAGE_EXTERNAL_STORAGE`（所有文件访问，AppLens 已引导授权）；`<external-path>` = `/storage/emulated/0`，需所有文件访问后才可读，未授权时扫描列表本就为空，安装入口自然不可达，无需额外处理 |
| 33–34 | 不变；`QUERY_ALL_PACKAGES` 已声明满足包可见性 | API 34 对 `REQUEST_INSTALL_PACKAGES` 有更严的商店政策（本项目 GitHub 分发，PRD §7.3 已评估，不阻塞） | `READ_EXTERNAL_STORAGE` maxSdk=32 既有上限不变；卸载/安装不新增任何存储权限 |

统一兼容策略：**不写任何 `Build.VERSION.SDK_INT` 分支**（`ACTION_DELETE` / `ACTION_VIEW` 安装链路在 26–34 行为一致）；签名读取分支沿用 `ArchiveApkDataSource.getArchivePackageInfo` 既有实现。

---

## 5. UI 与交互规格

### 5.1 详情页操作浮层「卸载应用」按钮（M8，PRD §6.2 照搬）

位置：`SmartisanAnimatedSheet` 内容末尾，「提取 APK」按钮之后：`Spacer(8.dp)` → 0.67dp `tokens.divider` 通栏分隔线 → `Spacer(8.dp)` → 全宽文字按钮「卸载应用」。
样式：`SmartisanButtonStyle.TEXT`，文字色覆盖为 `tokens.red`，15sp Medium，左对齐，触控热区 ≥ 44dp 高。
渲染条件：`apkPath == null`（安装包详情页整行不出现、不留占位）。点击 → 关浮层 + 打开卸载确认弹窗（本地 `showUninstallDialog` 状态）。

### 5.2 卸载确认弹窗（M8，PRD §6.3 照搬）

容器：`SmartisanCenterDialog`（visible/title/onDismiss/primary/secondary/content 全走既有参数）。

| 弹窗要素 | 规格 |
|---|---|
| 标题 | `uninstall_dialog_title`「卸载应用」 |
| 正文首行 | `uninstall_dialog_body_format`：`即将卸载「%1$s」`（应用名带书名号）+ 换行 `包名 %2$s`（等宽） |
| 不可恢复提示 | `uninstall_dialog_irreversible`：「卸载后该应用及其数据将被删除，且无法通过 AppLens 恢复。」 |
| 系统应用风险行（`basic.isSystemApp == true` 时追加，红色 11sp `tokens.red`） | `uninstall_dialog_system_app_warning`：「该应用为系统应用，系统通常会拒绝卸载。」——**只告知不禁用，「卸载」按钮可点** |
| 自卸载（`packageName == context.packageName`） | 正文追加 `uninstall_dialog_self_warning`（见 §5.6），替换普通不可恢复提示行；入口保留（PRD Q5 默认） |
| 按钮次/主 | `uninstall_dialog_cancel`「取消」（灰）/ `uninstall_dialog_confirm`「卸载」（主按钮 accent） |
| 点外部/返回 | 关闭弹窗，不发起卸载（QA-U-05/06） |

自卸载文案硬约束（REQ-006）：必须包含「你正在卸载 AppLens 自身」「应用数据也会一并清除，且无法通过 AppLens 恢复」「卸载过程中 AppLens 会被系统结束，可能来不及显示结果提示」三要素。

### 5.3 卸载接线与「已卸载」空态（M8）

- 弹窗点「卸载」→ `val intent = viewModel.confirmUninstall(context)`；intent 非 null → `uninstallLauncher.launch(intent)`；null 时浮窗已提示（红色），不 launch。
- launcher：`rememberLauncherForActivityResult(StartActivityForResult()) { result -> viewModel.onUninstallResult(context, result.resultCode, packageName) }`（必须在 Composable 顶层注册）。
- **空态（拍板决策 2）**：`state.uninstalled == true` 时，LazyColumn 区整体替换为居中列：
  - 标题行：应用名 17sp Bold `textEmphasis`（顶栏标题保持原应用名不变，作快照标识）；
  - 状态行：`uninstall_empty_status`「已卸载」13sp `tokens.red`；
  - 说明：`uninstall_empty_body_format`：「「%1$s」已从本机卸载。本页信息为卸载前的快照，应用数据已随卸载一并删除。」13sp 行高 21sp；
  - 动作：`SmartisanButton(PRIMARY)` `uninstall_empty_back`「返回列表」→ `onBack()`；不自动返回（区别于 PRD REQ-005）。
  - 同时浮窗显示「已卸载 %1$s」（常规色），应用列表将在返回列表页 `ON_RESUME` 时自动重载（既有 `load()` 机制，无需额外刷新代码；列表页切回 INSTALLED 分组即可看到消失）。

### 5.4 安装包列表行尾「安装」按钮（M9 + M7，PRD §6.5 照搬）

- `ArchiveRow` 内 `trailing = { active -> 安装按钮 }`：文字 `install_action`「安装」，13sp Medium，色 = `active ? tokens.onAccent : tokens.accent`；`Modifier.widthIn(min = 44.dp).heightIn(min = 32.dp).clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onInstall() }`（无 ripple，避免行高亮态下视觉破损；`clickable` 无长按回调 → 长按不触发任何动作，QA-I-04）。
- 与图标间距 ≥ 8dp（trailing 前 `Spacer(8.dp)`，§3.6 布局已定）。
- 行体点击仍进详情页、行体长按仍复制路径（零回归）；点「安装」弹确认弹窗不跳转（QA-I-02）。

### 5.5 安装确认弹窗（M9，PRD §6.4 照搬）与授权引导

容器 `SmartisanCenterDialog`，标题 `install_dialog_title`「安装应用」，按 `InstallConfirmState` 三态渲染：

| 态 | 正文 | 主按钮「继续安装」 | 次按钮 |
|---|---|---|---|
| Loading | `install_dialog_parsing`「正在解析安装包信息…」 | `enabled=false` | `install_dialog_cancel`「取消」 |
| Ready | 头部图标（复用 `viewModel.loadArchiveIcon(apkPath)`）+ 应用名 15sp Medium + 包名 13sp 等宽 + `版本 %1$s (versionCode %2$d)` + `签名 SHA-256 %1$s`（等宽；`signatureUnavailableReason != null` 时显示「读取失败」）+ `签名方案 %1$s`（labels join " + "）+ `大小 %1$s`（`AppListFormat.formatSize`）+ `路径 %1$s`（单行省略，点击复制完整路径）；`!isComplete` 时顶部追加黄色标注行 `install_dialog_incomplete_warning`「该安装包信息不完整」 | enabled | 「取消」 |
| Failed | `install_dialog_parse_failed_format`「无法解析该安装包：%1$s」 | `enabled=false` | 「取消」 |
| NeedPermission | `install_need_permission_body` + 跳转失败提示（`openUnknownSourcesSettings` 返回 false → `install_unknown_sources_open_failed`，11sp red） | `install_need_permission_go_settings`「去设置」→ `PackageActionRunner.openUnknownSourcesSettings(context)` | 「取消」 |

Ready 态底部固定两行 11sp：`install_dialog_grant_note`（隐私/授权说明，见 §4.3）与 `install_dialog_system_note`「最终安装由系统安装器完成，需你在系统界面再次确认。」。
点「继续安装」→ `viewModel.requestInstall(context)`：Launched → 关弹窗 + 浮窗 `install_launched`；Failure → 弹窗保持、浮窗红色 `install_failed_format`。**任何路径不显示「安装成功」**，只有 ON_RESUME 复核（REQ-013）后浮窗「检测到 %1$s 已安装」。

### 5.6 strings.xml 新增 key 全量清单（M3，工程师照抄）

```xml
<!-- 1.2.7 卸载（详情页） -->
<string name="uninstall_action">卸载应用</string>
<string name="uninstall_dialog_title">卸载应用</string>
<string name="uninstall_dialog_body_format">即将卸载「%1$s」\n包名 %2$s</string>
<string name="uninstall_dialog_irreversible">卸载后该应用及其数据将被删除，且无法通过 AppLens 恢复。</string>
<string name="uninstall_dialog_system_app_warning">该应用为系统应用，系统通常会拒绝卸载。</string>
<string name="uninstall_dialog_self_warning">你正在卸载 AppLens 自身。卸载后本机上的应用数据也会一并清除，且无法通过 AppLens 恢复；卸载过程中 AppLens 会被系统结束，可能来不及显示结果提示。</string>
<string name="uninstall_dialog_cancel">取消</string>
<string name="uninstall_dialog_confirm">卸载</string>
<string name="uninstall_success_format">已卸载 %1$s</string>
<string name="uninstall_cancelled">已取消卸载</string>
<string name="uninstall_failed_not_found">应用不存在或已卸载</string>
<string name="uninstall_failed_system">系统拒绝卸载：目标为系统应用或被设备管理策略限制</string>
<string name="uninstall_failed_unknown">卸载未完成，原因未知</string>
<string name="uninstall_empty_status">已卸载</string>
<string name="uninstall_empty_body_format">「%1$s」已从本机卸载。本页信息为卸载前的快照，应用数据已随卸载一并删除。</string>
<string name="uninstall_empty_back">返回列表</string>
<!-- 1.2.7 安装（安装包列表页） -->
<string name="install_action">安装</string>
<string name="install_dialog_title">安装应用</string>
<string name="install_dialog_parsing">正在解析安装包信息…</string>
<string name="install_dialog_parse_failed_format">无法解析该安装包：%1$s</string>
<string name="install_dialog_incomplete_warning">该安装包信息不完整</string>
<string name="install_dialog_field_version_format">版本 %1$s (versionCode %2$d)</string>
<string name="install_dialog_field_scheme_format">签名方案 %1$s</string>
<string name="install_dialog_field_size_format">大小 %1$s</string>
<string name="install_dialog_field_path_format">路径 %1$s</string>
<string name="install_dialog_signature_unreadable">读取失败</string>
<string name="install_dialog_grant_note">安装时 AppLens 会临时向系统安装器授权读取该安装包文件；全程本地操作，不联网、不上传文件。</string>
<string name="install_dialog_system_note">最终安装由系统安装器完成，需你在系统界面再次确认。</string>
<string name="install_dialog_cancel">取消</string>
<string name="install_dialog_continue">继续安装</string>
<string name="install_need_permission_title">需要允许 AppLens 安装未知应用</string>
<string name="install_need_permission_body">安装本地安装包前，需要先在系统设置中允许 AppLens 安装未知应用。授权后返回，再次点击「安装」即可继续。</string>
<string name="install_need_permission_go_settings">去设置</string>
<string name="install_unknown_sources_open_failed">无法打开系统设置，请手动前往 设置 → 应用 → 特殊应用权限 → 安装未知应用</string>
<string name="install_launched">已打开系统安装器，请在系统界面确认安装</string>
<string name="install_cancelled">已取消安装</string>
<string name="install_failed_format">无法打开系统安装器：%1$s</string>
<string name="install_staging_failed_format">无法授权安装该路径的安装包，准备临时副本失败：%1$s</string>
<string name="install_recheck_installed_format">检测到 %1$s 已安装</string>
```

补充约定：`install_dialog_body_*` 系列字段行 label 复用既有 `detail_label_package` / `detail_label_sha256` 等；`uninstall_failed_*` 三个 key 的值必须与 `:core` `UninstallReasons` 三常量**逐字一致**（VM 侧用 `context.getString` 按 outcome 类型取对应 key，core 常量供单测与日志使用，双源一致性由单测断言）。

---

## 6. 任务列表（有序、含依赖、按实现顺序）

| Task | 任务名 | 前置 | 涉及文件 | 验收要点 |
|---|---|---|---|---|
| **T01** | 基础设施：权限 + FileProvider paths + 文案 + :core 模型与单测 | 无 | M1 `AndroidManifest.xml`、M2 `file_paths.xml`、M3 `strings.xml`、N1 `InstallModels.kt`、N2 `UninstallOutcome.kt`、N3 `UninstallOutcomeTest.kt`、N4 `ApkSummaryInfoTest.kt` | `aapt dump permissions` 见 `REQUEST_DELETE_PACKAGES` 且仅新增此一项；`./gradlew :core:test` 全绿（判定矩阵 7 格 + isComplete/标签/failed 工厂）；编译通过 |
| **T02** | 数据与动作层：PackageActionRunner + ApkInstallRepository + 摘要解析 + ViewModel 状态机 | T01 | N5 `PackageActionRunner.kt`、N6 `ApkInstallRepository.kt`、M4 `AppInfoRepository.kt`、M5 `AppDetailViewModel.kt`、M6 `AppListViewModel.kt` | `confirmUninstall` 对不存在包返回 null 且 message 正确；`resolveInstallFile` 对主外部存储路径返回 Direct、对伪造二级卷路径返回 Staged/Failed；`loadArchiveSummary` 对损坏 APK 返回 `parseFailure != null` 且不抛异常；`requestInstall` 未授权时置 NeedPermission 且不拉起安装器 |
| **T03** | UI 组件层：AppListRow trailing 插槽 + AppMessageOverlay 抽取 | T01（文案）；与 T02 可并行 | N7 `AppMessageOverlay.kt`、M7 `AppListRow.kt` | `trailing=null` 时所有既有调用点（已安装行/安装包行/选择器）渲染与手势逐像素不变；点 trailing 不触发行点击、长按 trailing 无任何反应；`AppDetailScreen` 换用公共浮窗后失败红色样式与 4 秒时长不变 |
| **T04** | 卸载 UI：浮层入口 + 确认弹窗 + launcher 接线 + 已卸载空态 | T02、T03 | M8 `AppDetailScreen.kt` | QA-U-01~06、QA-U-08~15（除 QA-U-07 的"自动返回列表"断言——按拍板决策 2 改为"停留详情页出现已卸载空态"，见 §8.3）；自卸载无 FATAL/ANR |
| **T05** | 安装 UI：行尾按钮接线 + 确认弹窗 + 授权引导 + 消息浮窗 + 复核清理 | T02、T03 | M9 `AppListScreen.kt`（含 `ArchiveRow` trailing 传参） | QA-I-01~17；QA-I-14 按新口径（未覆盖路径自动临时副本重试，复制失败才提示）；全程无「安装成功」字样；ON_RESUME 后 `install_staging` 目录为空 |

依赖图：

```mermaid
graph LR
    T01[T01 基础设施] --> T02[T02 数据与动作层]
    T01 --> T03[T03 UI 组件层]
    T02 --> T04[T04 卸载 UI]
    T02 --> T05[T05 安装 UI]
    T03 --> T04
    T03 --> T05
```

---

## 7. 依赖包列表

**无新增依赖。** 所需能力全部来自既有依赖：`androidx.activity:activity-compose`（`rememberLauncherForActivityResult`，现有工程已用于权限 launcher）、`androidx.core`（FileProvider）、KotlinX Coroutines/Serialization（既有）。

---

## 8. 测试策略

### 8.1 `:core` 纯 JVM 单测（`./gradlew :core:test`）

| 测试 | 覆盖 |
|---|---|
| `UninstallOutcomeTest` | §3.2 判定矩阵全格（7 行）；`UninstallReasons` 三常量与 strings.xml 中文值逐字一致（测试读取 strings.xml 或以硬编码期望串断言，防双源漂移）；自卸载防御分支 |
| `ApkSummaryInfoTest` | `isComplete` 三类缺失组合；`signatureSchemeLabels(V1/V2/V3/V3_1)` 标签串；`failed()` 工厂语义（parseFailure 非 null 时其余字段无效） |

### 8.2 `:app` 侧（当前无 Robolectric，Android 依赖逻辑以真机手工验证为主）

- 单测仅覆盖纯逻辑（如有：`resolveInstallFile` 的路径判定可用注入 FileProvider 探测函数的方式抽纯函数，P1 可选，不强求）。
- 真机手工验证直接执行 PRD §9 全表，重点：QA-U-07/08/10/12/13（返回码不可靠 ROM 上的复核一致性）、QA-I-06（指纹与 `apksigner verify --print-certs` 逐字一致）、QA-I-13/14、QA-C-01~07 文案走查。

### 8.3 QA 断言口径更新（与 PRD §9 的差异，QA 必须知晓）

| PRD 条目 | 更新后口径（依据拍板决策 1/2） |
|---|---|
| QA-U-07 / QA-U-11 | 卸载成功后**不自动返回列表**：浮窗「已卸载 XX」+ 详情页出现「已卸载」空态（应用名 + 已卸载状态 + 返回列表按钮）；点「返回列表」后列表页该应用已消失（ON_RESUME 自动重载） |
| QA-I-14 | APK 位于 FileProvider 未覆盖路径（外置 SD 卡等）→ **自动复制临时副本并成功调起安装器**，浮窗不报错；仅复制失败（IO/空间不足）时提示 `install_staging_failed_format` 且不崩溃 |
| REQ-016 主断言 | `file_paths.xml` 覆盖 `files/selected_apks/` + `external/Download/` + 全量主外部存储（`<external-path path="."/>`），三者均可直接调起系统安装器 |
| QA-C-05 | Manifest 仅新增 `REQUEST_DELETE_PACKAGES` 一项（`<external-path>` 不是权限） |

### 8.4 QA 额外边界（新增，工程师自测）

- 安装调起后**在系统安装器内取消** → 返回 AppLens：浮窗「已取消安装」；`install_staging`（若走了副本）已清理；列表无变化。
- AppLens 进程在系统安装器界面被杀（adb am kill）→ 冷启动后 `install_staging` 兜底清理生效。
- `MANAGE_EXTERNAL_STORAGE` 未授权时：安装包列表为空 → 安装入口不可达，无需专门降级。
- 卸载 AppLens 自身后：确认无 FATAL/ANR；不出现"卸载成功"误报。

---

## 9. 共享知识（跨文件约定）

1. **命名**：数据类 `*Info` / `*Summary`（只读快照）、结果 `*Outcome` / `*Result`（sealed）、状态机 `*State`；文件名与类名一一对应；不新增缩写。
2. **文案 key 前缀**：卸载 `uninstall_*`、安装 `install_*`；格式串一律 `%1$s` 显式位参；危险/失败态文字色一律 `tokens.red`，禁止引入新颜色（QA-C-06）。
3. **错误文案口径**：失败必须给**具体原因**，格式「动作名 + 失败/拒绝 + ：原因」或「无法 X：%1$s」；禁止出现裸的「操作失败」「卸载失败」；禁止出现「免 Root」「强制卸载」「静默卸载」「秒卸」「一键卸载全部」及任何「安装成功」字样（除 REQ-013 复核路径）；能力宣称止步于「由系统安装器/系统卸载界面完成」。
4. **日志 tag**：沿用 `DETAIL`（AppDetailViewModel 业务）/ `DETAIL_UI`（详情页交互）/ `APP_LIST_UI`（列表页交互）/ `UPDATE`（既有更新链路，不动）；**新增 `INSTALL`**（PackageActionRunner / ApkInstallRepository / AppListViewModel 安装链路）。日志必须含 outcome/reason/路径/包名，便于真机排障。
5. **异步模式**：所有 IO 走 `viewModelScope.launch` + `withContext(Dispatchers.IO)` + `runCatching`，异常转 message/状态而非上抛（与 `loadArchiveIcon`/`exportApk` 一致）；解析结果按 apkPath 维度缓存（含失败缓存）。
6. **消息浮窗**：所有结果反馈统一走根层 `AppMessageOverlay`（4 秒、失败红色 `0xFFE6B32626` + Bold、最多 10 行），禁止再引入 Toast/Snackbar。
7. **写操作铁律**：任何卸载/安装发起前必须有确认弹窗；发起后必须复核（卸载查包存在性、安装查 lastInstallTarget）；复核结果优先于系统返回码；AppLens 自身只"发起与复核"，不执行、不重试、不静默。
8. **不修改既有链路**：`UpdateInstaller`（检查更新安装）与本次安装本地 APK 并存，各自独立调用 `PackageActionRunner`/`UpdateInstaller`，共享 file_paths 无冲突（`cache-path "."` 同时覆盖两者）。

---

## 10. 待明确事项

**无新增待明确事项**（PRD §8 Q1/Q2 已由用户拍板，Q3–Q8 按 PRD 默认执行）。

**PRD 内部矛盾记录（已解决，实现与验收按以下口径）**：

1. **REQ-005（§5.1）「卸载成功后详情页自动返回列表页」及 QA-U-07/QA-U-11 相关断言** 与用户拍板决策 2「卸载成功后留在详情页、显示已卸载空态」冲突 → 以用户决策为准，本设计 §5.3 实现空态，§8.3 已给出 QA 断言更新；REQ-005 中「列表页 ON_RESUME 重载」部分仍然成立。
2. **REQ-016/§7.2「P0 最小 FileProvider 覆盖 + 降级提示」（§8 Q2 默认）** 与用户拍板决策 1「`<external-path path="."/>` 全量覆盖」冲突 → 以用户决策为准，全量覆盖 + 临时副本兜底；REQ-016 的降级提示语义保留为"临时副本复制失败"分支，体验只升不降。
