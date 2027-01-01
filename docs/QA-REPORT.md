# AppLens 首版独立测试验证报告（含真实 Android SDK 最终回归）

| 项 | 内容 |
|---|---|
| 角色 | 严过关（Yan）· QA 工程师 |
| 验证对象 | `/workspace/AppLens` 首版代码（`:core` 纯 Kotlin 模块 + `:app` 构建产物与静态合规） |
| 输入依据 | `docs/PRD.md`（18 条需求）、`docs/UI-REFERENCE.md`（锤子风格强制基准）、`docs/ARCHITECTURE.md`（架构与沙箱边界） |
| 环境 | JDK 20、Gradle（`GRADLE_USER_HOME=/tmp/applens-gradle`）、**Android SDK `/tmp/android-sdk`（platforms/android-35、build-tools/35.0.0、platform-tools）**、**无真机/模拟器** |
| 测试轮次 | 无 SDK 阶段 2 轮（3 处 QA 断言自修）+ 真实 SDK 阶段最终回归 1 轮 |
| **智能路由判定** | **`NoOne`** — 未发现源码 Bug；**43/43** JUnit 用例通过、`clean assembleDebug` 产出真实可解析 Debug APK、静态合规全部命中预期 |

> **版本说明**：§1–§6 为 **R1（首版）** 验证记录，§7 为 **R2** 验证记录（含 D-1 回归），§8 为 **R3** 验证记录，§9 为 **R4** 记录，§10 为 **R5** 记录，§11 为 **R6** 记录，§12 为 **R6.1** 记录（D-R6-1 修复，1.0.7），§13 为 **R7** 记录（1.1.0 build 8），§14 为 **R7.1** 记录（D-R7-1/2/3 修复，1.1.1 build 9），§15 为 **R8** 记录（1.2.0 build 10），§16 为 **R8.1** 记录（P3 清理，1.2.1 build 11，59+2 tests），§17 为 **R9** 记录（v1.2.3 图标边缘色彩噪声修复回归，1.2.3 build 13，59+2 tests），§18 为 **R10** 记录（v1.2.3 图标二改：主体 92% + 光晕满幅平滑淡出，版本仍 1.2.3 build 13，59+2 tests），§19 为 **R11** 记录（v1.2.3 功能轮：图标换用户确认的 98% 主体 + 含光晕 100%，顶/底栏 14dp 阴影改锤子音乐 9-patch 实测剖面，版本仍 1.2.3 build 13，61 tests）。§17 的结论已被 §18 复检覆盖、§18 的图标几何结论已被 §19 覆盖：**§19「R11 终验」结论（路由 `Engineer`，仅 `CHANGELOG.md:7` 一处过时数值文案；代码/资源/APK 全部通过）已被 §20 覆盖。**
> §20 为 **R12 终验**（v1.2.3 图标 t50 + 顶栏图标统一 + 支持开发者页，版本仍 1.2.3 build 13，61 tests；当时路由 `Engineer`：I-1 MOON 4/3 横向拉伸变形、I-2 APK 自述不可复现、O-1 分片解码），§21 为 **R12 修复回归**（上述三项已全部关闭）。§22 为 **R13 终验**（支持开发者页数据全 0 的解析修复与在线数据源核对，版本仍 1.2.3 build 13，62 tests）。§23 为 **R14 终验**（v1.2.4 build 14：图标换用户确认的 T120 规范裁切版 + 升版与文档同步，62 tests）。**最新结论以 §23「R14 终验」为准（最终路由 `NoOne`；§22 的序列化器/数据源结论仍有效）。** §24 为 **R15 终验**（v1.2.4 图标衔接空隙修复，不升版，62 tests；最终路由 `NoOne`）：**最新结论以 §24 为准**（§23 的 T120 几何口径、工程与功能链路结论仍有效）。§25 为 **R16 终验**（v1.2.5 build 15 新增「提取 APK 并保存」，66 tests；最终路由 `NoOne`）：**最新结论以 §25 为准**（§24 的图标衔接口径、§23 的 T120 几何口径、§22 的序列化器/数据源结论及 §21 的 APK 一致性口径仍有效）。§26 为 **R16 补验**（O-1 分包数量口径统一，版本仍 1.2.5 build 15，67 tests；最终路由 `NoOne`）：**最新结论以 §26 为准**（§25 的其余功能/工程/文档/图标结论仍有效）。§27 为 **R17 终验**（v1.2.6 build 16：修复「提取 APK」点了没反应/无提示/找不到文件 + 崩溃日志升级为实时详细运行日志与设置二级页开关，79 tests；最终路由 `NoOne`）：**最新结论以 §27 为准**（§26 的分包口径、§25 的写盘/ZIP 口径、§24 的图标衔接口径、§23 的 T120 几何口径、§22 的序列化器/数据源结论及 §21 的 APK 一致性口径仍有效）。§28 为 **R17 补验**（§27 O-1/O-2 补丁：MediaStore `IS_PENDING=0` 更新返回 0 即抛异常触发直写兜底、`settings_log_note` 去重，版本仍 1.2.6 build 16，79 tests；最终路由 `NoOne`）：**最新结论以 §28 为准**（§27 的其余功能/日志/埋点/文档/图标结论仍有效）。§29 为 **R17 三次补验**（提取成功浮窗区分 APK / ZIP 并显示真实保存位置：`ApkExtractResult.savedLocation` + `ApkExtractFiles.savedLocationFor` 纯函数、成功文案改「已提取 APK：…（已保存到 …）」/「已提取压缩包 ZIP（含 N 个分包）：…（已保存到 …）」、成功日志补 `isZip`/`savedLocation`/`strategy`，版本仍 1.2.6 build 16，80 tests；最终路由 `NoOne`）：**最新结论以 §29 为准**（§28 的 MediaStore `IS_PENDING` 零返回口径、§27 的其余功能/日志/埋点/文档/图标结论仍有效）。§30 为 **R18 同步复核**（v1.2.6 发布后 GitHub Release / 数据站 / 文档同步动作的独立复核，版本仍 1.2.6 build 16；80 项用例实测 **79 通过 1 失败**；最终路由 `Engineer`）：**最新结论以 §31 为准**（§30 遗留的 B-1/B-2/B-3/B-4 四项已全部关闭，其中 B-1 另经 6 轮变异验证断言非空壳；§29 的浮窗文案与 `savedLocationFor` 纯函数口径、§28 的 MediaStore `IS_PENDING` 零返回口径、§27 的其余功能/日志/埋点/图标结论仍有效；§30 新增 **B-1** 兜底数据快照测试失配、**B-2** 发布 tag 与已发布产物不匹配、**B-3**/**B-4** 文档测试数口径陈旧四项待 Engineer 修复，§30 之前的发布/同步动作本身均核对通过）。§31 为 **R19 收尾复核**（v1.2.6 build 16：§30 四项缺陷修复后的独立收尾复核；80/80 单测实测全绿、B-1 另经 6 轮变异验证断言非空壳、tag `v1.2.6` 可逐字节复现已发布 APK、主仓库与数据站两处文档口径已同步、GitHub Pages 线上已核对；最终路由 `NoOne`）。§32 为 **R20 终验**（v1.2.7 build 17 新增「卸载已安装应用 + 安装本机 APK」：99 项单测实测全绿、badging 1.2.7(17)/apksigner v2=true/权限仅新增 REQUEST_DELETE_PACKAGES/APK SHA-256 `701b4a10…d0d067` 全部核对通过；最终路由 `Engineer`，D-32-1 卸载/安装后已安装列表不重载、D-32-2 卸载确认弹窗缺系统执行明示，两项待修复）：**最新结论以 §32 为准**（§31 及之前的全部结论仍有效）。§33 为 **R20.1 回归**（v1.2.7 build 17：§32 遗留的 D-32-1「卸载/安装后已安装列表不重载」与 D-32-2「卸载确认弹窗未明示系统执行」两项修复后的第 2 轮回归；105 项单测实测全绿（core 84 + app 21）、badging 1.2.7(17)/apksigner v2=true/APK SHA-256 `494d9202…c5ec225` 核对通过；最终路由 `NoOne`，D-32-1、D-32-2 两项缺陷**全部关闭**）：**最新结论以 §33 为准**（§32 的其余通过项与 §31 及之前的全部结论仍有效）。
> 已被 §8 覆盖的旧条目：§7.3 的阴影峰值/卡片令牌/组标题间距（R3 改为 14/3/2 层极淡阴影与 18/7/7 间距）、§7.2/§7.3 的顶底栏实现（R3 改真沉浸）、§7.4.1 的安装包手动导入路径（R3 改自动扫描）、§7.3 的 `SmartisanTooltip`（R3 已删除并改为根层长按气泡）、§7.4.6 的分割线缩进（列表行改 72dp、值行通栏）。R1/R2 的 `:core` 算法、导出、崩溃日志三态等结论仍然有效。

---

## 1. 独立复跑测试（不采信工程师口头结论）

### 1.1 执行命令

```bash
cd /workspace/AppLens
GRADLE_USER_HOME=/tmp/applens-gradle ./gradlew :core:test --no-daemon --rerun-tasks
```

使用 `--rerun-tasks` 强制绕过 Gradle 缓存；使用独立 `GRADLE_USER_HOME` 规避 `/root/.gradle/init.gradle` 的 `mavelCentral()` 拼写错误。

### 1.2 基线复跑结果（工程师交付的 25 项）

| XML 报告 | tests | failures | errors | skipped | 耗时 |
|---|---:|---:|---:|---:|---:|
| `TEST-com.applens.core.crypto.SignatureParserTest.xml` | 6 | 0 | 0 | 0 | 0.072s |
| `TEST-com.applens.core.format.ImageFormatEncoderTest.xml` | 4 | 0 | 0 | 0 | 0.263s |
| `TEST-com.applens.core.image.ResamplerTest.xml` | 6 | 0 | 0 | 0 | 0.156s |
| `TEST-com.applens.core.image.UnsharpMaskTest.xml` | 4 | 0 | 0 | 0 | 0.092s |
| `TEST-com.applens.core.svg.BitmapVectorTracerTest.xml` | 5 | 0 | 0 | 0 | 0.023s |
| **合计** | **25** | **0** | **0** | **0** | — |

结论：工程师所述 25 项测试与 XML 报告**属实**，复跑全绿。

### 1.3 查漏补缺：新增 `AcceptanceVerificationTest.kt`

新增文件：`core/src/test/kotlin/com/applens/core/qa/AcceptanceVerificationTest.kt`（17 项 JUnit5 用例），针对高风险验收点补充独立取证（含梯度能量量化、PNG 全 chunk CRC32 与 zlib 解压、ICO 内嵌 PNG 帧逐字节比对、SVG DOM 解析、签名方案组合与损坏降级、`FieldValue.Unavailable` 语义）。

### 1.4 无 SDK 阶段回归结果（第 2 轮，42 项）

```
BUILD SUCCESSFUL in 20s
4 actionable tasks: 4 executed
```

| XML 报告 | tests | failures | errors | skipped | 耗时 |
|---|---:|---:|---:|---:|---:|
| `TEST-com.applens.core.crypto.SignatureParserTest.xml` | 6 | 0 | 0 | 0 | 0.008s |
| `TEST-com.applens.core.format.ImageFormatEncoderTest.xml` | 4 | 0 | 0 | 0 | 0.107s |
| `TEST-com.applens.core.image.ResamplerTest.xml` | 6 | 0 | 0 | 0 | 0.135s |
| `TEST-com.applens.core.image.UnsharpMaskTest.xml` | 4 | 0 | 0 | 0 | 0.069s |
| `TEST-com.applens.core.qa.AcceptanceVerificationTest.xml` | **17** | 0 | 0 | 0 | 1.831s |
| `TEST-com.applens.core.svg.BitmapVectorTracerTest.xml` | 5 | 0 | 0 | 0 | 0.017s |
| **合计** | **42** | **0** | **0** | **0** | — |

### 1.5 真实 Android SDK 阶段最终回归（43 项 + Debug APK，已实测通过）

工程师在 SDK 环境修复构建脚本与 Compose / Android API 适配后，QA 独立执行完整 clean 构建并**强制绕过缓存**（`--rerun-tasks`，43/43 tasks executed）：

```bash
cd /workspace/AppLens
export ANDROID_HOME=/tmp/android-sdk
export GRADLE_USER_HOME=/tmp/applens-gradle
./gradlew clean :core:test assembleDebug --no-daemon --rerun-tasks
```

实测输出（关键行）：

```
> Task :app:compileDebugKotlin
w: ... PackageDataSource.kt:168:48 'field protectionLevel: Int' is deprecated. Deprecated in Java.
w: ... SmartisanControls.kt:94-96:21 'fun quadraticBezierTo(...)' is deprecated. Use quadraticTo() ...
> Task :app:compileDebugJavaWithJavac
> Task :app:dexBuilderDebug
> Task :app:packageDebug
> Task :app:assembleDebug

BUILD SUCCESSFUL in 34s
43 actionable tasks: 43 executed
```

XML 报告计数（6 个 XML 文件）：

| XML 报告 | tests | failures | errors | skipped | 耗时 |
|---|---:|---:|---:|---:|---:|
| `TEST-com.applens.core.crypto.SignatureParserTest.xml` | 6 | 0 | 0 | 0 | 0.105s |
| `TEST-com.applens.core.format.ImageFormatEncoderTest.xml` | 4 | 0 | 0 | 0 | 0.325s |
| `TEST-com.applens.core.image.ResamplerTest.xml` | 6 | 0 | 0 | 0 | 0.289s |
| `TEST-com.applens.core.image.UnsharpMaskTest.xml` | 4 | 0 | 0 | 0 | 0.176s |
| `TEST-com.applens.core.qa.AcceptanceVerificationTest.xml` | **18** | 0 | 0 | 0 | 1.932s |
| `TEST-com.applens.core.svg.BitmapVectorTracerTest.xml` | 5 | 0 | 0 | 0 | 0.023s |
| **合计** | **43** | **0** | **0** | **0** | — |

工程师所述「43/43 PASS」与 XML 报告一致；新增 1 项为 `uniform color upscaled with lanczos3 has no dc luma drift()`（对应 §4 观察项 1 的修复回归）。

覆盖估算：`:core` 全部公开算法入口（`IconPipeline` / `Resampler` / `SquareFit` / `UnsharpMask` / `PngEncoder` / `IcoEncoder` / `SvgSerializer` / `BitmapVectorTracer` / `FingerprintFormatter` / `ApkSigningBlockParser` / `FieldValue` / `HonestCopy`）约 **85%** 语句覆盖；`assembleDebug` 已验证 `:app` 全量 Kotlin/Java 编译、资源合并、DEX 打包与 APK 签名；**`:app` 运行时行为 0% 真机覆盖**（见 §5）。

### 1.6 APK 产物核验（`aapt2` / `apksigner` / `unzip`）

产物：`/workspace/AppLens/app/build/outputs/apk/debug/app-debug.apk`

```
-rw-r--r-- 1 root root 9332111 Dec 23 10:25 app/build/outputs/apk/debug/app-debug.apk
app/build/outputs/apk/debug/app-debug.apk: Android package (APK), with gradle app-metadata.properties
c01c6dabe6870660633b90feb76e6689d75388fdb14313171545520b39a164ab  app/build/outputs/apk/debug/app-debug.apk
```

与工程师报告的 **9,332,111 bytes** 完全一致。

**（1）`/tmp/android-sdk/build-tools/35.0.0/aapt2 dump badging` 实测关键行：**

```
package: name='com.applens' versionCode='1' versionName='1.0.0' platformBuildVersionName='15' platformBuildVersionCode='35' compileSdkVersion='35' compileSdkVersionCodename='15'
minSdkVersion:'26'
targetSdkVersion:'35'
uses-permission: name='android.permission.QUERY_ALL_PACKAGES'
uses-permission: name='com.applens.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION'
application-label:'应用洞察 AppLens'
application-icon-65534:'res/mipmap-anydpi-v26/ic_launcher.xml'
application-debuggable
launchable-activity: name='com.applens.MainActivity'  label='应用洞察 AppLens' icon=''
native-code: 'arm64-v8a' 'armeabi-v7a' 'x86' 'x86_64'
```

- 包名 / minSdk / targetSdk / compileSdk 与架构（Q7：`minSdk 26 / targetSdk 35 / compileSdk 35`）完全一致；
- `QUERY_ALL_PACKAGES` 已合入；`com.applens.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` 为 AndroidX Core 自动生成的 receiver 保护权限，属正常产物；**无 `INTERNET` 权限**；
- launchable activity 为 `com.applens.MainActivity`，应用 Label 为「应用洞察 AppLens」。

**（2）`/tmp/android-sdk/build-tools/35.0.0/apksigner verify -v --print-certs` 实测：**

```
Verifies
Verified using v1 scheme (JAR signing): false
Verified using v2 scheme (APK Signature Scheme v2): true
Verified using v3 scheme (APK Signature Scheme v3): false
Verified using v3.1 scheme (APK Signature Scheme v3.1): false
Verified using v4 scheme (APK Signature Scheme v4): false
Number of signers: 1
Signer #1 certificate DN: C=US, O=Android, CN=Android Debug
Signer #1 certificate SHA-256 digest: 61adc9010041dc125091f33f753cd510af7c2ae683a1bd9712c7868f0b1e2ac0
Signer #1 certificate SHA-1 digest: 104d51bca256b4f6993497b9f1311574dd3f3da1
Signer #1 certificate MD5 digest: aa1784d4d0909a494df610d451c519ca
Signer #1 key algorithm: RSA
Signer #1 key size (bits): 2048
```

Debug APK 使用 Android 调试证书、v2 签名方案通过校验（v1/v3/v3.1 为 false，符合 AGP 8.7.3 默认 debug 签名配置）。

**（3）`unzip -l` / `unzip -t` 实测：**

```
14142720  classes.dex
   32760  classes10.dex ... 8034064  classes15.dex  (共 16 个 dex)
    6432  AndroidManifest.xml
  236000  resources.arsc
No errors detected in compressed data of app/build/outputs/apk/debug/app-debug.apk.
```

`classes.dex`（含 multidex 分片）、`resources.arsc`、`AndroidManifest.xml` 均存在，ZIP 完整性校验无错误。

**（4）额外交叉验证（核心层签名解析器 vs 真实 APK）：**

用 `:core` 的 `ApkSigningBlockParser.detect()` 对同一真实 Debug APK 解析，输出：

```
CROSSCHECK detected=[V2] evidence={V2=0x7109871a (1390 B)} reason=Available(value=已读取 APK 签名块)
```

与 `apksigner verify -v` 的 `v2: true, v1/v3/v3.1: false` **完全一致**，为架构 Q2「精确解析 APK Signing Block」提供了真 APK 级交叉证据（但真机已安装应用的签名方案展示仍需实机走查，见 §5）。

---

## 2. 用例清单（43 项，含新增标记）

### 2.1 512×512 输出尺寸、非正方形适配与不拉伸不裁切

| 用例 | 来源 | 验收点 | 结果 |
|---|---|---|---|
| `ResamplerTest > process outputs exact 512 by 512 with fit center transparent padding` | 原有 | 200×100 → 512×512，上下透明补齐 128px | PASS |
| `ResamplerTest > non square icon is not stretched` | 原有 | 100×200 内部方块等比放大居中，无拉伸 | PASS |
| `ResamplerTest > square 512 input still runs enhancement deterministically` | 原有 | 512×512 原图仍执行 USM 且确定性 | PASS |
| `ResamplerTest > fit center white fills transparent padding for jpeg` | 原有 | JPEG 填白 | PASS |
| `ResamplerTest > upscale performance baseline stays under three seconds` | 原有 | 48×48→512×512 < 3s | PASS |
| `AcceptanceVerificationTest > non square asymmetric icon keeps aspect ratio and is centered without cropping` | **新增** | 120×60 非对称标记图：内容区恒 512×256（2:1）、上下各 128px 全透明、左上/右下标记均保留（不裁切）、原图不被修改 | PASS |
| `AcceptanceVerificationTest > pipeline outputs exact 512 for wide tall and square sources` | **新增** | 48×48 / 200×100 / 100×200 / 37×91 / 512×512 五组输入均输出精确 512×512 | PASS |

### 2.2 Lanczos3 / Bicubic / USM 清晰度（梯度能量）与确定性

| 用例 | 来源 | 验收点 | 结果 |
|---|---|---|---|
| `ResamplerTest > lanczos3 and bicubic produce different but valid 512 output` | 原有 | 两种算法输出不同且尺寸正确 | PASS |
| `UnsharpMaskTest > amount change produces different pixels` | 原有 | 强度变化改变像素 | PASS |
| `UnsharpMaskTest > sharpen is deterministic and keeps transparency` | 原有 | 确定性 + 透明保持 | PASS |
| `UnsharpMaskTest > pipeline with different usm amount changes output` | 原有 | 流水线参数生效 | PASS |
| `UnsharpMaskTest > disabled enhancement returns copy of scaled image` | 原有 | 关闭增强返回副本 | PASS |
| `AcceptanceVerificationTest > usm sharpening measurably increases gradient energy` | **新增** | 边缘区亮度梯度能量：USM 开启 > 关闭 | PASS |
| `AcceptanceVerificationTest > lanczos3 yields higher gradient energy than bicubic on edge source` | **新增** | 边缘感兴趣区（100..411）梯度能量：Lanczos3 > Bicubic | PASS |
| `AcceptanceVerificationTest > all enhancement combinations are deterministic` | **新增** | 2 算法 × 2 USM 开关共 4 组合逐像素确定性 | PASS |
| `AcceptanceVerificationTest > uniform color upscaled with lanczos3 has no dc luma drift` | **新增（工程师修复回归）** | 均匀色 `0xFF7B6351` 经 Lanczos3 放大与 USM 后中心与均匀区采样点误差 ≤1 级；`clampByte(127.5f)==128`、NaN/Inf 安全钳制 | PASS |

> **度量说明**：梯度能量取 `Σ(|L(x+1,y)-L(x,y)| + |L(x,y+1)-L(x,y)|)`，限定在边缘 ROI（100..411）。早期全图统计会被 `RgbaImage.clampByte(Float)` 向零截断引入的 ±1 级均匀背景直流漂移干扰，导致误判；工程师已将该函数改为四舍五入（见 §4 观察项 1 已修复），并补充上表回归用例；限定 ROI 后 Lanczos3 约 3.87×10⁸ > Bicubic 约 2.93×10⁸，符合「Lanczos3 更锐利」设计预期。

### 2.3 PNG / ICO 文件头、尺寸字段与内嵌 PNG 帧

| 用例 | 来源 | 验收点 | 结果 |
|---|---|---|---|
| `ImageFormatEncoderTest > png has valid signature and IHDR 512 by 512` | 原有 | PNG 魔数 / IHDR 512×512 / RGBA8 / IEND | PASS |
| `ImageFormatEncoderTest > ico has header 00 00 01 00 and embedded png frame` | 原有 | ICO 头、512 记为 0、32bpp、帧长度/偏移 | PASS |
| `ImageFormatEncoderTest > pipeline encode supports png ico svg and rejects platform formats` | 原有 | PNG/ICO/SVG 可编码，WebP/JPEG 明确拒绝 | PASS |
| `ImageFormatEncoderTest > params format jpeg emits honest warning` | 原有 | JPEG 透明提示 | PASS |
| `AcceptanceVerificationTest > png chunks have valid crc and declared 512 by 512 dimensions` | **新增** | 遍历 PNG 全部 chunk 校验 CRC32、IHDR 全部字段、IDAT zlib 解压字节数 `(512*4+1)*512` | PASS |
| `AcceptanceVerificationTest > ico header entry fields and embedded png frame are consistent` | **新增** | ICONDIR/ICONDIRENTRY 字段 + 内嵌帧与 `PngEncoder` 输出逐字节一致，且内嵌 PNG IHDR 为 512×512、CRC 正确 | PASS |
| `AcceptanceVerificationTest > ico dimension byte stores value below 256 directly` | **新增** | 小尺寸 32×48 直接写入尺寸字节，空 PNG 抛 `EncodeFailed` | PASS |

### 2.4 SVG 合法性、轮廓还原、透明背景与取消/超时

| 用例 | 来源 | 验收点 | 结果 |
|---|---|---|---|
| `BitmapVectorTracerTest > flat two color icon produces valid svg with matching color count` | 原有 | 双色扁平图 path/颜色数一致 | PASS |
| `BitmapVectorTracerTest > ring with hole yields extra inner contour` | 原有 | 环形内孔叠加绘制 | PASS |
| `BitmapVectorTracerTest > noise smaller than minRegionPixels is filtered` | 原有 | 噪点过滤 | PASS |
| `BitmapVectorTracerTest > cooperative cancellation stops tracing` | 原有 | 协作式取消 | PASS |
| `BitmapVectorTracerTest > empty source is rejected` | 原有 | 空源拒绝 | PASS |
| `AcceptanceVerificationTest > svg is well formed xml with expected viewBox path syntax and color count` | **新增** | `DocumentBuilderFactory` 真正解析 XML：命名空间、`viewBox="0 0 64 64"`、`d` 满足 `M...Q...Z`、`fill` 为 `#RRGGBB`、`fill-opacity∈[0,1]`、去重色数 = `colorCount` = 2 | PASS |
| `AcceptanceVerificationTest > transparent background is not emitted as a colored path` | **新增** | 全透明背景仅输出红色 1 条 path，无白色背景 path，viewBox 保持全画布 | PASS |
| `AcceptanceVerificationTest > flat icon contour bbox matches source square within two pixels` | **新增** | 32×32 红色方块轮廓包围盒与源区 [16,47] 误差 ≤2px，面积还原率 ≥90% | PASS |
| `AcceptanceVerificationTest > cancellation and timeout both produce explicit errors` | **新增** | 取消抛 `AppError.Cancelled("操作已取消")`；超时抛 `AppError.EncodeFailed(SVG_TIMEOUT_MESSAGE)` | PASS |

### 2.5 签名指纹格式化与 APK Signing Block v1/v2/v3/v3.1

| 用例 | 来源 | 验收点 | 结果 |
|---|---|---|---|
| `SignatureParserTest > fingerprint hex and colon formatting` | 原有 | 小写 hex / 大写冒号分组 | PASS |
| `SignatureParserTest > certificate fingerprints match message digest` | 原有 | MD5 32 / SHA-1 40 / SHA-256 64 与 `MessageDigest` 一致 | PASS |
| `SignatureParserTest > detect v1 only from central directory` | 原有 | v1 证据 `CERT.SF` | PASS |
| `SignatureParserTest > detect v2 v3 v3_1 from signing block` | 原有 | v1+v2+v3+v3.1 全检出 | PASS |
| `SignatureParserTest > detect v2 only without v1 entries` | 原有 | 仅 v2 检出 | PASS |
| `SignatureParserTest > corrupt or missing file returns explicit unreadable reason` | 原有 | 损坏/缺失文件降级 `Unavailable` | PASS |
| `AcceptanceVerificationTest > fingerprints have exact digest lengths lowercase hex and uppercase colon grouping` | **新增** | 三种摘要精确 32/40/64 位小写 `[0-9a-f]`，冒号分组大写 16/20/32 组，与 JDK `MessageDigest` 逐位一致 | PASS |
| `AcceptanceVerificationTest > detect all signing scheme combinations and ignore unknown ids` | **新增** | v1+v3、v1+v3.1、仅 v3、未知 ID 忽略、v1+v2+v3+v3.1 证据含 ID 与字节数 | PASS |
| `AcceptanceVerificationTest > corrupt truncated and non file apk inputs degrade to unavailable` | **新增** | 空文件/21B/随机字节/假 EOCD/截断 APK/缺失路径/目录 7 类损坏输入均无异常，统一 `Unavailable("无法读取 APK 签名块")` | PASS |

### 2.6 `FieldValue.Unavailable` 与诚实文案边界

| 用例 | 来源 | 验收点 | 结果 |
|---|---|---|---|
| `AcceptanceVerificationTest > unavailable never returns zero or empty placeholder` | **新增** | `displayText()=="不可用（系统未提供）"`，非 `"0"`/`""`/`"null"`；`valueOrNull()==null`；`map` 保留 `Unavailable`；与 `Available(0)` 严格区分 | PASS |
| `AcceptanceVerificationTest > honest copy states boundary and never claims lossless detail restoration` | **新增** | `HonestCopy.BOUNDARY` 含 `512×512` 与「不代表数学意义无损恢复原始细节」，不含「无损放大还原细节」 | PASS |

---

## 3. 静态合规复查（API 适配改动后重新取证，脚本/命令实测）

### 3.1 `:core` 零 Android 依赖

```bash
grep -rnE '^\s*import\s+android(x)?\.' core/src/ || echo "0 hits"
```
实测输出：`0 hits`；另核对 `settings.gradle.kts` 恒定 `include(":core")`，检测到 `/tmp/android-sdk` 时 `include(":app")` 生效并已成功编译。**通过**。

### 3.2 `R.string.*` 引用与 `strings.xml` 一致

```bash
grep -rn 'R\.string\.' app/src/main/ | sed 's/.*R\.string\.\([A-Za-z0-9_]*\).*/\1/' | sort -u > /tmp/qa_rstring_refs.txt
grep -oE 'name="[A-Za-z0-9_]+"' app/src/main/res/values/strings.xml | sed 's/name="//;s/"//' | sort -u > /tmp/qa_rstring_defs.txt
comm -23 /tmp/qa_rstring_refs.txt /tmp/qa_rstring_defs.txt   # 悬空引用
```
复查实测：`refs=183`、`defs=236`，悬空引用 **0 项**（另有 53 个预置未引用文案，非缺陷）。**通过**。

### 3.3 20 色日夜令牌与竖纹 7:1:7:1

用 Python 逐行解析 `docs/UI-REFERENCE.md` §2 表格与 `app/src/main/kotlin/com/applens/ui/theme/SmartisanTokens.kt` 的 `LightSmartisanTokens` / `DarkSmartisanTokens` 并归一化 `#RRGGBB` / `0xAARRGGBB`：

```
UI-REFERENCE §2 tokens=20, Light=19+stripeColors, Dark=19+stripeColors
mismatches: 0 []
LightSmartisanTokens stripeColors: ['FFF2F2F2','FFF1F1F1','FFF0F0F0','FFF1F1F1']
DarkSmartisanTokens  stripeColors: ['FF272A2F','FF26292E','FF24272C','FF26292E']
```
竖纹实现 `VerticalStripeBackground.kt:16`：`floatArrayOf(7f/3f, 1f/3f, 7f/3f, 1f/3f)`，周期 `16/3 dp`，宽度比 **7:1:7:1**，与 §1 一致。**通过**。

### 3.4 禁用项 0 命中

```bash
grep -rnE 'MaterialTheme|dynamicColor|rememberModalBottomSheetState|Monet|无损放大还原细节' app/src/main/ core/src/main/ settings.gradle.kts build.gradle.kts gradle/libs.versions.toml
```
实测：**0 hits**。可折叠分组标题检查：`SmartisanSectionTitle.kt` 仅用 `BasicText` 渲染静态 13.5sp 灰字，无点击态/展开三角；全局 `grep -rnE 'Expandable|expandable|ExpandArrow|expand_triangle|折叠'` 唯一命中为该文件的否定注释「无展开三角、不折叠」。文案常量已在工作台（`IconWorkbenchScreen.kt:141,218`）、导出弹层（`ExportSheet.kt:85`）、关于页（`SettingsAboutScreen.kt:115`）三处引用边界说明。**通过**。

> 说明：`app/src/main/res/values/themes.xml` 的 parent 为平台 `android:style/Theme.Material.Light.NoActionBar`，并非 Material 3 / `MaterialTheme` / Monet，不违反 §5 禁止项；`themes.xml` 未引入任何 `com.google.android.material` 依赖。

### 3.5 AndroidManifest 权限、FileProvider 与 XML 良构性

7 个 XML 文件全部经 `xml.etree.ElementTree.parse` 解析通过：

```
XML OK: app/src/main/AndroidManifest.xml
XML OK: app/src/main/res/drawable/ic_app_lens.xml
XML OK: app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml
XML OK: app/src/main/res/values/colors.xml
XML OK: app/src/main/res/values/strings.xml
XML OK: app/src/main/res/values/themes.xml
XML OK: app/src/main/res/xml/file_paths.xml
```

Manifest 关键项实测：
- `android.permission.QUERY_ALL_PACKAGES`（第 4 行）+ `<queries><intent>MAIN/LAUNCHER</intent></queries>`（第 6–11 行）；
- `androidx.core.content.FileProvider`，`authorities="${applicationId}.fileprovider"`、`exported="false"`、`grantUriPermissions="true"`、`@xml/file_paths`（第 35–43 行）；`file_paths.xml` 声明 `cache-path` / `external-files-path` / `external-cache-path`；
- `MainActivity` 配置 `android:configChanges="uiMode|screenLayout|screenSize|orientation|keyboardHidden|locale"`（第 24 行），支持切主题不重建 Activity；
- **无 `INTERNET` 权限**（`grep -n INTERNET` 0 hits），与「全链路默认离线」一致。**通过**。

---

## 4. 测试轮次与路由分析

### Round 1（新增 17 项验收用例后首次运行）

42 项中执行结果：39 PASS / 3 FAIL。逐项归因：

| 失败用例 | 实际 vs 期望 | 归因 | 处置 |
|---|---|---|---|
| `non square asymmetric icon keeps aspect ratio...`（第 66 行） | `alpha(fitted.get(256,383))=254`，期望 0 | **测试代码错误**：y=383 是内容区末行（内容 y=128..383），透明补齐从 y=384 开始；Lanczos3 负旁瓣使末行 alpha 为 254 属正常 | QA 自修：改检 y=384；内容区末行断言 `alpha>=250`；内容高度以 `alpha>240` 计数；标记色比较允许 ±2 级重采样误差 |
| `lanczos3 yields higher gradient energy than bicubic...` | `lanczos=557473112`、`bicubic=664849368` | **测试代码错误**：全图梯度能量被均匀背景的 ±1 级 8bit 截断直流漂移主导，未反映边缘锐度；限定边缘 ROI（100..411）后 Lanczos3 3.87×10⁸ > Bicubic 2.93×10⁸ | QA 自修：`gradientEnergy()` 限定边缘 ROI 并说明度量口径 |
| `transparent background is not emitted as a colored path` | `fill=#FE0000`，期望 `#FF0000` | **测试代码错误**：`threshold=128` 时 `ColorQuantizer.step=2`，255 被量化为 254 是设计的色阶量化行为，非源码缺陷 | QA 自修：改用 `threshold=64`（`step=1`）精确验证透明背景处理 |

**源码 Bug 数：0；测试代码 Bug 数：3（均由 QA 自行修复）。** 按智能路由规则，本轮路由为 `QA`。

### Round 2（自修后回归）

第一次回归仍剩 1 项 QA 断言过严（内容高度按 `alpha==255` 精确计数得 171 而非 256，同属 Lanczos3 直流漂移）；按同一口径修正为 `alpha>240` 并引入 `assertArgbClose(±2)` 后最终回归：**42/42 PASS，0 FAIL**。

### 最终回归（真实 Android SDK 环境）

`clean :core:test assembleDebug --no-daemon --rerun-tasks` 全量执行：**43/43 PASS**、真实 Debug APK 构建成功并通过 `aapt2` / `apksigner` / `unzip` 核验；静态合规复查全部通过。编译期仅 4 条弃用警告（`PackageDataSource.kt:168` 的 `protectionLevel` 与 `SmartisanControls.kt:94-96` 的 `quadraticBezierTo`），不影响构建与验收。

**最终智能路由判定：`NoOne`**（全部可执行测试、构建、产物与静态合规检查通过；无需回退 Engineer 或 QA）。

### 观察项状态

1. **已修复并回归**：早期 `RgbaImage.clampByte(Float) = value.toInt().coerceIn(0,255)` 向零截断导致均匀底色 ±1~2 级直流亮度漂移；工程师改为 `if (value.isNaN()) 0 else value.roundToInt().coerceIn(0,255)`（`RgbaImage.kt:100`），并新增 `uniform color upscaled with lanczos3 has no dc luma drift()` 回归用例，本轮 43 项全绿。
2. `strings.xml` 中 53 个字符串资源未被代码直接引用（含 `reason_*`、`common_*`、`workbench_*` 等预置文案）；核心层 `FieldReasons` 常量与 `reason_*` 语义一致，建议后续做一次文案收敛核对。
3. `BitmapVectorTracer` 的超时检查最小钳制为 1000ms（设计文档要求 10s 超时，默认 `timeoutMs=10_000` 符合），超时用例通过协作式检查人为跨越期限实现，未做 >10s 真实耗时压测。

---

## 5. 已实测通过项与真机未验证清单（严禁虚报）

### 5.1 已实测通过（真实 Android SDK 环境）

| 项 | 实证 |
|---|---|
| `clean :core:test assembleDebug --no-daemon --rerun-tasks` | BUILD SUCCESSFUL，43/43 tasks executed，6 个 XML 报告共 **43 tests / 0 failures / 0 errors / 0 skipped**（§1.5） |
| Debug APK 产物 | `app/build/outputs/apk/debug/app-debug.apk`，**9,332,111 bytes**，`file` 识别为 Android package，`unzip -t` 无错误，`classes.dex`（16 个）+ `resources.arsc` + `AndroidManifest.xml` 完整（§1.6） |
| `aapt2 dump badging` | `com.applens` / `versionCode=1` / `versionName=1.0.0` / `minSdk=26` / `targetSdk=35` / `compileSdk=35` / `QUERY_ALL_PACKAGES` / `com.applens.MainActivity` / 无 `INTERNET` 权限（§1.6） |
| `apksigner verify -v` | `Verifies`，v2 = true（v1/v3/v3.1/v4 = false），Debug RSA 2048 证书；与 `:core` 解析器对同一 APK 的 `detected=[V2]` 一致（§1.6） |
| 静态合规复查 | 20 色令牌 0 偏差、竖纹 7:1:7:1、`:core` 零 android import、`R.string` 零悬空、禁用项 0 命中、7 个 XML 良构（§3） |

### 5.2 真机运行时行为未验证清单（本次**未验证**，不得视为通过）

沙箱**无真机或模拟器**；以下项目仅有编译期与静态证据，**运行时行为全部未验证**：

| 类别 | 未验证项 | 验证条件 / 方法 |
|---|---|---|
| REQ-001 | 应用列表 2s 内加载、搜索/筛选/排序、空态、Android 14+ `QUERY_ALL_PACKAGES` 受限引导 | 真机 Android 8 / 14 / 15 走查 |
| REQ-002~005 | `PackageManager` 真实字段填充、`GET_SIGNING_CERTIFICATES`(API28+)/`GET_SIGNATURES`(API26-27) 兼容分支、APK SHA-256 与设备文件一致性、权限保护级别、四大组件与 intent-filter 展开、长按复制与剪贴板逐字一致 | 真机选取系统应用 + 用户应用 + 无签名/多签名者样本比对 |
| REQ-004/Q2 | 真机已安装应用签名方案的 UI 展示（本轮已对构建出的 Debug APK 完成 `apksigner` vs 核心解析器交叉验证，但未覆盖真机多类型已安装 APK） | 真机 `sourceDir` 拉取多样本 APK 执行 `apksigner verify -v` 并核对 UI |
| REQ-006/013 | launcher 图标提取、原始尺寸/density/类型标签、`AdaptiveIconDrawable` 前景/背景/合成三态预览与导出一致性 | 真机自适应图标应用 + 超小/超大图标样本 |
| REQ-008 | 图标提取后 WebP/JPEG 由 `Bitmap.compress` 编码的文件头与画质、MediaStore/SAF 写入、`FileProvider` + `ACTION_SEND` 分享面板、权限拒绝后不写文件 | 真机 Android 8 / 10 / 13 / 15 + 拒绝存储权限场景 |
| REQ-007/009/010/011 | 三处文案界面走查、SVG 渲染预览与矢量工具打开效果、扁平图标轮廓还原率 ≥90% 的 10 张基准图标集（架构 §10 Q6）、端到端耗时 ≤3s / SVG 描摹实机 ≤10s 性能、OOM 捕获提示 | 真机性能测试 + 设计提供基准图标集 |
| UI-REFERENCE | 锤子风格视觉保真（50dp/61dp 顶底栏、14dp 渐隐阴影、10dp 圆角+0.5dp 描边+九宫格投影、竖纹 7:1:7:1 实际渲染、按下变蓝行、36dp 图标按钮 1.12x、提示气泡 120ms/2.2s、底部弹层 300ms、亮度阈值 0.62 全屏预览）、主题切换不重载、崩溃日志下次启动弹层 | 真机截图比对与交互走查 |
| REQ-012~018 | P1/P2 功能（离线 AI 超分、批量导出与历史、签名比对与风险提示、本地 APK 解析）为首版预留，不在本次交付范围 | 后续迭代 |

---

## 6. 复现命令汇总

```bash
# 最终回归：clean + 全量 JUnit（43 项）+ 真实 Debug APK 构建（强制绕过缓存）
cd /workspace/AppLens
export ANDROID_HOME=/tmp/android-sdk
export GRADLE_USER_HOME=/tmp/applens-gradle
./gradlew clean :core:test assembleDebug --no-daemon --rerun-tasks

# APK 产物核验
/tmp/android-sdk/build-tools/35.0.0/aapt2 dump badging app/build/outputs/apk/debug/app-debug.apk
/tmp/android-sdk/build-tools/35.0.0/apksigner verify -v --print-certs app/build/outputs/apk/debug/app-debug.apk
unzip -l app/build/outputs/apk/debug/app-debug.apk | grep -E 'classes.*\.dex|resources\.arsc|AndroidManifest\.xml'
unzip -t app/build/outputs/apk/debug/app-debug.apk

# 解析 XML 报告计数
python3 -c "
import glob, xml.etree.ElementTree as ET
files = sorted(glob.glob('core/build/test-results/test/*.xml'))
t=f=e=s=0
for p in files:
    r=ET.parse(p).getroot()
    t+=int(r.get('tests')); f+=int(r.get('failures')); e+=int(r.get('errors')); s+=int(r.get('skipped'))
print(f'tests={t} failures={f} errors={e} skipped={s}')
"

# 静态合规（示例）
grep -rnE '^\s*import\s+android(x)?\.' core/src/
grep -rnE 'MaterialTheme|dynamicColor|rememberModalBottomSheetState|Monet|无损放大还原细节' app/src/main/ core/src/main/
```

---

# 7. R2 回归（UI-REVAMP 增量改造，2026-12-23）

| 项 | 内容 |
|---|---|
| 验证基准 | `docs/UI-REVAMP.md`（用户四条反馈：图标、安装包读取 + 筛选分段控件 + 排序小窗、卡片阴影学习锤子音乐、设置页重构、顶栏/底栏空白带），并与 `UI-REFERENCE.md §10 修订` 对齐 |
| 环境 | `/tmp/android-sdk`、`GRADLE_USER_HOME=/tmp/applens-gradle`；工程师交付前删除的 `local.properties`（`sdk.dir=/tmp/android-sdk`）由 QA 临时创建、验证后删除 |
| 构建 | `clean :core:test assembleDebug --no-daemon --rerun-tasks` → **BUILD SUCCESSFUL，43/43 tasks executed** |
| 测试 | **48 项 / 0 失败 / 0 错误 / 0 跳过**（7 个 XML；新增 `AppSortingTest` 5 项） |
| APK | `AppLens-debug.apk`，**9,730,018 bytes**，SHA-256 `07f48e5f…8fd1da38`（与本地重编产物逐字节一致；D-1 修复后重编为 `6d0396fa…25616d5f6`，见 §7.9） |
| **R2 智能路由判定** | 初判 **`Engineer`**（发现 D-1：崩溃日志导出目标目录与文案/规范不符，P2 非阻塞 UI 验收）→ **D-1 修复并回归通过后，最终判定 `NoOne`**（见 §7.9） |

## 7.1 构建与测试（真实命令与输出）

```bash
cd /workspace/AppLens
printf 'sdk.dir=/tmp/android-sdk\n' > local.properties      # 验证后已删除
export ANDROID_HOME=/tmp/android-sdk GRADLE_USER_HOME=/tmp/applens-gradle
./gradlew clean :core:test assembleDebug --no-daemon --rerun-tasks
```

```
> Task :app:compileDebugKotlin
w: ... PackageDataSource.kt:168 ... 'field protectionLevel: Int' is deprecated
w: ... SmartisanControls.kt:98 ... 'fun quadraticBezierTo(...)' is deprecated
> Task :app:packageDebug
> Task :app:assembleDebug

BUILD SUCCESSFUL in 36s
43 actionable tasks: 43 executed
```

> 说明：首次不加 `--rerun-tasks` 时 `:core:test` 命中 `FROM-CACHE`，为取得独立证据 QA 追加了 `--rerun-tasks` 全量重跑（结论一致）。

XML 报告核对（`core/build/test-results/test/*.xml`）：

| XML 报告 | tests | failures | errors | skipped | 耗时 |
|---|---:|---:|---:|---:|---:|
| `TEST-com.applens.core.crypto.SignatureParserTest.xml` | 6 | 0 | 0 | 0 | 0.060s |
| `TEST-com.applens.core.format.ImageFormatEncoderTest.xml` | 4 | 0 | 0 | 0 | 0.292s |
| `TEST-com.applens.core.image.ResamplerTest.xml` | 6 | 0 | 0 | 0 | 0.181s |
| `TEST-com.applens.core.image.UnsharpMaskTest.xml` | 4 | 0 | 0 | 0 | 0.106s |
| `TEST-com.applens.core.qa.AcceptanceVerificationTest.xml` | 18 | 0 | 0 | 0 | 1.656s |
| `TEST-com.applens.core.qa.AppSortingTest.xml` | **5** | 0 | 0 | 0 | 0.007s |
| `TEST-com.applens.core.svg.BitmapVectorTracerTest.xml` | 5 | 0 | 0 | 0 | 0.015s |
| **合计** | **48** | **0** | **0** | **0** | — |

工程师所述「48 项、AppSortingTest 5 项」经 XML 核实**属实**。AppSortingTest 覆盖：名称升/降序忽略大小写、更新时间默认降序且缺失排末尾、大小升降序缺失均排末尾、同值以包名 tie-break 确定性、缺失应用名回退包名 + 非法排序键 sanitize。

## 7.2 APK 产物核验

产物：`app/build/outputs/apk/debug/app-debug.apk` 与交付件 `/workspace/AppLens/AppLens-debug.apk` 大小均 9,730,018 bytes，SHA-256 均为 `07f48e5fe0839b6610b6e4e2ca5503d9625f5166fc463bc846bb48bd8fd1da38`（QA 重编结果与交付件逐字节一致，交付件已是最新）。

**`aapt2 dump badging` 关键行：**

```
package: name='com.applens' versionCode='1' versionName='1.0.0' compileSdkVersion='35'
minSdkVersion:'26'
targetSdkVersion:'35'
uses-permission: name='android.permission.QUERY_ALL_PACKAGES'
uses-permission: name='com.applens.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION'
application-label:'应用洞察 AppLens'
application-icon-160/240/320/480/640:'res/mipmap-anydpi-v26/ic_launcher.xml'
launchable-activity: name='com.applens.MainActivity'
native-code: 'arm64-v8a' 'armeabi-v7a' 'x86' 'x86_64'
densities: '160' '240' '320' '480' '640' '65534'
```

**`unzip -l` mipmap 资源（R2 新图标已打包，各密度齐全）：**

| 资源 | mdpi | hdpi | xhdpi | xxhdpi | xxxhdpi |
|---|---|---|---|---|---|
| `ic_launcher.png` | 48×48（5,230B） | 72×72（9,951B） | 96×96（15,547B） | 144×144（29,149B） | 192×192（47,359B） |
| `ic_launcher_foreground.png` | 108×108（10,374B） | 162×162（19,423B） | 216×216（30,532B） | 324×324（60,055B） | 432×432（100,740B） |

另含 `res/mipmap-anydpi-v26/ic_launcher.xml`（adaptive-icon：`@color/ic_launcher_background` + `@mipmap/ic_launcher_foreground`；`colors.xml` 已新增 `ic_launcher_background=#FFFFFF`）。

**签名与完整性：** `apksigner verify -v` → `Verifies`，v2 = true（v1/v3/v3.1/v4 = false，Debug 证书）；`unzip -t` → `No errors detected`。

**Manifest 关键项（`aapt2` + 源码复核）：** `QUERY_ALL_PACKAGES` + `<queries>`、`FileProvider(${applicationId}.fileprovider, exported=false, grantUriPermissions=true, @xml/file_paths)`、`MainActivity configChanges=uiMode|screenLayout|screenSize|orientation|keyboardHidden|locale`、无 `INTERNET` 权限。

## 7.3 静态取证（命令 + 实测结果）

| # | 检查项 | 命令 | 实测结果 |
|---|---|---|---|
| 1 | 顶/底栏渐变带残留 | `grep -rn 'BarShadowHeight\|verticalGradient' app/src/main/kotlin` | **0 hits**（`app/src` 全目录亦 0）；`SmartisanBars.kt` 顶栏/底栏仅 `background(tokens.titleBar/bar)`，与内容区直接相接；列表尾部仅 `ListBottomPadding=12.dp`（`AppListScreen.kt:212`） |
| 2 | `:core` 零 Android 依赖 | `grep -rnE '^\s*import\s+android(x)?\.' core/src/` | **0 hits** |
| 3 | MaterialTheme / Material3 / Monet | `grep -rniE 'MaterialTheme\|androidx\.compose\.material3\|dynamicColor\|Monet\|material3' app/src/main core/src/main gradle/libs.versions.toml build.gradle.kts settings.gradle.kts` | **0 hits** |
| 4 | 20 色基础令牌 | Python 比对 `UI-REFERENCE.md §2` 与 `SmartisanTokens.kt`（日/夜） | `base tokens=20 mismatches=0` |
| 5 | R2 分段控件 5 个新令牌 | Python 比对 `UI-REVAMP.md §3.2` 与 `SmartisanTokens.kt` | 日间 `#FFFFFF/#D9D9D9/#4A4A4A/#B3B3B3/#FFFFFF`、夜间 `#34373C/#4A4D52/#D2D3D5/#5C6066/#FFFFFF`，**逐项一致（match=True）** |
| 6 | 分段控件 4 段等宽 | 代码复核 `AppListScreen.kt:140-151` | `全部/用户/系统/安装包` 四项枚举，`weight(1f)` 等宽、`SegmentHeight=30dp`、`SegmentCorner=5dp`、`SegmentDivider=1dp`、按下 `segmentSelectedBg.darken(0.08f)`、`indication=null` 无涟漪 |
| 7 | 排序浮层为 Compose Popup | 代码复核 `AppListScreen.kt:238-246` | `androidx.compose.ui.window.Popup`，`PopupProperties(focusable=true, dismissOnClickOutside=true, dismissOnBackPress=true)`；非 Material3 DropdownMenu；宽 172dp、行高 44dp、3 行、仅底部阴影、蓝色对勾 + `↑/↓` |
| 8 | `R.string` 引用一致性 | `grep -rhoE 'R\.string\.[A-Za-z0-9_]+' app/src/main/kotlin \| sort -u` 对比 `strings.xml` | `refs=214`、`defs=239`，**悬空引用 0**；R2 新增字符串（`list_filter_archive`/`list_section_archives`/`list_select_apk*`/`list_archive_*`/`sort_arrow_*`/`settings_sub_*`/`settings_crash_*`/`reason_archive_not_applicable` 等）均已存在，`settings_theme_summary` 按规范「可复用 `theme_*`」未新增（允许） |
| 9 | 诚实文案禁忌 | `grep -rn '无损放大还原细节' app/src core/src` | 仅 `core/src/test/.../AcceptanceVerificationTest.kt:542` 的**反向断言**（`assertFalse(...contains(...))`），无正向文案 |
| 10 | 每行独立卡片 + 四周阴影残留 | `grep -rn 'SmartisanCard' app/src/main/kotlin`、`grep -rn 'ShadowExtents\|CardOuterMargin\|CardInnerMargin'` | `SmartisanCard` 仅 `IconWorkbenchScreen.kt`（6 处，已退化为 `SINGLE` 组卡片，仅上下阴影）；`AppListScreen`/`AppDetailScreen`/`SettingsAboutScreen` 全部走 `SmartisanGroupRow`；`ShadowExtents` 等九宫格四周阴影令牌 **0 hits** |
| 11 | XML 良构 | `python xml.etree` 解析 `app/src/main/**/*.xml` | 全部 OK（Manifest / colors / strings / themes / file_paths / ic_launcher / ic_app_lens） |

## 7.4 逻辑审查（读代码，逐项结论）

### 7.4.1 `AppListViewModel`（`app/src/main/kotlin/com/applens/viewmodel/AppListViewModel.kt`）

- **筛选 ALL/USER/SYSTEM/ARCHIVE**：`visibleApps`（:41-53）按 `isSystemApp` 分流，ARCHIVE 分支返回 `false`；`installedLazySection` 在 ARCHIVE 时改用 `archiveLazySection`（`AppListScreen.kt:196-211`）。`AppFilter` 枚举顺序 `ALL, USER, SYSTEM, ARCHIVE`（`AppInfo.kt:10`）与 4 段文案顺序一致，`AppFilter.values()[index]` 映射正确。**通过**
- **归档搜索/排序**：`visibleArchives`（:59-79）按包名 + 应用名 `contains(ignoreCase)` 过滤，`sortKey/sortAscending` 复用 `AppSorting.comparator`；解析失败的安装包恒排末尾。**通过**
- **sortOpen 收起**：`setFilter` 置 `sortOpen=false`（:165）；滚动收起已实现——`AppListScreen.kt:106-108` `LaunchedEffect(listState.isScrollInProgress) { if (isScrollInProgress) viewModel.dismissSort() }`；浮层外点击由 `dismissOnClickOutside` 处理；点当前项切换方向且**不**关闭（:180-195）。**通过**
- **排序方向持久化**：`selectSortKey` 先算后写（`setSortKey` + `setSortAscending`，:189-194）；`SettingsRepository` 以 `sort_key`/`sort_ascending` 两键存储，读取时缺省按 `defaultAscending(key)`（`SettingsRepository.kt:68-75`）。**通过**

### 7.4.2 `AppSorting`（`core/src/main/kotlin/com/applens/core/model/AppSorting.kt`）

- 缺失字段恒排末尾：`numericComparator` 中 `va==null && vb!=null → 1`、`vb==null → -1`，不受 `ascending` 影响（:48-51）；与 `AppListViewModel.visibleArchives`（:69-78）的 null 分支一致。**通过**
- 升降序方向：名称 `String.CASE_INSENSITIVE_ORDER` + 取负；数值 `va.compareTo(vb)` / 反向。**通过**
- 同值确定性：名称与数值均以 `packageName` 升序 tie-break（:41, :49, :54）。**通过**
- 默认方向：`defaultAscending = key == KEY_NAME`（名称升序，更新时间/大小降序）。**通过**；`sanitizeKey` 处理越界（:17）。**通过**

### 7.4.3 `ArchiveApkDataSource`（`app/src/main/kotlin/com/applens/data/source/ArchiveApkDataSource.kt`）

- **flags**：`getArchivePackageInfo`（:233-246）`GET_ACTIVITIES|SERVICES|RECEIVERS|PROVIDERS|PERMISSIONS` + API 28+ `GET_SIGNING_CERTIFICATES` / 以下 `GET_SIGNATURES`（`@Suppress("DEPRECATION")` 兼容分支）。**通过**
- **sourceDir/publicSourceDir 修正**：:113-114 先修正再取 label/icon（:115-116、:176）。**通过**
- **签名/组件/权限复用**：`SignatureDataSource.toSignerCertificates`（`SignatureDataSource.kt:51-69`）、`ComponentMapper.toBundle/findLauncherActivity/permissionLevel`（`ComponentMapper.kt`）为已安装应用与安装包共用，无重复实现。**通过**
- **方案检测**：`ApkSigningBlockParser.detect(apkFile)`（:158）；`signers` 为空时详情页显示「无 / 无签名」（`AppDetailScreen.kt:372-373`），不编造。**通过**
- **失败降级**：`parse` 整体 `runCatching{...}.getOrElse { Unavailable(READ_FAILED) }`（:109/:192）；`File` 不存在、`applicationInfo==null` 均返回 `Unavailable`（:110-112）。**通过**
- **导入失败清理**：复制到 `.tmp-<uuid>` → 校验大小 → `parse` 失败且原本不存在时 `target.delete()`（:99-103）；空文件/流不可读立即删除（:63-66、:79-82）。**通过**（异常中途的临时文件未清理，见 §7.5 观察项 5）
- **重名去重**：目标名 `<sha256 前 12 位>-<sanitized>.apk`，已存在则丢弃临时副本并复用（:84-88）。**通过**
- **SHA-256 流式**：导入时边复制边 `digest.update`（:67-77），解析时 `sha256Of` 以 64KB 缓冲分块（:278-289），无整文件读入内存。**通过**
- **`listImported` 重启恢复**：扫描 `filesDir/selected_apks/*.apk`（排除 `.tmp-*`）按 `lastModified` 倒序重建（:195-204）。**通过**
- **路径注入**：`sanitizeName`（:269-276）先去 `/`、`\` 目录前缀，再按白名单 `[A-Za-z0-9._-]` 替换其余字符，`take(48)` 截断，强制追加 `.apk`；最终路径再做 `<sha12>-` 前缀拼接，`../` 不可能逃出 `filesDir`。**通过**

### 7.4.4 `AppDetailViewModel` / 导航（`AppDetailViewModel.kt`、`AppLensNavHost.kt`）

- 路由 `detail/{packageName}?apk={apk}`，`apk` 默认 `""`；进入用 `Uri.encode(apkPath)`（`AppLensNavHost.kt:159`）、读取用 `Uri.decode(rawApk)`（:192）；空串 → `null` 走安装版分支（:156-158）。**通过**（二次 decode 见 §7.5 观察项 4）
- `load(packageName, apkPath)` apk 非空走 `getArchiveInfo`，否则 `getAppInfo`（`AppDetailViewModel.kt:43-55`）；安装版路由未改。**通过**
- 安装包详情导出 JSON/TXT 复用 `buildInfoJson/buildInfoText`（:57-66），`sourceDir`/`apkSha256` 有值输出，`ARCHIVE_NOT_APPLICABLE` 字段输出「不可用（安装包文件不提供）」。**通过**
- **`apkPath` 一路传递**：`AppDetailScreen.kt:143` `onOpenWorkbench(info.packageName, title, apkPath)` → `AppLensNavHost.kt:150-153` → `IconWorkbenchViewModel.selectApp(pkg, name, apkPath)`（:61-85，state 存 `apkPath`）→ `repository.extract/extractMeta(pkg, apkPath)` → `AndroidIconExtractor.loadDrawable`（`IconExtractor.kt:86-91`）→ `IconRendering.loadArchiveDrawable`。`generate()` 走 `extractLayers(pkg, apkPath)`（:95-96），安装包返回三项 `Unavailable(ARCHIVE_NOT_APPLICABLE)` 并回退 `original`，不崩溃（`IconExtractor.kt:36-45`）。**通过**

### 7.4.5 设置二级页（`SettingsAboutScreen.kt`）

- `BackHandler(enabled = page != ROOT)`（:66）+ 顶栏返回箭头（:86）双向返回根页；二级页为同一 composable 内 `remember` 状态切换，底栏 tab 保留（路由仍为 `settings`）；主题三选项点击 `setThemeMode` 并立即反映蓝色对勾（:250-288）；`TextSubPage`/`CrashSubPage` 使用 `SmartisanGroupRow` 组卡片。**通过**
- 崩溃日志页：状态行 `无记录 / 有 N 条` + 「导出到下载」行按钮 + 12sp 页内反馈（:356-362）。**反馈链路存在，但导出目标目录与文案不符 → 见 §7.6 缺陷 D-1**

### 7.4.6 `SmartisanGroupRow`（`app/src/main/kotlin/com/applens/ui/components/SmartisanGroupRow.kt`）

- 首/中/尾圆角：`SINGLE`/`TOP` 上圆角、`SINGLE`/`BOTTOM` 下圆角、`MIDDLE` 直角（:45-52）。**通过**
- 阴影仅上下：`TOP/SINGLE` 顶部 6dp（`strength=1f`）、`BOTTOM/SINGLE` 底部 4dp（`strength=1.8f`，峰值更重），左右不扩（:61-83、:93-120）。**通过**
- 分割线只在非组尾：`divider = position == TOP || position == MIDDLE`，行内 `showDivider` 传参（`AppListScreen.kt:548/579`、`AppDetailScreen.kt:224`、`SettingsAboutScreen.kt:226/265`）；缩进按 `leading != null` 取 60dp / 18dp（`SmartisanListRow.kt:136-144`）。**通过**
- 按下变蓝被 clip 在圆角内：`.clip(shape)` 位于 `.background(tokens.card)` 与 `content()` 之前（:84-86），行内 `Row` 的 `background(if (active) tokens.accent …)`（`SmartisanListRow.kt:83`）因此被圆角裁剪。**通过**
- 卡片左右 12dp（:56 `padding(horizontal = CardEdgeMargin)`）。**通过**

## 7.5 观察项（非阻塞，不计入路由失败）

1. `GroupSpacing = 12.dp`（`SmartisanTokens.kt:115`）定义后 0 引用；组间距实际由 `SectionTitleTop = 12.dp` 提供，建议删除死令牌或显式启用。
2. 列表行长按（`AppListScreen.kt:427-430`）同时「复制包名」并「跳转图标工作台」，提示气泡（2.2s）来不及展示。PRD §5.1 与 UI-REFERENCE §4.1 对长按定义不一致，需产品定口径。
3. `PermissionHelper.isAppListVisible(context)` 以 `remember {}` 缓存（`AppListScreen.kt:100`、`SettingsAboutScreen.kt:62`），用户跳系统设置授权返回后状态不刷新（需重建页面才更新）；建议改为生命周期 onResume 重查。
4. 导航 `apk` 参数被解码两次（Navigation 一次 + `Uri.decode` 一次，`AppLensNavHost.kt:192`）。当前 `sanitizeName` 白名单保证路径无 `%`，无实际故障；若将来放宽文件名规则会抛 `IllegalArgumentException`，建议只解码一次或包 `runCatching`。
5. `ArchiveApkDataSource.import` 的 `runCatching{...}.getOrElse`（:106）未删除异常中途残留的 `.tmp-<uuid>`（不被 `listImported` 收录，但会占空间）。
6. 反射读取隐藏字段：`ArchiveApkDataSource.parse` 的 `ApplicationInfo.primaryCpuAbi`（:118-120）与 `ComponentMapper.readIntentFilters` 的 `ComponentInfo.intentFilters`（`ComponentMapper.kt:61-80`）。Android 9+ 非 SDK 接口限制可能拦截 → 降级为「不可用」/ 空列表，不崩溃但安装包 ABI、组件 intent-filter 可能展不开，需真机确认。
7. 详情页整页为单个 `LazyColumn` `item`（`AppDetailScreen.kt:114-146`），组件/权限数量大时会一次性组合所有行，低端机有掉帧风险，建议拆 `items`。
8. `CrashLogDialog` 的 `onExport` 无成功/失败反馈且弹层不关闭（`AppLensNavHost.kt:279`），与设置页内导出的反馈不一致。
9. `strings.xml` 有 25 个未被直接引用的字符串（如 `crash_export_failed`、`reason_*` 系列——后者是核心层 reason 常量的镜像，属有意保留）；建议清理 `crash_export_failed` 或启用它。

## 7.6 缺陷清单

### D-1（P2，非阻塞 UI 验收｜**路由：Engineer**）崩溃日志「导出到 Download/AppLens/」实际写入应用私有外部目录

- **文件/行号**：`app/src/main/kotlin/com/applens/AppLensApplication.kt:52-61`（关键行 **:56**）
- **依据（三处不符）**：
  1. 同函数 KDoc（:52）写「导出崩溃日志到 Download/AppLens/」；
  2. 字符串 `crash_export`（`strings.xml:248`）= `导出到 Download/AppLens/`、`settings_crash_export`（:237）= `导出到下载`；
  3. `UI-REFERENCE.md §3` 要求「导出日志到 `Download/<AppName>/`」。
- **实际行为**：
  ```kotlin
  val dir = File(context.getExternalFilesDir(null), "exports")   // :56
  ```
  落盘路径为 `/storage/emulated/0/Android/data/com.applens/files/exports/AppLens-crash-<时间>.log`。Android 11+ 的文件管理器通常不展示 `Android/data`，用户点「导出到 Download/AppLens/」后在系统「下载」目录**找不到文件**。
- **对照**：同仓 `AndroidExportRepository.saveToPublic()`（`ExportRepository.kt:76-121`）已在 API 29+ 走 `MediaStore.Downloads` + `RELATIVE_PATH = Download/AppLens/`，API 26-28 回退应用外部目录；崩溃日志导出绕过了这套既有实现。
- **复现**：设置 → 崩溃日志 → 导出到下载（需先有一次崩溃日志），随后查看 `/sdcard/Download/`（无文件）与 `/sdcard/Android/data/com.applens/files/exports/`（有文件）。
- **修复建议**：把崩溃日志导出并入 `ExportRepository`（新增 `exportLogText(fileName, content)`，或直接复用 `exportInfoText` 的 `ExportTarget.DOWNLOADS` 路径），API 29+ 用 `MediaStore.Downloads` 落 `Download/AppLens/`；若不打算改落盘位置，则必须同步改文案（`crash_export` / `settings_crash_export` / KDoc）与 UI-REFERENCE，避免误导。
- **附带问题（同函数，建议一并修）**：
  - `exportCrashLog()` 在点击回调中同步调用（`SettingsAboutScreen.kt:119`、`AppLensNavHost.kt:279`）→ 主线程文件 IO，建议切 `Dispatchers.IO`；
  - 写入失败返回 `null`，`SettingsAboutScreen.kt:124` 展示 `crash_no_log`「没有可用的崩溃日志」，把「写失败」误报成「无日志」；`crash_export_failed`（`strings.xml:251`，值为「日志导出失败：%1$s」）已定义但从未引用。

> 说明：该缺陷不影响 R2 四条用户反馈（图标、安装包读取/分段筛选/排序小窗、卡片阴影、设置页结构），也不影响构建与 48 项单测，故判定为**非阻塞**；但属真实功能偏差，按规则路由 Engineer。

## 7.7 仍待真机验证（本次**未验证**，不得视为通过）

沙箱有 SDK 但**无真机/模拟器**，以下仅有编译期与静态证据：

| 类别 | 未验证项 |
|---|---|
| 顶/底栏无空白带 | 实际滚动到顶栏/底栏边缘无截断、无渐变遮罩、列表末尾 12dp 留白（用户原始反馈的直接验收点，必须在真机截图确认） |
| 组卡片阴影 | 首/中/尾圆角与上下阴影视觉、`drawBehind` 阴影层的实际观感（是否出现横向溢出或与卡片错位）、按下变蓝在圆角内不溢出 |
| 分段控件 | 4 段等宽与 1dp 分隔线渲染、选中/按下灰色填充与白字对比度、13.5sp Medium/Regular 字重、按下深 8% 观感 |
| 排序浮层 | `Popup` 定位（右对齐按钮下方）、`focusable` 下的外部点击/返回键收起、滚动收起、方向箭头 `↑/↓` 即时翻转、快捷键无遮挡 |
| 安装包读取 | SAF 多选（`*/*` 能否选到 `.apk`）、`getPackageArchiveInfo` 真实解析、sourceDir 修正后图标/标签、签名证书与 v1/v2/v3/v3.1 展示、组件 intent-filter 展开（隐藏字段反射在 API 28+ 是否被限制）、`primaryCpuAbi` 反射结果、导入失败计数提示、重启后 `listImported` 恢复、重名导入、超大 APK 复制耗时 |
| 详情/工作台链路 | 安装包详情 → 提取图标 → 工作台图标与元数据、自适应分层对安装包显示「不可用（安装包文件不提供）」、导出 JSON/TXT 内容 |
| 设置页 | 二级页进出与系统返回键、主题切换即时生效且不重载其他页面、底栏切 tab 后返回状态、崩溃日志导出落地位置与页内反馈（依赖 D-1 修复） |
| 图标资源 | 桌面启动图标（自适应前景/背景合成）实际显示效果、各密度切换无明显模糊 |
| 裁剪/性能 | 组件与权限数量较大的应用详情页滚动帧率、工作台 512 生成耗时（≤3s）、SVG 描摹实机耗时（≤10s） |

## 7.8 交付清理

- 已删除临时创建的 `local.properties`；
- 已删除 `app/build`、`core/build`、`build` 等构建产物目录；
- 保留最新 APK：`/workspace/AppLens/AppLens-debug.apk`（9,730,018 bytes，SHA-256 `07f48e5f…8fd1da38`，与本次 `clean assembleDebug` 产物逐字节一致）。

---

## 7.9 D-1 回归结果（最终）

工程师修复 D-1（崩溃日志导出）：删除 `AppLensApplication.exportCrashLogToDownloads`，`SettingsViewModel.exportCrashLog()` 改为 `suspend` 并复用 `ExportRepository.exportInfoText`（MediaStore → `Download/AppLens/`），新增 `CrashExportResult` 三态（`NoLog` / `Success` / `Failed`），设置页与 NavHost 弹窗改为协程调用并展示 `crash_export_failed`。QA 独立复核结论如下。

### 7.9.1 代码复核（逐条对照原缺陷）

| 复核点 | 证据 | 结论 |
|---|---|---|
| 旧函数已删除、无死代码 | `grep -rn 'exportCrashLogToDownloads' app/src` → **0 hits**；`AppLensApplication.kt` 现仅剩 `readPendingCrashLog` / `clearPendingCrashLog` / 私有 `writeCrashLog` / `timestampSuffix`（52 行，导出逻辑已被整体移除） | 通过 |
| 复用 `ExportRepository`（MediaStore → `Download/AppLens/`） | `SettingsViewModel.kt:74-86`：`withContext(Dispatchers.IO) { exportRepository.exportInfoText(fileName, text, "text/plain") }`；`ExportRepository.kt:69-74` `exportInfoText` → `saveToPublic` → API 29+ `saveViaMediaStore`（`ExportRepository.kt:84-110`：`MediaStore.Downloads.EXTERNAL_CONTENT_URI` + `RELATIVE_PATH = "${Environment.DIRECTORY_DOWNLOADS}/AppLens/"` + `DISPLAY_NAME = AppLens-crash-<时间>.log`）；API 26–28 走 `saveViaAppExternalDir`（`getExternalFilesDir(DIRECTORY_DOWNLOADS)/AppLens` + `MediaScannerConnection.scanFile`，与本应用其他导出路径口径一致） | 通过（落盘位置与文案「导出到 Download/AppLens/」一致） |
| 三态模型 | `SettingsViewModel.kt:23-32` `sealed interface CrashExportResult { NoLog / Success(fileName) / Failed(reason) }`；`exportCrashLog()` 无日志返回 `NoLog`、成功返回 `Success(result.displayName)`、异常按 `AppError.userMessage ?: message ?: "导出失败"` 返回 `Failed`（:75-85） | 通过 |
| 三态文案正确 | `SettingsAboutScreen.kt:123-135`：`NoLog → crash_no_log`（「没有可用的崩溃日志」）、`Success → crash_export_success`（「日志已导出：%1$s」）、`Failed → crash_export_failed`（「日志导出失败：%1$s」，**此前从未引用的字符串现已使用**） | 通过 |
| 主线程无 IO | 设置页 `rememberCoroutineScope().launch { … }`（`SettingsAboutScreen.kt:66/123`）调用 `suspend exportCrashLog()`；NavHost 弹窗 `onExport = { scope.launch { settingsViewModel.exportCrashLog() } }`（`AppLensNavHost.kt:128/282`）；仓库层再次 `withContext(Dispatchers.IO)` 包装 | 通过 |
| 依赖注入更新 | `AppLensNavHost.kt:94` `SettingsViewModel(application, repositories.settings, repositories.export)`，与新增构造参数一致，编译通过 | 通过 |
| 成功后清理待处理日志 | `Success` 分支调用 `viewModel.dismissCrashLog()`（删除私有副本 + 清 prefs），页面状态随之变「无记录」，不重复弹窗 | 通过 |
| 字符串一致性 | `refs=215`、`defs=239`、**悬空引用 0**；未引用字符串从 25 项降为 24 项（`crash_export_failed` 已被引用） | 通过 |

### 7.9.2 独立重跑（真实命令与输出）

```bash
cd /workspace/AppLens
printf 'sdk.dir=/tmp/android-sdk\n' > local.properties      # 验证后已删除
export ANDROID_HOME=/tmp/android-sdk GRADLE_USER_HOME=/tmp/applens-gradle
./gradlew clean :core:test assembleDebug --no-daemon --rerun-tasks
```

```
> Task :app:compileDebugKotlin          # 仅 1 条既有弃用警告（SmartisanControls.kt:98 quadraticBezierTo）
> Task :app:packageDebug
> Task :app:assembleDebug

BUILD SUCCESSFUL in 35s
43 actionable tasks: 43 executed
```

> 首次不加 `--rerun-tasks` 的运行命中 `FROM-CACHE`（`BUILD SUCCESSFUL in 11s，17 executed / 24 from cache`），为取独立证据追加 `--rerun-tasks` 全量重跑，结论一致。本次编译输出仅见 1 条既有弃用警告（`SmartisanControls.kt:98 quadraticBezierTo`）：`PackageDataSource` 已不再直接访问 `protectionLevel` 字段（改由 `ComponentMapper.permissionLevel` 读取，`grep protectionLevel app/src/main/kotlin` 中已无该文件），故 R2 首次记录的那条 `field protectionLevel` 警告本轮不再出现。

测试 XML（7 个文件）：`SignatureParserTest 6` + `ImageFormatEncoderTest 4` + `ResamplerTest 6` + `UnsharpMaskTest 4` + `AcceptanceVerificationTest 18` + `AppSortingTest 5` + `BitmapVectorTracerTest 5` = **48 tests / 0 failures / 0 errors / 0 skipped**（与修复前一致，无回归）。

APK 核验：

| 项 | 值 |
|---|---|
| 路径 | `app/build/outputs/apk/debug/app-debug.apk`（已同步 `/workspace/AppLens/AppLens-debug.apk`） |
| 大小 | **9,730,018 bytes** |
| SHA-256 | `6d0396fad29f5d0c14d57abe14090aab16a39926a01de3392adef2125616d5f6`（与交付件 `AppLens-debug.apk` **逐字节一致**） |
| `aapt2 dump badging` | `com.applens` / `1.0.0(1)` / minSdk 26 / targetSdk 35 / compileSdk 35 / `QUERY_ALL_PACKAGES` / launchable `com.applens.MainActivity` / 无 `INTERNET` |
| `apksigner verify -v` | `Verifies`，v2=true（v1/v3/v3.1/v4=false，Debug 证书） |
| `unzip -t` | `No errors detected` |

### 7.9.3 修复后的残留观察项（均非阻塞，不影响路由）

1. `CrashLogDialog` 的导出仍无成功/失败反馈且弹层不自动关闭（`AppLensNavHost.kt:282` 仅 `scope.launch { exportCrashLog() }`，丢弃返回值）——设置页内导出的反馈已完整，弹窗侧属 UX 增强项，规范未强制要求。
2. `SettingsViewModel` 构造时 `readPendingCrashLog` 与 `dismissCrashLog()`（`clearPendingCrashLog`）仍在主线程做小文件读写（`SettingsViewModel.kt:45/60`）；日志为 KB 级，ANR 风险可忽略，后续可用 `Dispatchers.IO` 包装。
3. `crashExportStatus` 文本记忆在页面级 `remember`（`SettingsAboutScreen.kt:64`），退出二级页再进入后仍会显示上次导出结果；建议回到根页/切换 tab 时清空。
4. 上一次 R2 报告 §7.5 列出的其余非阻塞观察（`GroupSpacing` 未使用、长按同时复制+跳转、`isAppListVisible` 用 `remember` 不刷新、导航 `apk` 二次 decode、导入临时文件清理、隐藏字段反射、详情页单 item 性能、24 个未引用字符串）本次未改动，仍然成立，均不阻塞。

### 7.9.4 最终智能路由判定

**`NoOne`** — D-1 已按建议修复并独立验证通过（落盘位置、三态文案、协程调用、死代码清理全部符合规范）；48/48 单测通过；`clean assembleDebug` 产物可解析且与交付件一致；静态合规与 R2 各验收点无回归。无新的阻塞缺陷。

仍待真机验证项与原 §7.7 一致（顶/底栏无空白带实机观感、组卡片阴影、分段控件渲染、Popup 交互、SAF + `getPackageArchiveInfo` 真实解析、工作台链路、桌面图标显示、性能），本次**未验证**。

### 7.9.5 交付清理（最终）

- 已删除临时 `local.properties`、`app/build`、`core/build`、`.gradle`、`.kotlin`；
- 保留 `/workspace/AppLens/AppLens-debug.apk`（9,730,018 bytes，SHA-256 `6d0396fa…25616d5f6`，与本次重编产物一致）。

---

# 8. R3 回归（UI-REVAMP-R3，2026-12-23）

| 项 | 内容 |
|---|---|
| 唯一验收基准 | `docs/UI-REVAMP-R3.md`（真沉浸、极淡阴影、间距字体、安装包自动扫描、去卡片化、长按气泡、Tab 无动画） |
| 环境 | `/tmp/android-sdk`、`GRADLE_USER_HOME=/tmp/applens-gradle`；`local.properties`（`sdk.dir=/tmp/android-sdk`）由 QA 临时创建，验证后删除 |
| 构建 | `clean :core:test assembleDebug --no-daemon --rerun-tasks` → **BUILD SUCCESSFUL in 40s，43 tasks（41 executed / 2 up-to-date）** |
| 测试 | **48 项 / 0 失败 / 0 错误 / 0 跳过**（7 个 XML，与 R2 一致，无回归） |
| APK（交付件） | `AppLens-debug.apk` 10,000,776 bytes，SHA-256 `0a152df8…6cc0a0d` —— **与 clean 重编产物不一致**，见 D-R3-2 |
| APK（clean 重编） | 9,759,150 bytes，SHA-256 `31f2542bc195a43561661cf4cd2f343600eb7a597975c22b6f2c047e81a6728b`（QA 已用它替换交付件） |
| **R3 智能路由判定** | 初判 **`Engineer`** —— 1 项功能缺陷（工作台提取失败/提取中无反馈，D-R3-1）+ 1 项交付产物缺陷（APK 非 clean 构建、含 7 个孤儿 zip 条目，D-R3-2）→ **修复后最终判定 `NoOne`（见 §8.9）** |

## 8.1 构建与测试（真实命令与输出）

```bash
cd /workspace/AppLens
printf 'sdk.dir=/tmp/android-sdk\n' > local.properties
export ANDROID_HOME=/tmp/android-sdk GRADLE_USER_HOME=/tmp/applens-gradle
./gradlew clean :core:test assembleDebug --no-daemon --rerun-tasks
```

```
> Task :app:compileDebugKotlin
w: .../SmartisanControls.kt:96 'fun quadraticBezierTo(...)' is deprecated
w: .../SmartisanControls.kt:97 'fun quadraticBezierTo(...)' is deprecated
w: .../SmartisanControls.kt:98 'fun quadraticBezierTo(...)' is deprecated
> Task :app:packageDebug
> Task :app:assembleDebug

BUILD SUCCESSFUL in 40s
43 actionable tasks: 41 executed, 2 up-to-date
```

XML 报告（7 个文件）：SignatureParserTest 6 + ImageFormatEncoderTest 4 + ResamplerTest 6 + UnsharpMaskTest 4 + AcceptanceVerificationTest 18 + AppSortingTest 5 + BitmapVectorTracerTest 5 = **48 / 0 / 0 / 0**。
（仅 3 条既有 `quadraticBezierTo` 弃用警告，与本次改动无关。）

## 8.2 APK 产物核验

**（1）`aapt2 dump badging` 关键行**

```
package: name='com.applens' versionCode='1' versionName='1.0.0' compileSdkVersion='35'
minSdkVersion:'26'
targetSdkVersion:'35'
uses-permission: name='android.permission.QUERY_ALL_PACKAGES'
uses-permission: name='android.permission.READ_EXTERNAL_STORAGE' maxSdkVersion='32'
uses-permission: name='android.permission.MANAGE_EXTERNAL_STORAGE'
uses-permission: name='com.applens.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION'
application-label:'应用洞察 AppLens'
application-icon-160/240/320/480/640/65534:'res/mipmap-anydpi-v26/ic_launcher.xml'
launchable-activity: name='com.applens.MainActivity'
```

`aapt2 dump permissions` 复核：`QUERY_ALL_PACKAGES`、`READ_EXTERNAL_STORAGE(maxSdkVersion=32)`、`MANAGE_EXTERNAL_STORAGE`，**无 `INTERNET`**（R3 §5 权限要求全部命中）。

**（2）`unzip -l`**：`classes.dex`（14,142,720）+ `classes2..15.dex`、`resources.arsc`(234,712)、`AndroidManifest.xml`(6,828)，mipmap 5 密度成对齐全（`ic_launcher.png` 48/72/96/144/192 + `ic_launcher_foreground.png` 108/162/216/324/432）+ `res/mipmap-anydpi-v26/ic_launcher.xml`，共 149 个条目；`unzip -t` 无错误；`apksigner verify -v` → `Verifies`（v2=true，Debug 证书）。

**（3）交付件 vs clean 重编（逐字节核对）** —— **不一致**，见 §8.5 D-R3-2。

## 8.3 静态取证（命令 + 实测）

| # | 检查项 | 命令/方法 | 实测结果 |
|---|---|---|---|
| 1 | 渐变/灰带残留 | `grep -rn 'BarShadowHeight\|verticalGradient' app/src/main/kotlin` | **0 hits**；顶栏/底栏均无阴影带、无占位条 |
| 2 | 真沉浸 | 读 `SmartisanBars.kt:62-127 / 143-182` | 顶栏 `Column(background(titleBar)){ Spacer(windowInsetsTopHeight(statusBars)); Box(height=50dp); 0.5dp divider }`；底栏 `Column(background(bar)){ 0.5dp divider; Row(height=61dp); Spacer(windowInsetsBottomHeight(navigationBars)) }`；**状态栏/导航栏区域与栏同色** |
| 3 | 系统栏样式 | 读 `MainActivity.kt:20-26`、`SmartisanTheme.kt:28-39` | `enableEdgeToEdge(SystemBarStyle.auto(TRANSPARENT, TRANSPARENT))`；Q+ `window.isNavigationBarContrastEnforced = false`；`DisposableEffect(dark)` 内 `isAppearanceLightStatusBars/NavigationBars = !dark`（随主题变化重跑） |
| 4 | 阴影峰值 | 读 `SmartisanGroupRow.kt:34-39,71-118` | 底部 14 层×0.0047=**0.0658**；顶部 3 层×0.004=**0.012**；左右 2 层×0.008=**0.016**；均 ≤0.07；`alpha` 通过 `copy(alpha=…)` 覆盖，不叠加 `tokens.shadow` 原 alpha；仅 `isTop`/`isBottom` 画上下；MIDDLE 无上下阴影 |
| 5 | 旧阴影实现 | `grep -rn '0\.14f\|strength = 1\.8f\|drawBandShadow\|layers = 5' app/src/main/kotlin` | **0 hits**（5 层高 alpha band 已删除） |
| 6 | 0.5dp 轮廓 | `drawGroupBorder`（:136-186） | 只描组外轮廓（SINGLE 整圈 / TOP 去底 / BOTTOM 去顶 / MIDDLE 仅左右竖线），`dims.CardBorder = 0.5dp` + `tokens.border`；圆角仅组首/组尾 10dp |
| 7 | 分隔线 | `SmartisanListRow.kt:159-167` + tokens | 色 `tokens.divider` = 日 `#F0F0F0` / 夜 `#3A3D42`，高 0.67dp；带图标行缩进 `DividerIndentWithIcon=72dp`，值行/设置行 `DividerIndentValue=0dp`（通栏）；`showDivider = position==TOP||MIDDLE`（组尾与单行组不画） |
| 8 | 卡片滥用 | `grep -rn 'SmartisanCard' app/src/main/kotlin` | **仅 1 处**：`IconWorkbenchScreen.kt:136` 预览内容卡（合法内容卡）；无 `SmartisanCard`/`SmartisanGroupRow` 用于空态/步骤/权限提示——`AppListScreen` 权限引导(:197)、无结果(:600)、未找到安装包(:597)、工作台步骤(:106-114)、未选应用空态(:116-132) 全部为 `BasicText` 纯文字 |
| 9 | 卡片嵌套 | 全仓检索 `SmartisanCard` / `SmartisanGroupRow(` 组合 | 无嵌套（`SmartisanCard` 内部仅 `Column`，工作台卡片内无二级卡片） |
| 10 | 间距/字号令牌 | 读 `SmartisanTokens.kt:115-188` | `SectionTitleStart=18dp / Top=7dp / Bottom=7dp`、`RowMinHeight=60dp`、`RowIconSize=48dp`、`SettingsTitleSize=17sp`、`SettingsValueSize=13.5sp`、`ListRowTitleSize=16sp`、`ListRowSubtitleSize=12.5sp`、`TopBarTitleSize=20sp`、`TabIcon=26dp`、`TabText=11sp`、`ChevronSize=10dp`、`CardBorder=0.5dp`、`BarDivider=0.5dp`；`titleText=#99000000`（夜 `#F2F2F2`）、`bar` 日 `#F7F7F7` / 夜 `#292C31`、`divider` 日 `#F0F0F0`、`listTitle` 日 `#353539`、`tabInactive` `#999999` |
| 11 | 令牌是否真被 UI 使用 | `grep -c "dims\.<token>"` | 全部 >0：SectionTitleStart 1 / Top 5 / Bottom 1、RowMinHeight 8、RowIconSize 4、SettingsTitleSize 4、SettingsValueSize 4、ListRowTitleSize 1、ListRowSubtitleSize 6、TopBarTitleSize 1、TopBarEdgeMargin 2、IconInnerSize 1、TabIcon/TabText 1、DividerIndent* 各 1、GroupShadow* 各 1、SortPopupCorner 1、Tooltip*（LongPress/Slop/Duration/FadeIn/PaddingH/PaddingV/OffsetY/Inset）全部 ≥1（非“只改令牌不改 UI”） |
| 12 | 顶栏标题 | `SmartisanBars.kt:68-80` | 20sp `FontWeight.Bold`、`color=tokens.titleText`、`TextAlign.Center`、`maxLines=1`、左右 88dp 对称 padding（保证两侧图标数不对称时仍居中）；图标 `36dp` 热区 + `22dp` 图标 + 距边 `6dp` |
| 13 | 长按气泡参数 | `IconHint.kt` + tokens | `#F2333333`、圆角 6dp、12sp 白字、内边距 10×5dp、按钮下方 6dp 居中、水平钳制 8dp、2.2s 显示、120ms 淡入、400ms 长按、12dp slop、`HapticFeedbackType.LongPress`；`Popup(focusable=false, dismissOnBackPress=false, dismissOnClickOutside=false)`；`IconHintLayer` 在 `AppLensRoot` 根层（`AppLensNavHost.kt:115-127`） |
| 14 | 旧 tooltip 已删 | `ls components/` + `grep smartisanTooltip` | `SmartisanTooltip.kt` **不存在**，引用 **0 hits** |
| 15 | icon-only 按钮覆盖 | `grep -A5 'SmartisanIconButton('` | 9 处调用点全部传 `tooltip`（顶栏主题/帮助/返回/导出、列表排序、搜索清除、工作台重置/预览/SVG 参数），均由 `stringResource(R.string.tooltip_*)` 提供；`SmartisanIconButton` 内 `rememberIconHint(tooltip)` 挂在 `.clip()` 之前，气泡由根层 Popup 绘制，不会被 clip/scale 裁剪 |
| 16 | 列表长按复制 | `SmartisanListRow.kt:95` | `rememberIconHint(tooltip, onLongClick)` → 气泡 + 复制仍生效 |
| 17 | Tab 无动画 | `grep -E 'Crossfade\|AnimatedContent\|slideIn\|fadeIn\|AnimatedVisibility'` | **0 hits**；`AppLensNavHost.kt:194-197` 四个 transition 全 `None` |
| 18 | Tab 保留现场 | `AppLensNavHost.kt:181-187` | `popUpTo(findStartDestination().id){saveState=true}` + `launchSingleTop=true` + `restoreState=true`；列表 `rememberLazyListState()`（saveable） |
| 19 | 依赖/主题禁令 | `grep -rniE 'MaterialTheme\|material3\|dynamicColor\|Monet'` | **0 hits** |
| 20 | `:core` 独立性 | `grep -rnE '^\s*import\s+android(x)?\.' core/src/` | **0 hits** |
| 21 | 字符串 | `grep -rhoE 'R\.string\.[A-Za-z0-9_]+'` vs `strings.xml` | refs=221、defs=229，**悬空 0**；未引用仅剩 8 个 `reason_*`（核心层 reason 常量镜像，有意保留）；R3 新字符串（`list_archive_scanning/scanned_count/rescan/not_found/permission_required/grant_permission/truncated/skipped_parse_format/manual_partial_format`、`workbench_steps/go_apps/state_on/state_off/no_target`）全部存在；`list_archive_empty` 等废弃项已清理 |
| 22 | 诚实文案 | `grep -rn '无损放大还原细节'` | 仅 `core/src/test/.../AcceptanceVerificationTest.kt:542` 反向断言，无正向文案 |
| 23 | Manifest | 读 `AndroidManifest.xml` + aapt2 | `READ_EXTERNAL_STORAGE maxSdkVersion=32`、`MANAGE_EXTERNAL_STORAGE`（`tools:ignore="ScopedStorage"`）、`QUERY_ALL_PACKAGES`、`<queries>`、FileProvider、`configChanges`、无 INTERNET |

## 8.4 逻辑审查

### 8.4.1 `AppListViewModel`（`app/src/main/kotlin/com/applens/viewmodel/AppListViewModel.kt`）

- **并发/取消**：`scanArchives()` 用 `if (scanJob?.isActive == true) return` 阻止重入（:192）；扫描中「重新扫描」按钮 `clickable(enabled = !state.archiveScanning)` 置灰（`AppListScreen.kt:510`）；`viewModelScope` 随 VM 销毁自动取消。**通过**（`importArchives` 里 `scanJob = null` 后立即重扫会与在飞扫描并行，见 §8.6 观察 2）
- **权限拒绝/返回**：`onArchiveTabEntered()` 每次重判 `hasAllFilesAccess`，`scanArchives(includeExternal = granted)`（:181-185）；未授权时只扫 `filesDir/selected_apks`；`ON_RESUME` 触发器在 `AppListScreen.kt:132-141` 注册（key 含 `state.filter`），从系统设置返回即重判并自动扫描，无需再点。**通过**
- **解析失败跳过**：`ArchiveApkDataSource.scan` 逐条 `summarize`，失败计入 `skippedFiles`（:82-85），UI 显示「已跳过 N 个无法解析的文件」（:527-534）。**通过**
- **搜索/排序**：`visibleArchives` 按 `query` 匹配包名/应用名，`sortKey` 走名称/修改时间/大小，同值以包名 tie-break（:69-91）。**通过**（降序用 `comparator.reversed()` 会把 tie-break 一起反向，见观察 3）
- **`archiveMessage` 清除**：每次扫描开始置 `null`（:194），切筛选清 `importNotice`（:151）。**通过**
- 状态字段 `archiveScanTruncated` 只写不读（UI 用 `archiveMessage.truncated`）—— 见观察 4

### 8.4.2 `ApkScanner`（`app/src/main/kotlin/com/applens/data/source/ApkScanner.kt`）

- **根目录与符号链接（重点）**：`symlink = child.canonicalPath != child.absolutePath`（:56）只作用于**子项**，根自身不做该判断（:36 直接入队）——`Environment.getExternalStorageDirectory()` 返回 `/storage/emulated/0`（FUSE 挂载点，非 symlink），其子项 `canonicalPath` 与 `absolutePath` 相同，`/sdcard` 那条符号链接不会被用作根，因此**不会误杀 `/storage/emulated/0` 本身或正常子目录**；`getOrDefault(true)` 使 `canonicalPath` 抛异常时按符号链接跳过（保守、不崩溃）。**通过**（真机仍需抽检，见 §8.7）
- **目录跳过**：隐藏目录 `name.startsWith(".")`（:55）；`isSkippedDir` 按 `parent.name == "Android"` 精确跳过 `data/obb/media`（:85-92）。**通过**
- **深度/数量**：`MAX_DEPTH=10`、`MAX_FILES=3000`；`visitedFiles++` 只在 `child.isFile` 分支（:62）——**目录不计入文件数**；超限置 `truncated=true` 并跳出（:50-53、:74）。**通过**
- **异常继续**：`canonicalPath`/`listFiles`/`length` 全部 `runCatching`，单目录失败 `continue`（:46-48）。**通过**
- **只收 `.apk` 且 >0**：`:63-70`；忽略大小写。**通过**
- **去重/排序**：`seenPaths` 以 canonicalPath 为键（:67），`visitedDirs` 防环（:47）；结果按 `modifiedAt` 倒序（:76）。**通过**
- 期间 `queue` 为 BFS，内存 O(目录数)，无递归栈风险。**通过**

### 8.4.3 `IconHint` 指针事件（`app/src/main/kotlin/com/applens/ui/components/IconHint.kt`）

- **长按后消费是否死循环**：触发后在 `Initial` 阶段循环消费，`event.changes.none { it.pressed }` 时 `break`（:195-199），随后回到外层 `awaitFirstDown` 等待下一次按下——松手事件已消费不会再次进入，**无死循环**（该模式与 Compose `detectTapGestures` 内部 long-press 一致）。
- **普通点击是否仍触发**：`awaitFirstDown(requireUnconsumed = false)` 只在 `Main` 阶段观察、不消费 down；未满 400ms 或位移 >12dp 即 `break`，`timedOut=false` 不产生任何消费 —— 子级 `clickable` 正常收到 up → 点击照常触发。**通过**
- **长按后不误触点击**：长按触发后持续在 `Initial` 消费，`clickable`（位于内层、Main 阶段）收到的是已消费事件 → 不派发 onClick（R3 §8「松手不得触发点击」）。**通过**（真机手感需实测）
- **列表长按复制是否被重复消费**：`SmartisanListRow` 用 `rememberIconHint(tooltip, onLongClick)`（:95）单一入口，长按只调一次 `onLongClick`；`clickable` 与提示修饰符作用于同一节点链，无第二处 long-press 监听（旧 `smartisanTooltip` 已删）。**通过**
- **滑块**：`SmartisanSlider` 用 `rememberIconHint(tooltip)`（:then 在 `pointerInput` 之前），不影响拖动/点按（不同 pass，不消费 down）。**通过**
- **气泡定位**：`popupX` 以 `bubbleWidth` 居中并 `coerceIn(edgePx, screenWidth-bubbleWidth-edgePx)`，首帧 `bubbleWidth=0` 会在 `onSizeChanged` 后修正（1 帧位移，见观察 5）

### 8.4.4 沉浸与布局细节

- 顶栏内容行 `height(dims.TopBarHeight)` = **50dp**（`SmartisanBars.kt:65`）；标题 `padding(horizontal = 88.dp)` 对称 → 左右图标数不同时仍居中；屏幕 360dp 时标题可用约 184dp，长标题走 `Ellipsis`（观察 6）。
- 底栏 `Row(height=dims.BottomBarHeight)` = **61dp**（:153），`Spacer(navigationBars)` 在其下方。
- 详情页无底栏：`AppDetailScreen.kt:149` 显式 `Spacer(windowInsetsBottomHeight(WindowInsets.navigationBars))`，页面根 `background(tokens.page)` 覆盖全屏，导航栏区域呈页面色而非黑条。**通过**
- 4 个页面全部使用 `SmartisanTopBar`（列表:149 / 详情:98 / 工作台:95 / 设置:88），3 个带底栏的页面共用 `SmartisanBottomBar`。**通过**

### 8.4.5 设置页 / 工作台

- 设置根页：60dp 行（`RowMinHeight`）、17sp 标题、13.5sp 蓝色值（有箭头）/ 灰值（无箭头）、18dp/8dp 内边距、10dp chevron、7/7 组标题、无额外 Spacer；二级页 `rememberSaveable` 保留页面态 + `BackHandler` + 顶栏返回；主题三行 60dp + 28dp 蓝色对勾，点击 `setThemeMode` 即时生效；崩溃日志保留 R2 D-1 三态。**通过**
- 工作台：步骤提示纯文字（无 `maxLines`，`lineHeight 18sp`，左右 18dp，上 7dp）不截断；未选应用空态为纯文字 + 蓝色「去应用列表选择」（`onGoToApps → switchTab("apps")`）；算法/格式分段控件保留；USM 开关、两条滑块、生成/重置、转 SVG、保存均为组内行（`heightIn(min=RowMinHeight)`，18dp 内边距）；单一内容卡（预览）无嵌套。**通过**
- **提取失败/提取中无反馈** → 见 D-R3-1

## 8.5 缺陷清单

### D-R3-1（P2｜路由 Engineer）图标工作台：提取失败与提取中都没有任何反馈，空态文案误导

- **文件/行号**：`app/src/main/kotlin/com/applens/ui/screen/IconWorkbenchScreen.kt:115-132`（空态分支）；`app/src/main/kotlin/com/applens/viewmodel/IconWorkbenchViewModel.kt:61-84`（`selectApp` 设置 `isExtracting` / `error`）
- **依据**：
  1. `state.original == null` 分支只渲染 `workbench_no_target`（「请先在应用列表中选择一个应用」）+「去应用列表选择」；
  2. `state.error` 仅在 `else` 分支的保存区渲染（:420-431），提取失败时 `original == null` → **错误文本永远不显示**，`errorText(error)`（`IconExtractionFailed`）不可见；
  3. `isExtracting` 在 UI 中**零引用**（`grep isExtracting IconWorkbenchScreen.kt` 无命中），提取期间也没有「正在提取…」提示；
  4. 违反 PRD REQ-006「异」：*图标加载失败显示占位图与「图标提取失败」重试按钮*；以及 PRD §5.3「受限状态优先解释，不用空白/误导文案」。
- **复现**：详情页对某个解析失败/图标异常的安装包或应用点「提取图标 → 图标工作台」；或在提取尚未完成时切入工作台 —— 页面显示「请先在应用列表中选择一个应用」，无错误说明、无重试按钮。
- **修复建议**：空态分支按状态分流 ——
  ```kotlin
  when {
      state.isExtracting -> 纯文字「正在提取图标…」
      state.error != null -> 纯文字 errorText(error)（如「图标提取失败」）+ 蓝色文字按钮「重试」
          （调用 viewModel.selectApp(state.packageName!!, state.appName, state.apkPath)）
          + 次要「去应用列表选择」
      else -> 现有「请先在应用列表中选择一个应用」+「去应用列表选择」
  }
  ```
  仍保持纯文字、无卡片无阴影（符合 §7）。

### D-R3-2（P3｜路由 Engineer，交付质量）交付的 `AppLens-debug.apk` 不是 clean 构建产物：含 7 个孤儿 zip 条目且 dex 与源码编译结果不一致

- **实测**：

| | 交付件 `AppLens-debug.apk` | QA `clean assembleDebug --rerun-tasks` |
|---|---|---|
| 文件大小 | 10,000,776 bytes | **9,759,150 bytes** |
| SHA-256 | `0a152df807b8b55d9f01e0d92b6881f63f6fe63e492991d5d173907fa6cc0a0d` | `31f2542bc195a43561661cf4cd2f343600eb7a597975c22b6f2c047e81a6728b` |
| 本地文件头计数 | **156**（7 个文件名为空） | 149 |
| 中央目录条目 | 149 | 149 |
| 差异 | `classes12.dex`、`classes14.dex` 各差 2~3 行字符串（Compose 编译器生成的 group-key 常量） | — |

- **依据**：交付件 zip 中多出 7 个 `PK\x03\x04` 本地头，`filename` 长度为 0、extra field 约 241KB，且不被中央目录引用（`unzip -l` / `apksigner` 仍正常，故安装不受影响）；两份 APK 的资源表、类名集合、权限、mipmap 完全一致，仅 Compose 编译器生成的 key 常量行文本不同 → 说明交付件来自另一趟/增量打包，不是当前源码的 clean 编译结果。
- **影响**：交付物不可由源码复现、夹带约 241KB 无效数据；`apksigner`/`unzip -t` 仍通过，功能无差异。
- **修复建议**：交付流程固定为 `./gradlew clean assembleDebug --no-daemon` 后复制产物；QA 已用本次 clean 重编结果替换 `/workspace/AppLens/AppLens-debug.apk`（见 §8.8）。

## 8.6 非阻塞观察

1. `IconWorkbenchScreen` 的 `SmartisanCard` 里含 2 个 icon-only 按钮（重置/全屏）与滑块 —— 非「带阴影按钮」，合规；但卡片内 18dp/12dp 内边距混用，建议统一。
2. `AppListViewModel.importArchives()`：先 `scanJob = null` 再 `scanArchives()`（:235-236），若此时已有扫描在飞，会出现两次并行扫描（结果同源，风险低）；建议改为 `scanJob?.cancel()` 后再扫。
3. `AppListUiState.visibleArchives` 降序用 `comparator.reversed()`（:90），同值时包名变成降序，与 `AppSorting`「同值恒按包名升序」的口径不一致（仅排序稳定性的细节）。
4. `archiveScanTruncated` 状态字段只写不读（UI 用 `archiveMessage.truncated`）；属冗余字段。
5. `IconHintLayer` 首帧 `bubbleWidth = 0` 时先按下 `anchorX + anchorW/2` 定位、`onSizeChanged` 后再居中，120ms 淡入期间可能看到极轻微位移；可先测量再显示。
6. 顶栏标题左右各 88dp padding，360dp 屏幕上长标题（如包名）会被较早省略号截断；如需更宽可改为「左右图标实际占用宽度」动态 padding。
7. `SortPopup` 底部阴影带宽度取 `SortPopupVerticalPadding * 2 = 12dp`，而 R3 §4 写「仅底部 6dp」；峰值仍 ≤0.047，视觉差异极微。
8. `ApkScanner` 只跳过 `Android/data|obb|media` 与隐藏目录，未跳过 `DCIM/Pictures/Movies/Download` 等媒体目录；`MAX_FILES=3000` 按**全部文件**计数，真实手机（相册上千张图）可能提前 `truncated` 而漏扫 `Download/` 下的 APK。规范如此，但建议改为「仅统计 .apk」或把上限提到 20000、或直接跳过媒体目录。
9. `ArchiveApkDataSource.iconCache` 为 64 张 `RgbaImage`（最大 512×512×4B≈1MB/张 → 极端 ~64MB），叠加每行 `produceState` 的 `ImageBitmap` 副本；低端机有内存压力，建议降到 24–32 张或缓存 96px 缩略图。
10. `PermissionHelper.isAppListVisible` 在 `AppListScreen:107`、`SettingsAboutScreen:67` 仍用 `remember{}`：R3 后因 Tab 切换会重建组合，实际会重新判定（较 R2 改善），但同一页面内（跳系统设置返回）仍不刷新。
11. `CrashLogDialog` 的导出仍不展示成功/失败反馈（`AppLensNavHost.kt:306` 丢弃 `CrashExportResult`）—— 沿自 R2 的遗留观察。
12. 工作台 `vectorRows`/`saveRows` 的分组位置计算正确，但 `TextRow` 最小高度 44dp（非 60dp）；规范只对「行（设置/列表）」要求 60dp，可接受。
13. 详情页整页仍为单个 `LazyColumn` item（`AppDetailScreen.kt:114`），组件/权限极多的应用有掉帧风险（自 R2 遗留）。

## 8.7 仍待真机验证（本次**未验证**，不得视为通过）

沙箱有 SDK 但**无真机/模拟器**，以下只能真机确认：

| 类别 | 未验证项 |
|---|---|
| 真沉浸 | 状态栏区域与顶栏同色（日 `#FFFFFF` / 夜 `#292C31`）、手势条区域与底栏同色、`isAppearanceLightStatusBars` 随日夜切换即时变色、无黑边/白边、键盘弹起时搜索框不遮挡 |
| 阴影观感 | 底部 14 层阴影在真实屏幕上的渐变是否平滑无硬边、组间是否出现灰带、夜间 `tokens.shadow`(0x55) 叠加 0.0047 层后的可见度、圆角 10dp 与 0.5dp 描边是否清晰 |
| 间距/字号 | 组标题 7/7dp 与 18dp 左缩进视觉、60dp 行高、48dp 图标、16/12.5sp 与 17/13.5sp 字重层次、70dp 分割线缩进是否与文字对齐 |
| 长按气泡 | 400ms 触发手感、12dp slop 是否误触发、震动、气泡是否出现在按钮正下方且不被裁剪、2.2s 自动消失、长按后松手不触发点击、列表滚动不被干扰、滑块拖动不误触发 |
| 安装包扫描 | 首次授权流程（跳 `ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION` 是否有该 Intent）、返回后自动重扫、`/storage/emulated/0` 实际 canonicalPath 是否与 absolutePath 一致（符号链接判断）、3000 文件上限在真实容量下是否过早截断、扫描耗时与内存、`getPackageArchiveInfo` 批量解析耗时、图标懒加载 LRU 内存、空态/未找到/截断提示、手动选择兜底合并、长按复制路径、点击进详情与工作台链路 |
| 设置/工作台 | 二级页返回手势与顶栏返回、主题切换即时生效不闪白、崩溃日志导出到 `Download/AppLens/` 的真实落盘与三态提示、工作台步骤文字在两行内完整换行、「去应用列表选择」切 Tab 行为 |
| Tab 切换 | 切换无缩放/淡入、切回保留滚动位置、点击当前 Tab 不重建、顶栏/底栏按下缩放微交互不引起页面过渡 |
| 图标 | 桌面自适应图标（各密度 + anydpi-v26）实际显示、深浅色下观感 |

## 8.8 判定与清理

**R3 智能路由判定：`Engineer`**（D-R3-1 属功能缺陷需修；D-R3-2 属交付流程缺陷，QA 已替换为 clean 产物）。
R3 八条验收项（沉浸 / 阴影 / 间距字号 / 列表 / 安装包自动扫描 / 设置 / 工作台去卡片化 / 长按气泡 / Tab 无动画）在**代码与静态层面全部达标**，48 项单测与 clean 构建通过；上述两个缺陷不影响 R3 视觉整改验收结论，但按规则需回 Engineer 修复后复核。

清理：已删除临时 `local.properties`、`app/build`、`core/build`、`.gradle`、`.kotlin`；`/workspace/AppLens/AppLens-debug.apk` 已替换为本次 clean 重编产物（9,759,150 bytes，SHA-256 `31f2542b…e81a6728b`）。

---

## 8.9 R3 最终回归（修复 D-R3-1 / D-R3-2 / 竞态 / 扫描边界 + 图标 v0 光晕版）

| 项 | 内容 |
|---|---|
| 复核范围 | `IconWorkbenchScreen.kt`(L110-175)、`IconWorkbenchViewModel.retrySelect`、`AppListViewModel.importArchives/scanArchives`、`ApkScanner.kt` 全文、APK 产物、`/workspace/icon-preview` 图标资产 |
| 构建 | `clean :core:test assembleDebug --no-daemon --rerun-tasks` → **BUILD SUCCESSFUL in 43s，43 tasks（41 executed / 2 up-to-date）** |
| 测试 | **48 项 / 0 失败 / 0 错误 / 0 跳过**（7 个 XML，与 R2/R3 一致） |
| APK | `AppLens-debug.apk` **9,751,838 bytes**，SHA-256 `bece5342448a115fae05b88fae6403262431266f0570ff160ff8d5fa26f9cef6`，**与 QA clean 重编产物逐字节一致** |
| **最终智能路由判定** | **`NoOne`** — D-R3-1/D-R3-2 及 3 项扫描/状态缺陷全部真实修复并回归通过；无新的阻塞缺陷 |

### 8.9.1 修复复核（逐条对照原缺陷）

| 原缺陷 | 复核证据 | 结论 |
|---|---|---|
| **D-R3-1** 工作台提取失败/提取中无反馈 | `IconWorkbenchScreen.kt:116-171` 空态分支改为三态 `when`：`isExtracting` → 「正在提取图标…」（14sp 次级色，`R.string.workbench_extracting`）；`error != null` → `error.userMessage`（14sp `tokens.red`、居中、lineHeight 20）+ 蓝色文字按钮「重试」（`common_retry`）+ 次要「去应用列表选择」；`else` → 「请先在应用列表中选择一个应用」+「去应用列表选择」。三分支**全部为 `Column` + `BasicText` + `clickable`，无 `SmartisanCard`/`SmartisanGroupRow`/背景/阴影**（符合 §7 去卡片化） | **已修复** |
| 重试丢失上下文 | `IconWorkbenchViewModel.kt:88-92` `retrySelect()` 读取 `state.packageName` 后 `selectApp(packageName, state.appName, state.apkPath)` —— **`apkName/apkPath` 完整保留**（安装包重试仍走 archive 路径） | **已修复** |
| 并行扫描竞态 | `AppListViewModel.importArchives`：入口增加 `_uiState.value.isImporting` 幂等保护；导入完成后 `scanJob?.cancel(); scanJob = null; scanArchives(includeExternal = granted)` —— 先取消在飞扫描再重扫 | **已修复** |
| 死字段 `archiveScanTruncated` | `grep -rn archiveScanTruncated app/src/main/kotlin` → **0 hits**（UI 统一用 `archiveMessage.truncated`） | **已修复** |
| **D-R3-2** 交付 APK 非 clean 产物 | QA 独立 `clean assembleDebug --rerun-tasks` 产物与交付件 **SHA-256 完全相同**（`bece5342…9cef6`，9,751,838 bytes）；本地文件头 **149 个、空名条目 0**（`PK\x03\x04` 计数与中央目录一致） | **已修复** |
| 图标回归（主理人 v0 光晕版） | 见 §8.9.3 | **通过** |

### 8.9.2 `ApkScanner` 重构审查（`app/src/main/kotlin/com/applens/data/source/ApkScanner.kt` 全文）

| 检查点 | 实测 | 结论 |
|---|---|---|
| 跳过媒体目录、保留 Download/Documents | `SKIPPED_MEDIA_DIRS = {dcim, pictures, movies, music, recordings, podcasts, ringtones, alarms, notifications, sounds, audiobooks}`（小写比较，:98-104/112-115）；脚本核对列表**不含 `download` / `documents`** | **通过** |
| 跳过 `Android/data\|obb\|media` | `isSkippedDir` 保留父目录 `Android` 判定（:101-103） | **通过** |
| 符号链接 | 改为 `Files.isSymbolicLink(child.toPath())`（:69），`getOrDefault(false)` —— 不再用 `canonicalPath != absolutePath` 推断，消除在 FUSE/多挂载设备上误杀正常子目录的风险；`visitedDirs` 以 canonicalPath 去重（:73-74），仍能阻断链接环 | **通过**（优于原实现） |
| canonicalPath 次数 | 根：每个 root 1 次（:43）；目录：每个目录 1 次并用于 `visitedDirs`（:73）；文件：**仅候选 `.apk`** 1 次，同时作去重键与最终路径（:81-84）——非 APK 文件不再做 canonical 解析，扫描 IO 明显下降 | **通过** |
| `defaultRoots` 仍含私有目录 | :27-35：`includeExternal` 时加 `getExternalStorageDirectory()`，**始终**追加 `filesDir/selected_apks` | **通过** |
| 条目/深度/超时截断 | `MAX_FILES=20000`、`MAX_DEPTH=10`、`MAX_DURATION_MS=8000`（:107-109）；`visitedEntries` 计数含目录（:68，隐藏项不计）；超限/超时置 `truncated=true` 并跳出（:51-54、:62-65、:75、:87） | **通过**（见观察 1） |
| 异常继续 / 仅 `.apk` / 大小 >0 / 去重 / 倒序 | `listFiles`/`isSymbolicLink`/`canonicalPath`/`length` 全部 `runCatching`（单目录失败 `continue`）；`:77-79` 大小写不敏感 + `size>0`；`seenPaths` 去重（:82）；`sortedByDescending { modifiedAt }`（:89） | **通过** |

### 8.9.3 图标资产核验（`/workspace/icon-preview`，v0 完整光晕版）

| 资产 | 尺寸/体积 | 不透明主体 bbox（alpha≥250） | 四边 alpha | 光晕 |
|---|---|---|---|---|
| `applens-icon-512.png` | 512×512，**256,026 bytes**（≈250KB） | 359×359 = **70.1%** 画布 | **max = 0**（四边全透明） | 有：any-alpha bbox (6,6)-(505,506)，中行 alpha 剖面 0→5→26→65→148→255 平滑淡入 |
| `applens-icon-hd.png` | 2048×2048，3,104,087 bytes | 1437×1437 = **70.2%** 画布 | **max = 0** | 有：any-alpha bbox (23,24)-(2023,2027) |

目视确认（ViewImage）：深蓝镜头/光圈主体 + 满画布淡蓝光晕，与 v0 描述一致。
应用内资源一致性：`mipmap-{mdpi..xxxhdpi}/ic_launcher.png` 不透明主体 69–70%、边缘 alpha 0（mdpi 因缩采样为 1，忽略）；`ic_launcher_foreground.png` 主体 46–47%（在自适应安全区内）、边缘 alpha 0。

**APK 内图标与源文件 MD5 逐密度比对（已解包实测）**：

| 密度 | `ic_launcher.png` APK vs 源 | MD5 | `ic_launcher_foreground.png` APK vs 源 | MD5 |
|---|---|---|---|---|
| mdpi | **SAME** | `282f2613c598e4d178e1541b5ea48864` | **SAME** | `41e99b7cb707b52ccefdc138f284fdea` |
| hdpi | **SAME** | `c83f55feef41752ae853834510b34554` | **SAME** | `5220e1f07caec43b81deec1ae5456e90` |
| xhdpi | **SAME** | `6d19d1e164794a7bc50d0ad980ce7c50` | **SAME** | `86b2bdcbfb0cea0c852bf9b862a5b9f8` |
| xxhdpi | **SAME** | `d39eda7039b0d833c4b1ac5fb0b08eaa` | **SAME** | `893210b921ca145609d7d2861342efba` |
| xxxhdpi | **SAME** | `7f6a7cd4635df970113e0b9a6061480e` | **SAME** | `32664f50cc1e34807ebc91e11c7839c4` |

### 8.9.4 附带复核（未回归）

- 静态：`BarShadowHeight|verticalGradient` **0**；MaterialTheme/material3/Monet **0**；`:core` android import **0**；`SmartisanTooltip` 残留 **0**；`SmartisanCard` 仍仅工作台 1 处内容卡；正向「无损放大还原细节」**0**。
- 字符串：refs=222 / defs=230，**悬空 0**，未引用仅剩 8 个 `reason_*` 镜像；新增 `workbench_extracting`、`common_retry` 已使用。
- 静态合规与 R3 八条验收项结论（§8.3/§8.4）继续有效，本次改动未触碰沉浸/阴影/间距/气泡/Tab 代码。

### 8.9.5 遗留观察（非阻塞，不影响路由）

1. `ApkScanner` 的 `MAX_DURATION_MS` 只在**目录间**检查（:51），单个巨大目录内的 `for (child in children)` 最多可跑 20000 次 `isSymbolicLink`（每次一次 stat），最坏情况总耗时可能超出 8s；如需严格上限，可在内层每 512 条检查一次 deadline。
2. `list_archive_truncated` 文案仍是「文件数量超过上限，仅显示部分扫描结果」，现已可能因**耗时**或**深度**超限触发，文案未覆盖后两种情况。
3. `scanArchives` 内 `runCatching { withContext(...) }.getOrNull()` 会吞掉 `CancellationException`，被 `scanJob.cancel()` 取消后仍会执行一次 `_uiState.update { archiveScanning=false; archiveScanned=true }`，可能与新扫描的 `archiveScanning=true` 产生极短状态抖动（最终结果不受影响）；建议改为 `catch (e: CancellationException) { throw e }` 或使用 `runCatchingCancellable`。
4. §8.6 的其余非阻塞观察（`visibleArchives` 降序 tie-break、气泡首帧位移、顶栏 88dp padding、排序浮层阴影带 12dp、icon LRU 64 张内存、`isAppListVisible` 缓存、CrashLogDialog 无反馈、详情页单 item、`TextRow` 44dp）本次未涉及，仍然成立。

### 8.9.6 仍待真机验证（本次未验证，不得视为通过）

R3 全部真机项仍有效（§8.7）：真沉浸视觉与系统栏图标随主题切换、阴影/圆角/描边/组标题间距实机观感、长按气泡手感与不误触点击、`MANAGE_EXTERNAL_STORAGE` 授权跳转与返回自动重扫、`/storage/emulated/0` 的 `Files.isSymbolicLink` 实测、媒体目录跳过是否如预期保留 `Download/Documents/tencent`、20000 条目/8s 预算在真实容量下的截断表现与扫描耗时、图标懒加载 LRU 内存、设置二级页与崩溃日志导出落盘、Tab 切换无动画且保留滚动、桌面自适应图标（新 v0 光晕版）实机显示。

### 8.9.7 判定与清理（最终）

**最终智能路由判定：`NoOne`** —— 初判 Engineer（D-R3-1 功能缺陷 + D-R3-2 交付产物缺陷）→ 两项均已真实修复并由 QA 独立复验；并行扫描竞态、死字段、扫描漏扫风险（媒体目录 / 条目上限 / 超时 / 符号链接判定）全部落实；构建可复现（APK 与交付件逐字节一致）；48 项单测全绿；图标 v0 光晕版资产与 APK 内资源一致。

清理：已删除临时 `local.properties`、`app/build`、`core/build`、`.gradle`、`.kotlin`；保留 `/workspace/AppLens/AppLens-debug.apk`（9,751,838 bytes，SHA-256 `bece5342…9cef6`，与本次 clean 重编产物一致）。

---

# 9. R4 回归（阴影改真实模糊 + 版本号 1.0.4）

| 项 | 内容 |
|---|---|
| 改动范围 | `SmartisanGroupRow.kt`（阴影重写）、`AppListScreen.kt:drawBottomOnlyShadow`、`SmartisanTokens.kt`（清旧令牌 + `ListBottomPadding=16dp`）、`AppListScreen.kt:497` / `AppDetailScreen.kt:124`（去重复 padding）、`app/build.gradle.kts:15-16`（versionCode 4 / versionName 1.0.4） |
| 构建 | `clean :core:test assembleDebug --no-daemon --rerun-tasks` → **BUILD SUCCESSFUL in 37s，43 tasks（41 executed / 2 up-to-date）** |
| 测试 | **48 项 / 0 失败 / 0 错误 / 0 跳过**（7 个 XML，无回归） |
| APK | `AppLens-debug.apk` **9,751,842 bytes**，SHA-256 `9dbe625f926a31d9d95a08f4afa1e442e01c7af2d359dbc446bf43341d0455d2`，**与 QA clean 重编产物逐字节一致**；`aapt2` → `versionCode='4' versionName='1.0.4'` |
| **R4 智能路由判定** | **`NoOne`** —— 阴影实现合格、无残留旧实现、无阻塞缺陷 |

## 9.1 阴影实现复核（关键行号）

| 要求 | 证据（`app/src/main/kotlin/com/applens/ui/components/SmartisanGroupRow.kt`） | 结论 |
|---|---|---|
| 删除 `*_SHADOW_LAYERS` 与循环 `drawRoundRect` | `grep -rn '_SHADOW_LAYERS\|BOTTOM_SHADOW\|TOP_SHADOW\|SIDE_SHADOW' app/src/main/kotlin` → **0 hits**；文件内仅剩语义化参数常量（:41-48：`SHADOW_BOTTOM_BLUR_DP=10f`、`SHIFT=5f`、`CLIP=14f`、`MAX_ALPHA=0.08f`、`SHADOW_TOP_BLUR_DP=3f`、`SHIFT=1f`、`CLIP=3f`、`MAX_ALPHA=0.022f`），无任何层级循环 | 通过 |
| `drawGroupShadow` 用 `BlurMaskFilter` | :122 `maskFilter = BlurMaskFilter(blur, BlurMaskFilter.Blur.NORMAL)`（底部）、:136 同上（顶部） | 通过 |
| `MIDDLE` 直接 return | :107 `if (position == GroupPosition.MIDDLE) return` —— 组中行零阴影 | 通过 |
| 底部只 clip 到卡片底边以下 | :125 `canvas.clipRect(-spill, h, w + spill, h + band)`，范围 `[h, h+14dp]`，**不覆盖上一行** | 通过 |
| 顶部只 clip 到上缘以上 | :139 `canvas.clipRect(-spill, -band, w + spill, 0f)`，范围 `[-3dp, 0]`，**不污染上一组** | 通过 |
| 颜色取自 `tokens.shadow`，无硬编码 | :83 传入 `tokens.shadow`；:121 / :135 `shadow.copy(alpha = minOf(shadow.alpha, …))` —— 只夹紧 alpha 上限，不改色值 | 通过 |
| API < 28 早退不崩 | :109 `if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return`（26–27 硬件画布不支持 `BlurMaskFilter`，避免退化成硬边灰块；`:108` 注释已说明，0.5dp 轮廓仍在） | 通过 |
| 圆角 / 轮廓 / clip 保留 | :71-76 `RoundedCornerShape` 仅组首/组尾 10dp；:85 `.clip(shape)`；:86 `.background(tokens.card)`；:87-94 `drawGroupBorder`（0.5dp `tokens.border`，只描外轮廓） | 通过 |

**`AppListScreen.kt` 排序浮层阴影**（:357-374）：旧 10 层循环已删除，改 `BlurMaskFilter(8dp)` + 形状下移 4dp + `clipRect(-spill, size.height, w+spill, size.height+band)` 仅底部可见，`Build.VERSION.SDK_INT < P` 时 `return@drawBehind` 早退，颜色取 `shadow.copy(alpha = minOf(shadow.alpha, 0.08f))`。**通过**

**令牌与间距清理**

- `grep -rn 'GroupShadow' app/src/main/kotlin` → 仅剩方法名 `drawGroupShadow` 2 处，**旧令牌 `GroupShadowTop/Bottom/Side` 已删除且无悬挂引用**；`SmartisanTokens.kt:130` `ListBottomPadding = 16.dp`，被 `AppListScreen.kt:251`、`SettingsAboutScreen.kt:142` 引用（2 处）。
- `AppListScreen.kt:493-497` archive-toolbar 行 `.padding(start = 18.dp, end = 18.dp, top = 4.dp)` —— **无 bottom**（注释说明后续组标题自带 top=7dp）。
- `AppDetailScreen.kt:121-125` 导出消息 `Modifier.padding(start = 18.dp, end = 18.dp, top = 8.dp)` —— **无 bottom**。

## 9.2 构建与测试（实跑）

```bash
cd /workspace/AppLens
printf 'sdk.dir=/tmp/android-sdk\n' > local.properties      # 验证后已删除
export ANDROID_HOME=/tmp/android-sdk GRADLE_USER_HOME=/tmp/applens-gradle
./gradlew clean :core:test assembleDebug --no-daemon --rerun-tasks
```

```
> Task :app:compileDebugKotlin        # 仅 3 条既有 quadraticBezierTo 弃用警告
> Task :app:packageDebug
> Task :app:assembleDebug

BUILD SUCCESSFUL in 37s
43 actionable tasks: 41 executed, 2 up-to-date
```

XML 报告：SignatureParserTest 6 / ImageFormatEncoderTest 4 / ResamplerTest 6 / UnsharpMaskTest 4 / AcceptanceVerificationTest 18 / AppSortingTest 5 / BitmapVectorTracerTest 5 = **48 / 0 / 0 / 0**。

## 9.3 APK 核验

| 项 | 值 |
|---|---|
| 文件 | `app/build/outputs/apk/debug/app-debug.apk`，与 `/workspace/AppLens/AppLens-debug.apk` **逐字节一致** |
| 大小 | **9,751,842 bytes** |
| SHA-256 | `9dbe625f926a31d9d95a08f4afa1e442e01c7af2d359dbc446bf43341d0455d2` |
| `aapt2 dump badging` | `com.applens` / **versionCode='4' versionName='1.0.4'** / minSdk 26 / targetSdk 35 / `QUERY_ALL_PACKAGES` |
| zip 结构 | 本地文件头 **149 个、空名条目 0**；`unzip -t` 无错误；`apksigner verify -v` → `Verifies`（v2=true） |

附带静态抽查（未回归）：MaterialTheme/material3/Monet **0**；`:core` android import **0**；`BarShadowHeight|verticalGradient` **0**；`R.string` refs=222/defs=230 **悬空 0**。

## 9.4 非阻塞观察

1. `drawGroupShadow` 每次绘制都 `new Paint(...)` + `RectF(...)`（:120-126、:134-140），滚动时每行每帧一次分配；可 `remember` 缓存 `Paint`/`RectF` 复用（非阻塞，现代设备影响很小）。
2. API 26–27 完全不画阴影（仅 0.5dp 轮廓），属已知取舍，需在真机（若仍有 Android 8/9 用户）确认视觉可接受。
3. `SHADOW_BOTTOM_MAX_ALPHA = 0.08f` 对日间 `tokens.shadow`(0x14≈0.078) 近似原值、对夜间(0x55≈0.333) 起封顶作用 —— 夜间阴影强度不再随主题 token 变化，属设计取舍，如需夜间更重可改用比例系数。

## 9.5 仍待真机验证（本次未验证，不得视为通过）

真实 `BlurMaskFilter` 阴影在硬件加速画布上的观感（底部近端是否约 6%、14dp 处是否收敛到不可见、组间是否出现灰带、横向是否在屏幕边缘被自然裁切而非硬切）；夜间模式下封顶 alpha 后的可见度；API 26–27 无阴影时的观感；滚动时每行 Paint 分配是否引起掉帧。

其余 R3 真机项（§8.7：沉浸状态栏/手势条、长按气泡手感、`MANAGE_EXTERNAL_STORAGE` 授权与自动重扫、扫描性能、图标 LRU、Tab 无动画、桌面图标显示等）本次同样**未验证**。

## 9.6 判定与清理

**R4 智能路由判定：`NoOne`** — 阴影已从层叠矩形改为真实 `BlurMaskFilter` 模糊（旧 `*_SHADOW_LAYERS` 与循环彻底删除），裁剪方向正确（底部只露底边以下、顶部只露上缘以上、MIDDLE 不画）、颜色来自 `tokens.shadow`、API<28 早退不崩、圆角/轮廓/clip 保留；排序浮层阴影同步改造；旧令牌与两处重复 padding 已清理；48 项单测与 clean 构建通过；APK 与交付件逐字节一致且版本号 1.0.4(4)。

清理：已删除临时 `local.properties`、`app/build`、`core/build`、`.gradle`、`.kotlin`；保留 `/workspace/AppLens/AppLens-debug.apk`（9,751,842 bytes，SHA-256 `9dbe625f…455d2`）。

---

# 10. R5 回归（文案 / 行对齐 / 阴影 RPC 裁剪 / 弹层滚动 / Material 图标，版本 1.0.5）

| 项 | 内容 |
|---|---|
| 改动范围 | `strings.xml`（`nav_apps`）、`SmartisanListRow.kt`（value 限宽）、`SmartisanGroupRow.kt` + `AppListScreen.drawBottomOnlyShadow`（clip 上边界改 0f）、`SmartisanAnimatedSheet.kt`（decorFitsSystemWindows + 高度上限 + 滚动）、`SmartisanIconVectors.kt`（26 个 Material 官方 path） |
| 构建 | `clean :core:test assembleDebug --no-daemon --rerun-tasks` → **BUILD SUCCESSFUL in 36s，43/43 tasks executed** |
| 测试 | **48 项 / 0 失败 / 0 错误 / 0 跳过**（7 个 XML，无回归） |
| APK | `AppLens-debug.apk` **9,751,850 bytes**，SHA-256 `db604b907d9ba60f87af0966d04a5d65167e30b806efc6745e65f5681fb997ac`，**与 QA clean 重编产物逐字节一致**；`versionCode='5'`、`versionName='1.0.5'` |
| **R5 智能路由判定** | **`NoOne`** —— 5 项修复全部落实且构建可复现；仅 1 项非阻塞观察（`WARNING` 图标为旧版 revision 路径，形状正确） |

## 10.1 文案（`strings.xml`）

- `strings.xml:6` `<string name="nav_apps">应用列表</string>`；`nav_workbench`=「图标工作台」、`nav_settings`=「设置」。
- 底栏三个 Tab 仅由 `nav_apps / nav_workbench / nav_settings` 驱动（`AppLensNavHost.kt:156-158` 三个 `BottomTabItem`），全库 `grep -nE 'name="nav_[a-z_]+"'` 只有这 3 条 —— **无其它指代「应用」的 Tab 文案残留**（`list_title`=「应用洞察」为列表页标题，不参与 Tab）。
- 包内实测：`aapt2 dump resources` → `string/nav_apps () "应用列表"`。**通过**

## 10.2 行对齐（`SmartisanListRow.kt`）

- 结构改为 `BoxWithConstraints`（:97-112）取行内容可用宽度 → `Row` 内：`leading` → `Column(Modifier.weight(1f))`（label，:126）→ `Spacer(8dp)` → `BasicText(value, Modifier.widthIn(max = valueMaxWidth), textAlign = TextAlign.End)`（:150-163）→ `Spacer(6dp)` → `trailing`（:165-168）。
- `valueMaxWidth = maxWidth * 0.58f`（:113 + 常量 :184）—— 由于 label 列 `weight(1f)` 吃掉全部剩余空间，**短值也被推到右边缘**，长值（≤58%）在自身宽度内右对齐换行，不会把 label 挤到 0：最坏情形（360dp 屏、带 48dp 图标 + 10dp chevron）label 仍余约 56dp；320dp 屏约 39dp。**通过**
- 三处落地：
  - **设置页**（`SettingsAboutScreen.kt:241-263`）：`labelSize=17sp`、`valueSize=13.5sp`、`valueColor=accent`、`horizontalStart/End=18/8dp`、`trailing`=10dp chevron → 蓝色值贴右，箭头紧随其后。✓
  - **详情页**（`AppDetailScreen.kt` `DetailGroup` → `SmartisanListRow`）：`monoValue=true`、默认 `valueMaxLines=4`，长文本（SHA-256 / intent-filter）在 58% 宽度内右对齐换行。✓
  - **列表页**（`AppListScreen.kt` `InstalledAppRow` / `ArchiveRow`）：`subtitle` + 右侧版本号 12.5sp，右对齐。✓
- **非阻塞观感提示**：详情页多行值采用 `TextAlign.End`，64 位十六进制指纹折成 2 行时两行右边缘对齐、左边缘参差；行内 label 因 `Row(verticalAlignment = CenterVertically)` 会居中于多行块（而非与首行对齐）。属观感取舍，非缺陷；若要更整齐可在详情页对长值改用 `valueMaxLines = 2` + 左对齐，或把长字段改为独占一行的块。

## 10.3 阴影裁剪（`SmartisanGroupRow.kt` / `AppListScreen.drawBottomOnlyShadow`）

| 要求 | 证据 | 结论 |
|---|---|---|
| 底部 clip 改为 `(…, 0f, …, h+band)` | `SmartisanGroupRow.kt:127` `canvas.clipRect(-spill, 0f, w + spill, h + band)`；`AppListScreen.kt:372` `canvas.clipRect(-spill, 0f, size.width + spill, size.height + band)` | 通过 |
| 绘制完整圆角矩形（含圆角） | `SmartisanGroupRow.kt:128` `drawRoundRect(RectF(0f, shift, w, h + shift), corner, corner, paint)`，`corner = rounded.toPx()`（卡片 10dp）；浮层为 8dp 圆角（`AppListScreen.kt:364/373`） | 通过 |
| 顶部只裁 y<0 | `:143` `canvas.clipRect(-spill, -band, w + spill, 0f)` + `drawRoundRect(RectF(0f, -shift, w, h), …)` | 通过 |
| MIDDLE 早退 / API<28 早退 | `:107` `if (position == GroupPosition.MIDDLE) return`；`:109` `if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return`（浮层同样 `:359 return@drawBehind`） | 通过 |
| 颜色取 `tokens.shadow` | `:83` 传入 `tokens.shadow`，`:121/:135` 仅 `copy(alpha = minOf(shadow.alpha, …))` | 通过 |

## 10.4 弹层（`SmartisanAnimatedSheet.kt`）与 5 个调用点

- `DialogProperties(usePlatformDefaultWidth=false, decorFitsSystemWindows=false, dismissOnBackPress=true, dismissOnClickOutside=true)`（:71-76）。
- `BoxWithConstraints(fillMaxSize)` → `maxSheetHeight = maxHeight * 0.86f`（:78-79、常量 :39）；遮罩 `Box(fillMaxSize)` 半透明 + `detectTapGestures { onDismiss() }`（:81-86）；内容 `Column`：`align(BottomCenter)` + 上滑 `offset`（:91）+ 顶部 10dp 圆角 `clip`（:92）+ `background(tokens.card)` + `windowInsetsPadding(navigationBars)`（:94）+ `heightIn(max = maxSheetHeight)`（:95）+ `verticalScroll(rememberScrollState())`（:96）+ 内边距 16/12dp（:97）。
- 动画：`slide 1→0` 与 `scrimAlpha 0→1` 各 300ms，`CubicBezierEasing(0,0,0.58,1)` 近似 `1-(1-t)^2`（:58-67）。
- 5 个调用点内容均可完整显示或滚动（**均为纵向 `Column` 内容，`weight` 只出现在内部 `Row`，不会与 `verticalScroll` 的无限高约束冲突**）：
  1. `AppLensNavHost.kt:268` 帮助弹层（标题 + 正文 + 两段边界 + 关闭按钮）；
  2. `AppDetailScreen.kt:157` 导出 JSON/TXT（两按钮一行）；
  3. `ExportSheet.kt:68` 导出目标（标题 + 说明 + 边界提示 + 4 按钮 2 行 + 关闭）；
  4. `IconWorkbenchScreen.kt:658` SVG 描摹参数（4 组滑块 + 确定）；
  5. `CrashLogDialog.kt:41` 崩溃日志（说明 + 日志文本块 `heightIn(max=180dp).verticalScroll` + 3 按钮）。
  **通过**（真机需确认长内容滚动与手势条避让，见 §10.6）

## 10.5 图标（`SmartisanIconVectors.kt`）

- **结构**：`private val ICON_PATHS: Map<SmartisanIconKind, String>` 共 **26 条**，与 `SmartisanIconKind` 枚举 26 个值**一一对应**（`getValue` 不会抛异常）；`smartisanIconVector` 用 `ImageVector.Builder(defaultWidth=24.dp, defaultHeight=24.dp, viewportWidth=24f, viewportHeight=24f).addPath(PathParser().parsePathString(...).toNodes(), fill = SolidColor(Color.Black))` + `HashMap` 缓存（:48-58）。
- **签名未变**：`SmartisanIcon(kind: SmartisanIconKind, tint: Color, modifier: Modifier)`（`SmartisanControls.kt`），内部改为 `Image(painter = rememberVectorPainter(vector), colorFilter = ColorFilter.tint(tint))`；所有调用点编译通过（build 成功）。
- **手绘残留**：`grep -n 'drawLine|drawArc|drawCircle|quadraticBezierTo|Canvas(' SmartisanControls.kt` 仅剩 `SmartisanSlider` 的轨道/滑块绘制（:289-299），图标手绘块已删净（3 条 `quadraticBezierTo` 弃用警告随即消失）。
- **官方路径抽验（实际联网比对 google/material-design-icons master `materialiconsoutlined/24px.svg`）**：

| 结果 | 数量 | 明细 |
|---|---|---|
| 与官方 outlined 路径**逐字节完全一致** | 21 | SUN(wb_sunny)、MOON(brightness_2)、HELP(help_outline)、BACK(arrow_back)、SHARE(share)、APPS(apps)、IMAGE(image)、SETTINGS(settings)、COPY(content_copy)、SAVE(save)、SEARCH(search)、CLOSE(close)、CHECK(check)、FILTER(filter_list)、SORT(sort)、INFO(info)、FOLDER(folder)、DELETE(delete)、COMPARE(compare)、TUNE(tune)、CHEVRON(chevron_right) |
| 官方路径被官方 SVG 的 `fill="none"` 占位 path 包住，**图标路径本身为逐字子串** | 2 | REFRESH(`navigation/refresh`)、FULLSCREEN(`navigation/fullscreen`) —— 全量比对时因占位 path 多出字符而报 diff，剔除占位后完全一致 |
| 与官方 SVG 内含占位 path 拼接后为**逐字子串** | 2 | EXPORT(`file/file_upload`)、ANDROID(`action/android`) |
| **与当前 master/gstatic 版本有 1 单位差异** | 1 | **WARNING**：仓库里为「外三角描边 + 感叹号」的旧版 outlined 形状 `M12 5.99L19.53 19H4.47L12 5.99M12 2L1 21h22L12 2zm1 14h-2v2h2v-2zm0-6h-2v4h2v-4z`；当前官方 `alert/warning/materialiconsoutlined` 为 `M1 21h22L12 2 1 21zm12-3h-2v-2h2v2zm0-4h-2v-4h2v4z`（实心三角），gstatic outlined v7 为同一轮廓但感叹号竖条长 5 单位、用绝对坐标。**形状语义正确（outlined 三角 + 中空感叹号，绕向构成镂空），非自编臆造路径**，仅感叹号竖条短 1 个单位 |

  → **未发现自编/错误路径**；`WARNING` 属版本 revision 差异（非阻塞，可择机替换为当前官方 path）。

## 10.6 构建 / 测试 / APK（实跑）

```bash
cd /workspace/AppLens
printf 'sdk.dir=/tmp/android-sdk\n' > local.properties      # 验证后已删除
export ANDROID_HOME=/tmp/android-sdk GRADLE_USER_HOME=/tmp/applens-gradle
./gradlew clean :core:test assembleDebug --no-daemon --rerun-tasks
```

```
BUILD SUCCESSFUL in 36s
43 actionable tasks: 43 executed
```

（首次不带 `--rerun-tasks` 命中 FROM-CACHE，已重跑取独立证据。）

- 测试 XML：6+4+6+4+18+5+5 = **48 / 0 / 0 / 0**。
- APK：`app/build/outputs/apk/debug/app-debug.apk` 与 `/workspace/AppLens/AppLens-debug.apk` **SHA-256 相同** `db604b90…fb997ac`，大小 **9,751,850 bytes**；`aapt2` → `versionCode='5' versionName='1.0.5'`；`aapt2 dump resources` → `string/nav_apps () "应用列表"`；本地文件头 149 个、**空名条目 0**；`unzip -t` 无错；`apksigner` v2 通过。

## 10.7 仍待真机验证（本次未验证，不得视为通过）

- 列表行在 320–360dp 窄屏下 label 与 value 的实际宽度分配、右对齐多行值的观感；
- 弹层在真机上的 86% 高度、整屏滚动、遮罩点击关闭、手势条避让（`decorFitsSystemWindows=false` 下不同厂商行为可能有差异）；
- 新版 26 个 Material 图标的实机渲染（尤其是 `WARNING` 与 `EXPORT` 的描边粗细/视觉重量是否与旧手绘版一致）；
- 阴影（R4 BlurMaskFilter）在实机的观感、API 26–27 无阴影表现；
- R3 遗留真机项（沉浸状态栏/手势条、长按气泡手感、`MANAGE_EXTERNAL_STORAGE` 授权与自动重扫、扫描性能、图标 LRU、Tab 无动画、桌面图标显示）。

## 10.8 判定与清理

**R5 智能路由判定：`NoOne`** —— 文案（`nav_apps`=应用列表）、行对齐（value ≤58% 右对齐 + label `weight(1f)` 不塌陷，三处调用落地）、阴影 clip 上边界 0f + 完整圆角矩形、弹层 `decorFitsSystemWindows=false` + 86% 高度上限 + `verticalScroll` + `navigationBars` padding（5 个调用点均无 `Column.weight` 冲突）、26 个图标改为 Material 官方路径（25 项与官方逐字节一致，1 项为旧 revision 形状）全部核实；48 项单测与 clean 构建通过；APK 与交付件逐字节一致、版本 1.0.5(5)。

清理：已删除临时 `local.properties`、`app/build`、`core/build`、`.gradle`、`.kotlin`；保留 `/workspace/AppLens/AppLens-debug.apk`（9,751,850 bytes，SHA-256 `db604b90…fb997ac`）。

---

# 11. R6 回归（列表改版 / 分隔线 / 手势与导航修复 / 工作台选择器，版本 1.0.6，53 tests）

> 验证方式：读源码逐项取证 + 独立 `clean :core:test assembleDebug` 实跑（真实 SDK `/tmp/android-sdk`）；**未修改任何产品代码**；真机行为一律列在 §11.9「未验证」，不计入通过。
> R6 之前各轮结论（`:core` 算法 / 阴影 `BlurMaskFilter` / 弹层 / 26 个 Material 图标 / 导出与崩溃日志）未被本轮改动触碰，仍然有效。

## 11.1 手势：统一走 `combinedClickable`（已核实）

| 检查项 | 证据（文件:行号） | 结论 |
|---|---|---|
| 手写长按探测已彻底删除 | `grep -rn 'awaitSilentLongPress\|awaitFirstDown\|awaitPointerEventScope' app/src/main` → **0 命中**（含注释）；`pointerInput` 全仓仅剩 4 处：`SmartisanAnimatedSheet.kt:85`（遮罩点击关闭）、`SmartisanControls.kt:289`（Slider 拖拽）、`SmartisanControls.kt:299`（Slider 长按气泡）、`SmartisanControls.kt:358`（弹层遮罩点击关闭） | 通过 |
| `IconHintHandle` 不再抢手势 | `IconHint.kt:79-86`：`modifier` 只含 `remember { Modifier.onGloballyPositioned { … } }`（:102-108，只记 anchor 位置/尺寸，**不挂 pointerInput**）；`longClick` 在 `active=false` 时返回 `null`（:85） | 通过 |
| 未注入控制器时不挂空回调 | `IconHint.kt:95-98`：`enabled=false` → `remember { IconHintHandle(Modifier, {}, false) }`，`longClick == null`；`combinedClickable(onLongClick = null)` 合法（等价于普通点击） | 通过 |
| 单击/长按互斥（不再同时触发） | 三处均为 `Modifier.combinedClickable(interactionSource, indication = null, onClick = …, onLongClick = hint.longClick)`：`SmartisanListRow.kt:111-116`、`AppListRow.kt:129-134`、`SmartisanControls.kt:110-115`（`SmartisanIconButton`）与 `:162-167`（`SmartisanButton`）。长按由 Compose 手势仲裁消费，`onClick` 不会再被回调 | 通过（真机手感见 §11.9） |
| `onClick == null` 的行不误触发、不闪蓝 | `SmartisanListRow.kt:89` `interactive = onClick != null \|\| hint.longClick != null`，`:110-117` 仅在 `interactive` 时挂 `combinedClickable`（否则 `Modifier`），`:91` `active = holdPressed && onClick != null` → 只读信息行（`AppDetailScreen.kt:254`、`SettingsAboutScreen.kt:262/305/362` 等）既不响应点击也不变蓝；仅长按复制/气泡的行同样不变蓝 | 通过 |
| icon 按钮长按只弹气泡、不触发 onClick | `SmartisanIconButton`（:102）/`SmartisanButton`（:155）只传 `rememberIconHint(tooltip)`（无业务 `onLongPress`）→ `onTrigger` 仅「轻震 + `controller.show(label, …)`」（`IconHint.kt:112-118`）；气泡在根层 `Popup(focusable=false, dismissOnBackPress=false, dismissOnClickOutside=false)`（`IconHint.kt:155`） | 通过 |
| `combinedClickable` 的 `onClick` 非空参数无语义错用 | `SmartisanListRow` 以 `onClick = { onClick?.invoke() }`（:114）配 `interactive` 门控；`AppListRow` 的 `onClick` 本身为非空必填参数（:107），两处列表行语义均为「可点击」；无「为凑参数传 `{}`」的假点击行 | 通过 |
| `SmartisanSlider` 不与拖拽冲突 | `:283` `hint.modifier` + `:289` `pointerInput(valueRange){ detectDragGestures{…} }` + `:299-301` `pointerInput(valueRange, hint){ detectTapGestures(onLongPress = { hint.longClick?.invoke() }, onTap = …) }` —— 两个独立 `pointerInput`；位移超过 touch slop 后由拖拽消费，tap/长按检测自动取消；长按到达 timeout 时仅在未发生拖拽下触发气泡 | 逻辑通过（**手势仲裁未在真机验证**） |
| `remember` key 不会导致 hint 不更新 | `IconHint.kt:109` `remember(label, onLongPress, controller)` → 主/副指标、ABI 文案变化时句柄随之刷新；锚点 `Modifier` 独立 `remember`（:102）不重建 | 通过（附带观察 P3-3） |

## 11.2 导航（`AppLensNavHost.kt`）

`switchTab`（:180-196）：`hintController?.hide()`（:181）→ `safeTarget` 白名单（:182-186，非法路由收敛到 `apps`）→ `navigate(safeTarget) { popUpTo(START_ROUTE) { inclusive = safeTarget == START_ROUTE; saveState = false }; launchSingleTop = true }`（:190-194），`START_ROUTE = "apps"`（:328）。

四类场景按 `popUpTo` 语义逐项推演（栈形始终收敛为 `[apps]` 或 `[apps, tab]`，不会堆栈膨胀）：

| 场景 | 推演 | 结论 |
|---|---|---|
| `apps` → 点 `apps` | `inclusive=true` 把 `apps` 自身弹空 → `[]`，再压入 `apps` | `[apps]`，不产生重复条目 → 正确 |
| `apps` → `detail` → 点 `workbench` | `popUpTo("apps", inclusive=false)` 弹掉 `detail`，压入 `workbench` | `[apps, workbench]` → 正确（修复了旧实现 `[apps, detail, workbench]` 的残留） |
| `workbench` → 点 `settings` | 弹掉 `workbench`，压入 `settings` | `[apps, settings]` → 正确 |
| `workbench` → 点 `apps` | `inclusive=true` 弹掉 `workbench` + `apps`，压入 `apps` | `[apps]` → 正确；再点 `workbench` 得 `[apps, workbench]` |

- `openWorkbench`（:198-202）：先 `workbenchViewModel.selectApp(packageName, appName, apkPath)` 再 `switchTab("workbench")` → 不会出现「先切到 workbench 空白态再补选」；详情页「提取图标」`onOpenWorkbench`（:242）与列表页（:218）**同一条路径**，无分叉。
- 残留气泡收起：`switchTab` 内 `hintController?.hide()`（:181）+ `LaunchedEffect(route) { hintController?.hide() }`（:157）双重兜底（切 tab、进详情、返回都会触发）。
- `showBottomBar = route == "apps" || route == "workbench" || route == "settings"`（:164）→ 详情页/二级设置页不显示底栏；`selectedTab` 映射（:165-169）与 `tabs`（:159-163）一致；四类 transition 全 `Transition.None`（:209-212）。
- **但**：`saveState = false`，且全仓 `grep restoreState` → **0 命中**（:190-194 只给 `saveState`/`launchSingleTop`）→ 见 §11.8 **D-R6-1**。

## 11.3 工作台选择器（`IconWorkbenchScreen.kt`）

- `pickerVisible = state.packageName == null || showPicker`（:106）→ 未选应用进入即选择器（搜索 + 分段 + 列表），选定即提取：`onPickInstalled`（:136-143）`showPicker=false` + `selectApp(pkg, name, null)`；`onPickArchive`（:144-147）`selectApp(pkg, name, apkPath)`。
- 已选应用编辑器顶部：`SmartisanGroupRow(GroupPosition.SINGLE)` + `SmartisanListRow(label = 应用名, subtitle = 包名, value = workbench_change_app, trailing = CHEVRON, onClick = { showPicker = true }, showDivider = false)`（:163-186）→ 有「更换应用」，点击回到选择器。
- 从详情进入直接编辑态：`LaunchedEffect(state.packageName) { if (state.packageName != null) showPicker = false }`（:107-109）+ `openWorkbench` 先 `selectApp`（§11.2）→ `packageName` 已非空、`showPicker` 默认 false，不闪选择器；更换后重选同一包也能退出选择器。
- `ensureArchivesScanned()`（`AppListViewModel.kt:194-203`）：先刷新 `archivePermissionGranted`（:195-199），再 `if (state.archiveScanned || state.archiveScanning || scanJob?.isActive == true) return`（:201）→ **只在「未扫描且无在途扫描」时触发一次**；触发条件受 `LaunchedEffect(pickerVisible, pickerTab) { if (pickerVisible && pickerTab == 1) … }`（:110-112）约束 → 不打开「安装包」分段就不会触发全盘扫描，重复进入选择器走缓存。
- `WorkbenchPicker`（:755-914）：`SmartisanSectionTitle(workbench_pick_title)`（:787）+ `SmartisanSearchField`（:788-793，按应用名/包名不区分大小写过滤 :767-784）+ `SmartisanSegmentedControl`「已安装/安装包」（:799-807）；已安装行 `SmartisanListRow(value = AppListFormat.abiLabel(primaryAbi), leading = AppIconView, showDivider = position 决定)`（:827-840）；安装包分支：无权限 → `list_archive_permission_required` + `workbench_picker_archive_hint` + 可点 `workbench_go_apps` → `onGoToApps`（:844-868，文案诚实、不谎报「未找到」）；扫描中 → `list_archive_scanning`（:869-876）；空 → `list_archive_not_found`（:877-884）；列表 `value = AppListFormat.versionLabel(versionName)` + `ANDROID` 图标（:885-909）；末尾 `ListBottomPadding`（:911）。全程纯文字列表、无卡片阴影、无动效。**通过**（附带观察 P3-4）

## 11.4 列表行（`AppListRow.kt` / `AppListFormat.kt`）

- 令牌（`SmartisanTokens.kt` `AppRow*` 组）：行高 64dp / 图标 42dp / 水平内边距 12dp / 图标间距 10dp / 名称 15sp / 包名 11.5sp / 主指标 13sp / 副指标 11sp / 指标列 68–76dp。落地：`AppListRow.kt:126` `heightIn(min = AppRowHeight)`、`:138` `size(AppRowIconSize)`、`:135` `padding(horizontal = AppRowHorizontalPadding, vertical = 6.dp)`、`:141` 图标间距、`:149` 名称 15sp、`:162-163` 包名 11.5sp + Monospace、`:170` `widthIn(min = 68.dp, max = 76.dp)`。
- 名称不被挤成 0：`:142` 中间列 `weight(1f)`，`:146` 名称 `weight(1f, fill = false)` + `maxLines = 1` + `Ellipsis`；`:168` 名称列与指标列之间 8dp 硬间隔，右侧指标列固定 68–76dp → 名称最少可获得「整宽 − 图标 52dp − 指标 76dp − 8dp」的宽度。
- 主/副指标随 `sortKey`：`appListMetrics`（`AppListRow.kt:217-234`）—— `KEY_UPDATE` → (日期, 大小)、`KEY_SIZE` → (大小, 版本)、其余（名称）→ (版本, 大小)；缺失值（`versionName == null` / `updateAt == null` / `sizeBytes == null`）统一回落 `common_dash`「—」（:223-228），**不写 0 或空串**。调用点：`AppListScreen.kt:630`（已安装，传 `state.sortKey`）、`:665`（安装包，传 `item.modifiedAt`/`item.sizeBytes`，ABI 经 `produceState` 懒解析 `viewModel.loadArchiveAbi`）。
- ABI 映射（`AppListFormat.abiLabel`）：`arm64-v8a`→「64位 ARM」、`armeabi-v7a`/`armeabi`→「32位 ARM」、`x86_64`→「64位 x86」、`x86`→「32位 x86」，其余返回 `null` → `AppListRow.kt:151` 仅在非 null 时渲染 `AbiBadge`（10sp/4dp 内边距/`accentSoft` 底/`accent` 字，:71-84），无 ABI 不占位。版本号统一 `versionLabel` = `"v$name"`。
- 已完全切到新行：`grep -n SmartisanListRow AppListScreen.kt` → **0 命中**；`AppListRow(` 调用仅 `AppListScreen.kt:632`（`InstalledAppRow` :617-646）与 `:666`（`ArchiveRow` :647-693）+ 定义 `AppListRow.kt:99`。安装包自动扫描 / 排序 / 筛选 / 持久化逻辑未改动。

## 11.5 分隔线

- 通栏（无 start padding）：`AppListRow.kt:199-205` `if (divider) Box(Modifier.fillMaxWidth().height(dims.Divider).background(tokens.divider))`，位于行 `Column` 之外、`SmartisanGroupRow` 之内 → 与卡片等宽；`SmartisanListRow.kt:182-189` 同样 `fillMaxWidth()` 通栏。`divider` 仅在 `TOP`/`MIDDLE` 画（组尾 `BOTTOM`/`SINGLE` 不画）：`AppListRow.kt:117`、`SmartisanListRow` 由 `showDivider` 控制。
- 规格：`SmartisanTokens.kt:124` `Divider = 0.67.dp`，颜色 `tokens.divider`（#F0F0F0，R1 已核）。
- `DividerIndent*` 已删：`grep -rn DividerIndent app/src/main` → **0 命中**；全仓亦无残留引用（编译通过佐证）。

## 11.6 额外自查

| 项 | 结果 |
|---|---|
| `clickable` + hint 组合残留 | 5 处 `.clickable { … }` 全部是「无长按气泡需求」的普通点击（`AppListScreen.kt:460` 重新扫描、`IconWorkbenchScreen.kt:487` 描摹、`:659` 弹层按钮、`:223/:237` 空态跳转、`SmartisanControls.kt:240`）与 `SmartisanBars.kt:168` 分段点击 → 无「clickable + 自绘长按」混用 |
| 新增 6 个字符串全部被引用 | `workbench_pick_title`(:787)、`workbench_picker_installed`(:801)、`workbench_picker_archive`(:802)、`workbench_picker_empty`(:815)、`workbench_picker_archive_hint`(:856)、`workbench_change_app`(:169)，外加 `common_dash`（`AppListRow.kt:223`）→ 均 1+ 处引用 |
| 未引用字符串 | `defs=237 / refs=228`，**无悬空引用**；未引用：`list_app_version_format`（`strings.xml:82`「版本 %1$s」，R6 改用 `versionLabel` 后失引）+ 8 个 R1 起的 `reason_*`（除 `reason_no_signature` 外本就未用）→ 非阻塞，见 P3-1 |
| 版本 | `app/build.gradle.kts:15-16` `versionCode = 6` / `versionName = "1.0.6"`（APK badging 一致，见 §11.7） |
| MaterialTheme / material3 / Monet | `grep -rn 'MaterialTheme\|material3\|Monet' app/src/main/kotlin` → **0 命中** |
| `:core` 零 Android 依赖 | `grep -rn '^import android' core/src/main` → **0 命中**；本轮 `:core` 仅新增 `AppListFormat.kt`（纯 Kotlin，无 `android.*`） |

## 11.7 构建 / 测试 / APK（实跑）

```bash
cd /workspace/AppLens
printf 'sdk.dir=/tmp/android-sdk\n' > local.properties      # 验证后已删除
export ANDROID_HOME=/tmp/android-sdk GRADLE_USER_HOME=/tmp/applens-gradle
./gradlew clean :core:test assembleDebug --no-daemon --rerun-tasks
```

```
BUILD SUCCESSFUL in 42s
43 actionable tasks: 41 executed, 2 up-to-date
```

（无任何 Kotlin 弃用/警告输出。`--rerun-tasks` 绕过 `FROM-CACHE` 取独立证据。）

测试 XML（`core/build/test-results/test/*.xml`）：

| 用例类 | tests | failures | errors | skipped |
|---|---|---|---|---|
| `SignatureParserTest` | 6 | 0 | 0 | 0 |
| `ImageFormatEncoderTest` | 4 | 0 | 0 | 0 |
| `ResamplerTest` | 6 | 0 | 0 | 0 |
| `UnsharpMaskTest` | 4 | 0 | 0 | 0 |
| `AcceptanceVerificationTest`（QA 补漏） | 18 | 0 | 0 | 0 |
| `AppListFormatTest`（R6 新增） | 5 | 0 | 0 | 0 |
| `AppSortingTest` | 5 | 0 | 0 | 0 |
| `BitmapVectorTracerTest` | 5 | 0 | 0 | 0 |
| **合计** | **53** | **0** | **0** | **0** |

APK 核验：

| 项 | 结果 |
|---|---|
| 大小 / SHA-256 | `app-debug.apk` 与 `/workspace/AppLens/AppLens-debug.apk` 均 **9,787,506 bytes**、SHA-256 `6359e654637c7ee64fb2c83bb55acca6c38d54c968a86ad576c2046e57df8443`（逐字节一致） |
| `aapt2 dump badging` | `package: name='com.applens' versionCode='6' versionName='1.0.6'`；`minSdkVersion:'26'`、`targetSdkVersion:'35'`；`launchable-activity: com.applens.MainActivity` |
| 权限 | `QUERY_ALL_PACKAGES`、`READ_EXTERNAL_STORAGE`（`maxSdkVersion='32'`）、`MANAGE_EXTERNAL_STORAGE` |
| zip 完整性 | 本地文件头 149 个、**空名条目 0**；`unzip -t` 无报错 |
| 签名 | `apksigner verify -v` → v2 `true`（debug 签名） |
| 资源抽查 | `aapt2 dump resources` → `string/nav_apps` =「应用列表」、`string/workbench_change_app` 存在 |

## 11.8 发现的问题

### D-R6-1（P2，规格回退：切回 Tab 丢失滚动位置，`saveState = false` / 无 `restoreState`）

- 位置：`app/src/main/kotlin/com/applens/ui/navigation/AppLensNavHost.kt:189-195`。
- 现行实现：`popUpTo(START_ROUTE) { inclusive = safeTarget == "apps"; saveState = false }` + `launchSingleTop = true`；全仓 **无 `restoreState = true`**（grep 0 命中）。
- 与验收基准冲突：`docs/UI-REVAMP-R3.md:146` 明确要求
  `navigate(target) { popUpTo(findStartDestination().id) { saveState = true }; launchSingleTop = true; restoreState = true }`「切回时恢复滚动位置」，且该文档 `:158` 的验收项 7 为「底部 Tab 无过渡动画、**保留滚动位置**」；`docs/UI-REVAMP.md:149` 同款要求。
- 实际后果：`应用列表` 滚到中段 → 点 `设置` → 点回 `应用列表` 时，`safeTarget == "apps"` 走 `inclusive = true` + `saveState = false`，`apps` 的 `NavBackStackEntry` 被销毁重建；`AppListScreen.kt:107` 的 `rememberLazyListState()` 随组合重建 → **列表回到顶部**（工作台/设置同理会丢各自 `rememberScrollState`）。工作台维度同理：编辑态下切到设置再切回，工作台被重建（应用选择状态在 ViewModel 中未丢，但编辑页滚动/弹层等现场丢失）。
- 根因判断（供工程师参考，未改代码）：先前「切 tab 后界面不切换」的根因是 `inclusive = true` + `saveState = true` 把 `[apps, detail]` 整栈存进 `apps` 的 saved state，随后 `restoreState = true` 又把它还原。可保持 `popUpTo` 恒为 **排他**（`inclusive = false`）+ `saveState = true` + `restoreState = true`：`apps` 始终留在栈底不被销毁（其滚动状态天然保留，切回 `apps` 命中 `launchSingleTop` 直接复用原条目）；`detail` 等非 tab 页被排他弹出后不会被还原，仅 tab 之间的 saved state 互相恢复 → 「切 tab 一定切换」与「切回保留滚动位置」可同时满足。
- 说明：本条不阻塞功能可用（不会崩溃、切 tab 行为正确），但它使 R3 已验收的条款退化，故按「源码缺陷」上报。

### P3 非阻塞观察（不改变本轮结论）

- **P3-1 未引用字符串**：`list_app_version_format`（`strings.xml:82`）在 R6 改为 `versionLabel`（`"v…"`）后无任何引用，属残留，建议删除或复用。
- **P3-2 按下态闪烁时长不一致**：`SmartisanListRow.kt:76-86` 用 `ViewConfiguration.getPressedStateDuration()` 做了 `holdPressed` 最小保持（`:73-86`），而 `AppListRow.kt:115` 直接用 `pressed` 驱动蓝底（`:128`）→ 极短的点击在应用列表行上可能「闪不出来」或闪动时长与设置/详情页行不一致；两处都不影响正确性。另：长按期间两行都会保持蓝底直到松手（`combinedClickable` 长按不取消 pressed），如需「长按不变蓝」需另判，当前与 R5 行为一致。
- **P3-3 `remember` key 用 lambda**：`IconHint.kt:109` 以 `onLongPress` 作 key，调用点（`AppListRow.kt:116`、`SmartisanListRow.kt:88`、`AppListScreen.kt:632/666` 的 lambda 实参）每次重组都可能产生新实例 → 句柄每次重组重建（行为正确、无锚点丢失，仅多一次小对象分配）。可用 `rememberUpdatedState` 消掉。
- **P3-4 权限状态变化后的选择器缓存**：`ensureArchivesScanned()`（`AppListViewModel.kt:194-203`）在 `archiveScanned == true` 时早退，且**不比对** `granted` 是否由 false 变 true；而无权限时 `scanArchives(includeExternal = false)` 仍会把 `archiveScanned` 置 true（:224）。正常路径（点「去应用列表选择」→ 安装包页 `onArchiveTabEntered()` 无条件重扫，`AppListScreen.kt:129/134-135`）不受影响；极端路径（用户在系统设置里单独授予「所有文件访问」后直接回到工作台选「安装包」）可能显示「未找到安装包」而不重扫。建议 `ensureArchivesScanned()` 在 `granted` 由 false→true 时强制重扫。
- **P3-5 安装包版本为空**：`IconWorkbenchScreen.kt:891` `AppListFormat.versionLabel(item.versionName)` 在 `versionName == null` 时返回 `null` → 该行右侧空（应用列表走 `appListMetrics` 会回落「—」）。当前解析器一般给出非空版本，属边角不一致。
- **历史遗留**：`SmartisanIconVectors.kt` 的 `WARNING` 仍为旧 revision 形状（R5 §10.5 已记录），非本轮引入。

## 11.9 仍待真机验证（本次未验证，不得视为通过）

- `combinedClickable` 在真机上的长按阈值（约 500ms）与既有气泡触感是否与 R3「400ms」的观感一致（R3 手写 400ms 已移除，改用系统阈值）；
- 应用列表行 64dp 行高 + 42dp 图标 + 76dp 指标列在 320–360dp 窄屏下名称截断与 ABI 徽章挤压情况（含超长中文名）；
- `AppListRow` 蓝底闪烁观感（P3-2）与长按期间保持蓝底的观感；
- 工作台选择器在真机上的滚动性能（应用数 200+ / 安装包数 300+）、`ensureArchivesScanned()` 全盘扫描耗时与进度可见性；
- `SmartisanSlider` 拖拽与长按气泡在真机上的手势仲裁（本次仅逻辑推演）；
- 从详情页「提取图标」进入工作台的转场观感（四类 transition `None`，`selectApp` 与导航同帧）；
- 首屏 cold start 的 `MANAGE_EXTERNAL_STORAGE` 授权流程、返回键行为（含 `[apps, tab]` 栈下的返回退出顺序）；
- R3/R4/R5 遗留真机项（沉浸状态栏/手势条、阴影观感与 API 26–27 无阴影、弹层 86% 高度与手势条避让、图标渲染、Tab 无动画、桌面图标）。

## 11.10 判定与清理

**R6 智能路由判定：`Engineer`** —— 手势（`pointerInput`/`awaitSilentLongPress` 全删、5 处 `combinedClickable` 统一仲裁、不可点击行不误触发不闪蓝、Slider 双 `pointerInput` 分工）、导航（`switchTab` 四场景栈形推演全部正确、`openWorkbench` 先 `selectApp` 后切 tab、详情「提取图标」同路径、双处 `hintController.hide()`、`showBottomBar` 仅三个 tab 显示）、工作台选择器（未选即 picker、已选有「更换应用」、`ensureArchivesScanned()` 仅「未扫且未在扫」时触发、无权限文案诚实且可跳转）、列表行与 `AppListFormat`（尺寸令牌、主副指标随 sortKey、「—」回落、ABI 映射与徽章、名称不塌陷、已完全切离 `SmartisanListRow`）、分隔线（通栏 `fillMaxWidth`、`Divider = 0.67.dp`、`DividerIndent*` 已删）全部核实；53/53 单测与 `clean assembleDebug` 通过；APK 9,787,506 bytes / SHA-256 `6359e654…df8443` / 1.0.6(6)，与交付件逐字节一致。**唯一阻断项：D-R6-1（`saveState = false` 且无 `restoreState`，切回 Tab 丢失滚动位置，违反 `UI-REVAMP-R3.md:146/158`）**，其余 5 项为 P3 非阻塞观察。

清理：已删除临时 `local.properties`、`app/build`、`core/build`、`.gradle`、`.kotlin`；保留 `/workspace/AppLens/AppLens-debug.apk`（9,787,506 bytes，SHA-256 `6359e654637c7ee64fb2c83bb55acca6c38d54c968a86ad576c2046e57df8443`）。

> 后续：D-R6-1 已在 R6.1（1.0.7）修复并闭环，见 **§12**。

---

# 12. R6.1 回归（D-R6-1 修复，版本 1.0.7）

> 验证方式：读改动源码 + 独立 `clean :core:test assembleDebug` 实跑；**未修改任何产品代码**；静态可核项全部核实，运行时滚动恢复仍属真机项（§12.4）。

## 12.1 导航修复（`AppLensNavHost.kt`）

现行实现（:180-200）：

```kotlin
fun switchTab(target: String) {
    hintController?.hide()
    val safeTarget = when (target) { "workbench" -> "workbench"; "settings" -> "settings"; else -> "apps" }
    navController.navigate(safeTarget) {
        popUpTo(START_ROUTE) { inclusive = false; saveState = true }   // :193-196
        launchSingleTop = true                                          // :197
        restoreState = true                                             // :198
    }
}
```

- 与验收基准 `docs/UI-REVAMP-R3.md:146` 要求的 `popUpTo(start){saveState=true} + launchSingleTop + restoreState=true` **一致**（此处 `popUpTo(START_ROUTE)` 与 `findStartDestination().id` 等价：`START_ROUTE = "apps"` :328 且即 `startDestination` :211）；`saveState = false` 的旧写法已消失（:194 `inclusive = false`、:195 `saveState = true`）。
- `openWorkbench`（:202-206）保持 **先 `selectApp` 再 `switchTab("workbench")`**，未回退。
- `hintController?.hide()`（:181）与 `LaunchedEffect(route){ hintController?.hide() }`（:157）保留。

六个场景逐项推演（`saveState` 以 destination id 维度保存被弹出条目的 state，`restoreState` 以**目标 destination id** 恢复，故 detail 的状态不会串到 tab 上）：

| 场景 | 推演 | 结论 |
|---|---|---|
| `apps` → 点 `apps` | 排他 `popUpTo` 无条目可弹；`launchSingleTop` 复用栈顶同一个 `apps` 条目；`restoreState` 查 `apps` 的 saved state（不存在）→ no-op | 栈 `[apps]`，**条目未被销毁 → `rememberLazyListState` 保留** → 正确 |
| `apps` → `detail` → 点 `workbench` | 排他弹出 `detail`（其 state 存到 `detail` 的 id 下）；`apps` 留在栈底未被销毁；`restoreState` 恢复 `workbench` 的 saved state（首次为无） | `[apps, workbench]`，`apps` 滚动保留，不会残留 `detail` → 正确 |
| `workbench` → 点 `settings` | 弹出 `workbench`（state 存入 `workbench` id）；恢复 `settings` 的 saved state | `[apps, settings]` →（tab 间互切均保留各自现场）正确 |
| `settings` → 点 `workbench`（回切） | 弹出 `settings`；`restoreState` 取 `workbench` 的 saved state → 还原上次的 `workbench` 条目（含 `rememberSaveable` 滚动/分段） | `[apps, workbench]`，**滚动位置恢复** → 正确 |
| `workbench` → 点 `apps` | 弹出 `workbench`（存 state）；`apps` 命中 `launchSingleTop` 复用原条目 | `[apps]`，`apps` 滚动保留 → 正确 |
| `detail` → 点 `apps`（本轮新增核实） | 弹出 `detail`（存 state）；`apps` 复用原条目 | `[apps]` → 正确 |

- **旧「切 tab 不切换」根因已消除**：该 bug 源于 `inclusive = true` + `saveState = true` 把 `[apps, detail]` 整栈挂在 `apps` 的 id 下、随后 `restoreState` 又还原出 `detail`；现在 `apps` **永不被弹出**（`inclusive = false`），不存在 `apps` 的 saved state，`restoreState` 对 `apps` 恒为 no-op，`detail` 只可能被恢复成 `detail`（而 `openDetail`（:171-178）的 `navigate(route)` **未传 `restoreState`**，默认 false → 不会误恢复旧 detail）。
- 观察（非阻塞）：`detail` 的 saved state 会留在 `backStackStates` 里直到被覆盖/清理（每次进入新 detail 再弹出时覆盖同一 key，不增长）；若将来有人给 `openDetail` 加 `restoreState = true`，会还原出旧 detail 现场，建议加注释。
- `showBottomBar`（:164）、`selectedTab`（:165-169）、四类 transition `None`（:213-216）与 R6 一致未动。

## 12.2 P3-1 / P3-2 清理核查

| 项 | 证据 | 结论 |
|---|---|---|
| `list_app_version_format` 已删 | `res/values/strings.xml` 全文 **0 命中**；`grep -rn list_app_version_format app/src` → **0 命中**；APK `aapt2 dump resources \| grep -c list_app_version_format` → **0** | 通过 |
| 字符串引用一致性 | `defs=236 / refs=228`，**无悬空引用**；未引用仅剩 8 个 R1 起的 `reason_*`（`reason_no_signature` 在用）——与 R1 结论一致，非本轮回归 | 通过 |
| `AppListRow` 最小按下保持 | `AppListRow.kt:121-132`：`var holdPressed by remember { mutableStateOf(false) }`、`minPressedMs = ViewConfiguration.getPressedStateDuration().toLong()`（:123）、`LaunchedEffect(pressed)`（:124-131，松手后 `delay(minPressedMs)` 再复位）、`val active = holdPressed`（:132）——与 `SmartisanListRow.kt:76-91` 同构 | 通过 |
| `active` 覆盖底色/文字/徽章 | 底色 `:145` `background(if (active) tokens.accent else Color.Transparent)`；标题 `:135` `titleColor = if (active) onAccent else listTitle`；副标题 `:136` `subColor = if (active) onAccent.copy(alpha=0.85f) else listSubtitle`；徽章 `:170` `AbiBadge(label, active = active)`（`AbiBadge` 内 `:83` 白 24% 底、`:89` `onAccent` 字） | 通过（观感待真机） |
| 其它 P3 未被触碰 | `ensureArchivesScanned()`（`AppListViewModel.kt:194-203`）、`IconHint.kt:109` 的 `remember` key、`IconWorkbenchScreen.kt:891` 版本空值、`WARNING` 图标均保持 R6 状态 → 仍为**非阻塞观察**，不计入本轮阻断 | 记录 |

## 12.3 构建 / 测试 / APK（实跑）

```bash
cd /workspace/AppLens
printf 'sdk.dir=/tmp/android-sdk\n' > local.properties      # 验证后已删除
export ANDROID_HOME=/tmp/android-sdk GRADLE_USER_HOME=/tmp/applens-gradle
./gradlew clean :core:test assembleDebug --no-daemon --rerun-tasks
```

```
BUILD SUCCESSFUL in 36s
43 actionable tasks: 41 executed, 2 up-to-date
```

- 测试 XML：6 + 4 + 6 + 4 + 18 + 5 + 5 + 5 = **53 / 0 / 0 / 0**（`SignatureParserTest 6`、`ImageFormatEncoderTest 4`、`ResamplerTest 6`、`UnsharpMaskTest 4`、`AcceptanceVerificationTest 18`、`AppListFormatTest 5`、`AppSortingTest 5`、`BitmapVectorTracerTest 5`）。
- 编译警告：`./gradlew :app:compileDebugKotlin --rerun-tasks` 输出无 `w:` / warning / deprecat 行 → **0 警告**。
- APK：`app/build/outputs/apk/debug/app-debug.apk` 与 `/workspace/AppLens/AppLens-debug.apk` 均 **9,787,094 bytes**、SHA-256 `74a7ec1096f6f4231e6fa710127e243771e3dbb09cb2266636a407f44063462d`（**逐字节一致**）。
- `aapt2 dump badging`：`package: name='com.applens' versionCode='7' versionName='1.0.7'`、`minSdkVersion:'26'`、`targetSdkVersion:'35'`、`launchable-activity: com.applens.MainActivity`（label「应用洞察 AppLens」）。
- 权限：`QUERY_ALL_PACKAGES`、`READ_EXTERNAL_STORAGE (maxSdkVersion='32')`、`MANAGE_EXTERNAL_STORAGE`、`com.applens.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` —— 与 R6 一致。
- zip：149 条目、本地文件头 149 个、**空名条目 0**、`unzip -t` 通过；`apksigner verify -v` → `Verifies`、v2 `true`。
- 资源抽查：`aapt2 dump resources` 中 `list_app_version_format` **0 条**（已随字符串删除）。

## 12.4 判定与清理

**最终智能路由判定：`NoOne`** —— D-R6-1 已按建议修复且写入正确：`popUpTo(START_ROUTE){ inclusive = false; saveState = true }` + `launchSingleTop` + `restoreState = true`（:193-198），`apps` 不再被弹出（`apps` 条目与其 `rememberLazyListState` 天然保留），tab 间互切靠 `saveState`/`restoreState` 恢复现场，`detail` 不会串栈（`openDetail` 不带 `restoreState`）；`openWorkbench` 仍先 `selectApp` 再 `switchTab`；`list_app_version_format` 已从源码与 APK 资源中消失（`defs=236/refs=228` 无悬空）；`AppListRow` 已补 `ViewConfiguration.getPressedStateDuration()` 最小按下保持并由 `active` 统一驱动底色/标题/副标题/ABI 徽章；53/53 单测、0 编译警告、`clean assembleDebug` 通过；APK 9,787,094 bytes / 1.0.7(7) / SHA-256 `74a7ec10…462d`，与交付件逐字节一致。剩余 4 项 P3 观察（§12.2 末行）不阻塞交付。

**仍待真机验证（本次未验证，不得视为通过）**：切 tab 往返后的**实际滚动位置恢复**与「回退键 → 退出应用/返回上一级」在 `[apps, tab]` 栈下的行为；tab 间快速连点时的 saved-state 恢复观感；`AppListRow` 最小按下态蓝底的闪烁观感与长按期间保持蓝底；R6 §11.9 所列全部真机项（`combinedClickable` 长按阈值/触感、窄屏 64dp 行截断、Slider 手势仲裁、选择器长列表性能与全盘扫描耗时、沉浸/阴影/弹层/图标渲染/桌面图标）。

清理：已删除临时 `local.properties`、`app/build`、`core/build`、`build`、`.gradle`、`.kotlin`；保留 `/workspace/AppLens/AppLens-debug.apk`（9,787,094 bytes，SHA-256 `74a7ec1096f6f4231e6fa710127e243771e3dbb09cb2266636a407f44063462d`）。

> 后续：R7（1.1.0 build 8）见 **§13**。

---

# 13. R7 回归（A：界面 / 交互 / 弹窗 / 权限说明；B：关于页 / 更新模块；版本 1.1.0 build 8）

> 验证方式：读源码逐项静态取证 + 独立 `clean :core:test :app:testDebugUnitTest assembleDebug` 实跑；**未修改任何产品代码**；真机项列在 §13.5，**未验证**。

## 13.1 构建 / 测试 / APK（实跑）

```bash
cd /workspace/AppLens
printf 'sdk.dir=/tmp/android-sdk\n' > local.properties      # 验证后已删除
export ANDROID_HOME=/tmp/android-sdk GRADLE_USER_HOME=/tmp/applens-gradle
./gradlew clean :core:test :app:testDebugUnitTest assembleDebug --no-daemon --rerun-tasks
```

```
BUILD SUCCESSFUL in 39s
49 actionable tasks: 47 executed, 2 up-to-date
```

| 模块 | 测试类 | tests | failures | errors | skipped |
|---|---|---|---|---|---|
| `:core:test`（59） | `SignatureParserTest` | 6 | 0 | 0 | 0 |
| | `ImageFormatEncoderTest` | 4 | 0 | 0 | 0 |
| | `ResamplerTest` | 6 | 0 | 0 | 0 |
| | `UnsharpMaskTest` | 4 | 0 | 0 | 0 |
| | `AcceptanceVerificationTest`（QA 补漏） | 18 | 0 | 0 | 0 |
| | `AppListFormatTest` | 5 | 0 | 0 | 0 |
| | `AppSortingTest` | 5 | 0 | 0 | 0 |
| | `PermissionGlossaryTest`（R7 新） | 2 | 0 | 0 | 0 |
| | `UpdateVersionTest`（R7 新） | 4 | 0 | 0 | 0 |
| | `BitmapVectorTracerTest` | 5 | 0 | 0 | 0 |
| `:app:testDebugUnitTest`（2） | `VersionHighlightsContractTest`（R7 新） | 2 | 0 | 0 | 0 |
| **合计** | | **61 / 0 / 0 / 0** | | | |

- 编译警告：`:app:compileDebugKotlin :app:compileDebugUnitTestKotlin --rerun-tasks` 输出无 `w:` / warning / deprecat 行 → **0 警告**。
- 新增单测真实存在且断言有效：`PermissionGlossaryTest` 断言 `entries.size >= 60` + 唯一性 + `android.permission.` 前缀 + 非空 + 级别枚举 + 短名补前缀 + 自定义权限/空白返回 null；`UpdateVersionTest` 覆盖 `v` 前缀/`+build`/非法 tag、数字段比较、正式版 > 同核心预发布、`beta.10 > beta.2`、`toString`；`VersionHighlightsContractTest` 断言 `VersionHighlights.version == BuildConfig.VERSION_NAME` 且 changes/acceptance/buildDate 非空（真实挂到 BuildConfig，不是自证）。

APK 核验：

| 项 | 结果 |
|---|---|
| 大小 / SHA-256 | `app/build/outputs/apk/debug/app-debug.apk` 与 `/workspace/AppLens/AppLens-debug.apk` 均 **9,910,813 bytes**、SHA-256 `8dce71b1ab1309453a1d72a1459badc214c04402f46a59f0dfb9a5b8c6191352`（**逐字节一致**） |
| `aapt2 dump badging` | `com.applens versionCode='8' versionName='1.1.0'`、minSdk 26、targetSdk 35、`application-label:'应用洞察'`（全部 locale 同为 应用洞察）、`launchable-activity com.applens.MainActivity` |
| 权限（全部） | `QUERY_ALL_PACKAGES`、`READ_EXTERNAL_STORAGE(maxSdkVersion='32')`、`MANAGE_EXTERNAL_STORAGE`、**`INTERNET`**、**`REQUEST_INSTALL_PACKAGES`**、`com.applens.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`（系统注入）→ **无其它新增异常权限** |
| zip | 150 条目、本地文件头 150 个、**空名条目 0**、`unzip -t` 通过 |
| 签名 | `apksigner verify -v` → `Verifies`、v2 = true |

## 13.2 R7-A 静态取证

### 13.2.1 更名与可见 "AppLens" 残留

- 文案：`app_name`=「应用洞察」、`nav_apps`=「应用洞察」、`nav_workbench`=「图标工作台」、`nav_settings`=「设置与关于」、`list_title`=「应用洞察」、`workbench_title`=「图标工作台」、`settings_title`=「设置与关于」 ✓。
- 全仓可见 "AppLens" 仅为**合理处**：`update_value_github`=「ODDSTEP/AppLens」（仓库名）、`crash_export`=「导出到 Download/AppLens/」（目录名）、`AppListScreen`/导出文件名 `AppLens-<pkg>.json/.txt`、icon 导出基名 `AppLens-…-512`、导出目录 `Pictures/AppLens/`、`ClipData` 标签、`User-Agent`/仓库 URL/缓存文件名。**一处设计不一致（P3-7）**：导出 TXT 内容首行 `AppDetailViewModel.kt:216` 仍写 `"AppLens 应用信息"`（用户可见的导出正文未随更名）。
- 历史文案残留（P3-4）：`workbench_go_apps`「去应用列表选择」、`workbench_no_target`「请先在应用列表中选择一个应用」、`workbench_picker_archive_hint`「可在「应用列表 → 安装包」…」仍指旧 tab 名「应用列表」（现 tab 叫「应用洞察」）。

### 13.2.2 跑马灯（R7-A）

| 检查项 | 证据 | 结论 |
|---|---|---|
| 默认值与持久化 | `SettingsRepository.kt:70-72` `MARQUEE_ENABLED`，`:113-115` 默认 `true`；`:119-121` 写入；`SettingsViewModel.kt:45-49` 暴露/写入 | 通过 |
| 根层注入 | `AppLensNavHost.kt:137/146` `collectAsStateWithLifecycle` + `LocalMarqueeEnabled provides marqueeEnabled`；`SmartisanText.kt:16` 默认 `true` | 通过 |
| `SmartisanText` 行为 | `SmartisanText.kt:31-58`：`useMarquee = marquee && marqueeEnabled && maxLines == 1 && overflow == Ellipsis`；开 → `basicMarquee(iterations=MAX, repeatDelay=1400, initialDelay=600, velocity=40.dp)`（`maxLines=1, softWrap=false, overflow=Clip`）；关或非单行 → 普通 `BasicText`（Ellipsis） | 通过（真机滚动观感未验证） |
| `BasicText(` 残留 | `grep -rn 'BasicText(' app/src/main/kotlin` → **仅 `SmartisanText.kt` 内 2 处**，其余 **0 处**；`SmartisanText(` 调用 104 处 | 通过 |
| 多行正文显式 `marquee=false` | 帮助 `AppLensNavHost.kt:359/365/371`、隐私/边界 `SettingsAboutScreen.kt:578/584/591`、崩溃弹层 `CrashLogDialog.kt:48/54`、导出边界 `ExportSheet.kt:87/92/96`、详情说明行 `AppDetailScreen.kt:529/534`、弹窗正文 220/243/264/271/296/314、`IconWorkbenchScreen.kt:156/693`、`CopyToast.kt:91` | 通过 |

### 13.2.3 顶 / 底栏阴影

- 实现：`AppLensNavHost.kt:322-348` **`Canvas(Modifier.matchParentSize())` 覆盖层**，`Brush.verticalGradient` + `drawRect`；无 `pointerInput` → 不拦截触摸；`matchParentSize` → 不占布局（Column 仍为全部高度）。
- 顶部：`topEdge = topInsetPx + TopBarHeight`（:326），从 `barShadow` 渐隐到透明、高 `BarShadowHeight`（:325）。
- 底部：仅 `if (showBottomBar)`（:336）绘制，`bottomEdge = size.height − navInset − BottomBarHeight`，从透明渐隐到 `barShadow`（:338-346）。
- 数值：`SmartisanTokens.kt:81/119` `barShadow = 0x22000000`（alpha 34/255 ≈ **0.133**）、`:204` `BarShadowHeight = 14.dp` → **0.13 / 14dp** ✓。
- 旧注释 `SmartisanBars.kt:36-37`「无任何 14dp 阴影带/渐变条」现与实现相反（仅文档过期，P3-9）。

### 13.2.4 应用洞察页（去工作台入口 + 长按复制 + 列表行复制）

- 入口移除：`AppDetailScreen.kt` 全文无 `onOpenWorkbench` / `workbench` / `extract_icon` 调用（仅 :166 注释说明已移除）；`AppLensNavHost.kt:275-283` 的 `AppDetailScreen(...)` 不再传 `onOpenWorkbench`；`AppListScreen.kt` 无 `onOpenWorkbench`/`IconWorkbench` 跳转；`grep onOpenWorkbench app/src/main` → 0 命中。**通过**。
- 详情复制：`AppDetailScreen.kt:80` `val copyText = rememberCopyText()`；`DetailGroup`（:236-269）对无显式回调的行统一 `onLongClick = row.onLongClick ?: row.value?.let { v -> { copyText(v) } }`（:263）；权限行 :468-469、组件行 :507-508 各自 `onClick`=弹窗、`onLongClick`=复制**权限名/组件名**；弹窗次要按钮 :179/:187 也复制名字；标题行（heading）无长按。**通过**。
- 列表行复制：`AppListScreen.kt:105` `rememberCopyText()` → `:409` 已安装行长按复制 `packageName`、`:583` 安装包行长按复制 `apkPath` → `AppListRow` `:132/:149` 的 `rememberIconHint(tooltip, onLongClick)` + `combinedClickable(onLongClick = hint.longClick)`。**通过**（复制路径 vs 包名的取舍见 P3-8）。
- `CopyToast`：`CopyToast.kt:34-47` 控制器 + `rememberCopyText()`（写剪贴板 + `copy_toast_format`「已复制：%1$s」，>24 字符截断加「…」）；`CopyToastHost`（:63-100）根层 overlay、`remember(seq) Animatable`、1.5s 显示 + 180ms 淡入淡出、`marquee=false`、无 `pointerInput`；根层顺序 `AppLensNavHost.kt:158-160` 气泡 → toast → SheetHost。**通过**。

### 13.2.5 顶栏图标尺寸

- 令牌 `SmartisanTokens.kt:227-229`：`TopBarIconButton = 40.dp`、`TopBarIconSize = 24.dp`、`TopBarHelpIconSize = 22.dp`。
- `SmartisanBars.kt`：返回/月亮/太阳（:86-102）与右侧 action 均传 `Modifier.size(40.dp)` + `iconSize = 24.dp`；HELP（:103-112）传 `22.dp`。`SmartisanIconButton`（`SmartisanControls.kt:85-127`）内部 `modifier.size(IconHotspot 36dp)` 被调用方 `.size(40.dp)` 的固定约束覆盖 → 实际热区 **40dp** ✓。
- HELP 22dp：源码注释（:110）说明「问号圆环在 24dp 下视觉偏大，缩至 22dp 与月亮/返回光学大小一致」——**设计合理，非阻塞观察**（真机观感未验证）。

### 13.2.6 右缘槽

`SmartisanListRow.kt:175-182`：`trailing != null` → `Spacer(6dp) + trailing()`；否则 `value != null` → `Spacer(ValueTrailingSlot = 16.dp)`（令牌 `SmartisanTokens.kt:226` = 10dp chevron + 6dp 间距）；`value == null && trailing == null` 不占位。**通过**。

### 13.2.7 权限 / 组件说明弹窗

- `PermissionGlossary.kt`：**98 条**（`grep -c 'p("'` = 98，>=60），全部 `android.permission.` 前缀、唯一、级别 ∈ {normal, dangerous, signature, special}；`find()`（:134-138）精确 + 短名补前缀，**未收录返回 null**（无 `fill()` 之类臆造补全，UI 用 `permission_unknown_name/desc` 诚实说明）→ 通过。`:core` 无任何 `android.*` 依赖（仅字符串 `"android.permission."` / 注释）。
- 接线：`AppDetailScreen.kt:554` `PermissionGlossary.find(entry.name)`；`:561-603` 权限弹窗（全名/中文名/说明/级别/词典级别/已授予 + 复制权限名 + 知道了）；`:649-690` 组件弹窗（类名/类型中文 + 一句作用/exported/enabled/permission/launchMode(Activity)/intent-filter 摘要 + 复制组件名 + 知道了）；未知权限 valueColor 用 `tokens.red`、已收录用 `textEmphasis`（:578）。
- 组件行点击：:507 `onClick = { onShowComponent(component, title) }`；`grep -i expand AppDetailScreen.kt` → **0 命中** → 原「展开」已移除，不再有展开态。**通过**。
- 弹窗本身 `SmartisanCenterDialog.kt:53-101`：Dialog 默认宽 + dim、24dp 圆角、24×22 内边距、标题 17sp Bold（最多 2 行）、正文区 `heightIn(max = 360.dp) + verticalScroll`、按钮行在滚动区**之外**（永远可见）、次按钮灰/主按钮 accent、`dismissOnBackPress/ClickOutside = true`。**通过**（小屏横屏 360dp 上限可能顶满，见 §13.5）。

### 13.2.8 Sheet（底部弹层）改为根层 overlay

- **底部弹层已不再是 Dialog**：`SmartisanAnimatedSheet.kt` 全文无 `Dialog`；全仓 `Dialog(` 仅 3 处——`SmartisanCenterDialog.kt`（居中说明弹窗，设计如此）、`SmartisanControls.kt:369`（全屏图标预览，非弹层）；`grep ModalBottomSheet/BottomSheet` → 0。
- `SheetController`（:53-86）：`owner / content / dismissHandler / session`；`show()`（:66-72）仅在 `owner !== owner || content !== content` 时更新并 `session++`；`hideIfOwner`（:74-80）只清自己；`dismiss()`（:83-85）只调持有者回调。
- `SmartisanAnimatedSheet(visible, onDismiss, content)`（:96-109）签名未变 → 5 处调用全部编译通过：`AppLensNavHost.kt:351`（帮助）、`AppDetailScreen.kt:192`（导出 JSON/TXT）、`ExportSheet.kt:68`（导出目标）、`IconWorkbenchScreen.kt:733`（SVG 参数，调用点 :573）、`CrashLogDialog.kt:40`（崩溃日志，根层 `:383`）。
- `SheetHost`（:117-157）：在 `AppLensRoot` 根 `Box` **最后**绘制（`AppLensNavHost.kt:158-160`：气泡 → toast → **SheetHost**）；全屏遮罩 `#99000000` + `detectTapGestures { dismiss() }`（:133-139）；`BackHandler(enabled = true)`（:129）；`BoxWithConstraints`（:140）→ `maxHeight * 0.86f`（:141，常量 :46）→ `align(BottomCenter)` + 400dp 上滑 `offset`（:146）+ 10dp 顶部圆角 `clip`（:147）+ `tokens.card`（:148）+ `windowInsetsPadding(navigationBars)`（:149）+ `heightIn(max)`（:150）+ `verticalScroll`（:151）；300ms 上滑/遮罩淡入（:122-128、`SheetDurationMs=300`）。
- 遮罩点按不误关：内容 `Column` 挂 `verticalScroll`（pointerInput 节点覆盖整块），命中测试先落在内容层 → 点弹层自身空白区不会穿透到遮罩。**通过**
- **但** `session++` 的判定键是 `content` lambda 身份 → 见 **D-R7-3**。

## 13.3 R7-B 审查

### 13.3.1 Manifest / 文案

- `INTERNET`（带注释 :14）、`REQUEST_INSTALL_PACKAGES`（:16）已声明；FileProvider `android:authorities="${applicationId}.fileprovider"`（manifest :55）+ `res/xml/file_paths.xml` 含 `cache-path "."` → 覆盖 `cacheDir/update/`（`UpdateDownloader.kt:31-32`）。`usesCleartextTraffic="false"` 保留。**通过**。
- 隐私/帮助文案已更新且无「全程离线」矛盾：`boundary_offline`（strings:315）=「除主动检查更新外全程离线处理…」、`help_body`（:317）第 3 条、`settings_privacy_1..3`（:293-295）明确「仅用户主动点击…才联网；只访问 GitHub API / 发布页（github.com、gh-proxy.com）；不上传应用列表、包名、签名、图标或任何用户数据」；`grep 全程离线` 仅此一处且已限定条件。**通过**。

### 13.3.2 `UpdateChecker.kt`

- URL：`API_URL = https://api.github.com/repos/ODDSTEP/AppLens/releases?per_page=100`（:26）、`REPO_URL`/`RELEASES_URL`（:22-23）→ **正确**；`Accept: application/vnd.github+json`、`User-Agent: AppLens-UpdateChecker`、连接/读取各 8s（:25/40-41）、`useCaches=false`。
- 过滤（`parseResponse` :62-76）：`draft` 跳过（:67）、非法 tag（`version == null`）跳过（:68）、`prerelease && !currentIsPre` 跳过（:69）、`version <= current` 跳过（:70）、无 APK 附件跳过（:71）；取最大版本（:72）。
- 异常：非 200 → `Error("HTTP $code")`（:48，403/404 都被拦）；`IOException` → `Error("网络不可用")`；其它 → `Error("响应解析失败")`；JSON 非法 → `Error("响应解析失败")`（:63）；`finally` 断连。**不抛到 UI**。
- 观察（P3-3）：`UpdateViewModel.kt:48/66` 调 `UpdateChecker.check(current)` 未传 `currentIsPre`（恒 false）→ 即使当前是预发布也永远看不到预发布更新；当前 1.1.0 为正式版，无实际影响。

### 13.3.3 `UpdateDownloader.kt`

- 候选顺序：`[url, "https://gh-proxy.com/" + url]`（:20/:48），逐个尝试，失败清理 `dest` 再试下一个（:51）。
- 流式写 64KB 缓冲（:73-87）；字节数校验 `downloaded != total`（:89-93）；ZIP 头 `PK\x03\x04`（`looksLikeApk` :127-133）；SHA-256：`expectedSha256` 非空才校验，不匹配删文件并换候选（:99-107），为空则 `verified=false`（:108-110）——不臆测；任何失败分支都 `dest.delete()`（:90/95/103/114/117）。
- 进度边界：`percent = ((downloaded*100)/total).toInt().coerceIn(0, 99)`（:80）→ 不会 >99/负数；`total>0` 才报进度（:79，避免除 0）；结束 `onProgress(100)`（:111）→ 0..100 单调。
- 文件名：`apkFile = "update-${sanitize(tag)}-${sanitize(assetName)}"`（:35-36）；`sanitize`（:148-152）把非 `[A-Za-z0-9._-]`（含 `/`）换成 `_`、截 80、空则 `update`；前缀 `update-` 保证不可能等于 `..`/`.`，且 `/` 已替换 → **无路径穿越**。
- 观察（P3-6）：`total` 依赖 `Content-Length` 或 `expectedSize`；直链传 `expectedSize = -1`（`UpdateViewModel.kt:92`），若服务端 chunked 无 `Content-Length`，进度永远停在 0% 直到直接跳 Ready。

### 13.3.4 `UpdateInstaller.kt`

- authority = `context.packageName + ".fileprovider"`（:46）→ `com.applens.fileprovider`，与 manifest 一致；`FileProvider.getUriForFile` 传 `cacheDir/update/*.apk`，`file_paths` `cache-path "."` 覆盖 ✓。
- Intent：`ACTION_VIEW` + MIME `application/vnd.android.package-archive` + `FLAG_GRANT_READ_URI_PERMISSION | FLAG_ACTIVITY_NEW_TASK`（:47-51）；`canRequestPackageInstalls()` 为 false → 打开 `ACTION_MANAGE_UNKNOWN_APP_SOURCES`（:42，内部 `runCatching`）+ 返回 `NeedPermission`（:43）；全部 `runCatching`，`Failure` 不崩（:45-56）。**通过**。

### 13.3.5 `UpdateViewModel.kt` 状态机

- 并发：`checkForUpdate`（:40）、`onlineUpdate`（:58）、`downloadAvailable`（:77）、`downloadDirect`（:83）均 `job?.isActive` 门禁；`installReady`（:103）以状态 `ReadyToInstall` 为门禁，重入时状态已是 `Installing` → no-op。**通过**。
- 闭环：`Error→Idle`（`dismissError` :117-119，UI :288-291 同时 null 弹窗）；`Available→稍后` — **仅 null 弹窗，状态仍为 `Available`**（:240-241），见 **D-R7-2**；`ReadyToInstall→立即安装→NeedPermission` → `ready.copy(hint = …)`（:109-111）→ 再点立即安装（已授权）→ `Launched` → `Idle`（:108）✓；`downloadDirect` 不依赖检查（:82-100）✓；`publishProgress` 仅当状态仍为 `Downloading` 才写（:147-151），IO 线程写 StateFlow 合法 ✓。
- 死代码（P3-2）：`dismissAvailable()`（:122-124）**无任何调用点**（"稍后"并未用它复位）。

### 13.3.6 关于页 / 版本弹窗 / 外部链接

- 关于组 6+3 = 9 行、顺序：应用洞察（value `settings_version_value` → `1.1.0 (build 8)`，点击版本弹窗，:384-394）→ 检查更新（value = `updateStatusText`，:395-401）→ 在线更新（`获取并安装`，:402-408）→ GitHub 直链更新（`下载最新 APK`，:409-415）→ GitHub 仓库（`ODDSTEP/AppLens`，:416-422）→ 联系作者（`在酷安找到作者`，:423-429）→ 放大能力与文案边界（value null，:430-436）→ 隐私与离线（value null，:437-443）→ 崩溃日志（value = `settings_crash_state_*`，:444-450）；全部 `showChevron = true`（`SettingsValueRow` :497 蓝字 + :502-512 10dp chevron）与 value 一致。位置 TOP/MIDDLE×7/BOTTOM → 分隔线只画 TOP/MIDDLE（:489）。**通过**。
- 版本弹窗 `VersionInfoDialog`（:671-719）：标题 `version_dialog_title` =「应用洞察 1.1.0 (build 8)」、构建日期 `VersionHighlights.buildDate`「2026-12-23」、本版更新 9 条、建议验收 5 条、可滚动、单按钮「知道了」。**通过**。
- 外部链接：`openUri`（:738-742）`runCatching{ startActivity(ACTION_VIEW) }.getOrDefault(false)`；`openAuthorPage`（:745-756）先包名 `com.coolapk.market` 尝试、失败回退 `openUri`；失败置 `linkError` → 居中弹窗「无法打开链接：设备上没有可处理该链接的应用」（:305-318）。**通过**。

## 13.4 发现的缺陷

### D-R7-1（P2）设置页「长文字滚动显示」开关行丢失分组卡片（未包 `SmartisanGroupRow`）

- 位置：`app/src/main/kotlin/com/applens/ui/screen/SettingsAboutScreen.kt:458-477`（`SettingsSwitchRow`），调用点 `:364-369`。
- 事实：`SettingsValueRow`（:480-517）以 `SmartisanGroupRow(position)`（:490）包裹行；而 `SettingsSwitchRow` 直接 `SmartisanListRow(...)`，**没有 `SmartisanGroupRow`**，形参 `position` 也完全未使用。而卡片背景（`tokens.card`）、圆角/裁剪、10/12dp 阴影、左右 12dp 卡片边距全部由 `SmartisanGroupRow.kt:80-90` 绘制（`SmartisanListRow` 自身只有按下蓝底 `:107`）。
- 后果：外观组第一行「主题模式」是卡片（TOP：上圆角、下直边、带阴影），第二行「长文字滚动显示」**无卡片底、无圆角、无阴影，且内容左缘比上一行少 12dp**（row 直接贴屏边，start padding 18 而非 12+18）——整组卡片断裂、文字悬浮在条纹页背景上。真机可见（静态即可确定）。
- 修复：`SettingsSwitchRow` 内用 `SmartisanGroupRow(position) { SmartisanListRow(...) }` 包裹（与 `SettingsValueRow` 一致），或删除 `position` 形参并改由调用方包 `SmartisanGroupRow(GroupPosition.BOTTOM)`。

### D-R7-2（P2）更新弹窗由持久状态驱动，`已是最新 / 发现新版本 / 下载完成` 每次回到设置页都会重新弹出（「稍后」不生效为一次性）

- 位置：`SettingsAboutScreen.kt:88-98`（`var updateDialog by remember` + `LaunchedEffect(updateState){ UpToDate→UP_TO_DATE; Available→AVAILABLE; ReadyToInstall→READY; Error→ERROR }`）；`UpdateViewModel.kt:34-36`（状态常驻）、`:122-124`（`dismissAvailable()` 无人调用）。
- 机制：`updateDialog` 是 `remember`（离开设置页即丢），而 `UpToDate / Available / ReadyToInstall` 在 VM 中**永不复位**（只有 `Error` 在关闭弹窗时 `dismissError()` 回 `Idle`）。切到其它 tab 再回设置页 → 新的组合重新执行 `LaunchedEffect(updateState)` → 立刻又把弹窗设回打开。
- 后果：
  1. 点「检查更新」得到「已是最新」→ 知道了 → 切到应用洞察再切回设置 → **「已是最新版本」再次弹出**（且每次进入都弹）；
  2. `Available` 弹窗点「稍后」→ 状态仍 `Available` → 重进设置页再次弹出（“稍后”没有真正被记住；同时行内 value 永远显示「发现 1.1.x」）；
  3. `READY` 点「稍后」→ 同理会再弹。
  - 满足「Error→Idle」「Ready→立即安装→权限→返回后状态」两条，但「Available→稍后」未闭环，与你给的验收项直接冲突。
- 修复建议（任一）：VM 增加 `consumeNotice()`（`UpToDate/Available→Idle`，`ReadyToInstall` 保留可安装态但不再自动弹），由弹窗关闭时（含稍后）调用；或把 `updateDialog` 改为“已提示过的状态”记录在 VM（`lastPrompted`），`LaunchedEffect` 仅在该状态首次出现时弹一次；`Available` 关闭时应调用已存在的 `dismissAvailable()`。

### D-R7-3（P2）弹层内容重组即重播入场动画（`session++` 以 `content` lambda 身份为键；拖滑块/导出状态变化时弹层反复从底部 400dp 弹起）

- 位置：`SmartisanAnimatedSheet.kt:66-72`（`show()`：`if (this.owner === owner && this.content === content) return`，否则 `session++`）、`:101-108`（`SmartisanAnimatedSheet`：`SideEffect { if (visible) controller.show(token, content, onDismiss) … }`）、`:121-128`（`SheetHost`：`val slide = remember(session) { Animatable(1f) }` + `LaunchedEffect(session){ animateTo(0f) }`）、`:142-151`（`offset { 400dp * slide.value }`）。
- 机制：`content` 是每个调用点传入的 composable lambda；Kotlin 2.0 / Compose 编译器（强跳过）按捕获值记忆该 lambda，**捕获值一变/被判定不稳定就会得到新实例**。`show()` 用 `===` 判等 → 新实例 ⇒ `session++` ⇒ `remember(session)` 新建 `Animatable(1f)` ⇒ 弹层偏移瞬间跳回 **400dp** 再 300ms 滑上来。
- 必然触发的两处：
  1. `IconWorkbenchScreen.kt:725-750`（`SvgParamsSheet`，调用点 :573）：内容 lambda 捕获 `val p = state.svgParams`（:731），拖动任意 `SmartisanSlider` 都会 `onUpdate{ copy(…) }` → `state` 变 → `p` 变 → 新 lambda → **拖动过程中弹层持续跳回底部再滑上来**（滑块跟手但整个面板一直抖/滑）。
  2. `ExportSheet.kt:68-107`：内容 lambda 捕获 `message`（:49/:98），导出完成 `message` 更新 → 新 lambda → 弹层重新滑入一次（闪烁）。
  - 其余 3 处（帮助、详情导出、崩溃日志）内容捕获值在打开期间基本不变，暂不触发，但同样脆弱。
- 修复建议：把去重键与动画会话解耦——例如 `show(owner, content, onDismiss)` 仅当 `owner` 变化（从无到有或换 owner）时才 `session++`，内容变化只更新 `content`（`if (owner === owner) { content=…; dismissHandler=…; return }`）；或 `SmartisanAnimatedSheet` 内用 `rememberUpdatedState(content)` 把“当前内容”放在一个稳定 lambda 中传入，使 `content` 身份恒定；另建议 `show` 同时更新 `dismissHandler`（当前内容相同而 `onDismiss` 换了人时 handler 不会更新，属同一处小隐患）。

### P3 非阻塞观察

- **P3-1 已删/未引用字符串**：`defs=295 / refs=286`、**无悬空引用**；未引用 = `detail_label_data`（`strings.xml:146`「data」，历史遗留未引用）+ 8 个历史 `reason_*`（除 `reason_no_signature` 外自 R1 起未用）。R6 的 `list_app_version_format` 已确认删除。
- **P3-2 死代码**：`UpdateViewModel.dismissAvailable()`（:122-124）无调用点（与 D-R7-2 相关）。
- **P3-3 预发布通道**：`check(current)` 未传 `currentIsPre`（:48/:66）→ prerelease 版本永远不会被提示（当前正式版无影响）。
- **P3-4 旧 tab 名残留**：`workbench_go_apps`「去应用列表选择」、`workbench_no_target`「请先在应用列表中选择一个应用」、`workbench_picker_archive_hint`「可在「应用列表 → 安装包」…」仍叫「应用列表」（现 tab 为「应用洞察」）。
- **P3-5 字典级别**：`PermissionGlossary.kt:60` `PROCESS_OUTGOING_CALLS` 标 `special`（AOSP 传统为 `dangerous`）；其余抽查（CAMERA/READ_SMS/ACCESS_FINE_LOCATION/MANAGE_EXTERNAL_STORAGE/QUERY_ALL_PACKAGES/REQUEST_INSTALL_PACKAGES/READ_LOGS/BIND_*）与官方级别一致。
- **P3-6 进度 0%**：`UpdateDownloader.kt:67-85` 在 `total <= 0`（chunked 且 `expectedSize=-1`，直链路径 `UpdateViewModel.kt:92`）时永不报中间进度，行内停在「下载中 0%」直到完成。
- **P3-7 导出正文残留旧名**：`AppDetailViewModel.kt:216` `appendLine("AppLens 应用信息")`（导出 TXT 首行）；文件名 `AppLens-*.json/.txt`、图标名 `AppLens-…-512` 属文件名约定，可保留。
- **P3-8 列表行复制内容**：安装包行长按复制的是 `apkPath`（:583）而非包名（已安装行复制 `packageName` :409），两者不一致，按产品意图确认即可。
- **P3-9 过时注释**：`SmartisanBars.kt:36-37`「无任何 14dp 阴影带/渐变条」与 R7 覆盖层阴影相反。
- **P3-10 多 owner 边界**：`SheetController.show`（:66-72）被第二个 owner 覆盖后，第一个 owner 仍 `visible=true` 但 `owner` 已换；第二个关闭后 `owner=null`，第一个只有在其宿主重组时才会重新 `show`（例如根层崩溃日志弹层 + 帮助弹层同时存在的极端场景）。真机场景极罕见。
- **P3-11 `sha256Verified` 未呈现**：`UpdateDownloader.kt:27/100-112` 计算了是否校验过 digest，但 `ReadyToInstall` 无该字段、UI 也无「已校验/未校验」提示（文案本身不撒谎，仅信息未呈现）。

## 13.5 仍待真机验证（本次未验证，不得视为通过）

- 跑马灯：`basicMarquee` 在 15sp/17sp/20sp 各行与顶栏标题上的实际滚动速度（40dp/s）、600ms/1400ms 节奏、与 `combinedClickable` 长按/点击、列表滚动是否冲突；开关关闭后的 Ellipsis 是否即时生效。
- 顶/底栏 14dp 渐隐阴影在浅色/深色主题、带状态栏刘海/挖孔机型上的实际观感与像素（顶部 `topInset + 50dp`、底部 `navInset + 61dp` 是否与栏边严丝合缝）；切到详情页（无底栏）时底部阴影消失是否即时。
- 44dp/40dp 热区在真机的可点性；HELP 22dp 与 24dp 图标的视觉均衡。
- 长按复制：真机触感、`CopyToast` 位置（距底 96dp，底栏之上）、连续长按两次是否重置计时。
- `SmartisanCenterDialog` 在 360dp 宽/横屏小高度下的 360dp 正文上限、长权限名换行、按钮可达性；点外部/返回关闭。
- 底部弹层：根层 overlay 是否覆盖状态栏（边缘到边缘）、遮罩点击、`BackHandler` 返回、86% 高度 + 滚动 + `navigationBars` 避让、300ms 滑入；**重点验证 D-R7-3 修复后的滑块拖动与导出提示是否不再重播动画**。
- 更新链路（**全程未联网执行**）：GitHub API 真实响应（含 403 限流）、`releases/latest/download/AppLens.apk` 302 跳转与 `gh-proxy.com` 回退、Content-Length 进度、digest 校验、缓存文件被系统清理后的「立即安装」、`canRequestPackageInstalls` 跳转与返回、系统安装器界面（`REQUEST_INSTALL_PACKAGES` + FileProvider URI 授予）、Android 13/14/15 各版本权限页文案。
- 隐私/帮助/边界页文案更新后的排版（`marquee=false` 多行）；状态栏/导航栏在设置二级页与详情页的沉浸表现。

## 13.6 判定与清理

**R7 智能路由判定：`Engineer`** —— 构建与测试（`:core` 59 / `:app` 2，共 61 全过、0 编译警告）、APK（9,910,813 B / 1.1.0(8) / `8dce71b1…1352` / 逐字节一致 / 150 条目无空名 / v2 通过 / 权限新增仅 INTERNET + REQUEST_INSTALL_PACKAGES / label 应用洞察）、R7-A 静态项（更名、跑马灯链路与全仓 `BasicText` 归零、`marquee=false` 覆盖、Canvas 阴影 0.13/14dp 且仅底栏时画底、详情去工作台入口、详情/列表长按复制 + CopyToast、顶栏 40/24/22、`ValueTrailingSlot`、98 条词典 + 未收录诚实兜底 + 展开已移除、弹层去 Dialog + 根层最后绘制 + BackHandler/遮罩/86%+滚动+insets）、R7-B（Manifest/FileProvider、`UpdateChecker` 过滤与错误处理、`UpdateDownloader` 候选/校验/清理/进度/文件名、`UpdateInstaller` authority/flag/权限分支/异常、`UpdateViewModel` 并发与主要闭环、关于组 6+3 行与版本弹窗、外部链接不崩）均核实通过；但发现 **3 个 P2 源码缺陷**需工程师修复：
1. **D-R7-1** `SettingsSwitchRow` 未包 `SmartisanGroupRow`（`SettingsAboutScreen.kt:458-477`）→ 开关行丢卡片/圆角/阴影且错位 12dp；
2. **D-R7-2** 更新弹窗由常驻状态驱动（`:88-98`）→ 重进设置页反复弹「已是最新/发现新版本/下载完成」，「稍后」不生效（`dismissAvailable()` 未调用）；
3. **D-R7-3** `show()` 以 `content` lambda 身份判重（`SmartisanAnimatedSheet.kt:66-72` + `:121-128`）→ 内容状态变化即 `session++` 重播滑入动画（拖 SVG 参数滑块、导出提示更新必现）。
另 11 项 P3 观察（§13.4 末）不阻塞。

清理：已删除临时 `local.properties`、`app/build`、`core/build`、`build`、`.gradle`、`.kotlin`；保留 `/workspace/AppLens/AppLens-debug.apk`（9,910,813 bytes，SHA-256 `8dce71b1ab1309453a1d72a1459badc214c04402f46a59f0dfb9a5b8c6191352`）。

> 后续：D-R7-1 / D-R7-2 / D-R7-3 已于 1.1.1 修复并闭环，见 **§14**。

---

# 14. R7.1 回归（D-R7-1 / D-R7-2 / D-R7-3 修复，版本 1.1.1 build 9）

> 验证方式：读改动源码 + 独立 clean 构建与测试；**未修改任何产品代码**；真机项仍未验证（§14.5）。

## 14.1 三个 P2 的修复核查

### D-R7-1（开关行分组卡片）— 已修复

- `SettingsAboutScreen.kt:479-500`：`SettingsSwitchRow` 现在 `val divider = position == TOP || MIDDLE`（:486）→ **`SmartisanGroupRow(position) { SmartisanListRow(...) }`**（:487-488），与 `SettingsValueRow` 同构；`position` 形参已真正使用（不再有无用参数）。
- 调用点 :385-390 仍传 `GroupPosition.BOTTOM` → 无底部分隔线；卡片背景/圆角/阴影/12dp 卡片边距由 `SmartisanGroupRow` 统一绘制 → 与上一行「主题模式」（TOP）拼成同一张卡，左缘对齐。**闭环**。

### D-R7-2（更新弹窗反复弹 / 「稍后」不闭环）— 已修复

- `UpdateViewModel.kt`：
  - 新增 `private val _notice = MutableStateFlow(false)` + `val notice: StateFlow<Boolean>`（:40-42）；`consumeNotice()`（:47-49）仅清 notice、保留 state（行文案继续显示）。
  - `publish(state)`（:176-186）：写入终态并 `notice = state ∈ {UpToDate, Available, ReadyToInstall, Error}`，其余 false → 一次性标记只由**状态机写入**。
  - `Checking / Idle / Downloading / Installing` 转换时 `_notice.value = false`：`:55-56`（checkForUpdate）、`:76-77`（onlineUpdate）、`:104-105`（downloadDirect）、`:125-126`（installReady）、`:141`（dismissError）、`:153-154`（downloadRelease）+ `publishProgress`（:169-173）不动 notice。
  - `dismissAvailable()` 已删除（`grep dismissAvailable app/src/main` → **0 命中**）。
  - `installReady` 的 `NeedPermission` 分支走 `publish(ready.copy(hint=…))`（:130-132）→ **notice 重新置 true** → 授权页返回后弹窗带 hint 再次出现，「Ready→立即安装→权限→返回」闭环保持；`Launched` → 直接 `Idle`（:129）不置 notice。
- `SettingsAboutScreen.kt`：`val updateNotice by updateViewModel.notice.collectAsStateWithLifecycle()`（:89）；`LaunchedEffect(updateState, updateNotice) { if (!updateNotice) return@LaunchedEffect; when (state) { UpToDate→UP_TO_DATE; Available→AVAILABLE; ReadyToInstall→READY; Error→ERROR } }`（:92-101）。关闭路径**全部** `consumeNotice()`：
  - UP_TO_DATE：`onDismiss`（:218-221，单按钮默认 `onPrimary = onDismiss`）；
  - AVAILABLE：`onDismiss`（:240-243）、`onPrimary`（:245-249，先 consume 再 `downloadAvailable()`）、`onSecondary`「稍后」（:251-254）；
  - READY：`onDismiss`（:266-269）、`onPrimary`（:271-275，先 consume 再 `installReady()`）、`onSecondary`「稍后」（:277-280）；
  - ERROR：`onDismiss`（:308-312，consume + `dismissError()`）。
- 行为推演：关闭后 `notice=false` → 离开/重进设置页 `LaunchedEffect` 早退 → **不再反复弹**；行内 value 仍显示当前状态（`updateStatusText`）；
  - 行点击重开：状态 `Available` → 直接开 AVAILABLE（:146）；`ReadyToInstall` → READY（:147/:158）；`UpToDate`/`Idle`/`Error`(已回 Idle) → 重新 `checkForUpdate`（:148）→ 再次 `publish` → notice=true → 弹窗 ✓；`Checking/Downloading/Installing` 点击无操作（:145/:153/:164）✓。
- 边界：下载中切走 → 完成时 `notice=true` → 回设置页自动弹一次 READY ✓；旋转/重建时 notice 未被消费 → 重新弹出（合理，因为用户尚未关闭过）。**闭环**。

### D-R7-3（弹层内容变化重播入场动画）— 已修复

- `SmartisanAnimatedSheet.kt:66-78`：
  ```kotlin
  val ownerChanged = this.owner !== owner
  val wasHidden = this.content == null
  this.owner = owner; this.content = content; this.dismissHandler = onDismiss
  if (ownerChanged || wasHidden) session++
  ```
- 语义核查：打开（owner null→token / content null→非空）→ `session++` 播 300ms 滑入 ✓；可见期间上层重组导致 `content`/`onDismiss` 变新实例 → 只更新字段，**`session` 不动** → `SheetHost:121-128` 的 `remember(session){Animatable(1f)}` 与 `LaunchedEffect(session)` 不重启 → **拖 SVG 参数滑块 / 导出提示更新不再从头滑入**；`SheetHost` 因读取 `controller.content`（State）而重组，即时显示新内容 ✓；`dismissHandler` 同步更新（顺带修掉旧「content 相同而 onDismiss 换了」不更新的隐患）✓；两个不同 owner 先后出现 → `ownerChanged` 正确重启动画；关闭（`hideIfOwner` :80-86 置 owner/content null）后重开 → `ownerChanged`（null→token）成立 → 再次播放入场 ✓。**闭环**。

## 14.2 顺手项核查

| 项 | 证据 | 结论 |
|---|---|---|
| 导出 TXT 首行 | `AppDetailViewModel.kt:216` `appendLine("应用洞察 应用信息")` | 已改 ✓ |
| 旧 tab 名 | `strings.xml:174`「去应用洞察选择」、`:214`「请先在应用洞察中选择一个应用」、`:220`「可在「应用洞察 → 安装包」…」 | 已改 ✓ |
| `detail_label_data` 删除 | `strings.xml` 已无该键；`defs=294 / refs=286`、**无悬空引用**，未引用仅剩 8 个历史 `reason_*`（除 `reason_no_signature`） | 已删 ✓ |
| `SmartisanBars` 过期注释 | `SmartisanBars.kt:42/142` 改为「本组件自身不画阴影；R7-A 起由根层 Canvas 叠 14dp 渐变」 | 已修 ✓ |
| 版本同步 | `app/build.gradle.kts:15-16` `versionCode = 9` / `"1.1.1"`；`VersionHighlights.kt:9` `version = "1.1.1"`；changes 4 条改为本版修复说明、buildDate `2026-12-23` | 一致 ✓ |

## 14.3 构建 / 测试 / APK（实跑）

```bash
cd /workspace/AppLens
printf 'sdk.dir=/tmp/android-sdk\n' > local.properties      # 验证后已删除
export ANDROID_HOME=/tmp/android-sdk GRADLE_USER_HOME=/tmp/applens-gradle
./gradlew clean :core:test :app:testDebugUnitTest assembleDebug --no-daemon --rerun-tasks
```

```
BUILD SUCCESSFUL in 39s
49 actionable tasks: 47 executed, 2 up-to-date
```

- `:core:test`：**59 / 0 / 0 / 0**（6+4+6+4+18+5+5+2+4+5）；`:app:testDebugUnitTest`：**2 / 0 / 0 / 0**（`VersionHighlightsContractTest`，确认 `VersionHighlights.version == 1.1.1` 通过）；合计 **61 / 0 / 0 / 0**。
- 编译警告：`./gradlew :app:compileDebugKotlin --rerun-tasks` 输出匹配 `^w:|warning:` 行数 **0**。
- APK：`app/build/outputs/apk/debug/app-debug.apk` 与 `/workspace/AppLens/AppLens-debug.apk` 均 **9,910,413 bytes**、SHA-256 `0b5fa9970334e55a63e8b6d5094b742a4c358386e11ac29b1db307d2ba96ddb1`（**逐字节一致**）。
- `aapt2 dump badging`：`com.applens versionCode='9' versionName='1.1.1'`、minSdk 26、targetSdk 35、`application-label:'应用洞察'`、`launchable-activity com.applens.MainActivity`；权限 = `QUERY_ALL_PACKAGES`、`READ_EXTERNAL_STORAGE(max32)`、`MANAGE_EXTERNAL_STORAGE`、`INTERNET`、`REQUEST_INSTALL_PACKAGES`、`com.applens.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` —— **与 1.1.0 完全一致，无新增权限**。
- zip：150 条目、本地文件头 150、**空名条目 0**、`unzip -t` 通过；`apksigner verify -v` → `Verifies`、v2 = true。

## 14.4 剩余 P3（非阻塞，均不改变本轮结论）

1. **历史未引用字符串**：8 个 `reason_*`（`reason_apk_unreadable` / `reason_archive_not_applicable` / `reason_icon_extract_failed` / `reason_no_launcher` / `reason_no_permission` / `reason_protection_unknown` / `reason_read_failed` / `reason_system_not_provided`），自 R1 起仅由 `FieldReasons` 常量同名字符串映射约定，未直接 `R.string.*` 引用。
2. **版本弹窗内一处陈旧数字**：`VersionHighlights.kt:22` 建议验收第 1 条仍写「点击「应用洞察」弹出 **1.1.0** 版本说明」，而实际标题为 1.1.1 (build 9)（1.1.1 未同步该行）。
3. **预发布通道**：`UpdateViewModel.kt:63/83` 调 `UpdateChecker.check(current)` 未传 `currentIsPre` → prerelease 版本永不被提示（正式版流程无影响）。
4. **词典级别**：`PermissionGlossary.kt:60` `PROCESS_OUTGOING_CALLS` 标 `special`（AOSP 传统为 `dangerous`）。
5. **直链进度**：`UpdateViewModel.kt:110` `expectedSize = -1L`，若服务端 chunked 无 `Content-Length` 则进度恒 0%（`UpdateDownloader.kt:67-85`）。
6. **列表行长按复制对象**：安装包行复制 `apkPath`（`AppListScreen.kt:583`）而已安装行复制 `packageName`（:409），口径不同，按产品意图确认即可。
7. **多 owner 弹层边界**：`SheetController.show` 被第二 owner 接管后，原 owner 需等其宿主重组再次 `show` 才会重新显示（`SmartisanAnimatedSheet.kt:66-78`）；需要「崩溃日志弹层 + 帮助弹层同时可见」才会出现，真机极罕见。
8. **`sha256Verified` 未呈现**：`UpdateDownloader.kt:27` 算出的「是否校验过 digest」在 `UpdateViewModel` 转入 `ReadyToInstall` 时丢弃，UI 无「已校验/未校验」提示（文案本身不撒谎）。

## 14.5 仍待真机验证（未验证，不得视为通过）

- 外观组卡片：开关行与「主题模式」行拼卡后的圆角/阴影/左缘对齐，开关点击整行切换、无重复触发；
- 更新弹窗：关闭后切 tab 往返不再弹出；`Available`「稍后」后重进行为；`Ready`「稍后」后点行重开；授权返回后带 hint 再弹；下载在后台完成/失败后回设置页弹一次；
- 弹层：拖 SVG 参数滑块与导出结果提示时**整层不再重跳**、内容即时刷新；首次打开/关闭再开仍有 300ms 上滑；两个不同弹层先后切换；
- R7 §13.5 仍未验证的全部真机项（跑马灯实际滚动、14dp 顶底阴影贴边、40/22dp 图标观感、长按复制与 CopyToast、中心弹窗滚动与小屏、根层弹层覆盖状态栏/手势条、整条 GitHub 更新链路与系统安装器、Android 13–15 权限页与 `REQUEST_INSTALL_PACKAGES` 授权流）。

## 14.6 判定与清理

**最终智能路由判定：`NoOne`** —— D-R7-1（`SettingsSwitchRow` 已包 `SmartisanGroupRow(position)`，:487-488）、D-R7-2（`notice` 一次性标记 + `consumeNotice()`，`publish/Checking/Downloading/Installing/dismissError` 均正确置位/清零，UI 四条弹窗**全部**关闭路径都 consume，行点击可重开，`dismissAvailable` 已删）、D-R7-3（`show()` 以 `ownerChanged || wasHidden` 决定 `session++`，内容更新不再重播动画，`dismissHandler` 同步更新）三项全部按建议落地并闭环；顺手项（TXT 首行「应用洞察 应用信息」、三处旧 tab 名、`detail_label_data` 删除、注释更正、`VersionHighlights.version = 1.1.1`）均核实；61/61 测试通过、0 编译警告；APK 9,910,413 bytes / 1.1.1(9) / SHA-256 `0b5fa997…ddb1` 与交付件逐字节一致、权限未变、150 条目无空名、v2 通过。剩余 8 项 P3 不阻塞交付。

清理：已删除临时 `local.properties`、`app/build`、`core/build`、`build`、`.gradle`、`.kotlin`；保留 `/workspace/AppLens/AppLens-debug.apk`（9,910,413 bytes，SHA-256 `0b5fa9970334e55a63e8b6d5094b742a4c358386e11ac29b1db307d2ba96ddb1`）。

> 后续：R8（1.2.0 build 10）见 **§15**。

---

# 15. R8 回归（去重更新入口 / 现场保留 / 圆角统一 / 工作台选择器 / 复制气泡，版本 1.2.0 build 10）

> 验证方式：读改动源码 + 独立 clean 构建与测试；**未修改任何产品代码**；真机项列 §15.7，**未验证**。

## 15.1 构建 / 测试 / APK（实跑）

```bash
cd /workspace/AppLens
printf 'sdk.dir=/tmp/android-sdk\n' > local.properties      # 验证后已删除
export ANDROID_HOME=/tmp/android-sdk GRADLE_USER_HOME=/tmp/applens-gradle
./gradlew clean :core:test :app:testDebugUnitTest assembleDebug --no-daemon --rerun-tasks
```

```
BUILD SUCCESSFUL in 41s
49 actionable tasks: 47 executed, 2 up-to-date
```

- `:core:test`：**59 / 0 / 0 / 0**；`:app:testDebugUnitTest`：**2 / 0 / 0 / 0**（`VersionHighlightsContractTest`，1.2.0 通过）；合计 **61 / 0 / 0 / 0**；编译警告 **0**。
- APK：`app/build/outputs/apk/debug/app-debug.apk` 与 `/workspace/AppLens/AppLens-debug.apk` 均 **9,908,285 bytes**、SHA-256 `9a6f3431f63c1efdc5b83013cf0ab85a1cb1153b070a8341d1495bb655c01a21`（**逐字节一致**）。
- `aapt2 dump badging`：`com.applens versionCode='10' versionName='1.2.0'`、minSdk 26、targetSdk 35、`application-label:'应用洞察'`、`launchable-activity com.applens.MainActivity`；权限与 1.1.1 **完全一致**（`QUERY_ALL_PACKAGES` / `READ_EXTERNAL_STORAGE(max32)` / `MANAGE_EXTERNAL_STORAGE` / `INTERNET` / `REQUEST_INSTALL_PACKAGES` / 系统注入 `DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`）。
- zip：150 条目、本地文件头 150、**空名 0**、`unzip -t` 通过；`apksigner` v2 = true。

## 15.2 关于页去重与更新链路

| 检查项 | 证据 | 结论 |
|---|---|---|
| 关于组 7 行且顺序正确 | `SettingsAboutScreen.kt:398-461`：应用洞察（:403-416）/ 检查更新（:411 `settings_update_check`）/ GitHub 仓库 / 联系作者 / 放大能力与文案边界 / 隐私与离线 / 崩溃日志（`BOTTOM`）；无在线更新、无直链更新 | 通过 |
| `UpdateViewModel` 无残留 | `grep -rn 'onlineUpdate\|downloadDirect\|dismissAvailable' app/src/main` → **0 命中**；状态机保留 `Idle/Checking/UpToDate/Available/Downloading/ReadyToInstall/Installing/Error` + `notice/consumeNotice` | 通过 |
| `UpdateDownloader` 直链常量已删 | `DIRECT_APK_URL` / `DIRECT_TAG` / `directApkFile` 均 0 命中；`PROXY_PREFIX` 保留（release 附件下载回退仍用） | 通过 |
| strings 清理 | `settings_update_online` / `settings_update_direct` / `update_value_online` / `update_value_direct` 均 0 命中；`defs=289 / refs=281`、**无悬空**，未引用仅 8 个历史 `reason_*` | 通过 |
| 文案只提「检查更新」 | `settings_privacy_1`（:287）「除用户主动点击「检查更新」外不联网…」、`settings_privacy_3`（:289）、`boundary_offline`（:309）、`help_body`（:311）均为只提「检查更新」，无「在线更新 / 直链」残留；`在线更新/直链` 全仓仅剩历史说明与 KDoc（§15.7 P3） | 通过 |
| 检查→下载→安装链路 | `checkForUpdate` → `publish(Available)`（notice=true）→ `SettingsAboutScreen.kt:225-254` 弹窗「下载并安装」`onPrimary`→`downloadAvailable()`（:243）→ `downloadRelease`（Downloading→`publish(ReadyToInstall)`）→ `:255-296` 弹窗「立即安装」`onPrimary`→`installReady()`（:269）→ `Installed/Idle`、`NeedPermission` 带 hint 回 Ready、`Failure`→Error；四条弹窗关闭路径仍 `consumeNotice()`（:215/:237/:242/:248/:263/:268/:274/:305） | 通过 |

## 15.3 现场保留（焦点 + 滚动状态）

| 检查项 | 证据 | 结论 |
|---|---|---|
| 行不抢焦点 | `SmartisanListRow.kt:109`、`AppListRow.kt:147` 均 `.focusProperties { canFocus = false }`，位置在 focusable 修饰符（`combinedClickable`）之前 | 通过 |
| 开外链前清焦点 | `SettingsAboutScreen.kt:162`（GitHub）、`:166`（联系作者）`focusManager.clearFocus()`（:85 取 `LocalFocusManager.current`） | 通过 |
| 显式滚动状态 | `AppListScreen.kt:106` → `:155` `LazyColumn(state = listState)`；`AppDetailScreen.kt:83` → `:125`；`SettingsAboutScreen.kt:90` → `:151` → `SettingsRoot` :345 → `:368` `LazyColumn(state = listState)`；`IconWorkbenchScreen.kt:115`（编辑 `:178`）/`:116`（选择器 `:162` → `LazyColumn(state = scrollState)` :818）——均 `rememberLazyListState()`（saveable，随 Nav `restoreState` / SaveableStateHolder 恢复） | 通过 |
| 二级页滚动 | `ThemeSubPage` :535、`TextSubPage` :576、`CrashSubPage` :617 均 `verticalScroll(rememberScrollState())`（状态在子页作用域内，离开子页会重置 → P3-2） | 通过（附 P3） |
| ON_RESUME 重扫不重建 listState | `AppListScreen.kt:131-139` 仅注册 `LifecycleEventObserver` → `viewModel.onArchiveTabEntered()`（重扫）；`listState` 在 :106 早于一切 effect 声明，重扫只换数据不换 state | 通过 |
| 覆盖面 | 应用洞察列表 / 详情 / 设置根 / 设置三个二级页 / 工作台编辑 / 工作台选择器 —— 8 个滚动面均有显式 state | 通过 |

## 15.4 圆角统一

| 项 | 证据 | 结论 |
|---|---|---|
| 令牌 | `SmartisanTokens.kt:168` `SearchCorner = 10.dp`、`:171` `SegmentCorner = 10.dp`、`:176` `SortPopupCorner = 10.dp`（均与 `CardCorner = 10.dp` :131 一致） | 通过 |
| 搜索框 | `SmartisanSearchField.kt:45-53` `shape = RoundedCornerShape(SearchCorner)`，`clip(shape)`、`background(tokens.card)`、`border(dims.CardBorder, tokens.border, shape)` 同一 shape | 通过 |
| 分段控件 | `SmartisanControls.kt:230-237` `shape = RoundedCornerShape(SegmentCorner)`，`clip(shape)` + `background(segmentTrack)` + `border(…, shape)`；子段 `background(bg)` 由父级 `clip` 裁切 → 首/尾选中段圆角正确（4 段与 2 段同源） | 通过 |
| 排序浮层 | `AppListScreen.kt:299-311` `shape = RoundedCornerShape(SortPopupCorner)` + `clip` + `background(card)` + `border(shape)`；阴影 `:351-369` `drawRoundRect(…, corner, corner, paint)` 的 `corner = 10.dp`（:359，注释标明与 SortPopupCorner 同步；硬编码见 P3-6） | 通过 |

## 15.5 工作台

| 检查项 | 证据 | 结论 |
|---|---|---|
| 选择器头部顺序 | `IconWorkbenchScreen.kt:818-843`：`Spacer(SectionTitleTop)` → `SmartisanSearchField`（:821）→ `Spacer(8.dp)`（:827）→ `SmartisanSegmentedControl`（:832，左右 `CardEdgeMargin` 12dp）→ `SmartisanSectionTitle(选择应用)`（:843，自带 7/7/18dp）→ 列表；与应用洞察列表头部 `AppListScreen.kt:156-191`（7dp → 搜索 → 8dp → 分段行）节奏一致 | 通过 |
| 选择器行统一 `AppListRow` | 已安装 `:859-867`、安装包 `PickerArchiveRow` :943-966 均为 `AppListRow`（`AppListRow.kt:144` `heightIn(min = AppRowHeight 64dp)`、`:158` 图标 42dp、`:162-187` 名称 + ABI 徽章 / 包名两行分行，`:171-174` 徽章在名称行内 `weight(1f, fill=false)` 后，不重叠）；选择器内已无 `SmartisanListRow`（该组件仅保留在编辑器「更换应用」行 :194） | 通过 |
| 编辑态返回箭头逻辑 | `:118` `editing = packageName != null && !showPicker`；`:120-127` `topBarBack`：editing → `{ clearSelection(); showPicker = false }`（:122-123）；`showPicker && packageName != null` → `{ showPicker = false }`（:125，即「更换应用」进的 picker 可返回编辑态）；初始无选择 → `null`（无箭头） | 通过 |
| 选择后进入编辑态 | `onPickInstalled`（:163-170）/ `onPickArchive`（:171-174）均 `showPicker = false` + `viewModel.selectApp(...)`；`LaunchedEffect(state.packageName)`（:128-130）兜底 | 通过 |
| 离开 workbench 清选择 | `AppLensNavHost.kt:193-196` `LaunchedEffect(route){ hintController?.hide(); if (route != "workbench") workbenchViewModel.onLeaveTab() }`；`IconWorkbenchViewModel.kt:98-102` `onLeaveTab()` 仅在 `packageName != null || original != null` 时 `clearSelection()`（:91-95 取消 traceJob + 重置 `WorkbenchUiState()`） | 通过 |
| 切回工作台为选择器且保留搜索/分段 | 清选择后 `packageName == null` → `editing=false` → `pickerVisible=true` → 选择器；`pickerTab`/`pickerQuery` 为 `rememberSaveable`（:111/:113）随 tab saved-state 恢复 | 通过 |
| `switchTab` 未受影响 | `AppLensNavHost.kt:219-239` 仍为 `popUpTo(apps){inclusive=false;saveState=true} + launchSingleTop + restoreState=true`；`openWorkbench` 已删除（仅 :229 一处过期注释） | 通过 |

## 15.6 复制气泡

| 检查项 | 证据 | 结论 |
|---|---|---|
| `tooltip_copy` 已清除 | `grep -rn tooltip_copy app/src` → **0 命中**（字符串与引用均已删） | 通过 |
| 列表行无气泡 | `AppListScreen.kt:623-633`（已安装）、`:656-680`（安装包）调 `AppListRow` **不传 tooltip**；`AppListRow.kt:134` `rememberIconHint(null, onLongClick)` → `IconHint.kt:93-121`：`label` 为空 → `onTrigger` 只轻震 + 调 `onLongClick`，**不 `controller.show(...)`** → 无气泡 | 通过 |
| 详情行无气泡 | `AppDetailScreen.kt:258-267` `DetailGroup` 仅透传 `row.tooltip`（普通信息行为 null）；长按复制仍生效（:266 兜底 + 权限行 :472 / 组件行 :511） | 通过（权限/组件行保留「点击查看权限说明」见 P3-4） |
| 复制 toast 仍生效 | `rememberCopyText()`（`AppListScreen.kt:105`、`AppDetailScreen.kt:81`）→ `ClipboardHelper.copy` + `CopyToastHost` 仍由根层绘制（`AppLensNavHost.kt:159`） | 通过 |
| 图标按钮 tooltip 保留 | `tooltip_theme/help/back/export/reset/preview/fullscreen/sort/clear/svg_params/contrast` 全在并仍传给 `SmartisanIconButton`（如 `AppListScreen.kt:152-153`、`:266` 排序按钮、`AppDetailScreen.kt:113-116`） | 通过 |

## 15.7 发现的问题（均为 P3 非阻塞，无 P2/P1）

1. **P3-1 过期 KDoc/注释**：`UpdateViewModel.kt:19` 仍写「只在用户点击「检查更新 / 在线更新 / GitHub 直链更新」时发生」；`UpdateChecker.kt:12`、`UpdateDownloader.kt:13`、`UpdateInstaller.kt:11` 仍冠 `[在线更新]`；`AppLensNavHost.kt:229` 注释仍提 `openWorkbench`（方法已删）。功能无影响。
2. **P3-2 设置二级页滚动不自持**：`ThemeSubPage`/`TextSubPage`/`CrashSubPage` 的 `rememberScrollState()`（`SettingsAboutScreen.kt:535/576/617`）位于子页组合内，`when(page)` 切走后重置（回根再进子页从顶部开始）。根页 `rootListState` 已保留，若要求子页也保留需把三个 state 提升到 `SettingsAboutScreen`。
3. **P3-3 选择器两分段共用 `pickerListState`**：已安装 ↔ 安装包切换时沿用同一滚动位置（短列表会被夹到末尾），非回归（R7 之前同样共用），仅提示。
4. **P3-4 权限/组件行长按同时出「点击查看权限说明」气泡 + 复制 toast**：`AppDetailScreen.kt:469/508` 保留 `tooltip = tooltip_permission_info / tooltip_component_info` 且 `onLongClick` 为复制 → 长按既弹该气泡（文案说的是「点击」）又弹底部「已复制」，双反馈且语义不完全一致；其它行已无气泡。建议这两行 `tooltip = null`（或把文案改为长按说明）。
5. **P3-5 行禁用焦点带来的可访问性取舍**：`AppListRow.kt:147` / `SmartisanListRow.kt:109` `canFocus = false` 也意味着硬件键盘 / 方向键无法聚焦这些可点击行（TalkBack 走无障碍焦点不受影响）；如后续支持键盘导航需改用其它方式规避 `bringIntoView`。
6. **P3-6 阴影圆角硬编码**：`AppListScreen.kt:359` `val corner = 10.dp.toPx()` 与 `SortPopupCorner` 仅有注释约定，未共享令牌（`Modifier.drawBehind` 非 @Composable，取不到 dims）→ 令牌变更时易脱节。
7. **P3-7 应用洞察页权限跳转未清焦点**：`AppListScreen.kt:204/226`（`openAppDetailsSettings`）与 `requestArchiveAccess`（:116-122）前未 `clearFocus()`；若搜索框持有焦点，从系统设置返回可能重新聚焦并滚动（与 R8 修的是同一类问题，仅影响已聚焦搜索框的场景）。
8. **P3-8 死常量**：`UpdateChecker.RELEASES_URL`（:23）无引用（`REPO_URL` 在用）。
9. **P3-9 历史未引用字符串**：`reason_*` 8 个（`reason_no_signature` 在用），自 R1 起遗留。
10. **P3-10 离开工作台即丢编辑成果**：`onLeaveTab → clearSelection()` 会重置 `WorkbenchUiState()`（提取/增强结果、SVG 参数回默认）；这是 R8 明确要求的行为（切走再回显示选择器），仅提示产品预期。

## 15.8 仍待真机验证（未验证，不得视为通过）

- 「点 GitHub / 联系作者 → 外部应用 → 返回」后设置页、应用洞察、详情页**实际停在原滚动位置**（不跳底部）；键盘/焦点在窗口重获焦点时的行为。
- 选择器：搜索框/4 段与 2 段分段/排序浮层的 10dp 圆角观感（尤其首尾选中段圆角与 0.5dp 描边贴合）、排序浮层阴影圆角与卡片一致性。
- 工作台：初始无箭头、编辑态返回清选择回选择器、」「更换应用」进选择器带箭头回编辑、切 tab 再回来是选择器并保留搜索词/分段/滚动；选择器 200+ 应用与 300+ 安装包的滚动与图标懒加载。
- 复制：长按列表行/详情行只有轻震 + 底部「已复制」toast（无气泡）；权限/组件行是否出现「气泡 + toast」双提示（P3-4）；图标按钮长按仍有 tooltip。
- 更新链路真机：GitHub API 4xx/5xx、release 附件下载（含 gh-proxy 回退）、`下载并安装 → 下载完成 → 立即安装`、无 `REQUEST_INSTALL_PACKAGES` 授权时的跳转与返回带 hint 弹窗。
- R7 §13.5 与 R7.1 §14.5 仍未验证的全部真机项（跑马灯、14dp 顶底阴影、中心弹窗、根层弹层覆盖状态栏/手势条、Android 13–15 权限与安装授权流）。

## 15.9 判定与清理

**R8 智能路由判定：`NoOne`** —— 关于页 7 行去重、`UpdateViewModel`/`UpdateDownloader`/strings 无旧入口残留、隐私/帮助/边界文案只提「检查更新」、「检查更新→Available（下载并安装）→Downloading→ReadyToInstall（立即安装）→权限/完成」链路与 `notice/consumeNotice` 逻辑完整；现场保留（两处 `focusProperties { canFocus = false }`、两处外链前 `clearFocus()`、8 个滚动面显式 state、ON_RESUME 重扫只换数据不换 `listState`）全部核实；圆角（`SearchCorner/SegmentCorner/SortPopupCorner = 10dp`，搜索框/分段 clip+border 同 shape，排序浮层 clip+border+阴影圆角同步）；工作台（头部顺序与间距、选择器统一 `AppListRow` 64dp/42dp 图标/ABI 徽章、三态返回箭头、`onLeaveTab` 清选择、`switchTab` 未动）；复制（`tooltip_copy` 0 命中、列表/详情行无气泡、toast 生效、图标按钮 tooltip 保留）；构建 61/61 测试通过、0 警告；APK 9,908,285 bytes / 1.2.0(10) / SHA-256 `9a6f3431…1a21` 与交付件逐字节一致、权限未变、150 条目无空名、v2 通过。未发现需返工的源码缺陷，10 项 P3 观察列于 §15.7。

清理：已删除临时 `local.properties`、`app/build`、`core/build`、`build`、`.gradle`、`.kotlin`；保留 `/workspace/AppLens/AppLens-debug.apk`（9,908,285 bytes，SHA-256 `9a6f3431f63c1efdc5b83013cf0ab85a1cb1153b070a8341d1495bb655c01a21`）。

> 后续：R8.1（1.2.1 build 11）见 **§16**。

---

# 16. R8.1 终验（P3-1 / P3-4 / P3-7 / P3-8 清理，版本 1.2.1 build 11）

> 验证方式：读改动源码 + 独立 clean 构建与测试；**未修改任何产品代码**；真机项沿用 §15.8。

## 16.1 改动核查

| 项 | 证据 | 结论 |
|---|---|---|
| 权限行 tooltip=null | `AppDetailScreen.kt:470` `tooltip = null`（注释 R8.1 P3-4）；`onClick = { onShowPermission(entry) }`（:472）仍打开 `PermissionInfoDialog`；`onLongClick = { onCopyName(entry.name) }`（:473）仍复制权限名 | 通过 |
| 组件行 tooltip=null | `AppDetailScreen.kt:510` `tooltip = null`；`onClick = { onShowComponent(component, title) }`（:512）仍打开 `ComponentInfoDialog`；`onLongClick = { onCopy(component.name) }`（:513）仍复制组件名 | 通过 |
| `tooltip_permission_info` / `tooltip_component_info` 已删 | `grep -rn 'tooltip_copy\|tooltip_permission_info\|tooltip_component_info' app/src` → **0 命中**；`defs=287 / refs=279`、**无悬空**，未引用仅 8 个历史 `reason_*` | 通过 |
| 图标按钮 tooltip 保留 | `tooltip_theme/help/back/export/reset/preview/fullscreen/sort/clear/svg_params/contrast` 字符串仍在（`strings.xml:38-48`），Kotlin 侧 18 处引用（如 `AppDetailScreen.kt:113-116`、`AppListScreen.kt:152-153`、`:266`） | 通过 |
| `AppListScreen` 两处跳系统设置前清焦点 | `AppListScreen.kt:104` 取 `LocalFocusManager`；`requestArchiveAccess()` 内 `:121` `focusManager.clearFocus()`（覆盖 `openAllFilesAccessSettings` 与 `READ_EXTERNAL_STORAGE` 两条分支）；「应用详情设置」处 `:209` `focusManager.clearFocus()` → `:210` `openAppDetailsSettings(context)` | 通过 |
| `UpdateChecker.RELEASES_URL` 已删 | `grep -rn RELEASES_URL app/src/main/kotlin` → **0 命中**（`REPOSITORY`/`REPO_URL` 保留在用） | 通过 |
| KDoc / 注释清理 | `UpdateChecker.kt:12`「[检查更新]」、`UpdateDownloader.kt:13`「[检查更新]」、`UpdateViewModel.kt:19`「全部流程只在用户点击「检查更新」时发生」、`AppLensNavHost.kt:229` 改为「应用洞察/详情不再有跳工作台入口，工作台只从底栏进入」；`grep 在线更新\|直链` 全仓仅剩 `VersionHighlights.kt:17` 的**历史变更说明**（保留） | 通过 |
| 版本 | `app/build.gradle.kts:15-16` `versionCode = 11` / `"1.2.1"`；`VersionHighlights.kt:9` `version = "1.2.1"`（changes 首条为本次清理，buildDate `2026-12-23`） | 一致 |

## 16.2 构建 / 测试 / APK（实跑）

```bash
cd /workspace/AppLens
printf 'sdk.dir=/tmp/android-sdk\n' > local.properties      # 验证后已删除
export ANDROID_HOME=/tmp/android-sdk GRADLE_USER_HOME=/tmp/applens-gradle
./gradlew clean :core:test :app:testDebugUnitTest assembleDebug --no-daemon --rerun-tasks
```

```
BUILD SUCCESSFUL in 39s
49 actionable tasks: 47 executed, 2 up-to-date
```

- `:core:test`：**59 / 0 / 0 / 0**；`:app:testDebugUnitTest`：**2 / 0 / 0 / 0**（`VersionHighlightsContractTest`，1.2.1 通过）；合计 **61 / 0 / 0 / 0**；编译警告 **0**。
- APK：`app/build/outputs/apk/debug/app-debug.apk` 与 `/workspace/AppLens/AppLens-debug.apk` 均 **9,907,433 bytes**、SHA-256 `24c5da4270aa39857466c0ed2ef486e80aad18232bb9a02466052014ac17be05`（**逐字节一致**）。
- `aapt2 dump badging`：`versionCode='11' versionName='1.2.1'`、minSdk 26、targetSdk 35、label「应用洞察」、launchable `com.applens.MainActivity`；权限与 1.2.0 **完全一致**（`QUERY_ALL_PACKAGES` / `READ_EXTERNAL_STORAGE(max32)` / `MANAGE_EXTERNAL_STORAGE` / `INTERNET` / `REQUEST_INSTALL_PACKAGES` / 系统注入项）。
- zip：150 条目、本地文件头 150、**空名 0**、`unzip -t` 通过；`apksigner` v2 = true。

## 16.3 剩余 P3（非阻塞）

R8 §15.7 中 P3-1（过期 KDoc）、P3-4（权限/组件行双提示）、P3-7（应用洞察页跳系统设置未清焦点）、P3-8（`RELEASES_URL` 死常量）已闭环；仍保留：P3-2 设置二级页滚动不自持、P3-3 选择器两分段共用 `pickerListState`、P3-5 行禁用焦点的键盘可访问性取舍、P3-6 阴影圆角硬编码 10dp、P3-9 8 个历史 `reason_*` 字符串、P3-10 离开工作台即丢编辑成果（R8 明确要求的行为）。均不阻塞。

## 16.4 判定与清理

**R8.1 最终智能路由判定：`NoOne`** —— 权限/组件行 `tooltip = null` 且单击弹窗、长按复制均保留；`tooltip_copy` / `tooltip_permission_info` / `tooltip_component_info` 全仓 0 命中，字符串无悬空（287/279，未引用仅历史 `reason_*`）；图标按钮 tooltip 全保留；`AppListScreen` 两处跳系统设置前 `clearFocus()`（`:121`、`:209`）；`RELEASES_URL` 已删无引用；更新模块 KDoc 与 NavHost 注释已改为「检查更新」；61/61 测试通过、0 编译警告；APK 9,907,433 bytes / 1.2.1(11) / SHA-256 `24c5da42…be05` 与交付件逐字节一致、权限未变、150 条目无空名、v2 通过。

清理：已删除临时 `local.properties`、`app/build`、`core/build`、`build`、`.gradle`、`.kotlin`；保留 `/workspace/AppLens/AppLens-debug.apk`（9,907,433 bytes，SHA-256 `24c5da4270aa39857466c0ed2ef486e80aad18232bb9a02466052014ac17be05`）。

---

# 17. R9 终验（v1.2.3 图标边缘色彩噪声修复回归，1.2.3 build 13）

> 验证方式：独立像素统计（Pillow 12.3.0 / NumPy 2.3.5，脚本 `artifact/.../qa/verify_pixels.py`）、独立三底色合成与 3x 放大目视（`visual_check.py`）、APK 解包逐字节比对 + `aapt2 dump badging` / `apksigner verify`、`--rerun-tasks` 全量单测、git diff 范围审计。**未修改任何产品代码**；真机项沿用 §15.8。

## 17.1 512 图标像素级独立统计（含旧版对照）

| 指标 | 新 512（v1.2.3） | 修复前（v1.2.2，git HEAD） | 旧备份 v0 | 结论 |
|---|---:|---:|---:|---|
| 尺寸 / 模式 / 字节 | 512×512 RGBA / **254,999 B**（≤512KB） | 512×512 RGBA / 290,349 B | 512×512 RGBA / 256,026 B | 通过 |
| SHA-256 | `c397ef5c…26d4`（与工程师自述一致） | `d8b25abd…00f5` | `4a3773f3…bf8b` | 通过 |
| low(a=1..31) 像素数 | 24,178 | 23,921 | 43,556 | — |
| 青色 `a<32 & G>30 & R<5` | **0** | **11,574** | 10,617 | 通过（自述 11,574 复现属实） |
| low hue p1/p50/p99 | **206.7° / 214.9° / 220.1°** | 180.0° / 211.5° / 240.0° | 180.0° / 216.9° / 240.0° | 通过（与自述逐位一致） |
| 黑色 `a>0 & RGB=0` | **0** | 3,789 | 3,457 | 通过 |
| `a=0` 且 RGB≠0 | **0** | 39 | 0 | 通过 |
| 纯蓝 `(0,0,255)` a=1..63 | **0** | 5,132 | 1,946 | 通过 |
| 低 α(1..63) 离群：`G>B` / `B-R<20` / `R>G` | **0 / 0 / 0** | 0 / 3,789 / 0 | 49 / 3,507 / 0 | 通过 |
| 半径 α≥8 / α≥1 | **99.22% / 99.79%** | 99.22% / 99.81% | 93.78% / 98.23% | 通过（构图与 v1.2.2 一致） |
| 四边最大 alpha | **0** | 0 | 0 | 通过 |
| 外圈环带 alpha 中位数（r 0.70→1.00） | 255→208→151→98→46→8→0，**单调不增 True** | 同曲线附近 | 207→89→12→0 | 通过 |
| any-alpha 外接框 | 510×510（99.6%），中心 (255.5,255.5) 居中 | 510×510 | 500×501 | 通过 |
| 颜色多样性 | 58,686 唯一 RGBA（旧 27,267） | — | 30,620 | 平滑渐变 |

色相平滑度量化（外圈无色环/色带）：新图 `a[1,32)` 色相 std **3.17°**（旧 20.99°），最外环 `r[0.95,1.00)` std **3.27°**（旧 23.50°）；全低 alpha 区色相范围 **206.6°–222.2°**，全部落在蓝色包络 205°–225°（且满足 R≤G≤B）。旧图该区出现 180°/240° 离群。

## 17.2 视觉验证（独立合成，非工程师拼图）

生成证据（`/root/.codebuddy/artifact/2f8a7d30-9c21-4f0b-1da2-fd2d4db17000/qa/`）：

| 文件 | 内容 | 目视结论 |
|---|---|---|
| `new512_white_black_checker.png` | 新 512 分别合成白底 / 黑底 / 16px 棋盘格 | 光晕由蓝到透明平滑淡出，无青色/彩色碎点、无色带或亮边 |
| `cmp_v122_vs_v123_white_checker.png` | 2×2：新/旧 × 白底/棋盘格 | 新图外缘干净；旧图（右列）在白底与棋盘格可见一圈彩虹/青紫杂色环 |
| `zoom3x_top_arc_*.png` | 顶部外圈弧带 256×100 区域 3× 最近邻放大（新白/旧白、新黑/新棋盘格） | 新图渐变连续、无色阶断层；旧图外圈有细碎彩色弧线 |
| `zoom3x_topleft_corner_*.png` | 左上 96×96 角落 3× 放大（新白/旧白/新棋盘格） | 角落透明干净、无残留 RGB |
| `diff_white_new_vs_old_x4.png` | 新 vs 旧白底合成差 ×4 | 差异仅集中在光晕外圈低 alpha 环带（即被修掉的噪声区），主体未变 |

构图核对：主体大小与旧版一致（α≥8 半径同为 99.22%，any-alpha 外接框同为 510×510、中心偏差 0px），四角与四边完全透明。

## 17.3 各密度 mipmap 逐一统计（含旧版基线）

| 资源 | 尺寸 | 新 cyan / black / a0rgb | 旧(HEAD) cyan / black | 四边 αmax | 前景 bbox 占比 / 居中偏差 | 结论 |
|---|---|---|---:|---:|---|---|
| mdpi / launcher | 48×48 | 0 / 0 / 0 | 96 / 86 | 14 | — | 通过 |
| mdpi / foreground | 108×108 | 0 / 0 / 0 | — | 0 | 65.74% / dx −0.5, dy −0.5 px | 通过 |
| hdpi / launcher | 72×72 | 0 / 0 / 0 | 213 / 175 | 11 | — | 通过 |
| hdpi / foreground | 162×162 | 0 / 0 / 0 | — | 0 | 66.05% / −0.5, −0.5 px | 通过 |
| xhdpi / launcher | 96×96 | 0 / 0 / 0 | 383 / 254 | 9 | — | 通过 |
| xhdpi / foreground | 216×216 | 0 / 0 / 0 | — | 0 | 66.20% / −0.5, −0.5 px | 通过 |
| xxhdpi / launcher | 144×144 | 0 / 0 / 0 | 896 / 453 | 6 | — | 通过 |
| xxhdpi / foreground | 324×324 | 0 / 0 / 0 | — | 0 | 66.05% / 0, 0 px | 通过 |
| xxxhdpi / launcher | 192×192 | 0 / 0 / 0 | 1,650 / 739 | 4 | — | 通过 |
| xxxhdpi / foreground | 432×432 | 0 / 0 / 0 | — | 0 | 65.97% / −0.5, −0.5 px | 通过 |

所有 10 张低 α(1..63) 离群 `G>B / B-R<20 / R>G / 纯黑 / 纯蓝` 均为 **0**；前景四边整行/整列 alpha 全 0；launcher 外圈环带 alpha 单调性通过（hdpi/xhdpi 在 r≈0.70–0.74 内部过渡有 ±1/255 的 Lanczos 抖动，不在最外淡出环，肉眼不可见，记为观察项）。

旧版 APK 对比：归档 `/workspace/AppLens-1.2.2-debug.zip` 内 `AppLens-debug.apk`（1.2.2 / versionCode 12）的 5 张 launcher 图标 cyan/black 为 96/86、213/175、383/254、896/453、1,650/739，与上表旧版基线逐项吻合；v1.2.3 APK 已全部归零。

## 17.4 APK 验证

| 项 | 实测 | 结论 |
|---|---|---|
| 文件 | `/workspace/AppLens/AppLens-debug.apk` **9,929,133 bytes**（与自述一致），SHA-256 `547b40d0…b8f5` | 通过 |
| badging | `com.applens` **versionCode=13 / versionName=1.2.3**，minSdk 26，targetSdk 35；权限：`QUERY_ALL_PACKAGES`、`READ_EXTERNAL_STORAGE(max32)`、`MANAGE_EXTERNAL_STORAGE`、`INTERNET`、`REQUEST_INSTALL_PACKAGES` | 通过 |
| 签名 | `apksigner verify`：Verifies，**v2 = true**（v1/v3 false），Signer `CN=Android Debug`，证书 SHA-256 `61adc901…2ac0` | 通过 |
| 包结构 | 150 条目、空名 0、`zipfile.testzip()` = None（无 CRC 错误） | 通过 |
| 10 张 mipmap 比对 | APK 内 `res/mipmap-{mdpi..xxxhdpi}-v4/ic_launcher(_foreground).png` 与仓库 `app/src/main/res/mipmap-*` **10/10 逐字节一致**（尺寸 5,233/10,104/10,080/19,547/16,007/30,902/30,460/59,474/48,127/96,013 B） | 通过 |
| APK 内图标哈希 | xxxhdpi launcher `34126df558f9f17f…d5bb7e`、foreground `5e25ce132a7344b8…69dae2`，与自述前缀一致 | 通过 |
| APK 内像素 | 10 张图标全部 cyan=0 / a>0 黑=0 / a=0 非零 RGB=0；尺寸逐一正确；前景 edge αmax=0；launcher edge αmax=14/11/9/6/4 | 通过 |
| 自适应图标入口 | `res/mipmap-anydpi-v26/ic_launcher.xml` adaptive-icon 引用 background/foreground，资源表 `mipmap/ic_launcher`、`ic_launcher_foreground` 五密度齐全 | 通过 |

## 17.5 功能回归与改动范围

```bash
cd /workspace/AppLens
printf 'sdk.dir=/tmp/android-sdk\n' > local.properties   # 已删除
ANDROID_HOME=/tmp/android-sdk GRADLE_USER_HOME=/tmp/applens-gradle \
  ./gradlew :core:test :app:testDebugUnitTest --no-daemon --rerun-tasks
```

实测：`BUILD SUCCESSFUL in 31s`，**28 actionable tasks: 28 executed**（强制重跑，非 UP-TO-DATE）。

| 套件 | tests | failures | errors | skipped |
|---|---:|---:|---:|---:|
| `:core`（10 个测试类：SignatureParser 6、ImageFormatEncoder 4、Resampler 6、UnsharpMask 4、AcceptanceVerification 18、AppListFormat 5、AppSorting 5、PermissionGlossary 2、UpdateVersion 4、BitmapVectorTracer 5） | **59** | 0 | 0 | 0 |
| `:app`（`VersionHighlightsContractTest`：`versionMatchesBuildConfig`、`changesAndAcceptanceAreNonEmpty`） | **2** | 0 | 0 | 0 |
| **合计** | **61** | **0** | **0** | **0** |

`VersionHighlightsContractTest > versionMatchesBuildConfig` 断言 `BuildConfig.VERSION_NAME == VersionHighlights.version`（1.2.3），changes/acceptance 非空且与 CHANGELOG 1.2.3 条目语义一致（修复图标边缘彩色噪点 / 浮点预乘 / 蓝色包络 / 构图不变）。

`git status --porcelain` 共 **15 项改动、0 未跟踪**，全部落在预期范围：
- 10 张图标：`mipmap-{mdpi,hdpi,xhdpi,xxhdpi,xxxhdpi}/ic_launcher.png` + `ic_launcher_foreground.png`
- `docs/icon-512.png`（254,999 B 新 512）
- 版本/文档：`app/build.gradle.kts`（13 / 1.2.3）、`app/src/main/kotlin/com/applens/update/VersionHighlights.kt`（仅版本串与文案，无逻辑）、`CHANGELOG.md`、`README.md`
- **无功能代码改动**、无新增文件、无权限/Manifest 变更。

## 17.6 发布前一致性

| 位置 | 值 | 一致 |
|---|---|---|
| `app/build.gradle.kts` | `versionCode = 13` / `versionName = "1.2.3"` | 基准 |
| `VersionHighlights.kt` | `version = "1.2.3"`，`buildDate = "2026-12-23"` | 通过 |
| `CHANGELOG.md` 顶部 | `## 1.2.3 — 2026-12-23`（图标噪点修复条目） | 通过 |
| `README.md` | 图标说明 `图标（v1.2.3）…光晕无彩色噪点`；测试数 59+2=61 与实际一致 | 通过 |
| `/workspace/icon-preview/applens-icon-512.png`、`docs/icon-512.png`、`/workspace/AppLens-dev-stats/assets/icon.png` | 三者 SHA-256 同为 `c397ef5cf22413f1089d26671534cf4ac23c7619db8ac7ad0acd531f772726d4`，254,999 B | 通过 |
| APK versionName/versionCode | 1.2.3 / 13（`aapt2 dump badging`） | 通过 |

说明：`docs/UI-REVAMP.md:125` 仍保留 v0 时期「244KB、97.9%」的历史设计记录，属阶段设计文档而非发布说明，不随 1.2.3 变更（非阻塞观察项）。

## 17.7 判定与清理

**R9 最终智能路由判定：`NoOne`** —— 新 512 像素统计与工程师自述**逐项吻合**（sha256 `c397ef5c…26d4`、254,999 B、cyan 0、hue 206.7/214.9/220.1、black 0、a0rgb 0、radius α≥8 99.22%、四边 α=0、外圈 α 单调不增）；低 α(1..63) 无 `G>B` / `B-R<20` / `R>G` / 纯黑 / 纯蓝离群；独立白/黑/棋盘格合成与 3× 放大确认光晕平滑无色带色环，构图与旧版一致；10 张 mipmap 尺寸正确、无噪点、前景四边透明居中，旧版 mipmap 存在的 cyan/black 噪点已全部清零（旧 xxxhdpi 1,650/739 → 新 0/0）；APK 9,929,133 B / 1.2.3(13) / v2 签名通过 / 150 条目完好 / 10 张图标与仓库逐字节一致且无噪点；`--rerun-tasks` 强制重跑 61/61 全部通过（28 tasks executed）；改动范围仅图标资源 + 版本 + 文档，无功能代码越界；四处版本与三份 512 字节一致。未发现需返工缺陷；观察项：hdpi/xhdpi launcher 内部 r≈0.70–0.74 存在 ±1/255 Lanczos 抖动、`docs/UI-REVAMP.md:125` 历史记录未更新，均非阻塞。

清理：已删除临时 `local.properties`、`app/build`、`core/build`、`.gradle`、`.kotlin`、`/tmp/qa-apk`；保留 `/workspace/AppLens/AppLens-debug.apk`（9,929,133 bytes）。验证证据保存在 `/root/.codebuddy/artifact/2f8a7d30-9c21-4f0b-1da2-fd2d4db17000/qa/`（`verify_pixels.py`、`pixel_verify.log`、`visual_check.py`、5 张合成/放大 PNG、修复前 512 备份 `icon-512-v122-prefix.png`）。

---

# 18. R10 终验（v1.2.3 图标二改：主体 92% + 光晕满幅平滑淡出，版本仍为 1.2.3 build 13）

> 验证方式：独立像素统计（Pillow 12.3.0 / NumPy 2.3.5，脚本 `artifact/2f8a7d30-9c21-4f0b-1da2-fd2d4db17000/qa_v2/*.py`）、独立三底色合成与 4×/7× 放大目视、`--rerun-tasks` 全量单测、APK 解包（`aapt2 dump badging` / `apksigner verify` / 10 张 mipmap 逐字节）、`git diff` 范围审计、文档口径逐处核对。**未修改任何产品代码与资源**；真机项沿用 §15.8。
>
> 被验对象：`/workspace/icon-preview/applens-icon-512.png`（226,650 B，MD5 `10a933a6cae73f5634a77831b817b3c6`，与 `docs/icon-512.png`、`/workspace/AppLens-dev-stats/assets/icon.png` 三者同哈希）、`/workspace/icon-preview/applens-icon-hd.png`（2,411,637 B，MD5 `7571b204bfa3360821b89103a54edd45`）、10 张 mipmap、`AppLens-debug.apk`（9,907,021 B，SHA-256 `d623af24107eb3e046b3f21e64ca89ab9fbdf0662122c0a279a2a42d763ec87e`）、`CHANGELOG.md` / `README.md` / `VersionHighlights.kt`。

## 18.1 旧问题复现对照（被否决版 vs 本次二改）

被否决版备份：`artifact/.../icon/applens-icon-512-v123-old.png`（254,999 B，MD5 `b1ab3e4e9eefb9df81ef6b128c2aee5b`）。

| 指标 | 旧 v1.2.3（已否决） | 新 v1.2.3b | 结论 |
|---|---:|---:|---|
| 实心主体 α≥250 外接框 | 390×390（**76.17%**） | **472×472（92.19%）** | 通过（旧"75%"问题已消除） |
| α≥255 外接框 | 388×388（75.78%） | 472×472（92.19%） | 通过 |
| α=255 面积等效半径 | 194.31 | **235.523** | 通过（目标 235.5±1） |
| α≥1 最外半径（光晕外沿） | **255.45**（距画布边 <1px） | **251.68**（距边 4px，r≥252 全 0） | 通过（光晕不再拖到外缘） |
| 外缘 α 剖面 r[248..256) | 17.17 / 15.77 / 14.48 / 13.28 / 11.70 / 7.80 / 3.30 / **0.40** / 0 | 4.64 / 2.55 / 1.32 / 0.68 / **0 / 0 / 0 / 0 / 0** | 通过 |
| 外缘 4px α 落差（r251→255） | **13.28 → 0.40（1px 最大降幅 4.51）** | 0.68 → 0（区间 [250,256) 每步 ≤0.69） | 通过（旧"陡降"已复现并关闭） |
| 外圈直通色最低通道（α<20） | **38.75**（sat 84.46%，饱和蓝） | **209.44**（sat 17.65%，近白） | 通过（旧"蓝色圈"已复现并关闭） |
| 外缘 r[253,255) 最低通道 | 39.5（仍是饱和蓝） | 该处 α 已为 0；α<20 区整体 209.44 | 通过 |
| 外圈色相 std（α<20） | 3.11° | **0.56°** | 通过 |

旧版复现结论：外缘 4px 内 alpha 由 **13.28 陡降到 0.40**、颜色仍是饱和蓝（minch 39.4–39.5、sat 84.2%）——与用户否决理由**逐项吻合**。新图同区 α≤0.68 且去饱和至 minch 209.4，两个否决点均关闭。

## 18.2 几何

| 检查项 | 512 母版 | 2048 HD | 结论 |
|---|---|---|---|
| α≥250 bbox 宽高 / 占比 | 472×472 / **92.1875%** | 1886×1886 / 92.0898%（等效 471.5/512） | 通过 |
| bbox 中心 / 画布中心 | (255.5,255.5) — 偏移 **0** | (1023.5,1023.5) — 偏移 **0** | 通过 |
| α=255 面积等效半径 | **235.523** | **235.532** | 通过（≈235.5±1） |
| α=255 最外像素半径 | 235.526 | 235.530 | 通过 |
| α≥250 最外像素半径 | 235.624 | 235.631 | 通过（bbox 472 成立） |
| α≥1 最外半径 | 251.679 | 251.690 | 通过 |
| 画布四边 max α | 0（上/下/左/右） | 0 | 通过 |
| 四角 α | 0/0/0/0 | 0/0/0/0 | 通过 |
| α=0 但 RGB≠0 | 0 | 0 | 通过 |

自适应前景（5 张 foreground，尺寸 108/162/216/324/432）：

| 密度 | 尺寸 | 主体 bbox（α≥250） | 占比 | 中心 | 四边 max α |
|---|---:|---|---:|---|---:|
| mdpi | 108 | 66×66 | 61.11% | (53.5,53.5) = 画布中心 | 0 |
| hdpi | 162 | 98×98 | 60.49% | (80.5,80.5) 居中 | 0 |
| xhdpi | 216 | 132×132 | 61.11% | (107.5,107.5) 居中 | 0 |
| xxhdpi | 324 | 196×196 | 60.49% | (161.5,161.5) 居中 | 0 |
| xxxhdpi | 432 | **262×262** | **60.65%**（=66%×92%） | (215.5,215.5) 居中 | 0 |

launcher 五密度主体占比均为 91.67%（44/48、66/72、88/96、132/144、176/192，±1px 量化；母版 92.19%），中心全部落在画布中心，四边 max α=0。自适应合成（白色背景 + 72dp 圆形遮罩，`adaptive_masked_white_384.png`）：主体占视窗 91%，遮罩内光晕平滑淡出。

## 18.3 径向平滑性

1px 环带 α 均值（半径按 512 标度）：

| r | 230–234 | 235 | 236 | 237 | 238 | 239 | 240 | 241 | 242 | 243 | 244 | 245 |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| 512 | 255.0 | 249.2 | 209.0 | 169.5 | 136.3 | 107.9 | 83.5 | 63.7 | 48.1 | 35.3 | 25.3 | 17.6 |
| 2048 | 255.0 | 249.3 | 209.8 | 170.0 | 136.1 | 107.6 | 83.8 | 64.2 | 48.3 | 35.5 | 25.5 | 17.7 |

| r | 246 | 247 | 248 | 249 | 250 | 251 | 252 | 253 | 254 | 255 | 256 |
|---|---|---|---|---|---|---|---|---|---|---|---|
| 512 | 11.9 | 7.5 | 4.6 | 2.5 | 1.3 | 0.7 | 0 | 0 | 0 | 0 | 0 |
| 2048 | 11.9 | 7.6 | 4.7 | 2.6 | 1.3 | 0.7 | 0 | 0 | 0 | 0 | 0 |

| 检查项 | 512 | 2048 | 结论 |
|---|---|---|---|
| 0.25px 剖面自 r=236 单调不增 | True（最大回升 0.000） | True（0.000） | 通过 |
| 平台 / 台阶 / 鼓包 | 0.25px 全 72 bin 无回升；零增量点仅出现在主体内与 α≤0.7 的量化尾段 | 同 | 通过 |
| 一阶差分最大位置（0.25px 剖面） | r=236.88（−11.06/0.25px） | r=236.38（−11.18） | 通过（**不在最外缘**） |
| 一阶差分最大位置（1px 环带） | r=235（−40.23，主体→光晕起辉边） | r=236（−39.81） | 通过（外缘 r≥250 每步 ≤0.7） |
| r=250 处 α | 2.00（0.25px 剖面） | 2.00 | 通过（≤3） |
| r∈[250,256] 逐像素降幅 | 0.64 / 0.68 / 0 / 0 / 0 / 0 | 0.63 / 0.69 / 0 / 0 / 0 / 0 | 通过（≤1） |
| r≥252 处 α=0 | 是 | 是 | 通过 |
| 画布最外 4px | 全 0 | 全 0 | 通过 |
| 核函数 255·(1−t)⁴（Rb=235.5、R=256）拟合 | 指数 **4.002**，平均残差 0.21/255，最大 1.20/255 | 4.002 / 0.21 / 1.23 | 通过（确为 (1−t)⁴，余量正好 8%） |
| 各密度 mipmap 归一化剖面 r≥236 单调不增 | 5 张 launcher + 5 张 foreground 全 True | — | 通过 |

口径说明（非缺陷）：工程师自述的 r=240…256 剖面（95.8/74.0/56.5/…/0.2）是其核函数 255·(1−t)⁴ 的**点采样值**（f(240)=94.7、f(241)=73.1、f(245)=21.1、f(250)=1.87），按环带统计的实测均值为 83.5/63.7/…/1.3。我用 0.25px 分区均值、1px 环带均值、解析拟合三种口径互相印证；所有验收判据按**自述口径与实测口径双口径均通过**。

## 18.4 颜色 / 噪声

| α 分桶 | 像素数 | 最低通道均值 | 饱和度均值 | 色相 p1 / p99 | 色相 std |
|---|---:|---:|---:|---|---:|
| α<20 | 10,092 | **209.44**（旧 38.75） | **17.65%**（旧 84.46%） | 211.9° / 214.3° | **0.56**（旧 3.11） |
| 20≤α<63 | 5,536 | 163.46 | 35.64% | 211.6° / 214.1° | 0.58 |
| 63≤α<128 | 4,192 | 127.96 | 49.62% | 209.4° / 211.9° | 0.66 |
| α≥128 | 179,172 | 81.97（含图案本体，p1=4） | 62.20% | 图案本体决定，不适用 | — |

- 青色（α<32 且 G>30 且 R<5）**0**；纯黑（α>0 且 RGB=0）**0**；纯蓝 (0,0,255)（1≤α≤63）**0**；α=0 且 RGB≠0 **0**；低 α(1..63) 离群 `G>B` / `B−R<20` / `R>G` 各 **0**（新旧 512 均为 0，本版不回归）。
- 分环带（由内向外单调去饱和提亮、无色相离群）：r[235.5,240) 最低通道 94.5 / sat 61.4% → r[240,245) 153.9 / 39.4% → r[245,250) 203.0 / 20.1% → r[250,252) 225.3 / 11.6%；全部低 α 色相落在 209°–215° 单一蓝色包络。
- 10 张 mipmap（仓库）与 APK 内 10 张：青色 / 纯黑 / 纯蓝 / α=0 非零 RGB / 低 α 离群**全部 0**；α<20 最低通道 209.5–210.8、sat 17.1–17.6%、色相 std 0.55–0.58（mdpi、xxxhdpi launcher 与 xxxhdpi foreground 逐桶复测一致）。

## 18.5 视觉（自己合成，未使用工程师的图）

证据在 `/root/.codebuddy/artifact/2f8a7d30-9c21-4f0b-1da2-fd2d4db17000/qa_v2/`：

| 文件 | 内容 | 目视结论 |
|---|---|---|
| `new_white.png` / `new_black.png` / `new_checker.png` | 新 512 分别合成白底 / 黑底 / 16px 棋盘格 | 白底光晕收窄近白，**无蓝圈、无分界**；黑底亮晕连续淡出；棋盘格浅白晕平滑无色带 |
| `white_x6_new_vs_old.png` | 左新 / 中旧（白底）+ 右 与白差 ×6 | 差异只在光晕环带：旧版为一圈宽饱和蓝晕（r≈195–510），新版收窄至 r235.5–252 且去饱和；主体内部完全一致 |
| `zoom4x_arc_new_white_black_checker_oldwhite.png` | 右上弧带 212×110 区域 4× 最近邻 | 新图三底色过渡连续、无台阶/色带；末片（旧白底）可见外缘蓝晕硬切 |
| `zoom7x_body_edge_new_white_black_vs_oldwhite.png` | 顶部主体边界 100×44 区域 7× | 主体→光晕 1px 起辉边后连续衰减，无锯齿；旧版同处为宽蓝晕 |
| `adaptive_masked_white_384.png` | 自适应图标（白底 + 72dp 圆遮罩） | 主体占视窗 91%，遮罩内光晕平滑淡出，无环 |
| `downscale_128_64_white.png` | 128px / 64px 实际显示尺寸 | 无可见环 / 硬边 / 蓝圈 |
| `old_white.png` / `old_black.png` / `old_checker.png` | 旧版同法合成（对照） | 白底与棋盘格可复现一圈蓝色晕圈（用户否决点） |

目视判定：白底与棋盘格上**未发现可见环、硬边或蓝圈**，光晕由主体边界连续淡出到透明；旧版蓝色晕圈在同方法下可稳定复现。**满足用户新要求，不判 Engineer。**

## 18.6 工程回归

```bash
cd /workspace/AppLens
printf 'sdk.dir=/tmp/android-sdk\n' > local.properties      # 验证后已删除
ANDROID_HOME=/tmp/android-sdk GRADLE_USER_HOME=/tmp/applens-gradle \
  ./gradlew :core:test :app:testDebugUnitTest --no-daemon --rerun-tasks
```

实测：`BUILD SUCCESSFUL in 32s`，**28 actionable tasks: 28 executed**（强制重跑，非 UP-TO-DATE）。

| 套件 | tests | failures | errors | skipped |
|---|---:|---:|---:|---:|
| `:core`（10 类：SignatureParser 6 / ImageFormatEncoder 4 / Resampler 6 / UnsharpMask 4 / AcceptanceVerification 18 / AppListFormat 5 / AppSorting 5 / PermissionGlossary 2 / UpdateVersion 4 / BitmapVectorTracer 5） | 59 | 0 | 0 | 0 |
| `:app`（`VersionHighlightsContractTest` 2） | 2 | 0 | 0 | 0 |
| **合计** | **61** | 0 | 0 | 0 |

编译警告 **0**；`VersionHighlightsContractTest versionMatchesBuildConfig` 通过（`VersionHighlights.version == BuildConfig.VERSION_NAME == 1.2.3`）。

| 项 | 实测 | 结论 |
|---|---|---|
| APK | `/workspace/AppLens/AppLens-debug.apk` **9,907,021 B**，SHA-256 `d623af24107eb3e046b3f21e64ca89ab9fbdf0662122c0a279a2a42d763ec87e`（与自述一致） | 通过 |
| badging | `com.applens` **versionCode=13 / versionName=1.2.3**，minSdk 26、targetSdk 35 | 通过（版本未升） |
| 签名 | `apksigner verify`：Verifies，**v2 = true**（v1/v3 false），`CN=Android Debug`，证书 SHA-256 `61adc901…2ac0`（与 R9 同一证书） | 通过 |
| 包结构 | 150 条目、空名 0、`testzip()` = None | 通过 |
| 权限 | `QUERY_ALL_PACKAGES` / `READ_EXTERNAL_STORAGE(max32)` / `MANAGE_EXTERNAL_STORAGE` / `INTERNET` / `REQUEST_INSTALL_PACKAGES` + 系统注入项，与前版一致 | 通过 |
| 10 张 mipmap | APK 内 `res/mipmap-{mdpi..xxxhdpi}-v4/ic_launcher(_foreground).png` 与仓库 **10/10 逐字节一致**（4,483 / 9,136 / 8,694 / 18,125 / 14,106 / 28,835 / 27,686 / 56,564 / 44,158 / 92,043 B） | 通过 |
| 图标哈希 | xxxhdpi launcher SHA-256 `3c7fa2b5e1fde626…`、foreground `d53517adcadaa602…`（与自述前缀一致；自述把这两项标成 md5，实为 SHA-256 前缀，值无误） | 通过 |
| 自适应入口 | `res/mipmap-anydpi-v26/ic_launcher.xml`：background=`@color/ic_launcher_background`(#FFFFFF)、foreground=`@mipmap/ic_launcher_foreground`，五密度齐全 | 通过 |

改动范围 `git status --porcelain`：**14 项、0 未跟踪** —— 10 张图标 + `docs/icon-512.png` + `VersionHighlights.kt`（仅版本说明字符串）+ `CHANGELOG.md` + `README.md`；**`app/build.gradle.kts` 未改（13 / 1.2.3）、无功能代码、无 Manifest / 权限 / 字符串资源改动**。

文档口径核对：

| 位置 | 实测文本 | 一致 |
|---|---|---|
| `CHANGELOG.md:7`（1.2.3 条目） | "实心主体占画布 92%…剩余全部为光晕并平滑淡出至画布边缘透明（r≥250 处 alpha ≤3/255、边缘 0，单调不增无台阶）…外层去饱和提亮至近白" | 通过（对应实测 92.19% / r250=2.0 / 边缘 0 / minch 209.4） |
| `README.md:10` | "实心主体占画布 92%，剩余余量全部为光晕…白底 / 棋盘格 / 黑底均无边界、无蓝圈、无彩色噪点" | 通过 |
| `VersionHighlights.kt:15/20/26`（changes 1 / acceptance 1–2 / acceptance 末条） | 主体 92%、余量 8% 全部光晕并收敛 alpha=0、`alpha≥250 外接直径 471px±1`、主体更饱满 | 通过（实测像素计数 472、几何直径 471，均在 ±1 内） |
| 过时表述残留 | 全仓 `99%` 仅剩 `CHANGELOG.md:11`（**1.2.2 历史条目**），README / 代码 / 其它文档 0 命中 | 通过 |

## 18.7 观察项（非阻塞，无 P1/P2）

1. **O-1 光晕起辉边（设计预期）**：α 在 r=235.5 与主体连续（255→209 于 1px 内），但颜色由主体边缘深蓝切到光晕亮蓝，白底合成亮度 r234→237 为 68.5→95.4→177.1→201.3，即在 r≈236–237 形成约 2px 亮描边。属"光晕自边界起辉"的固有形态，4×/7× 连续无锯齿，128/64px 与桌面尺寸不可见；若要更内敛可换更平缓的核起始（如 (1−t)⁶ 或加 1px 过渡）。**非缺陷。**
2. **O-2 小密度 launcher 占比 91.67%**：48/72/96/144/192 px 的 α≥250 外接框比母版 92.19% 少 0.5 个百分点，为像素量化（176/192 而 192×0.9219=177.0）。
3. **O-3 dev-stats 文案滞后（本次约束内不可改）**：`/workspace/AppLens-dev-stats/{dev_stats.json:23,25,31,33、README.md:29、index.html:101}` 的 1.2.3 条目仍是被否决版描述（"透明边缘彩色噪点…约 99% 占比不变"），而 `assets/icon.png` 已同步为新图（MD5 `10a933a6…`、226,650 B）；按本次约束**未改动**其 json / html / README，需产品侧另行同步。
4. **O-4 自述哈希标签错位**：xxxhdpi launcher / foreground 报的 `3c7fa2b5…`、`d53517ad…` 实为 SHA-256 前缀（MD5 为 `e5ef82e5…`、`33612da4…`），哈希值本身正确。
5. **O-5 自述径向剖面为点采样**：见 §18.3 口径说明。
6. 沿用 R8/R9 遗留 P3：设置二级页滚动不自持、选择器两分段共用 `pickerListState`、行 `canFocus=false` 的键盘可访问性取舍、`AppListScreen:359` 阴影圆角硬编码、8 个历史 `reason_*` 字符串、离开工作台即丢编辑成果、`docs/UI-REVAMP.md:125` v0 时期"97.9%"历史记录；真机项见 §15.8。

## 18.8 判定与清理

**R10 智能路由判定：`NoOne`** —— 旧否决点全部复现并关闭（旧：α≥250 仅 76.17%、α≥1 拖到 r=255.45、外缘 4px 内 13.28→0.40、外圈 minch 38.75/sat 84.5%；新：472×472=92.19%、α≥1 止于 251.68、r≥252 全 0、α<20 minch 209.44/sat 17.7%）；几何（512/2048 α=255 等效半径 235.523/235.532、中心偏移 0、四边四角 α=0）；径向平滑（0.25px 与 1px 两口径单调不增、无平台鼓包、最大一阶差分落在主体边界 r≈235–236 而非外缘、r250=2.0≤3、[250,256) 每步降幅 ≤0.69、核函数拟合指数 4.002 / 残差 ≤1.2/255）；颜色噪声（青 / 黑 / 纯蓝 / α=0 非零 RGB / 低 α 离群全 0，分环带单调去饱和）；视觉（独立白 / 黑 / 棋盘格合成 + 4×/7× 放大 + 128/64px，无环无硬边无蓝圈）；自适应前景五密度 60.65%（262/432=66%×92%）居中且四边透明；61/61 单测通过、0 警告；APK 9,907,021 B / 1.2.3(13) / v2 通过 / 150 条目 / 10 张 mipmap 逐字节一致；改动范围仅图标资源 + 版本说明 + 文档，版本号未升；CHANGELOG / README / VersionHighlights 与新图事实一致，无过时"99%"残留（仅 1.2.2 历史条目保留）。**无需返工，不判 Engineer、不判 QA 自修。**

清理：已删除临时 `local.properties`、`app/build`、`core/build`、`build`、`.gradle`、`.kotlin`；保留 `/workspace/AppLens/AppLens-debug.apk`（9,907,021 bytes）。证据目录 `/root/.codebuddy/artifact/2f8a7d30-9c21-4f0b-1da2-fd2d4db17000/qa_v2/`：`geo.py`、`radial.py`、`analyze.py`、`cliff.py`、`color.py`、`mip.py`、`mipradial.py`、`fgradial.py`、`visual.py`、`gradle.log`、12 张合成/放大 PNG、`apk_icons/`。

---

# 19. R11 终验（v1.2.3 功能轮：图标换 98% 主体 + 含光晕 100%；顶 / 底栏 14dp 阴影改锤子音乐 9-patch 实测剖面；版本仍 1.2.3 build 13）

> 验证方式：独立 Pillow 12.3.0 / NumPy 2.3.5 像素统计（脚本 `artifact/2f8a7d30-9c21-4f0b-1da2-fd2d4db17000/qa_r11/*.py`，**未采信工程师给出的任何表格与剖面数字**，46 行阴影 alpha 由本轮自行从 9-patch 读图提取、Kotlin 侧 stops 由本轮自行解析源码）；独立白底 / 黑底 / 棋盘格合成 + 4× 放大目视；`clean` 全量重跑单测与 `assembleDebug`；APK 解包（`aapt2 dump badging` / `apksigner verify` / 10 张 mipmap 逐字节 / 加密哈希）；`git status` 范围审计；文档逐句核对。**未修改任何产品代码与资源**（`git diff` 中 `SmartisanBars.kt` 仅注释两处，见 §19.12）。
>
> 被验对象：`/workspace/icon-preview/candidate-98-512.png`（234,874 B，SHA-256 `464f80c8…65fcd`）、`candidate-98-hd.png`（2,452,441 B，SHA-256 `4f0a4145…14a30`）、`app/src/main/res/mipmap-*/ic_launcher(_foreground).png`（10 张）、`docs/icon-512.png`、`/workspace/AppLens-dev-stats/assets/icon.png`、`SmartisanTokens.kt`（`BarShadowProfile`）、`AppLensNavHost.kt`、`AppLens-debug.apk`（9,931,037 B，SHA-256 `dfb2adaa…47e`）。
>
> 真机/模拟器仍不可用（沿用 §15.8）：阴影为数值 + 栅格化模拟验证，**未声称真机渲染**；图标视觉为本轮自行合成，未使用工程师的图。

## 19.1 图标几何（512 母版 / 2048 HD，独立统计）

| 指标 | candidate-98-512 | candidate-98-hd (2048) | 自述 | 结论 |
|---|---|---|---|---|
| α≥250 外接框 / 占比 | **502×502 / 98.0469%** | **2008×2008 / 98.0469%** | 502 / 98.05% | 通过 |
| α≥1 外接框 / 占比 | **512×512 / 100.0000%** | 2044×2044 / 99.8047% | 512=100% | 通过（512 为 100%；2048 因缩放留 2px 空边，见 O-1） |
| α≥250 框中心 vs 画布中心 | (255.5,255.5) 偏移 **0** | (1023.5,1023.5) 偏移 **0** | 居中 | 通过 |
| α≥1 框中心 | (255.5,255.5) 偏移 **0** | (1023.5,1023.5) 偏移 **0** | — | 通过 |
| 四角 α | **0 / 0 / 0 / 0** | 0 / 0 / 0 / 0 | 四角 0 | 通过 |
| 四边 max α | **1**（每边仅 12 px 为 1，其余 0；α≥2 为 0） | **0** | 边缘 0 | 通过（α=1/255 视觉即透明；CHANGELOG 的"边缘 0"取 512 严格值有 1/255 尾差，见 O-2） |
| 最外非零像素半径 | **255.57**（画布半径 256） | 1022.31（等效 255.58） | 外接 100% | 通过 |
| α=0 但 RGB≠0 | **0** | 0 | 无 | 通过 |

哈希一致性（逐字节）：`candidate-98-512.png` = `icon-preview/applens-icon-512.png` = `AppLens/docs/icon-512.png` = `AppLens-dev-stats/assets/icon.png`（同为 SHA-256 `464f80c8b3aad21b66abab97f0fc1d8b064f4c8607039b948ba0be0b6de65fcd`，234,874 B）；`candidate-98-hd.png` = `icon-preview/applens-icon-hd.png`（`4f0a4145…`，2,452,441 B）；`candidate-98-preview.png` = `applens-icon-preview.png`（`45a7745a…`）。**5/5 全等**，无"跑版"。

## 19.2 径向 α 剖面（1px 环带均值，中心 (W−1)/2）

| r（512 标度） | 249 | 250 | 251 | 252 | 253 | 254 | 255 | 256 |
|---|---|---|---|---|---|---|---|---|
| 512 环带均值 | 255.00 | 255.00 | 233.57 | 140.89 | 69.73 | 26.21 | 5.48 | 0.11 |
| 2048 环带均值 | 255.00 | 255.00 | 232.44 | 138.93 | 68.19 | 25.28 | 4.96 | 0.08 |

| 检查 | 实测 | 结论 |
|---|---|---|
| 环带均值单调不增（r≥246） | 是（255→0.11 全程无回升） | 通过（无台阶/鼓包） |
| 光晕跨度 | 主体边界 r≈251 → 画布边 r≈256，约 5px 完成 255→0 | 通过（98% 主体 + 2% 光晕的必然形态） |
| 一阶差分最大位置 | 落在 **r=252～253**（主体→光晕起辉边，−92.7/1px），不在最外缘（r≥254 步降 ≤20.7，r≥255 步降 ≤5.4） | 通过（外缘无陡降） |
| α>3 的最外半径 | 255.08（即 **r≥255.5 起 α≤1**） | 见 O-3（CHANGELOG 的 `r≥250 处 ≤3/255` 为旧版 92% 口径，**已失效**） |
| 最外 1px 环带 α 均值 | 0.11（r=256） | 通过 |

## 19.3 颜色 / 噪声（沿用 §18 判据，本轮独立复算）

| 项 | 512 | 2048 | 判据 | 结论 |
|---|---:|---:|---|---|
| 青色（α<32 且 G>30 且 R<5） | **0** | 0 | 0 | 通过 |
| 纯黑（α>0 且 RGB=0） | **0** | 0 | 0 | 通过 |
| 纯蓝 (0,0,255)（1≤α≤63） | **0** | 0 | 0 | 通过 |
| α=0 且 RGB≠0 | **0** | 0 | 0 | 通过 |
| 低 α 离群 G>B / R>G | **0 / 0** | 0 / 0 | 0 | 通过 |
| 低 α 离群 B−R<20 | **224**（全部 α=1、RGB=(236,245,255)、饱和 7.5%） | 3852（同族） | 0 | 见 O-4（判据临界，非缺陷） |

| α 分桶 | 像素数 | 最低通道均值 | 平均饱和度 | 结论 |
|---|---:|---:|---:|---|
| 1≤α<5 | 932 | **233.87** | 8.29% | 通过（近白去饱和，非暗边） |
| 5≤α<20 | 1,328 | 222.08 | 12.80% | 通过 |
| 20≤α<63 | 1,732 | 194.02 | 23.62% | 通过 |
| 63≤α<128 | 1,468 | 152.81 | 39.84% | 通过 |
| 128≤α<250 | 1,908 | 102.00 | 58.87% | 通过 |
| α≥250（主体） | 197,820 | 81.71 | 62.19% | 通过 |

（注：`α<20` 若把 α=0 的透明像素算进去会得到 minch≈8.7 的假读数；本轮已按 1≤α<20 口径分离，透明区 RGB 恒为 0 → 无黑边、无暗角。）

## 19.4 各密度 mipmap（10 张，逐一实测）

| 密度 | ic_launcher 尺寸 | 主体(α≥250) | α≥1(含光晕) | 四角 | 四边 maxα | ic_launcher_foreground 尺寸 | 主体占比 | 含光晕占比 | 主体框中心 vs 画布中心 | 四边 maxα |
|---|---|---|---|---|---:|---|---:|---:|---|---:|
| mdpi | 48 | 46×46 = **95.83%** | 48×48 = 100% | 0 | 166 | 108 | 69×69 = **63.89%** | 72×72 = **66.67%** | (53.0,53.0) vs 53.5（−0.5） | **0** |
| hdpi | 72 | 70×70 = 97.22% | 72×72 = 100% | 0 | 121 | 162 | 104×104 = 64.20% | 108×108 = 66.67% | (80.5,80.5) 偏移 0 | **0** |
| xhdpi | 96 | 94×94 = 97.92% | 96×96 = 100% | 0 | 77 | 216 | 138×138 = 63.89% | 142×142 = 65.74% | (107.5,107.5) 偏移 0 | **0** |
| xxhdpi | 144 | 140×140 = 97.22% | 144×144 = 100% | 0 | 28 | 324 | 209×209 = 64.51% | 214×214 = 66.05% | (161.0,161.0) vs 161.5（−0.5） | **0** |
| xxxhdpi | 192 | 188×188 = 97.92% | 192×192 = 100% | 0 | 15 | 432 | 278×278 = 64.35% | 286×286 = 66.20% | (215.5,215.5) 偏移 0 | **0** |

- 10 张全部无颜色违规：青色 / 纯黑 / 纯蓝 / α=0 非零 RGB / G>B / B−R<20 / R>G **全为 0**；低 α 色相单一、无噪点。
- 自适应前景：整构图 **65.7%–66.7%** 居中（±0.5px 为偶数画布的栅格取整），主体 63.89%–64.51%，四边四角 α=0 → 与自述"66% 居中 / 主体 63.9–64.5%"吻合（xxhdpi 64.51% 超出上限 0.01pp，为像素量化，见 O-1）。
- 10 张径向 α 由主体边界向外 1px 环带**单调不增**（例：xxxhdpi foreground 253.3→185.7→61.9→8.1→0.1→0；xhdpi foreground 254.5→179.7→22.0→0），无 Lanczos 振铃/过冲。
- mdpi/hdpi 等 launcher 四边 maxα=166/121 是"构图铺满 100% + 圆盘边界正好压在画布边"的粗采样抗锯齿结果（非透明边泄漏）；自适应前景五张四边恒 0。

## 19.5 重采样方式核查（是否 BOX / 面积平均）

把 2048 母版预乘 alpha 后分别用 Pillow `BOX` 与 `LANCZOS` 缩到各密度，与仓库文件逐像素比对：

| 密度 | ic_launcher BOX 平均/最大 α 差 | LANCZOS 平均/最大 α 差 | RGB 平均差 BOX / LANCZOS |
|---|---|---|---|
| mdpi | **0.026 / 0.5** | 0.656 / 11.1 | **0.201** / 7.158 |
| hdpi | **0.022 / 0.5** | 0.430 / 13.5 | **0.200** / 6.872 |
| xhdpi | **0.017 / 0.5** | 0.333 / 13.2 | **0.198** / 5.978 |
| xxhdpi | **0.013 / 0.5** | 0.260 / 13.6 | **0.195** / 5.543 |
| xxxhdpi | **0.011 / 0.5** | 0.225 / 12.5 | **0.194** / 4.401 |

结论：5/5 与 **BOX（面积平均）** 逐像素一致（差 ≤0.5 即 8bit 取整），与 LANCZOS 差一个量级（最大 13.6/255，且正是"噪点"来源）→ 自述"BOX 重采样、Lanczos 会出噪点"**属实**。

## 19.6 阴影参考：本轮自行从 9-patch 提取（未用给定表）

`/tmp/sm2repo/app/src/main/res/drawable-xxhdpi/title_bar_shadow.9.png` 12×48；第 0 行（横拉标记 6px）、末行、首列、末列为 9-patch 标记，内容区 **10×46**。逐行 alpha（横向 10 列完全相同，已验证 `np.all(row==row[:, :1])`）：

```
34 33 20 19 18 18 17 16 15 14 14 13 12 11 10 10 9 8 8 7 7 6 6 5 5
4 4 4 3 3 3 3 2 2 2 2 2 1 1 1 1 1 1 1 1 1 0
```

- 46 行、内容区 RGB 唯一值 **(0,0,0)**（纯黑）、单调不增 True、峰值 34/255 = **13.33%**、末行 0。
- 与工程师自述的 46 段剖面**逐点一致**，但本轮的数值来自独立读图，非引用。

## 19.7 源码 stops 与 Compose 分段线性曲线（自行解析 + 复算）

- 解析 `SmartisanTokens.kt` 的 `BarShadowProfile.alphas`：46 个值 = `34,33,20,19,18,18,17,16,15,14,14,13,12,11,10,10,9,8,8,7,7,6,6,5,5,4,4,4,3,3,3,3,2,2,2,2,2,1,1,1,1,1,1,1,1,0`（`/255f`）→ 与参考**逐点 0 差**（max 0.000/255）。
- `topStops`：fraction = i/45（0→1，升序），alpha = alphas[i]；`bottomStops`：alpha = alphas[45−i]（时间轴反向，fraction 仍升序）；`Color.copy(alpha=…)` 只改 α、RGB 恒 (0,0,0)（`barShadow=Color(0x22000000)`，日夜同为 0x22000000）。
- Compose `Brush.verticalGradient(colorStops=…)` 在相邻 stop 间线性插值 → 在 t=i/45 处 **误差恒为 0**；1001 点细采样与参考线性插值比对 max = **0.000/255**（实现曲线与"参考剖面直接铺满 0..1"数学等价）。

**关键 t 三点对照（参考 / 实现 / 旧线性 13.3%→0）**

| t | 参考（行内插） | 实现（Compose curve） | 旧线性 | 旧/新倍数 |
|---|---|---|---|---|
| 0.045 | **19.98/255 = 7.83%** | **19.98/255 = 7.83%** | 32.47/255 = 12.73% | 1.63× |
| 0.2 | **14.00/255 = 5.49%** | **14.00/255 = 5.49%** | 27.20/255 = 10.67% | 1.94× |
| 0.5 | **5.50/255 = 2.16%** | **5.50/255 = 2.16%** | 17.00/255 = 6.67% | **3.09×** |
| 0.8 | **2.00/255 = 0.78%** | **2.00/255 = 0.78%** | 6.80/255 = 2.67% | 3.40× |

误差（实现−参考）四点均为 **+0.00/255**。

## 19.8 方向 / 尺寸 / 造型 / 触摸 / 主题

| 检查 | 源码实测 | 结论 |
|---|---|---|
| 顶栏方向 | `startY = topEdge`（= 状态栏 + 顶栏高）、`endY = topEdge + 14dp`；`topStops` fraction 0 = 34/255 → **贴栏最深**，向下渐隐 | 通过 |
| 底栏方向 | `startY = bottomEdge − 14dp`、`endY = bottomEdge`；`bottomStops` = `alphas.asReversed()`，fraction 0 = 0、fraction 1 = 34/255 → **贴栏最深**，向上渐隐 | 通过 |
| 高度 | `BarShadowHeight = 14.dp`，`topEdge = topInsetPx + TopBarHeight`，绘制矩形高 = `shadowHeight` | 通过（仍 14dp） |
| 颜色 | `barShadow = Color(0x22000000)`（日/夜同值，纯黑 RGB=0），α 由剖面逐点覆盖 | 通过（纯黑底，不再作线性两端色） |
| 旧线性残留 | `grep verticalGradient` 仅 `AppLensNavHost.kt:336/348` 两处，均为 `*stops.toTypedArray()`；无 `listOf(barShadow, Color.Transparent)` | 通过 |
| 不拦截触摸 | 阴影仅 `Canvas(Modifier.matchParentSize())` + `drawRect`，`pointerInput/clickable` 在该文件仅出现在注释中（328 行）；不占布局 | 通过 |
| 日夜一致 | `topShadowStops`/`bottomShadowStops` 由 `remember(tokens.barShadow)` 派生，两主题 token 同值、剖面为常量 | 通过 |
| 旧描述残留（非历史） | 仅 CHANGELOG 1.1.0 历史条目（"约 13.3% → 0"）与注释里作对比说明，无旧实现/旧描述遗留 | 通过 |

## 19.9 14dp@xxhdpi 栅格化模拟（42px，未真机）

按像素中心 t=(j+0.5)/42 采样：参考 46 行缩放 → 42 行，实现曲线 → 42 行，旧线性 → 42 行。

| 行 0..7（α/255） | 0 | 1 | 2 | 3 | 4 | 5 | 6 | 7 |
|---|---|---|---|---|---|---|---|---|
| 参考(42px) | 33.5 | 25.1 | 19.3 | 18.2 | 18.0 | 17.1 | 16.0 | 15.0 |
| 实现(42px) | **33.5** | **25.1** | **19.3** | **18.2** | **18.0** | **17.1** | **16.0** | **15.0** |
| 旧线性 | 33.6 | 32.8 | 32.0 | 31.2 | 30.4 | 29.5 | 28.7 | 27.9 |

- 实现 − 参考（42 行逐行）：max **0.00**、mean **0.00**；**不存在比参考更重的中段**。
- 中段（t 0.2–0.7）均值：参考 **7.41** = 实现 **7.41**，旧线性 **19.02**（旧是参考 2.57×）。
- 对照图 `shadow_strips_ref_impl_old_x6.png`（左参考 / 中实现 / 右旧线性，6× 纵向放大）：左中肉眼一致，右侧中段明显更黑 → 与"锤子剖面"一致，旧"阴影太大"已消除。
- 说明：本轮**无法真机渲染**，上述为数值 + 像素化模拟；真机项仍待 §15.8 清单。

## 19.10 工程回归（本轮实跑）

```bash
cd /workspace/AppLens && printf 'sdk.dir=/tmp/android-sdk\n' > local.properties
ANDROID_HOME=/tmp/android-sdk GRADLE_USER_HOME=/tmp/applens-gradle \
  ./gradlew clean :core:test :app:testDebugUnitTest assembleDebug --no-daemon
```

`BUILD SUCCESSFUL in 11s`，`49 actionable tasks: 22 executed, 27 from cache`；代码编译警告 0。`local.properties` 用后即删。

| 套件 | tests | failures | errors | skipped |
|---|---:|---:|---:|---:|
| `:core`（10 类：SignatureParser 6 / ImageFormatEncoder 4 / Resampler 6 / UnsharpMask 4 / AcceptanceVerification 18 / AppListFormat 5 / AppSorting 5 / PermissionGlossary 2 / UpdateVersion 4 / BitmapVectorTracer 5） | 59 | 0 | 0 | 0 |
| `:app`（VersionHighlightsContractTest） | 2 | 0 | 0 | 0 |
| **合计** | **61** | **0** | **0** | **0** |

## 19.11 APK 校验

| 项 | 实测 | 结论 |
|---|---|---|
| 文件 | `/workspace/AppLens/AppLens-debug.apk` **9,931,037 B**，SHA-256 `dfb2adaac605d7ed37539e97e20700b59b21b5079802e5ad64b0eb142c37347e` | 通过（与我本轮 `clean` 重建结果、与自述 `dfb2adaa…47e` 三方同哈希，构建可复现） |
| badging | `com.applens` **versionCode='13' versionName='1.2.3'**，minSdk 26 / targetSdk 35 | 通过（未升版） |
| 签名 | `apksigner verify --verbose`：Verifies；**v2 = true**（v1/v3/v3.1/v4 false）；`CN=Android Debug`，证书 SHA-256 `61adc901…e2ac0`（与 R9/R10 同一证书） | 通过 |
| 包结构 | 150 条目，`testzip()` = None | 通过 |
| 10 张 mipmap | APK 内 `res/mipmap-{mdpi..xxxhdpi}-v4/ic_launcher(_foreground).png` 与仓库 **10/10 逐字节一致**（4,786 / 9,225 / 8,982 / 17,405 / 14,141 / 27,637 / 27,034 / 55,088 / 44,081 / 91,309 B） | 通过 |
| 自适应入口 | `mipmap-anydpi-v26/ic_launcher.xml`：`@color/ic_launcher_background` 底 + `@mipmap/ic_launcher_foreground` 前景 | 通过 |

## 19.12 改动范围审计（`git status --porcelain`）

**18 项修改、0 未跟踪**（`AppLens-debug.apk`、`app/build`、`core/build`、`.gradle`、`.kotlin`、`local.properties` 均为 `.gitignore` 忽略，非未跟踪污染）：

| 类别 | 文件 | 结论 |
|---|---|---|
| 图标资源（11） | `docs/icon-512.png` + 5 密度 × `ic_launcher.png` / `ic_launcher_foreground.png` | 在范围内 |
| 阴影实现（3，含注释） | `SmartisanTokens.kt`（+57：`BarShadowProfile`、注释口径）、`AppLensNavHost.kt`（+15/−…：两处 `colorStops`、注释）、`SmartisanBars.kt`（**仅 2 处注释**，无逻辑改动） | 在范围内（无越界功能代码） |
| 版本说明 / 文档（4） | `CHANGELOG.md`、`README.md`、`docs/UI-REFERENCE.md`、`VersionHighlights.kt`（仅 `changes`/`acceptance` 文案） | 在范围内 |
| 版本号 / 构建脚本 / 权限 / 字符串 | `app/build.gradle.kts`、`AndroidManifest.xml`、`strings.xml` **未改** | 通过 |

## 19.13 文档口径核对

| 位置 | 实测文本要点 | 结论 |
|---|---|---|
| `CHANGELOG.md:7`（1.2.3 图标） | "主体 98% / 光晕剩余 2% / 含光晕外接 100% / 四角透明 / 单调不增无台阶" | 通过（98.05% / 100% / 四角 0 / 单调 True） |
| `CHANGELOG.md:7` 内 **"r≥250 处 alpha ≤3/255"** | 实测 r=250 环带 **α=255**；α>3 延到 **r=255.08**（α≤1 自 r≥255.5） | **FAIL（旧 92% 版残留口径）→ 见 I-1** |
| `CHANGELOG.md:8`（1.2.3 阴影） | "贴边 13.3%、t=0.2 约 5.5%、t=0.5 约 2.2%、远端 0；原先 13.3%→0 线性" | 通过（19.98/14.00/5.50/0 逐点吻合；旧线性 3.09×） |
| `README.md:5` / `:10` / `:43` | 图标 98%/含光晕 100%/四角透明；阴影"贴边 13.3% → 中段约 5.5% → 远端 0，非线性" + 独立条目 | 通过 |
| `VersionHighlights.changes[0..1]` | "主体 98%、光晕 2%、含光晕外接 100%" / "贴边 34/255 只占极短一段，t=0.2 约 5.5%、t=0.5 约 2.2%、远端 0" | 通过 |
| `VersionHighlights.acceptance[0..1]` | "98%（α≥250 外接 502px@512 / 2008px@2048）、含光晕 100%（512px@512）、前景 66% 居中、主体 63.9–65%"；"贴栏约 13.3%、往下 2dp 约 8%、两侧方向正确、不占布局不拦截触摸、日夜一致" | 通过（几何逐项吻合；"往下 2dp ≈8%"实测 6.5%，"约"字口径见 O-5） |
| `docs/UI-REFERENCE.md:10` | 已补"高度 14dp、剖面取自锤子音乐 9-patch 实测（贴边 34/255≈13.3% → t=0.2 5.5% → t=0.5 2.2% → 远端 0，线性不再；见 `BarShadowProfile`）" | 通过（**第 10 行确已补充**） |
| 旧口径残留（92% / 8% / 471px / 13.3% 线性） | 全仓仅 `CHANGELOG.md:40`（**1.1.0 历史条目**）、`docs/UI-REVAMP.md` 历史设计文档；现行 README/VersionHighlights/UI-REFERENCE/代码 0 命中 | 通过（历史条目不算） |

## 19.14 视觉（本轮自行合成，未用工程师的图）

证据：`artifact/2f8a7d30-9c21-4f0b-1da2-fd2d4db17000/qa_r11/`（`new_white.png`、`new_black.png`、`new_checker.png`、`zoom4x_top_new_*.png`、`downscale_128_white.png`、`downscale_64_white.png`、`downscale_64_black.png`、`shadow_strips_ref_impl_old_x6.png` 等）。

- 白底：主体占画布 98%，外缘 5px 由深蓝经浅蓝平滑过渡到白，**无蓝圈、无硬切、无分界台阶**（4× 放大顶部弧带连续）；128px / 64px 桌面尺寸无可见环。
- 黑底：亮晕连续淡出到黑，无灰晕、无脏边。
- 棋盘格：仅最外 5px 半透，无彩色噪点、无方格渗色。
- 与 92% 旧图相比，光晕环带由 ~16px 收到 ~5px（符合"98% 主体"的新方案），主体构图与配色未变。

## 19.15 判定与清理

**R11 智能路由判定：`Engineer` —— 仅 1 处文档数值（`CHANGELOG.md:7` 的"r≥250 处 alpha ≤3/255"为新图已失效的旧口径）。** 除该行外全部通过：图标 512 α≥250 = 502×502 = **98.0469%**、α≥1 = 512×512 = **100%**、四角 0、中心偏移 0、最外非零半径 255.57、八点径向剖面单调（255.00→0.11）；青色/纯黑/纯蓝/α=0 非零 RGB/低 α 离群（G>B、R>G）全 **0**，低 α 层最低通道 233.87→102.00 逐层去饱和；4 份 512 与 2 份 2048 哈希两两一致；10 张 mipmap 尺寸/居中/前景四边透明/占比（64%±/66%±）与 BOX 重采样全部吻合（BOX 逐像素 ≤0.5，LANCZOS 差 10×）；阴影参考 46 行本次独立读图为 `34…0`（纯黑、单调），源码 46 个 alpha 与之 0 差，Compose 曲线在 t=i/45 与 1001 点细采样误差均 **0.000/255**，t=0.045/0.2/0.5/0.8 逐点吻合且比旧线性轻 1.6×/1.9×/3.1×/3.4×，42px 栅格化后中段均值 **7.41 = 7.41**（旧 19.02）；顶栏 startY=栏底、底栏终点=栏顶方向正确，仍 14dp / 纯黑 / 无 pointerInput / 日夜同剖面 / 旧 `listOf(barShadow, Transparent)` 写法已清零；61/61 单测通过；APK 9,931,037 B、`dfb2adaa…47e`、1.2.3(13)、v2 通过、150 条目、10 张图标逐字节一致；改动仅 18 项、0 未跟踪、无功能代码越界。

**ISSUES（1 项，文档口径）**
- **I-1（P3，必须改文案，不涉及代码/资源）**：`CHANGELOG.md:7` 1.2.3 条目保留 "r≥250 处 alpha ≤3/255"，该值来自 92% 旧图标（当时 r=250 α=2.0）；现图 r=250 α=**255**，α≤3 实际出现在 **r≥255.1**（α≥1 最外 255.57）。建议改为"r≥255 处 alpha ≤2/255"或删除该括号从句。修正后无需重建 APK、无需重跑单测。

**观察项（非阻塞，不判缺陷）**
- **O-1** 2048 的 α≥1 外接为 2044×2044（99.80%），非 100%（缩放留 2px 空边）；VersionHighlights 的"100%"已限定 `@512`，成立。xxhdpi 前景主体 64.51%，比"63.9–64.5%"上限高 0.01pp（像素量化）。
- **O-2** 512 四边各有 12 px 为 α=1/255（合计 48 px），四角与其余边界为 0；这是"含光晕外接正好 100%"的必然结果，CHANGELOG 写"边缘 0"属严格值差 1/255，肉眼不可见。
- **O-3** 见 I-1。
- **O-4** 旧判据"低 α 离群 B−R<20"本轮命中 224 px（全部 α=1、RGB (236,245,255)、饱和 7.5%）：新图光晕更薄、更快到近白，B−R 从 30 收到 19 越过阈值，属判据临界而非噪声（色相 std 极低、无青/黑/纯蓝）。
- **O-5** `VersionHighlights.acceptance` "往下 2dp 左右已降到约 8%"：实测 t=0.143（2dp）为 16.5/255 = **6.5%**；8%（20/255）出现在 t≈0.044（≈0.6dp）。"约"字口径可接受，若追求精确可写"2dp 已降到 6.5%"。
- **O-6** 阴影 9-patch 内容高 46px@xxhdpi ≈ 15.3dp，token 取 14dp（与 `smartisan_tokens.xml` 一致），纵向 46→42 行压缩属设计约定，非缺陷（19.9 已验证压缩后与参考 42px 采样等价）。
- 沿用 R8–R10 遗留 P3 与真机项（§15.8、§18.7）。

清理：已删除临时 `local.properties`、`app/build`、`core/build`、`.gradle`、`.kotlin`、`/tmp/qa11_apk`、`/tmp/qa11_apk2`；保留 `/workspace/AppLens/AppLens-debug.apk`（9,931,037 B，与工程师自述同哈希）。证据目录 `/root/.codebuddy/artifact/2f8a7d30-9c21-4f0b-1da2-fd2d4db17000/qa_r11/`：`check_icon.py`、`check_mip_resample.py`、`check_shadow.py`、`icon_out.txt`、`mip_out.txt`、`mip_radial_out.txt`、`shadow_out.txt`、`apk_icons_out.txt`、`gradle.log`、`shadow_42px_alpha.txt`、8 张合成/放大/对照 PNG。

---

## 20. §20 R12 终验（v1.2.3 图标 t50 + 顶栏图标统一 + 支持开发者页）

| 项 | 内容 |
|---|---|
| 验证对象 | `/workspace/AppLens` 本轮三项改动（图标 t50、顶栏图标统一、支持开发者页）；不升版，仍 1.2.3 build 13 |
| 方法 | 独立读像素/解析路径/光栅化拟合/源码走查/临时 `local.properties`（`/tmp/android-sdk`）`clean :core:test :app:testDebugUnitTest assembleDebug --rerun-tasks`/`aapt2 dump badging`/`apksigner verify`/`git status`；未真机渲染 |
| 证据目录 | `/root/.codebuddy/artifact/2f8a7d30-9c21-4f0b-1da2-fd2d4db17000/qa_r12/`（`check_icons.py`、`check_icons2.py`、`check_icons_vectors.py`、`icons_out.txt`、`icons2_out.txt`、`topbar_icon_compare.png`、`moon_orig_vs_stretch_overlay.png`、`t50_triple.png`、`t50_white.png`、`t50_black.png`、`t50_checker.png`、`gradle.log`） |
| **最终路由** | **`Engineer`** — 见 I-1（MOON 横向 4/3 拉伸造成月牙圆弧椭圆变形，P1 视觉缺陷）；另 I-2（APK 体积/哈希自述不可复现，P3 取证口径） |

### 20.1 图标 t50（源 / 文档 / 预览 / 10 张 mipmap / APK）

512 与 2048 逐字节核对（SHA-256 前 16 位）：

| 文件 | 尺寸 | 字节 | SHA-256₁₆ | 结论 |
|---|---:|---:|---|---|
| `/workspace/applens-v0-trim/v0-trim-t50-512.png` | 512×512 | 278,586 | `358f50e6cc27a0d1` | 基准 |
| `docs/icon-512.png` | 512×512 | 278,586 | `358f50e6cc27a0d1` | 通过（逐像素 0 差） |
| `/workspace/icon-preview/applens-icon-512.png` | 512×512 | 278,586 | `358f50e6cc27a0d1` | 通过（逐像素 0 差） |
| `/workspace/applens-v0-trim/v0-trim-t50-2048.png` | 2048×2048 | 2,577,283 | `bb03d894fed4660e` | 基准 |
| `/workspace/icon-preview/applens-icon-hd.png` | 2048×2048 | 2,577,283 | `bb03d894fed4660e` | 通过（逐像素 0 差） |
| `/workspace/icon-preview/applens-icon-preview.png` | 1600×1140 | 658,443 | `a50ccd7f6d772939` | 通过（三底色肉眼与自合成 `t50_triple.png` 一致） |
| `/workspace/AppLens-dev-stats/assets/icon.png` | 512×512 | 234,874 | `464f80c8b3aad21b` | 通过（仍为旧图，本轮未同步 GitHub） |

512 alpha 剖面与异常像素（沿用 R9–R11 判据）：

| 判据 | 实测 | 结论 |
|---|---|---|
| α≥250 外接 | (43,43)–(468,468) = **426×426 = 83.203%**（像素面积 54.27%） | 通过（自述 83.2%） |
| α≥10 / α≥1 外接 | 498/512 = **97.266%**、505/512 = **98.633%**（bbox 498×501 / 505×507） | 通过（自述 97.27% / 98.63%，为线性外接占比） |
| 质心 / 四边四角 | (255.41,255.10) vs 理想 (255.50,255.50)，偏移 ≤0.40px；四边四角 α 全 **0** | 通过 |
| 径向单调 | r≤201 均值 255.00 → r=240 44.62 → 250 8.21 → 255 0.99 → 256 0.63 → r≥260 全 0 | 通过 |
| 异常像素（512/2048 及 10 张 mipmap 共 15 文件） | cyan(α<32,G>30,R<5) / 纯黑 / 纯蓝(0,0,255,1≤α≤63) / a0rgb / 低 α `G>B` `R>G` `B−R<20` **全 0** | 通过 |

5 密度 10 张 mipmap：尺寸 48/72/96/144/192（`ic_launcher`）与 108/162/216/324/432（`ic_launcher_foreground`）正确；前景 α≥250 核心外接占比 **54.63% / 54.94% / 55.09% / 54.94% / 54.86%**，与 66%×83.203% = **54.91%** 偏差 ≤0.28pp；质心偏差 ≤0.5px、四边 α=0；与 t50 源 BOX/LANCZOS 重采样平均绝对差 0.58–1.02/255；APK 内 `res/mipmap-{mdpi..xxxhdpi}-v4/ic_launcher(_foreground).png` **10/10 逐字节一致**。三底色（白/黑/棋盘格）与预览拼图肉眼检查：光晕柔和、无蓝圈/硬边/彩色噪点。

### 20.2 顶栏图标统一（发现变形 → I-1）

`SmartisanTokens.kt` 已删 `TopBarHelpIconSize`，四处顶栏按钮均用 `TopBarIconSize = 24.dp`。`SmartisanIconVectors.kt` 中 MOON 对原 Material `brightness_2` 仅作 x'=2+(x−5)·4/3 横向拉伸。以 cairosvg 10× 光栅化并做轴对齐椭圆拟合：

| 图标 / 版本 | 光学 bbox（24dp viewport） | W×H | W/H | 墨迹面积 | 外弧半轴 a(x)/b(y)，a/b | 内弧 a/b |
|---|---|---:|---:|---:|---|---|
| MOON 原始 `brightness_2` | x=5..20, y=2..22 | 15×20 | **0.750** | 107.42 | 10.014/10.004 = **1.001**（正圆） | **1.000**（正圆） |
| MOON 本轮拉伸后 | x=2..22, y=2..22 | 20×20 | **0.995** | 143.37 | 13.355/10.005 = **1.335**（椭圆） | **1.334**（椭圆） |
| HELP (`help_outline`) | x=2..22, y=2..22 | 20×20 | 1.000 | 147.35 | — | — |
| SUN (`wb_sunny`) / BACK (`arrow_back`) | x=1..23,y=0.6..22.4 / x=4..20,y=4..20 | 22×21.9 / 16×16 | 1.005 / 1.000 | 106.76 / 66.87 | — | — |

横向放大 **1.333×**、墨迹面积 **+33.5%**；月牙原本内外两条正圆弧被拉成长轴在 x 方向的椭圆，`topbar_icon_compare.png` 与 `moon_orig_vs_stretch_overlay.png` 可见月牙明显变胖、外侧弧度变平。属各向异性形变而非等比缩放 → **I-1，判 Engineer**。

### 20.3 「支持开发者」页

| 检查点 | 实测 | 结论 |
|---|---|---|
| 入口位置 | `SettingsAboutScreen.kt:477-486` 在「关于」组卡片内、崩溃日志行之前；`AppLensNavHost.kt:198-202` 底栏仍 3 项（应用洞察/图标工作台/设置与关于），无第 4 Tab | 通过 |
| 页面与返回 | `SettingsPage.SUPPORT` 二级页，`BackHandler(enabled = page != ROOT)` 与顶栏返回均回 ROOT；`SupportDeveloperScreen` 由 `LaunchedEffect(Unit)` 先 `loadLocal` 再 `fetchRemote` | 通过 |
| 永久隐藏 | `SettingsRepository.supportHidden` = DataStore `booleanPreferencesKey("support_hidden")`（默认 false）；仅 `setSupportHidden(true)` 被确认弹窗 `onPrimary` 调用（`SettingsAboutScreen.kt:162-166`），设置/代码均无恢复入口 | 通过 |
| 6 项数据卡 | `stats.code.main.lines`=11,759 行代码、`test_cases`=61 项测试、`versions_count`=11 个版本迭代、`commits`=6 次代码提交、`user_messages`=23 条需求沟通、`formatHours(12.3)`=12.3 小时开发时长；与 `assets/dev_stats.json` 一致 | 通过 |
| 禁用字段 | 全项目文本仅 `assets/dev_stats.json:134` 有 `"tool_calls": 497`；`DevStats` 模型未声明该字段且 `Json { ignoreUnknownKeys = true }`，不解析不展示；strings.xml/代码无 `tool_calls` 或 AI 努力类展示文案（`support_stats_title`=「这些数字背后的努力」属人力表述） | 通过 |
| 收款码 | `sponsor_wechat_qr.png` 510×510 `911e962b…8556`、`sponsor_alipay_qr.png` 708×708 `f8dd8a9f…3551`，与 `/tmp/sm2repo/app/src/main/res/drawable-nodpi/` 逐字节一致，APK 内 `res/drawable-nodpi-v4/` 逐字节一致；点击 `Dialog` 看大图，`saveQrToGallery` 存 `Pictures/应用洞察/`（API≥29 MediaStore IS_PENDING，26–28 `insertImage`），成功/失败/加载失败 Toast 见 `strings.xml:331-333` | 通过 |
| 远端与兜底 | `REMOTE_URL = https://oddstep.github.io/AppLens-dev-stats/dev_stats.json`，GET，`connectTimeout=readTimeout=8000ms`，`useCaches=false`，上限 512KB；异常/非 200/解析失败返回 null 保留本地；沙箱网络不可达（curl 8s 超时）故未能实测远端响应，代码路径核对通过 | 通过（静态） |
| 隐私/帮助一致性 | `strings.xml:285-287` 与 `help_body` 已声明主动打开「支持开发者」页只读联网、不上传用户数据；`AndroidManifest.xml:13` INTERNET 注释同步 | 通过 |

### 20.4 工程回归与文档口径

- `GRADLE_USER_HOME=/tmp/applens-gradle ./gradlew clean :core:test :app:testDebugUnitTest assembleDebug --no-daemon --rerun-tasks` → **BUILD SUCCESSFUL in 41s，49 tasks executed**；`:core` 59/59 + `:app` 2/2 = **61/61 通过，0 失败/0 错误/0 跳过**；1 条 Kotlin 弃用警告（`insertImage`，API 26–28 兜底，非阻塞）。临时 `local.properties` 已删除。
- `aapt2 dump badging`：`com.applens` **versionCode='13' versionName='1.2.3'**，minSdk 26 / targetSdk 35；`apksigner verify --verbose`：**Verifies，v2=true**（v1/v3/v3.1/v4=false）；`unzip -t` 153 条目无错。
- APK 实测：`app/build/outputs/apk/debug/app-debug.apk` **10,120,154 B**，SHA-256 `5967951f8b8ddb7341de722aa5028b6a1a075e8b04c2b281da45b1edeb7fb86c`（与 R11 基线 9,931,037 B + 新增 QR 151,609 B + dev_stats 3,317 B + dex 32,286 B 增量吻合）；工程师自述 **9,512,650 B / `ff8c4921…25`** 在全盘均不可复现 → **I-2**。根目录 `AppLens-debug.apk` 仍为 R11 旧包（9,931,037 B / `dfb2adaa…47e`）。
- `git status --short`：22 项修改 + 5 项新增（assets/dev_stats.json、DevStatsRepository.kt、SupportDeveloperScreen.kt、2 张 QR），均在范围内，0 未跟踪临时文件；未 commit/push。
- `CHANGELOG.md` / `README.md` / `VersionHighlights.kt` 已统一 t50「83.2% 圆盘 + 含光晕接近 100%」，无 98% 主体口径残留（仅 `assets/dev_stats.json` 内历史版本描述残留 98%，该字段不解析不展示）；但三处均写「月亮路径横向微调/横向展开至 2..22」，需随 I-1 一并修正。

### 20.5 判定与观察项

**R12 智能路由：`Engineer`（最多 1 轮反馈）。**

**ISSUES**
- **I-1（P1，源码视觉缺陷，`SmartisanIconVectors.kt:21`）**：MOON 仅沿 x 轴 4/3 拉伸，将 Material `brightness_2` 的 15×20（AR 0.750）正圆月牙（外/内弧 a/b=1.001/1.000）拉成 20×20（AR 0.995）椭圆月牙（a/b=1.335/1.334，墨迹 +33.5%），肉眼明显变胖。建议恢复官方等比路径，改以**统一光学尺寸**达成一致：两图标同为 24dp 容器但统一按 22dp optical size 等比绘制（MOON 13.75×18.33、HELP 18.33×18.33），或让 HELP 等比缩至与 MOON 原比例一致；不要各向异性拉伸 MOON。同步修正 `SmartisanIconVectors.kt:15,19-20` 注释与 `CHANGELOG.md:8`、`README.md:47`、`VersionHighlights.kt:16,23` 的「横向微调/2..22 包围盒」表述。
- **I-2（P3，取证口径）**：自述 APK 9,512,650 B / `ff8c4921…25` 不可复现；独立 clean 重建为 10,120,154 B / `5967951f…86c`，与 R11→R12 资源增量精确吻合；根目录旧 APK 未刷新。建议工程师以真实重建产物回报哈希。

**观察项（非阻塞）**
- **O-1（P3 潜在健壮性）**：`DevStatsRepository.kt:64-76` 每 8KB 分片直接 `String(chunk, …)` 解码，若远端 JSON 中文多字节字符恰跨 8192 边界会产生替换字符致解析失败并静默回退本地；当前 8,716 B 底包恰在 8192 处为完整字符边界故无实害。建议改用 `ByteArrayOutputStream` 累积后整体解码。
- **O-2**：真机/模拟器不可用，未做运行时视觉与相册写盘实测；本文视觉结论来自 10× 矢量光栅化与三底色像素合成。

清理：临时 `local.properties` 已删；未改产品代码/资源、未 commit/push、未触碰 `/workspace/AppLens-dev-stats`、未写任何令牌；证据全部落在 `/root/.codebuddy/artifact/2f8a7d30-9c21-4f0b-1da2-fd2d4db17000/qa_r12/`。

---

## 21. §21 R12 修复回归（MOON 等比恢复 + APK 产物一致 + 分片解码）

| 项 | 内容 |
|---|---|
| 验证对象 | §20 判定 `Engineer` 的 3 项修复（I-1 MOON 路径恢复、I-2 APK 同步、O-1 一次性 UTF-8 解码）；不升版，仍 1.2.3 build 13 |
| 轮次 | 第 2 轮（最后一轮，最多 1 轮反馈），独立实测、不采信自述 |
| 证据 | `/root/.codebuddy/artifact/2f8a7d30-9c21-4f0b-1da2-fd2d4db17000/qa_r12/`（`check_r21_vectors.py`、`r21_topbar_icons.png`、`gradle_r21.log`） |
| **最终路由** | **`NoOne`** — I-1 / I-2 / O-1 全部关闭，61/61 通过，APK 逐字节可复现 |

### 21.1 I-1 顶栏 MOON 等比恢复

`SmartisanIconVectors.kt:19` MOON pathData 与 `HEAD` 官方 Material `brightness_2` **逐字节一致**（`M10 4c4.41 0 8 3.59 8 8s-3.59 8-8 8…`）；仅新增说明注释「全部路径保持官方原样，顶栏按钮统一以 24dp 等比显示，不做各向异性变形」。`TopBarHelpIconSize` 无残留，`SmartisanBars.kt:94,102,118,126` 四处均 `iconSize = dims.TopBarIconSize`（24.dp）。

以 cairosvg 10×/40× 光栅化 + 椭圆拟合实测：

| 图标 | bbox（24dp viewport） | W×H | W/H | 墨迹面积 | 外弧 a/b | 内弧 a/b |
|---|---|---:|---:|---:|---:|---:|
| **MOON（本轮）** | x=5.00..19.90, y=2.00..21.90 | **15×20** | **0.750** | **107.42** | 10.014/10.004 = **1.001**（正圆） | 9.969/9.972 = **1.000**（正圆，rms 0.0072dp） |
| MOON（§20 失败态） | x=2.10..21.90, y=2.00..21.90 | 20×20 | 0.995 | 143.37 | 1.335（椭圆） | 1.334（椭圆） |
| HELP / SUN / BACK | 2..22 / 1..23 / 4..20 | 20×20 / 22×21.9 / 16×16 | 1.000 / 1.005 / 1.000 | 147.35 / 106.76 / 66.87 | — | — |

`r21_topbar_icons.png` 肉眼确认月牙恢复标准窄月形，无变胖/弧度变平；文案 `CHANGELOG.md:8`、`README.md:47`、`VersionHighlights.kt:16,23`、`SmartisanTokens.kt:229` 已统一为「官方 24dp 矢量、24dp 等比无变形、仅移除问号 22dp 特例」；现行文档/代码精确检索「横向微调 / 横向展开 / 2..22 / TopBarHelpIconSize / 98%」**0 命中**（仅 1.1.0 历史条目「64/32」误匹配 `4/3` 字面）。**I-1 关闭。**

### 21.2 I-2 工程回归与 APK 产物一致

| 项 | 实测 | 结论 |
|---|---|---|
| 构建 | `clean :core:test :app:testDebugUnitTest assembleDebug --no-daemon --rerun-tasks`：**BUILD SUCCESSFUL in 42s，49 tasks executed**；`:core` 59 + `:app` 2 = **61/61 通过**，0 失败/0 错误/0 跳过；临时 `local.properties` 已删 | 通过 |
| 根目录 APK vs 构建产物 | `AppLens-debug.apk` 与 `app/build/outputs/apk/debug/app-debug.apk` 均 **10,120,154 B**，SHA-256 均 **`f9f8207e6af892efcd2fa090fe315390adf45f2165bbbee6d2637eba2d8670b4`**，`cmp` 逐字节一致，与工程师回报完全一致且本次独立 clean 重建可复现 | 通过 |
| badging / 签名 | `aapt2 dump badging`：`com.applens` **versionCode='13' versionName='1.2.3'**；`apksigner verify --verbose`：**Verifies，v2=true**；153 条目 `unzip -t` 无错 | 通过 |
| APK 资源 | 10 张 mipmap 与仓库 **10/10 逐字节一致**；`sponsor_wechat_qr.png`(47,428 B)、`sponsor_alipay_qr.png`(104,181 B)、`assets/dev_stats.json`(8,716 B) 均已入包且逐字节一致 | 通过 |

**I-2 关闭。**

### 21.3 O-1 分片解码修复与快速抽验

`DevStatsRepository.kt:64-77` 已改为 `java.io.ByteArrayOutputStream` 累积原始字节，循环结束才 `buffer.toString(Charsets.UTF_8.name())` 一次性解码，仍保留 8KB 分片读、512KB 上限与异常兜底，跨多字节中文字符边界问题消除。**O-1 关闭。**

快速抽验（不重复 §20 全量）：`docs/icon-512.png` SHA-256₁₆ `358f50e6cc27a0d1`、四角 0、α≥250 外接 426/512=**83.203%**（α≥10 498×501、α≥1 505×507，同 §20 口径）；两张 QR 与 sm2repo 逐字节一致（`911e962b…` / `f8dd8a9f…`）；`/workspace/AppLens-dev-stats/assets/icon.png` 仍为旧图 `464f80c8b3aad21b`（未同步 GitHub）；`CHANGELOG.md` / `README.md` / `VersionHighlights.kt` 与本轮事实一致，无 98% 口径或 MOON 拉伸残留；`git status --short` 为 22 项修改 + 5 项新增（含本次 `docs/QA-REPORT.md`），0 未跟踪临时文件。

### 21.4 最终判定

**R12 修复回归最终智能路由：`NoOne`。** §20 的 I-1（P1 月牙变形）、I-2（P3 APK 取证）、O-1（P3 UTF-8 分片健壮性）全部关闭；无新增问题，无需返工。约束遵守：未 commit/push、未改产品代码/资源、未触碰 `/workspace/AppLens-dev-stats`、未写令牌、临时 `local.properties` 已清理。

---

## 22. §22 R13 终验（支持开发者数据解析修复与在线数据源核对）

| 项 | 内容 |
|---|---|
| 验证对象 | 「支持开发者」页 6 张数据卡全 `0`、「数据已同步至」为空的修复；版本仍 **1.2.3 (versionCode 13)** |
| 轮次 | 独立回归 **1 轮（最终结论）**，不采信工程师自述，全部自行复跑/取证 |
| 根因 | `:app` 缺 `org.jetbrains.kotlin.plugin.serialization` → `@Serializable` data class 未生成 `$$serializer` → `Json.decodeFromString<DevStats>` 抛 `MissingKSerializer` 类异常，被 `loadLocal`/`fetchRemote` 的 `runCatching` 静默吞掉并返回全零 `DevStats()`（`generated_at=""` 即「数据已同步至」为空） |
| 修复 | `gradle/libs.versions.toml` 新增 `kotlin-serialization` 插件别名，`app/build.gradle.kts` 应用；新增 `DevStatsRepositoryParseTest`；把最新 `dev_stats.json`（`generated_at=2026-12-24 11:57`、`code.main.lines=12322`、62 测试、11 版本、6 提交、33 需求沟通、26.4 小时）复制入 `app/src/main/assets/dev_stats.json` 并同步测试断言 |
| **最终路由** | **`NoOne`** — 62/62 通过，序列化器入 DEX，本地/APK/线上三处 JSON 逐字节一致，APK 与回报哈希一致；无阻塞问题 |

### 22.1 独立构建与测试实测

命令：`printf 'sdk.dir=/tmp/android-sdk\n' > local.properties && GRADLE_USER_HOME=/tmp/applens-gradle ./gradlew clean :core:test :app:testDebugUnitTest assembleDebug --no-daemon --rerun-tasks`（结束后已删临时 `local.properties`）。

| 项 | 实测 | 结论 |
|---|---|---|
| 构建 | **BUILD SUCCESSFUL in 40s，49 actionable tasks: 49 executed**（全量 `--rerun-tasks`，无缓存） | 通过 |
| JUnit 汇总 | **62/62 通过**，0 failures / 0 errors / 0 skipped；`:core` 59 + `:app` 3（含 `DevStatsRepositoryParseTest.bundledAssetDeserializesToRealStats` 1 项） | 通过 |
| 测试明细 | `AcceptanceVerificationTest` 18、`SignatureParserTest` 6、`ResamplerTest` 6、`AppListFormatTest` 5、`AppSortingTest` 5、`BitmapVectorTracerTest` 5、`ImageFormatEncoderTest` 4、`UnsharpMaskTest` 4、`UpdateVersionTest` 4、`VersionHighlightsContractTest` 2、`PermissionGlossaryTest` 2、`DevStatsRepositoryParseTest` 1 | 通过 |
| 根目录 APK vs 构建产物 | `AppLens-debug.apk` 与 `app/build/outputs/apk/debug/app-debug.apk` 均 **10,120,394 B**，SHA-256 均 **`dccb74b0dc5853448cbdff4487b8f38e7d8d48fa843059021704331d685d0f37`**，`cmp` 逐字节一致，与工程师回报完全一致且独立重建可复现 | 通过 |
| badging / 签名 / 压缩包 | `aapt2 dump badging`：`com.applens` **versionCode='13' versionName='1.2.3'**；`apksigner verify --verbose`：**Verifies，v2=true**（v1=false、v3=false）；`unzip -t` 153 条目无错 | 通过 |

### 22.2 序列化器生成核验（根因直接证据）

- `javap -classpath app/build/tmp/kotlin-classes/debug`：三个 `GeneratedSerializer` 实现均存在且含 `deserialize`/`getDescriptor`/`childSerializers`：
  `com.applens.data.repository.DevStats$$serializer`、`DevCodeStats$$serializer`、`DevMainCodeStats$$serializer`。
- APK `classes9.dex` `strings` 中三条描述符全部命中：`Lcom/applens/data/repository/DevStats$$serializer;`、`DevCodeStats$$serializer;`、`DevMainCodeStats$$serializer;`；`dexBuilderDebug/out` 内对应 `.dex` 亦存在。
- 结论：编译器插件已生效，反序列化不再走抛异常→全零兜底路径。

### 22.3 数据源一致性与字段映射

| 来源 | 大小 | SHA-256 | 结论 |
|---|---:|---|---|
| `app/src/main/assets/dev_stats.json` | 9,016 B | `20d04da5e72dc29a5c98e7007d64b6b5b01461b5cb87546a827ffba82b3ade65` | 基准 |
| `/workspace/AppLens-dev-stats/dev_stats.json` | 9,016 B | `20d04da5e72dc29a5c98e7007d64b6b5b01461b5cb87546a827ffba82b3ade65` | `cmp` 逐字节一致 |
| APK 内 `assets/dev_stats.json` | 9,016 B | `20d04da5e72dc29a5c98e7007d64b6b5b01461b5cb87546a827ffba82b3ade65` | `cmp` 逐字节一致 |
| 线上 `https://oddstep.github.io/AppLens-dev-stats/dev_stats.json` | 9,016 B | `20d04da5e72dc29a5c98e7007d64b6b5b01461b5cb87546a827ffba82b3ade65` | **HTTP 200**、`application/json; charset=utf-8`、非零数据，无 Pages 延迟 |

线上/本地数据实测值：`generated_at="2026-12-24 11:57"`、`code.main.lines=12322`（文件 76）、`code.test_cases=62`、`versions_count=11`、`commits=6`、`user_messages=33`、`span_hours=26.4`（`formatHours` → `"26.4"`）。

`DevStatsRepository.kt:35` `REMOTE_URL` 精确为 `https://oddstep.github.io/AppLens-dev-stats/dev_stats.json`；`Json { ignoreUnknownKeys = true }` 忽略 `tool_calls`、`versions` 等额外键；6 个展示字段与 `DevStats` data class 一一对应：`generated_at`、`code.main.lines`、`code.test_cases`、`versions_count`、`commits`、`user_messages`、`span_hours`（类型 String / Int / Int / Int / Int / Int / Double 与 JSON 匹配）。`loadLocal` 读 assets 打底，`fetchRemote` 8s 超时只读 GET、512KB 上限、`ByteArrayOutputStream` 一次性 UTF-8 解码，失败保留本地。

### 22.4 展示口径与改动范围

`SupportDeveloperScreen.kt` 的 `statItems` 与 `strings.xml:316-322` 六项标签为「行代码 / 项测试 / 个版本迭代 / 次代码提交 / 条需求沟通 / 小时开发时长」及「数据已同步至 %1$s」；精确检索 `tool_calls`、`AI 努力`、`effort` 在展示层 **0 命中**（`tool_calls: 698` 仅存在于 JSON 底包且未被读取/展示；`strings.xml:315`「这些数字背后的努力」为区块通用标题，非 AI 努力文案）。

`git status --short`：**25 项修改 + 5 项新增**（含本轮 `docs/QA-REPORT.md`），均属 R13 修复范围（构建插件、解析测试、assets 快照、支持开发者页与配套文档/资源）；0 临时文件，临时 `local.properties` 已删。约束遵守：未 commit/push、未改产品代码/资源、未碰 `/workspace/AppLens-dev-stats`、未写令牌。

### 22.5 根因与关闭结论

全零问题的唯一根因是 `:app` 序列化编译器插件缺失，而非数据源缺失或网络异常；修复后序列化器生成、单元测试、APK 产物、本地/APK/线上三方数据全部对齐。**R13 终验智能路由：`NoOne`**，无需返工；无 Known Issues。真机/模拟器仍不可用，运行时视觉未实测（同 §21 观察项，非阻塞）。

---

## 23. §23 R14 终验（v1.2.4：T120 规范外圈裁切 + 升版）

| 项 | 内容 |
|---|---|
| 验证对象 | 「应用洞察」**1.2.4（versionCode 14）**：图标换用户确认的 T120 规范裁切版（`/workspace/applens-v0-trim/v0-trim-t120-512.png` / `2048.png`），升版与文档同步；自述 APK 10,126,430 B / `7311a563…309a`、62/62 单测 |
| 轮次 | 独立终验 1 轮；全量自测/自算，不采信工程师任何表格与数字；脚本与日志落 `/tmp/qa_r14/`（`analyze_icon.py`、`radial_compare.py`、`gen_v0_scaled.py`、`check_t120.py`、`check_mip_apk.py`、`t120_out.txt`、`mip_apk_out.txt`、`gradle.log`、`r14_edge_preview.png`） |
| 约束 | 未 commit/push、未改产品代码/资源、未碰 `/workspace/AppLens-dev-stats`、未写令牌；临时 `local.properties` 已删；本轮仅追加本报告与顶部版本指针 |
| **最终路由** | **`NoOne`** — T120 内圈一致性、外圈平滑落零、版本/文档、62/62 单测、APK 逐字节可复现与 v2 签名、支持开发者页全链路全部通过；2 项非阻塞观察（O-1/O-2） |

### 23.1 T120 规范检查（重点：内圈一致性实测）

**参考构造**：V0 源 `/workspace/icon-preview/versions/v0-2048.png`（3,104,087 B，SHA-256 `5176a514…13f2f`）按等比放大到 512 画布的精确复现为中央裁 `229..1819`（1590×1590）后 Pillow `LANCZOS` 缩至 512（等效放大 `2048/1590 = 1.28805`；工程师自述 `1.2899` 对应圆盘半径比 `231.5/179.5 = 1.28969`，两者相差 0.14%，不影响判据）。径向剖面口径：中心 `(W−1)/2`、1440 角度双线性采样、1px 环带均值，单位 0..255。

**内圈一致性实测表（盘缘至 r=244，final vs V0 等比版）**：

| r | `docs/icon-512.png` α | V0 等比版 α | 差值 | 结论 |
|---:|---:|---:|---:|---|
| 0 / 100 / 180 | 255.000 | 255.000 | +0.000 | 一致 |
| 225 / 228 | 255.000 | 255.000 | +0.000 | 一致 |
| 230 | 254.918 | 254.918 | −0.000 | 一致 |
| 231 | 251.452 | 251.650 | −0.198 | ≤1/255 |
| 232 | 236.843 | 237.262 | **−0.419**（全段最大） | ≤1/255 |
| 233 | 212.299 | 212.313 | −0.014 | ≤1/255 |
| 234 | 194.414 | 194.189 | +0.225 | ≤1/255 |
| 235 | 196.668 | 196.488 | +0.181 | ≤1/255 |
| 236 | 200.718 | 200.938 | −0.219 | ≤1/255 |
| 238 | 190.539 | 190.542 | −0.003 | ≤1/255 |
| 240 | 181.381 | 181.410 | −0.028 | ≤1/255 |
| 242 | 171.500 | 171.511 | −0.011 | ≤1/255 |
| 244 | 161.529 | 161.500 | +0.029 | ≤1/255 |

**全段统计（r=0..244，共 245 个整数半径）**：`max|diff| = 0.4189/255`、`mean|diff| = 0.00623/255`、超 1/255 半径数 **0**、超 0.5/255 半径数 **0**。内圈光晕与盘缘衔接完全保持 V0 原样（r=234→236 的 +6.3 微起伏同源于 V0 等比版，非裁切引入），**PASS**。

**外圈平滑落零（仅 r≈244..253 裁淡尾）**：

| r | 244 | 245 | 246 | 247 | 248 | 249 | 250 | 251 | 252 | 253 | 254+ |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| final α | 161.529 | 156.355 | 147.493 | 129.021 | 103.342 | 74.794 | 47.182 | 23.833 | 7.638 | 0.715 | **0.000** |
| 步进 | −5.17 | −8.86 | −18.47 | −25.68 | −28.55（最大） | −27.61 | −23.35 | −16.20 | −6.92 | −0.72 | 0 |

V0 等比版在 r=244..254 仍为 161.5→116.3，final 自此平滑单调收敛至 0，最大单步 28.55/255（约 10px 淡出段），无硬边、无环线、无反冲振铃。**PASS**。

**几何 / 颜色 / 文件一致性**：

| 项 | 实测 | 结论 |
|---|---|---|
| 圆盘 / 含光晕口径 | α≥250 外接 462/512=**90.234%**（等效等面积直径 462.62/512=**90.355%**；α≥245 外接 90.430%、等效直径 90.483%），与自述 90.46% 偏差 ≤0.23pp；α≥1 等效等面积直径 505.68/512=**98.766%**（外接 506/512=98.828%），与自述 98.78% 吻合 | 通过 |
| 四角 / 四边 / 质心 | 512 与 2048 四角、四边 α 全 **0**；质心 (255.492, 255.293) / (1023.469, 1022.671)，偏移 ≤0.33px；α≥250 外接居中 (25,25)–(486,486) / (98,98)–(1950,1950) | 通过 |
| 异常像素（512 / 2048） | 青色(α<32,G>30,R<5) / 纯黑 / 纯蓝(0,0,255,1≤α≤63) / a0rgb(α=0 非零 RGB) / 低 α `G>B` `R>G` `B−R<20` **全 0**；PNG color_type=6 (RGBA) | 通过 |
| 512 vs 2048 几何 | `docs/icon-512.png` = `v0-trim-t120-512.png` = `icon-preview/applens-icon-512.png`：**270,349 B** / `f55cfd81…98f`（三者逐字节一致）；`v0-trim-t120-2048.png` = `icon-preview/applens-icon-hd.png`：**2,450,328 B** / `8eb3f342…f5`（逐字节一致）；同半径 4× 抽样 α 差 |≤3.3/255|（盘缘 Lanczos 平滑差），外圈同步归零 | 通过 |
| 预览拼图与目视 | `icon-preview/applens-icon-preview.png`（1600×1140，628,200 B）白/棋盘/黑三底色 T120 与旧 98% 对比；独立合成放大目视：淡蓝外晕柔和收敛、无硬边/蓝圈/环线/青色噪点 | 通过 |

### 23.2 版本与文档

| 项 | 实测 | 结论 |
|---|---|---|
| 版本 | `app/build.gradle.kts` `versionCode=14` / `versionName="1.2.4"`；`aapt2 dump badging`：`com.applens` **versionCode='14' versionName='1.2.4'**，minSdk 26 / targetSdk 35 | 通过 |
| 版本说明契约 | `VersionHighlights.version = "1.2.4"` == `BuildConfig.VERSION_NAME`（`VersionHighlightsContractTest` 2/2 通过）；changes 首条与 acceptance 首条均写 T120 90.46% / 98.78% 与 V0 内圈原样 | 通过 |
| CHANGELOG | 顶部 `## 1.2.4 — 2026-12-24` 四条相对 HEAD（1.2.3 98% 版）的变化：T120 图标（含较 1.2.3 t50 83.2% 更饱满）、顶栏 24dp 官方矢量、支持开发者页、序列化全零修复；数值与实测吻合 | 通过 |
| README | 图标说明为 v1.2.4 T120 90.46% / 98.78%；精确检索 `t50 / 98% / 98.6 / 83.2 / 97.27 / 92% / 100%` **0 命中**；测试数已同步 59+3=62 | 通过 |
| QA-REPORT | 验证前 `docs/QA-REPORT.md` 停在 §22（12:00，无 §23/R14 字样），未提前改；本轮追加 §23 并更新顶部版本指针 | 通过 |

### 23.3 工程回归与产物可复现

命令：`printf 'sdk.dir=/tmp/android-sdk\n' > local.properties && GRADLE_USER_HOME=/tmp/applens-gradle ./gradlew clean :core:test :app:testDebugUnitTest assembleDebug --no-daemon --rerun-tasks`（结束删 `local.properties`）。

| 项 | 实测 | 结论 |
|---|---|---|
| 构建 / 单测 | **BUILD SUCCESSFUL in 42s，49 tasks executed**（全量 `--rerun-tasks`）；XML 汇总 **62/62 通过，0 failures / 0 errors / 0 skipped**（`:core` 59 + `:app` 3）；2 条既有非阻塞警告（`insertImage` 弃用、冗余 `Json` 实例） | 通过 |
| APK 逐字节与哈希 | 根目录 `AppLens-debug.apk` 与 `app/build/outputs/apk/debug/app-debug.apk` 均 **10,126,430 B**、SHA-256 **`7311a563a4469188229aaf0c2164434c1c83786e43e49231b5efed8bd8ff309a`**，`cmp` 一致，与工程师自述完全一致且独立 clean 重建可复现 | 通过 |
| 签名 / 压缩包 | `apksigner verify --verbose`：**Verifies，v2=true**（v1/v3/v3.1/v4=false，1 signer）；`unzip -t` **153 条目**无错 | 通过 |
| 10 张 mipmap | 5 密度×(`ic_launcher` 48/72/96/144/192、`ic_launcher_foreground` 108/162/216/324/432)，APK 内与仓库 **10/10 逐字节一致**；与 T120-2048 预乘 BOX/LANCZOS 重采样平均 α 差 0.01–0.68/255（launcher）；四角全 0；前景 α≥250 外接 58.33–59.88%（≈66%×90.46%=59.70%，偏差 ≤1.37pp，低密度整数取整）居中 | 通过 |
| 支持开发者页 | `SupportDeveloperScreen.kt:124-130` 六项 `statItems` 与 `strings.xml:316-322` 六标签一一对应；`DevStatsRepositoryParseTest` 通过；`javap` 三序列化器实现完整；APK DEX 含三条 `DevStats/DevCodeStats/DevMainCodeStats$$serializer` 描述符；两张 QR（47,428 / 104,181 B）与源逐字节一致；本地 `assets/dev_stats.json` 9,016 B / `20d04da5…e65` 与 APK 内一致；远端 `https://oddstep.github.io/AppLens-dev-stats/dev_stats.json` HTTP 200、同哈希（`generated_at=2026-12-24 11:57`，12322 行 / 62 测试 / 11 版本 / 6 提交 / 33 消息 / 26.4 小时） | 通过 |
| 范围审计 | `git status --short`：**25 M + 5 ??**（含本轮 `docs/QA-REPORT.md`），均为本轮及前序 R12/R13/R14 合理范围，0 未跟踪临时文件；未 commit/push | 通过 |

### 23.4 观察项与最终判定

**观察项（非阻塞，不判 Engineer）**
- **O-1（P3，口径精度）**：自述等比放大系数 `1.2899` 与像素级精确复现 V0 等比版的 `2048/1590 = 1.28805` 相差 0.14%（`1.2899` 实为圆盘半径比 `231.5/179.5 = 1.28969`）；按精确等比参考实测内圈全段最大差 **0.4189/255 ≤ 1/255**，T120 规范判据成立。建议在发版记录中把放大系数统一标注为 ≈1.288–1.290，避免复现者按 1.2899 直接采样得到 r=232 处约 7.5/255 的盘缘错位。
- **O-2（P3，低密度缩采样边缘）**：T120 含光晕达 98.78%（α≥1 外接 506/512），缩到 48/72/96/144px launcher 后外晕触及画布边缘，四边 α 最大值分别 **63 / 23 / 4 / 1**（四角仍全 0），并出现 8 / 5 / 3 / 0 个 α≤8 的低 α 青色缩采样像素；同口径 t50 的 mdpi 四边 α≤13。属高占比光晕缩采样的必然结果，512/2048 与 10 张自适应前景均无异常像素，肉眼未见硬边；如后续要求低密度 launcher 四边严格 α=0，需单独为低密度生成留白版本。
- **O-3**：真机/模拟器不可用，运行时视觉与桌面图标实际渲染未实测（同 §21、§22，非阻塞）。

**R14 终验智能路由：`NoOne`。** 核心 T120 规范（内圈逐半径 ≤0.419/255、仅外圈 r=244..253 平滑落零、无硬边/环线/青色/黑/纯蓝/a0rgb、四角 α=0、512 与 2048 几何/体积一致、10 张 mipmap 与 APK 逐字节一致）、版本与文档、62/62 单测、APK 10,126,430 B / `7311a563…309a` 可复现与 v2 签名、支持开发者页 6 卡/序列化器/QR/远端 URL 与本地 JSON 全部通过；无需返工，无 Known Issues。

---

## 24. §24 R15 终验（v1.2.4 图标衔接空隙修复）

| 项 | 内容 |
|---|---|
| 验证对象 | 「应用洞察」**1.2.4（versionCode 14，不升版）** 本轮图标衔接修复：源 `/workspace/applens-v0-trim/v0-trim-t120-gapfix-512.png` / `2048.png`（在 T120 基础上仅修复盘缘–光晕衔接带 alpha 凹陷再反弹与直通色 R 鼓包），生成 10 张 mipmap 与 `docs/icon-512.png`；CHANGELOG / README / VersionHighlights 追加一条不删旧内容；自述 APK 10,124,422 B / `ae6402c4…2a7ad`，62/62 单测 |
| 轮次 | 独立终验 1 轮；全量自测/自算，不采信工程师任何表格与数字；脚本与日志落 `/tmp/qa_r15/`（`probe.py`、`verify_images.py`、`diag.py`、`outside.py`、`check_2048.py`、`make_zoom.py`、`images_out.txt`、`diag_out.txt`、`outside_out.txt`、`gradle.log`、`junction_zoom.png`、`full_three_bg.png`） |
| 约束 | 未 commit/push、未改产品代码/资源、未碰 `/workspace/AppLens-dev-stats`、未写令牌；临时 `local.properties` 已删；本轮仅追加本报告与顶部版本指针 |
| **最终路由** | **`NoOne`** — 衔接带单调性、直通色无鼓包、带外逐像素零差异、几何/资源/APK 逐字节一致、62/62 单测、版本与文档追加全部通过；3 项非阻塞观察（O-1/O-2/O-3） |

### 24.1 衔接剖面新旧对比（最终 `docs/icon-512.png` vs T120 旧版）

**口径**：中心 `(W−1)/2`、1440 角度双线性采样、1px 环带均值，单位 0..255；`Δα` 为新版步进（本环 − 上一环）；`R` 为 PNG 直通色（未预乘）R 通道环带均值。旧版基准 `t120-old-512.png` = 272,709 B / `f3d408ad…65e1`；新版 `docs/icon-512.png` = 264,688 B / `b045eda4…1e34`（= `/workspace/icon-preview/applens-icon-512.png`）。

| r | 旧版 α | 新版 α | 新版 Δα | 旧版直通 R | 新版直通 R |
|---:|---:|---:|---:|---:|---:|
| 228 | 255.000 | 255.000 | +0.000 | 11.245 | 11.245 |
| 229 | 255.000 | 255.000 | +0.000 | 12.098 | 12.099 |
| 230 | 254.831 | 254.895 | −0.105 | 13.569 | 13.998 |
| 231 | 248.297 | 253.337 | −1.558 | 16.778 | 18.397 |
| 232 | 220.731 | 249.335 | −4.002 | 25.363 | 23.523 |
| 233 | 174.329 | 243.124 | −6.211 | 39.792 | 28.723 |
| **234** | **140.574** | **235.002** | −8.122 | 58.016 | 33.926 |
| **235** | **144.814**（+4.241 反冲） | **226.192** | −8.811 | **74.985** | 39.122 |
| **236** | **152.464**（+7.650 反冲） | **216.591** | −9.600 | **78.156**（鼓包峰） | 44.294 |
| 237 | 145.618 | 206.634 | −9.957 | 73.170 | 49.437 |
| 238 | 133.206 | 197.006 | −9.628 | 67.574 | 54.572 |
| 239 | 123.006 | 188.235 | −8.771 | 64.319 | 59.737 |
| 240 | 115.937 | 181.680 | −6.555 | 63.508 | 63.153 |
| 241 | 106.907 | 176.612 | −5.068 | 63.527 | 63.527 |
| 242 | 97.231 | 171.500 | −5.112 | 63.509 | 63.510 |
| 244 | 78.362 | 161.529 | −4.999 | 62.526 | 62.522 |
| 246 | 59.510 | 147.493 | −8.862 | 61.022 | 61.023 |
| 248 | 41.191 | 103.342 | −25.678 | 59.581 | 59.582 |
| 249 | 32.476 | 74.794 | −28.549（最大步） | 58.984 | 58.984 |
| 250 | 24.084 | 47.182 | −27.612 | 56.753 | 58.378 |
| 251 | 16.566 | 23.833 | −23.348 | 47.258 | 57.882 |
| 252 | 10.577 | 7.638 | −16.195 | 37.684 | 56.668 |
| 253 | 6.411 | 0.715 | −6.923 | 24.974 | 20.375 |
| 254+ | 3.872 / 2.159 / 1.190… | **0.000** | −0.715 → 0 | 16.347… | 0.000 |

**单调性与旧缺陷复现**：
- 旧版 r=228..252 有 **2 处正步进**（r=235 `+4.241`、r=236 `+7.650`）与局部谷 `r=234`；0.25px 细分剖面实测旧版谷值 **138.700（r=234.25）→ 150.674（r=235.50）**（+11.97），与工程师所述「r≈234 处 137.9→151.5」吻合（差 ≤1/255）；2048 标度旧版亦为 `138.762（r=235）→ 153.174（r=236）`。
- 新版 r=228..252 **正步进 0 处、局部谷 0 处**，最大步进 `+0.000`、最小步进 `−28.549/255`，严格单调不增，并于 r=254 精确归零；上述凹陷反弹完全消失。**PASS**。
- 直通色 R：旧版 `58.016(234) → 74.985(235) → 78.156(236)` 后回落至平台 `63.5(241..243)`，鼓包 **+14.65/255**（以 r=241..249 平台均值 61.602 计为 +16.554）；新版 `33.926(234) → 39.122(235) → 44.294(236) → 63.153(240)`，r=232..239 每步约 `+5.13..+5.20` 均匀线性爬升，峰值 `63.527(r=241)` = 平台起点（相对平台均值 +1.925），**R 鼓包消失**。**PASS**。

**带外一致性与目视**：
- 逐像素实测改动仅落在 **r=229..258**：r≤228 与 r≥259 全部通道 **max|diff| = 0.000/255、0 个变化像素**（远优于 ≤1/255 判据）；r=229..255 为衔接修复，r=256..258 为 243 个 α≤17 的极淡边缘毛刺清零（旧版 α=1..17、新 α=0，RGB 同步归零）；`docs/icon-512.png` 相对旧版绝对路径差为 36,362 像素、全图像素级最大差 255 均在上述带内。
- 白 / 黑 / 棋盘格 6× 放大并排目视（`/tmp/qa_r15/junction_zoom.png`、`full_three_bg.png`，另核对刷新后的 `applens-icon-preview.png` 上排）：旧版可见一圈暗色透底空隙与细亮边，新版为平滑单调渐隐，**无透色空隙、细亮边、硬边或环线**；四角与四边 α 全 **0**，青 / 纯黑 / 纯蓝 / a0rgb / 低 α 异常像素 **全 0**，PNG color_type=6。**PASS**。

### 24.2 几何与资源

| 项 | 实测 | 结论 |
|---|---|---|
| 512 / 2048 源与最终成品 | 源 `v0-trim-t120-gapfix-512.png` 267,501 B / `6d3f7fda…81a6`、`v0-trim-t120-gapfix-2048.png` 2,444,514 B / `661da0a4…01e5`（衔接修复、外圈仍保留 T120 淡尾至 r=258）；最终安装口径 `docs/icon-512.png` = `applens-icon-512.png` 264,688 B / `b045eda4…1e34`、`applens-icon-hd.png` 2,398,392 B / `58c86ba3…8cfa`（在衔接修复基础上叠加 T120 外圈裁淡与毛刺清理）。四者四角/四边 α=0、异常像素全 0、color_type=6 | 通过 |
| 512 与 2048 几何 | 最终 `docs/icon-512.png`：α≥250 外接 467×468（91.211%，等效直径 90.811%）、α≥1 外接 506×506（98.828%，等效直径 98.766%）、质心 (255.500, 255.275)；`applens-icon-hd.png`：α≥250 外接 1869×1874（91.260%）、α≥1 外接 2026×2026（98.926%）、质心 (1023.503, 1022.601)、四边 α=0；同半径 4× 抽样 α 差 0.0–10.2/255（陡降段 Lanczos3 下采样平滑差），几何一致 | 通过 |
| 10 张 mipmap | 5 密度×(`ic_launcher` 48/72/96/144/192、`ic_launcher_foreground` 108/162/216/324/432)，全部 color_type=6、四角 α=0；前景 α≥250 外接 59.88–60.19%（≈66%×90.46%=59.70%，低密度取整偏差 ≤0.49pp）居中、四边 α=0、青/黑/纯蓝/a0rgb/低 α 异常像素全 0；launcher 中 mdpi/hdpi/xhdpi 各有 3 个 α≤8 低 α 青色缩采样像素（同 §23 O-2 既有观察） | 通过 |
| APK 内 10 张 | 仓库 10 张与 APK `res/mipmap-<density>-v4/*.png` **10/10 逐字节一致**；`unzip -t` 153 条目无错 | 通过 |

### 24.3 工程与文档

命令：`printf 'sdk.dir=/tmp/android-sdk\n' > local.properties && GRADLE_USER_HOME=/tmp/applens-gradle ./gradlew clean :core:test :app:testDebugUnitTest assembleDebug --no-daemon --rerun-tasks`（结束删 `local.properties`）。

| 项 | 实测 | 结论 |
|---|---|---|
| 构建 / 单测 | **BUILD SUCCESSFUL in 43s，49 tasks executed**（全量 `--rerun-tasks`）；XML 汇总 **62/62 通过，0 failures / 0 errors / 0 skipped**（`:core` 59 + `:app` 3，`VersionHighlightsContractTest` 2/2、`DevStatsRepositoryParseTest` 1/1）；2 条既有非阻塞警告 | 通过 |
| APK 与哈希 | 根目录 `AppLens-debug.apk` 与 `app/build/outputs/apk/debug/app-debug.apk` 均 **10,124,422 B**、SHA-256 **`ae6402c47d0ab40c462fb023e9cb6cf18bad7d4be8fda95ebdeac34f4da2a7ad`**，`cmp` 逐字节一致，与工程师自述完全一致且独立 clean 重建可复现 | 通过 |
| badging / 签名 | `aapt2 dump badging`：`com.applens` **versionCode='14' versionName='1.2.4'**（minSdk 26 / targetSdk 35，未升版）；`apksigner verify --verbose`：**Verifies，v2=true**（v1/v3/v3.1/v4=false，1 signer） | 通过 |
| 文档追加 | `git diff` 相对 HEAD：`CHANGELOG.md` 1.2.4 原有 **4 条全在**，末尾追加第 5 条衔接修复；`README.md` 图标说明行在原句后追加同步修复说明（1 行内追加，未删原内容）；`VersionHighlights.kt` `changes` 追加第 5 条、`acceptance` 追加第 10 条，`version="1.2.4"` 契约测试通过；`docs/icon-512.png` 与预览拼图已同步 | 通过 |
| 范围审计 | `git status --short`：**15 项 M**（本轮交付 14 项：3 文档 + 10 mipmap + `docs/icon-512.png`，另加本报告 `docs/QA-REPORT.md`），0 未跟踪临时文件，未 commit/push；未改产品代码、未碰 `/workspace/AppLens-dev-stats`、未写令牌 | 通过 |

### 24.4 观察项与最终判定

**观察项（非阻塞，不判 Engineer）**
- **O-1（P3，源与成品口径）**：自述源 `v0-trim-t120-gapfix-512/2048.png` 为衔接修复中间母版（外圈仍留 T120 淡尾至 r=258），与最终安装口径 `docs/icon-512.png` / `applens-icon-hd.png` 并非逐字节同一文件；后者在衔接修复之上叠加 T120 外圈裁淡（r=254 归零）与 α≤17 毛刺清理，因此 `docs/icon-512.png` 在 r=229..258 相对旧版有变化而 r≤228 / r≥259 逐像素零差异。属「其余半径保持 T120 原样」的正确最终形态，仅提示复现者勿直接把中间母版当作成品。
- **O-2（P3，沿用 §23 O-2）**：低密度 launcher（48/72/96/144/192px）因 98.8% 含光晕缩采样，四边 α 最大值 61/24/4/1/1、四角仍全 0，mdpi/hdpi/xhdpi 各有 3 个 α≤8 低 α 青色缩采样像素；自适应前景与 512/2048 均无异常像素，肉眼无硬边，属既有非阻塞观察。
- **O-3**：真机/模拟器不可用，运行时桌面图标实际渲染未实测（同 §21–§23，非阻塞）。

**R15 终验智能路由：`NoOne`。** 衔接带 r=228..252 alpha 严格单调不增（0 处反冲、旧版 138.700→150.674 凹陷已消失）、直通色 R 鼓包由 +14.65/255 降至 0、带外 r≤228 / r≥259 逐像素 0/255 差异、白/黑/棋盘格 6× 放大无空隙/细亮边/硬边/环线、四角四边 α=0 与四类异常像素全 0、512/2048 与 10 张 mipmap/APK 逐字节一致、62/62 单测与 APK 10,124,422 B / `ae6402c4…2a7ad` 可复现、v2 签名有效、1.2.4(14) 不升版、文档追加不删旧内容均通过；无需返工，无 Known Issues。

---

## 25. §25 R16 终验（v1.2.5 新增「提取 APK 并保存」）

| 项 | 内容 |
|---|---|
| 验证对象 | 「应用洞察」**1.2.5（versionCode 15）** 新增「提取 APK 并保存」：新增 `ApkExtractRepository.kt`（接口 + Android 实现 + 纯 JVM `ApkExtractFiles`）与 `ApkExtractRepositoryTest.kt`（4 项），修改 `AppDetailViewModel.kt`、`AppDetailScreen.kt`、`AppLensNavHost.kt`、`strings.xml`、`app/build.gradle.kts`、`VersionHighlights.kt`、`CHANGELOG.md`、`README.md`；工程师自述 66/66 单测、APK 10,142,974 B / `de4a6cac…6c54`、badging 1.2.5(15) |
| 轮次 | 独立终验 1 轮；逐项代码审查 + 全量 `--rerun-tasks` 重建 + 产物/文档/图标逐字节实测，不采信工程师表格 |
| 约束 | 未 commit/push、未改产品代码/资源、未碰 `/workspace/AppLens-dev-stats`、未写令牌；临时 `local.properties`（仅 `sdk.dir=/tmp/android-sdk`）已删；本轮仅追加本报告与顶部版本指针 |
| **最终路由** | **`NoOne`** — 需求逐项代码审查、UI/DI/消息链路、66/66 单测、APK 字节一致性与签名、文档只追加、图标未回归全部通过；3 项非阻塞观察（O-1/O-2/O-3） |

### 25.1 代码审查（`ApkExtractRepository.kt` 逐项核对）

| 核对点 | 实测证据 | 结论 |
|---|---|---|
| API≥29 MediaStore | `ApkExtractRepository.kt:234-269`：`Build.VERSION.SDK_INT >= Q` → `writeViaMediaStore`；`ContentValues` 写 `DISPLAY_NAME`、`MIME_TYPE`、`RELATIVE_PATH="${Environment.DIRECTORY_DOWNLOADS}/AppLens/"`（即 `Download/AppLens/`）、`IS_PENDING=1`，`MediaStore.Downloads.EXTERNAL_CONTENT_URI`；写入成功后 `values.clear()` + `IS_PENDING=0` + `contentResolver.update` | 通过 |
| API 26–28 公共目录 + MediaScanner | `ApkExtractRepository.kt:271-309`：`Environment.getExternalStoragePublicDirectory(DIRECTORY_DOWNLOADS)/AppLens`，`uniqueFile` 避重名；写完 `MediaScannerConnection.scanFile`；公共目录不可写时回退 `getExternalFilesDir(DIRECTORY_DOWNLOADS)/AppLens` 并同样扫描 | 通过 |
| 流式复制 / ZIP 打包 | `ApkExtractRepository.kt:41,94-105,182-198`：`BUFFER_SIZE = 64 * 1024`，`copyStream` 循环读写 64KB 缓冲；无分包 `FileInputStream(...).use` → `copyStream(input, output)` 直接写 `.apk`；有分包 `ZipOutputStream` 逐条 `putNextEntry(ZipEntry(source.entryName))` 写 `base.apk`、`split-1.apk`… 并 `closeEntry()`/`finish()`，无整包读入内存；`CountingOutputStream` 精确统计写入字节 | 通过 |
| 源文件校验与失败清理 | `ApkExtractRepository.kt:141-173,209-227`：先校验全部源 `isFile && canRead() && length() > 0` 且路径非私有目录、以 `.apk` 结尾，**全部通过后才创建目标**；MediaStore 异常 `finally` 中 `completed=false` → `contentResolver.delete(uri)`；legacy 异常 `finally` 中 `file.delete()`；不留 0 字节/半成品 | 通过 |
| 文件名清洗 / 重名 | `ApkExtractRepository.kt:43-92`：`ILLEGAL_CHARS` 过滤 `/\?%*:|"<>` 与控制字符为 `_`，折叠下划线、去首尾 `_`/`.`/空白，分段限长 40/96/24 且基础名 ≤120，空则回落 `APK`；`uniqueFile` 同名追加 `-1`/`-2`；MediaStore 侧由系统自动避重名 | 通过 |
| 公开路径 / 私有目录 / IO 线程 | `ApkExtractRepository.kt:138-139,208-227`：`withContext(Dispatchers.IO)`；`validateSource` 拒绝 `/data/data/`、`/data/user/0/`、`/data/user_de/0/` 与非 `.apk`，仅读 `PackageManager` 的 `sourceDir`/`splitSourceDirs` 或安装包路径；`AppDetailViewModel.kt:79` 亦显式 `Dispatchers.IO`；无网络权限/调用 | 通过 |
| 安装包详情页分支 | `ApkExtractRepository.kt:143-153`：`apkPath` 非空时直接 `validateSource(archivePath)` 并复制该 `.apk`，**不调用 `pm.getApplicationInfo`**；`AppDetailViewModel.kt:48,85` 由 `load(packageName, apkPath)` 记录 `currentApkPath` 传入 | 通过 |

### 25.2 UI、状态与 DI 装配

| 项 | 实测证据 | 结论 |
|---|---|---|
| 操作浮层入口与位置 | `AppDetailScreen.kt:111,195-243`：顶栏 `onAction` 打开 `SmartisanAnimatedSheet`；JSON/TXT 一行下方有 Split 提示（`223-231`，取 `info.data.splits.size`，与 `PackageDataSource.kt:144` 的 `splitSourceDirs` 一致）、8dp 间距后整宽 `SECONDARY`「提取 APK」按钮（`233-241`），点击 `viewModel.exportApk(context)` 且 `showExportSheet = false` | 通过 |
| 成功 / 失败提示 | `AppDetailScreen.kt:89-94,127-134`：`state.message` 显示 2500ms 后 `consumeMessage()`；`AppDetailViewModel.kt:74-105` 成功按 `isZip` 选 `detail_apk_extract_success`（`strings.xml:139`，含文件名与条目数）或 `detail_apk_extract_success_single`（`:140`），失败用 `detail_apk_extract_failed`（`:141`，带异常原因，不吞错）；`strings.xml:138,142` 按钮与 Split 提示文案齐备 | 通过 |
| DI 装配 | `AppLensNavHost.kt:106,129-132`：`AppRepositories.apkExtract = AndroidApkExtractRepository(application)` 注入 `AppDetailViewModel(appInfo, export, apkExtract)` | 通过 |

### 25.3 单测质量与工程回归

命令：`printf 'sdk.dir=/tmp/android-sdk\n' > local.properties && GRADLE_USER_HOME=/tmp/applens-gradle ./gradlew clean :core:test :app:testDebugUnitTest assembleDebug --no-daemon --rerun-tasks`（结束删 `local.properties`）。

| 项 | 实测 | 结论 |
|---|---|---|
| 单测质量 | `ApkExtractRepositoryTest.kt:18-88` 4 项均实打实断言：`sanitizeSegment` 过滤全 10 类非法字符+控制字符且限长/空值；`baseName` 三段拼接与非法应用名回落；`splitEntryNames` 唯一且含 `base.apk`；`uniqueFile` 重名 `-1` + `copyStream` 写 `2*64KB+17` 字节并以 `ZipFile` 逐条目回读校验字节完全相同（非空壳） | 通过 |
| 构建 / 单测 | **BUILD SUCCESSFUL in 40s，49 tasks executed**（全量 `--rerun-tasks`）；XML 汇总 **66/66 通过，0 failures / 0 errors / 0 skipped**（`:core` 59 + `:app` 7，新增 `ApkExtractRepositoryTest` 4/4、`VersionHighlightsContractTest` 2/2、`DevStatsRepositoryParseTest` 1/1）；2 条既有非阻塞警告 | 通过 |
| APK 与哈希 | 根目录 `AppLens-debug.apk` 与 `app/build/outputs/apk/debug/app-debug.apk` 均 **10,142,974 B**、SHA-256 **`de4a6cac56ce128198cf7c2d37c9f757b3b05174ac20fd09ac1ecd3371f56c54`**，`cmp` 逐字节一致，与工程师自述完全一致且独立 clean 重建可复现 | 通过 |
| badging / 签名 / 压缩包 | `aapt2 dump badging`：`com.applens` **versionCode='15' versionName='1.2.5'**（minSdk 26 / targetSdk 35）；`apksigner verify --verbose`：**Verifies，v2=true**（v1/v3/v3.1/v4=false，1 signer）；`unzip -t` **153 条目**（含 `res/mipmap-anydpi-v26/ic_launcher.xml`）无错 | 通过 |
| 图标未回归 | `docs/icon-512.png` = 264,688 B / SHA-256 **`b045eda463de87af02fd2602fc304efefbee486f3b0e659db9917866ee4b1e34`**（仍为 §24 衔接修复版 `b045eda4…e34`）；仓库 10 张 mipmap 与 APK `res/mipmap-<density>-v4/*.png` **10/10 逐字节一致** | 通过 |

### 25.4 文档与只追加纪律

| 项 | 实测 | 结论 |
|---|---|---|
| CHANGELOG 严格只追加 | `git show HEAD:CHANGELOG.md` 与当前文件比对：`git diff -- CHANGELOG.md` 仅 **+6 行 / −0 行**，在纪律说明之后、`## 1.2.4` 之前仅插入新 `## 1.2.5 — 2026-12-28` 节（3 条），1.2.4 及历史补录旧条目一字未改 | 通过 |
| README 纯追加 | `git diff -- README.md` 仅 **+9 行 / −0 行**：功能列表新增 1 行 + 文末追加「## 1.2.5 新增：提取 APK 并保存」节 | 通过 |
| 版本一致性 | `VersionHighlights.kt:9` `version = "1.2.5"`（与 `app/build.gradle.kts` `versionName = "1.2.5"` / `BuildConfig.VERSION_NAME` 一致，`VersionHighlightsContractTest.versionMatchesBuildConfig` 通过）；`buildDate = "2026-12-28"`，`changes`/`acceptance` 已同步本版 | 通过 |
| QA-REPORT 与范围 | 本轮前 `docs/QA-REPORT.md` 未提前改动；构建后 `git status --short` 为 8 M + 2 ??（本轮交付范围 + 本报告自追加），`local.properties` 已删，0 临时文件；未 commit/push、未改产品代码/资源、未碰 `/workspace/AppLens-dev-stats`、未写令牌 | 通过 |

### 25.5 观察项与最终判定

**观察项（P3，非阻塞，不判 Engineer）**
- **O-1（提示文案口径）**：`AppDetailViewModel.kt:92` 将 `result.entryCount`（`ApkExtractRepository.kt:203` 为 `namedSources.size` = `base.apk` + 分包数）填入 `strings.xml:139` 的「含 %2$d 个分包」。若应用有 2 个 Split，浮层提示「检测到 2 个 Split APK」（`AppDetailScreen.kt:227`），成功提示却为「含 3 个分包」，即把 `base.apk` 计入了「分包」。ZIP 内容与条目数本身正确，仅文案可将 `entryCount` 改为 `entryCount - 1`（或文案改为「含 N 个 APK 文件」）。
- **O-2（单测覆盖边界）**：4 项 JVM 单测未覆盖 `validateSource`（`ApkExtractRepository.kt:209-227`）的私有目录/非 `.apk`/不可读拒绝分支，也未直接跑 Android 实现的 MediaStore 与 legacy 写盘路径（需 Robolectric 或真机）；上述逻辑已逐行静态核对符合需求，属测试覆盖缺口而非实现缺陷。
- **O-3**：无真机/模拟器，运行时 MediaStore 落盘、文件管理器可见性、Split 应用 ZIP 解压安装与浮层视觉未实测（同 §21–§24，非阻塞）。

**R16 终验智能路由：`NoOne`。** `ApkExtractRepository.kt` 的 MediaStore/legacy 双路径、64KB 流式复制与 ZIP 打包、源文件先校验与异常清理、文件名清洗/避重名、公开 APK 路径限制与 IO 调度、安装包详情页免 PackageManager 分支全部符合需求；UI/DI/消息链路、4 项真实单测与 66/66 全量复跑、APK 10,142,974 B / `de4a6cac…6c54` 逐字节可复现与 v2 签名、badging 1.2.5(15)、CHANGELOG/README 零删除纯追加、`VersionHighlights.version` 一致、`docs/icon-512.png` `b045eda4…e34` 与 10 张 mipmap 未回归均通过；无需返工，无 Known Issues。

---

## 26. §26 R16 补验（O-1 分包数量口径统一）

| 项 | 内容 |
|---|---|
| 验证对象 | §25 O-1（P3 提示文案口径）修复：版本仍 **1.2.5（versionCode 15）**，仅 3 处改动 |
| 轮次 | 轻量复核 1 轮（改动范围 + 单测/构建/APK 复现 + 文档零删除），不重复 §25 已通过的图标与资源检查 |
| 约束 | 未改产品代码/资源、未 commit/push、未碰 `/workspace/AppLens-dev-stats`、未写令牌；临时 `local.properties` 已删；本轮仅追加本报告与顶部版本指针 |
| **最终路由** | **`NoOne`** — O-1 已关闭，67/67 单测、APK 字节与哈希、badging、v2 签名、CHANGELOG 旧条目零改均通过 |

### 26.1 改动范围与口径核对

| 项 | 实测 | 结论 |
|---|---|---|
| 仅 3 处改动 | ① `ApkExtractRepository.kt:30-40`：`ApkExtractResult` 新增派生属性 `val splitCount: Int get() = (entryCount - 1).coerceAtLeast(0)`；② `AppDetailViewModel.kt:92`：`detail_apk_extract_success` 实参由 `result.entryCount` 改为 `result.splitCount`；③ `ApkExtractRepositoryTest.kt:50-54`：新增 `splitCountExcludesBaseApk`（`entryCount=1→0`、`3→2`）。其余 §25 已验文件无新增改动 | 通过 |
| 文案同口径 | `strings.xml:139`「已提取：%1$s（含 %2$d 个分包）」现填真实分包数，与 `strings.xml:142`「检测到 %1$d 个 Split APK」（`AppDetailScreen.kt:223-231` 取 `info.data.splits.size`）及 ZIP 内 `base.apk` + `split-1.apk`… 结构一致（2 个 Split → 提示「含 2 个分包」）；`coerceAtLeast(0)` 防止异常 `entryCount` 出现负数 | 通过 |

### 26.2 构建、产物与文档复现

命令：`printf 'sdk.dir=/tmp/android-sdk\n' > local.properties && GRADLE_USER_HOME=/tmp/applens-gradle ./gradlew clean :core:test :app:testDebugUnitTest assembleDebug --no-daemon`（结束删 `local.properties`）。

| 项 | 实测 | 结论 |
|---|---|---|
| 构建 / 单测 | **BUILD SUCCESSFUL in 9s，49 tasks executed**；XML 汇总 **67/67 通过，0 failures / 0 errors / 0 skipped**（`:core` 59 + `:app` 8，`ApkExtractRepositoryTest` 5/5） | 通过 |
| APK 与哈希 | 根目录 `AppLens-debug.apk` 与 `app/build/outputs/apk/debug/app-debug.apk` 均 **10,142,974 B**、SHA-256 **`1e94c89b0ea71d9b9b39f5c008500e3d72349a2f4a82c45cb5a49b24126bed94`**，`cmp` 逐字节一致，与工程师自述完全一致 | 通过 |
| badging / 签名 | `aapt2 dump badging`：`com.applens` **versionCode='15' versionName='1.2.5'**；`apksigner verify --verbose`：**Verifies，v2=true**（1 signer） | 通过 |
| CHANGELOG / 范围 | `git diff -- CHANGELOG.md` 相对 HEAD 仍 **+6 / −0**（旧条目零改）；`git status --short` 为 8 M + 2 ??（本轮交付 + 本报告自追加），0 临时文件，未 commit/push | 通过 |

### 26.3 结论

§25 O-1 已关闭，§25 剩余 O-2（JVM 单测未覆盖 `validateSource`/Android 写盘分支）与 O-3（无真机运行时实测）仍为非阻塞观察。**R16 补验智能路由：`NoOne`**，无 Known Issues。

---

## 27. §27 R17 终验（v1.2.6：APK 提取修复 + 实时运行日志）

| 项 | 内容 |
|---|---|
| 验证对象 | 「应用洞察」**1.2.6（versionCode 16）**：①修复「提取 APK」点了没反应/无提示/找不到文件；②崩溃日志升级为实时详细运行日志 + 设置二级页开关（默认开启）。新增 `AppLogger.kt`、`ApkExtractRepository.kt`（1.2.5 引入，本版补多策略/校验）、`AppLoggerTest.kt`（8 项）、`ApkExtractRepositoryTest.kt`（扩至 9 项），改动 20 个既有源文件与资源；工程师自述 79/79 单测、APK 10,196,218 B / `2416393788668cd068a0752180f88ff6e988fc775bf970c3099a9e3896e8f11a`、badging 1.2.6(16)、CHANGELOG 纯追加 13 行 0 删除 |
| 轮次 | 独立终验 1 轮；逐项代码审查（UI/VM/Repository/Logger/DI/埋点）+ 非空壳单审 + 全量 `--rerun-tasks` 重建与产物/文档/图标实测，不采信工程师表格 |
| 约束 | 未 commit/push、未改产品代码/资源、未碰 `/workspace/AppLens-dev-stats`、未写令牌；临时 `local.properties`（仅 `sdk.dir=/tmp/android-sdk`）已删；本轮仅追加本报告与顶部版本指针 |
| **最终路由** | **`NoOne`** — 两项需求逐项代码审查、79/79 单测、APK 字节与哈希可复现、badging/v2 签名、文档纯追加与图标未回归全部通过；3 项非阻塞观察（O-1/O-2/O-3） |

### 27.1 APK 提取修复实测表

| 核对点 | 实测证据 | 结论 |
|---|---|---|
| 根层浮窗与 4s 自动消失 | `AppDetailScreen.kt:107` 在 `Column` 之前套 `Box(Modifier.fillMaxSize())`，`:186` 于同一根层 Box 末尾调用 `DetailMessageOverlay`（`:275-305`：`Box(fillMaxSize, BottomCenter)` + 180ms alpha 动画 + `CopyToastBottomInset`，无 `pointerInput`/不参与 LazyColumn），故不受 `:138` 的 `LazyColumn` 滚动影响、不拦截触摸；`:97-101` `LaunchedEffect(state.message)` `delay(4000L)` → `viewModel.consumeMessage()`（`:142-144` 清 message 与 `messageIsError`） | 通过 |
| 点击即显示进行中 / 成功失败文案 | `AppDetailViewModel.kt:98-112` `exportApk` 同步先置 `message = R.string.detail_apk_extracting`（`strings.xml:138`「正在提取 APK…」，`messageIsError=false`）再 `viewModelScope.launch`；`:117-137` 成功按 `result.isZip` 选 `detail_apk_extract_success`（`:139`，用 `result.splitCount` 保持 §26 分包口径）或 `_success_single`（`:140`），失败 `detail_apk_extract_failed`（`:141`「提取 APK 失败：%1$s」）+ `messageIsError=true`（浮窗红底 `Color(0xFFE6B32626)` 粗体、`maxLines=10`、`TextOverflow.Visible` 展示完整原因） | 通过 |
| 写盘策略顺序与 `openOutputStream` | `ApkExtractRepository.kt:60,67-71,263` `writeStrategyOrder`：API≥29 `[MEDIASTORE, PUBLIC_DOWNLOAD, APP_EXTERNAL]`，API 26–28 `[PUBLIC_DOWNLOAD, APP_EXTERNAL]`；`:316-347` 按序逐策略 try/catch 并记录每步 `AppLogger.i` 与失败堆栈 `AppLogger.e`，全部失败抛带「已尝试 …」+ `lastError.message` 的 `IllegalStateException`；`:395` `context.contentResolver.openOutputStream(uri)` **不带 `"w"`**（注释 :394 说明国产 ROM 兼容），`:383-405` `IS_PENDING=1` → 写流 → `IS_PENDING=0` + `update` | 通过 |
| MediaScanner / 公共目录 / 兜底 | `ApkExtractRepository.kt:416-432` `hasPublicDownloadWriteAccess`（API≥R `Environment.isExternalStorageManager()`，API 26–28 查 `WRITE_EXTERNAL_STORAGE`）、`publicDownloadDir()`=`Download/AppLens`、`appExternalDownloadDir()`=`getExternalFilesDir(DIRECTORY_DOWNLOADS)/AppLens`（为空回落 `filesDir/Download/AppLens`）；`:485` 直写成功后 `MediaScannerConnection.scanFile(context, ..., arrayOf(mime), null)`；`AndroidManifest.xml:10-12` 补 `WRITE_EXTERNAL_STORAGE` `maxSdkVersion=28` | 通过 |
| 文件名冲突与失败清理 | `ApkExtractRepository.kt:105-115` `uniqueDisplayName`（MediaStore 侧按已有 `DISPLAY_NAME` 避重名，`:350-372`）、`:153-164` `uniqueFile`（同名追加 `-1/-2`）；`:392,406-411` MediaStore `finally` 中 `!completed` → `contentResolver.delete(uri)` 清 pending；`:480,488-493` 目录写 `finally` 中 `!completed` → `file.delete()` 清半成品；`:336` 0 字节判失败；`:221` 先校验全部源再创建目标 | 通过 |
| 源校验具体原因 / 不静默吞错 / 安装包透传 | `ApkExtractRepository.kt:80-102` `validateSource` 分别报「路径为空」「位于应用私有目录」「不是 .apk 文件」「不可读：…（exists=…, isFile=…, canRead=…, length=…）」，拒绝 `/data/data/`、`/data/user/0/`、`/data/user_de/0/`（`:62-64,74-77`），放行 `/data/app/.../base.apk` 与 `/system/app/...`；`:309-312` catch 写 `AppLogger.e(TAG, ..., error)` 含完整堆栈后 `throw error`；`AppDetailViewModel.kt:47,50-51,105` `currentApkPath` 在 `load` 记录并透传 `ApkExtractRequest.apkPath`，`:132` 失败再写 `AppLogger.e("DETAIL", ...)` 且浮窗显示原因；`AppLensNavHost.kt:289-295` 路由 `apk` 参数解码后传入 `AppDetailScreen`，`:108,131-134` 注入 `AndroidApkExtractRepository` | 通过 |

### 27.2 实时详细运行日志实测表

| 核对点 | 实测证据 | 结论 |
|---|---|---|
| 路径 / 格式 / flush / 滚动 | `AppLogger.kt:24-29` `LOG_DIR="logs"`、`LOG_FILE_NAME="applens-runtime.log"`、`MAX_FILE_BYTES=2MB`、`MAX_FILES=2`、`TAG_CRASH="CRASH"`；`:154-174` `formatEntry` 输出 `yyyy-MM-dd HH:mm:ss.SSS \| LEVEL \| [thread] \| tag \| message`（消息内换行归一）+ `\n` + `throwable.stackTraceToString()`；`:207-221` `FileOutputStream(main, true).use { write; flush() }` 同步立即落盘；`:224-238` 超限删 `.1.log` 并把主文件改名 `.1.log`（最多 2 文件），`:240-250` `readAll` 按 `.1.log` → 主文件时间序拼接；`:36-55` 启动时写分隔行与版本/构建/SDK/机型/`logEnabled` | 通过 |
| 开关默认 true / 持久化 / 关后停写 | `SettingsRepository.kt:37-39,52,55-58,121-137` `log_enabled`（DataStore 默认 `true`），`setLogEnabled` 写 DataStore 并镜像到 `applens_runtime` SharedPreferences，`readLogEnabledSync` 默认 `true`；`AppLensApplication.kt:28-44` 启动同步读镜像初始化 `AppLogger.initialize`，再 `collect { AppLogger.setEnabled(it) }` 与 DataStore 实时同步；`SettingsViewModel.kt:48-50,72-79` `logEnabled` 默认 `true`，切换先 `AppLogger.setEnabled` 再异步持久化；`AppLogStore.append` `:201` `if (!enabled) return false`、`writeStartupHeader` `:179` 同约束（单测已证） | 通过 |
| 崩溃 handler 链原 handler 与 E/CRASH | `AppLensApplication.kt:48-62` 保存 `Thread.getDefaultUncaughtExceptionHandler()`，新 handler 内 `AppLogger.e(AppLogger.TAG_CRASH, ..., throwable)` + `writeCrashLog(this, thread, throwable)`（`:86-102` 写 `filesDir/crash/crash-<时间戳>.log` 与下次启动提示路径），最后 `previous?.uncaughtException(thread, throwable)` 不吞崩溃；`SettingsViewModel.kt:52-70,119-132` 合并崩溃摘要与 `AppLogger.readTail(6000)` 供下次启动提示复制 | 通过 |
| 设置二级页（运行日志）与导出/复制/清空 | `SettingsAboutScreen.kt:68` `SettingsPage.LOG` 替换 `CRASH`，`:97-102` 统计 `entryCount/sizeBytes/lastWriteMillis` 由 `logStatsVersion` 驱动刷新；`:212-256` 传 `onToggleEnabled/onExport/onCopy/onClear`；`:695-763` `LogSubPage` 含 `SettingsSwitchRow`（「实时记录日志」）、统计行（`N 条 · 大小 · 最近写入`）、导出/复制/清空三行与 `settings_log_note` 本地隐私文案；`SettingsViewModel.kt:81-96,138-147` + `AppLogger.kt:102-116`：`exportToDownload` 用 `ExportRepository.exportInfoText` 经 `ExportRepository.kt:93-120` 写入 `Download/AppLens/AppLens-log-<yyyyMMdd-HHmmss>.log`（`text/plain`），复制走 `ClipboardHelper.copy`，清空 `AppLogger.clear()` 删主/滚动文件；`AppLensNavHost.kt:421-431` 崩溃提示弹窗导出按三态 `Success/Failed/NoLog` 显示浮窗；`strings.xml:280-289,296-310` 隐私/帮助/崩溃提示措辞均改为「完整运行日志已记录、仅存本地不自动上传、仅主动导出/复制时离开本应用」 | 通过 |
| 全链路埋点抽查 | 18 个源文件共 143 处 `AppLogger.` 调用：`ApkExtractRepository.kt` 17 处覆盖请求开始/源校验/每步策略/写盘字节/成功与失败堆栈；`AppListViewModel.kt` 12 处覆盖初始化/已安装加载/筛选排序/安装包扫描与手动导入；`AppDetailViewModel.kt` 10 处 + `AppDetailScreen.kt` 9 处覆盖详情加载、字段不可用统计、JSON/TXT/APK 导出与弹窗/复制；`ExportRepository.kt` 5 处、`SettingsViewModel.kt` 20 处、`SettingsAboutScreen.kt` 11 处、`SupportDeveloperScreen.kt` 3 处、`UpdateChecker.kt` 5 处 + `UpdateViewModel.kt` 7 处 + `UpdateDownloader.kt` 6 处、`IconWorkbenchViewModel.kt` 13 处、`AppLensApplication.kt` 8 处、`AppLensNavHost.kt` 6 处、`DevStatsRepository.kt` 6 处、`CopyToast.kt` 1 处；无令牌打印 | 通过 |

### 27.3 单测质量、构建与产物实测

命令：`printf 'sdk.dir=/tmp/android-sdk\n' > local.properties && GRADLE_USER_HOME=/tmp/applens-gradle ./gradlew clean :core:test :app:testDebugUnitTest assembleDebug --no-daemon --rerun-tasks`（结束删 `local.properties`）。

| 项 | 实测 | 结论 |
|---|---|---|
| 新增单测非空壳 | `AppLoggerTest.kt:23-168` 8 项真实断言：格式含毫秒/级别/线程/tag/堆栈且消息换行归一、同步写与统计、小阈值 300B 触发滚动保留 2 文件且时间序 7 条完整、开关关闭停写与重开、尾部 UTF-8 修整与清空、启动头受开关约束、异常堆栈不计为多条、非法 maxBytes 返回空；`ApkExtractRepositoryTest.kt:18-172` 9 项覆盖非法字符/长度、baseName、ZIP 条目与 splitCount、64KB 缓冲流式复制 ZIP 回读、SDK 26/28/29/35 策略顺序、私有目录判定、`validateSource` 空/私有/非 .apk/不存在的具体原因与合法 APK 放行、MediaStore 重名避让（较 §26 新增 4 项） | 通过 |
| 构建 / 单测 | **BUILD SUCCESSFUL in 40s，49 tasks executed**（全量 `--rerun-tasks`）；XML 汇总 **79/79 通过，0 failures / 0 errors / 0 skipped**（`:core` 59 + `:app` 20；新增 `AppLoggerTest` 8/8、`ApkExtractRepositoryTest` 9/9）；2 条既有非阻塞警告（`:app:compileDebugKotlin` `SupportDeveloperScreen.kt:395` 弃用 API、`AppDetailViewModel.kt:87` 冗余 Json 实例） | 通过 |
| APK 与哈希 | 根目录 `AppLens-debug.apk` 与 `app/build/outputs/apk/debug/app-debug.apk` 均 **10,196,218 B**、SHA-256 **`2416393788668cd068a0752180f88ff6e988fc775bf970c3099a9e3896e8f11a`**，`cmp` 逐字节一致，与工程师自述完全一致且独立 clean 重建可复现 | 通过 |
| badging / 签名 / 压缩包 | `aapt2 dump badging`：`com.applens` **versionCode='16' versionName='1.2.6'**（minSdk 26 / targetSdk 35；含 `WRITE_EXTERNAL_STORAGE maxSdkVersion='28'`）；`apksigner verify --verbose`：**Verifies，v2=true**（v1/v3/v3.1/v4=false，1 signer）；`unzip -t` 无错 | 通过 |
| 图标未回归 | `docs/icon-512.png` = 264,688 B / SHA-256 **`b045eda463de87af02fd2602fc304efefbee486f3b0e659db9917866ee4b1e34`**（仍为 §24 衔接修复版 `b045eda4…e34`）；仓库 10 张 mipmap PNG 与 APK `res/mipmap-<density>-v4/*.png` **10/10 逐字节一致** | 通过 |

### 27.4 文档与只追加纪律

| 项 | 实测 | 结论 |
|---|---|---|
| CHANGELOG 严格只追加 | `git diff --numstat -- CHANGELOG.md` = **13 / 0**：仅在纪律说明之后、`## 1.2.5` 之前插入 `## 1.2.6 — 2026-12-28` 节（4 条），1.2.5/1.2.4 及历史补录旧条目一字未改 | 通过 |
| README 纯追加 | `git diff --numstat -- README.md` = **16 / 0**：功能列表新增「提取 APK」1 行 + 文末追加「## 1.2.6 新增：提取 APK 修复 + 实时详细运行日志」节（4 条），旧内容未删 | 通过 |
| 版本一致性 | `VersionHighlights.kt:9` `version = "1.2.6"`（与 `app/build.gradle.kts` `versionName="1.2.6"` / `BuildConfig.VERSION_NAME` 一致；`VersionHighlightsContractTest.versionMatchesBuildConfig` 通过），`buildDate = "2026-12-28"`，`changes`/`acceptance` 已同步本版两项改动与验收点 | 通过 |
| QA-REPORT 与范围 | 本轮前 `docs/QA-REPORT.md` 相对 HEAD 已有 §25/§26 追加（95/1：仅顶部版本指针 1 行改写 + 新增 §25/§26），未提前写入 §27；本轮仅追加 §27 与顶部版本指针，旧章节零删；`git status --short` 为 23 M + 4 ??（本轮交付范围 + 本报告自追加），0 临时文件；未 commit/push、未改产品代码/资源、未碰 `/workspace/AppLens-dev-stats`、未写令牌 | 通过 |

### 27.5 观察项与最终判定

**观察项（P3，非阻塞，不判 Engineer）**
- **O-1（文案重复）**：`strings.xml:289` `settings_log_note` 与 `:285` `settings_privacy_3` 内「运行日志仅存本地，不自动上传；仅在用户主动导出时离开本应用」语义各重复出现一次，且 `settings_log_note` 前句已含「仅供排查问题，不上传」，仅为文案冗余，不影响功能与隐私口径。
- **O-2（关闭瞬间日志与 MediaStore 返回值边界）**：`SettingsViewModel.kt:73-74` 先 `AppLogger.setEnabled(false)` 再打「设置实时记录日志 enabled=false」，按「关闭后停写」设计该条被抑制；`ApkExtractRepository.kt:403` 对 `contentResolver.update` 仅判 `< 0` 抛错，正常插入的 URI 返回 1，理论 0 行不会触发清理。均为边界设计取舍，非缺陷。
- **O-3**：无真机/模拟器，国产 ROM 上 MediaStore→公共目录→应用外部目录逐级回退、文件管理器可见性与根层浮窗视觉未实测（同 §21–§26，非阻塞）。

**R17 终验智能路由：`NoOne`。** ①APK 提取：根层浮窗 4s 与进行中/成功/失败完整原因、多策略写盘顺序与 `openOutputStream(uri)` 无 `"w"`、MediaScanner、冲突避让、源校验与异常清理、`currentApkPath` 透传及不静默吞错均通过；②实时日志：格式/flush/2MB 滚动、`log_enabled` 默认 true 且持久化与关后停写、崩溃 handler 链原 handler 与 `E/CRASH`、设置二级页统计/导出/复制/清空/隐私文案与全链路埋点均通过；79/79 单测、APK 10,196,218 B / `2416393788668cd068a0752180f88ff6e988fc775bf970c3099a9e3896e8f11a` 逐字节可复现与 v2 签名、badging 1.2.6(16)、CHANGELOG/README 零删除纯追加、`VersionHighlights.version` 一致、`docs/icon-512.png` `b045eda4…e34` 与 10 张 mipmap 未回归全部通过；无需返工，无 Known Issues。

---

## 28. §28 R17 补验（MediaStore IS_PENDING 零返回触发直写兜底）

| 项 | 内容 |
|---|---|
| 验证对象 | §27 观察项 O-2（MediaStore 返回值边界）与 O-1（文案冗余）补丁；版本仍 **1.2.6（versionCode 16）**，仅 2 处改动 |
| 轮次 | 轻量复核 1 轮（改动范围核对 + 全量 `clean` 构建/单测/APK 与签名复现 + 文档零删除），不重复 §27 已通过的逐项代码与图标审查 |
| 约束 | 未改产品代码/资源、未 commit/push、未碰 `/workspace/AppLens-dev-stats`、未写令牌；临时 `local.properties` 已删；本轮仅追加本报告与顶部版本指针 |
| **最终路由** | **`NoOne`** — 改动仅 2 处且符合预期，79/79 单测、APK 10,196,158 B / `7e68b396…7e03b` 一致、badging 1.2.6(16)、v2 签名与 CHANGELOG 旧条目零改均通过 |

### 28.1 改动范围与口径核对

| 项 | 实测证据 | 结论 |
|---|---|---|
| 仅 2 处改动 | `find app/src/main -newermt "2026-12-28 09:30:00"` 仅命中 `app/src/main/kotlin/com/applens/data/repository/ApkExtractRepository.kt` 与 `app/src/main/res/values/strings.xml`；其余 §27 已验文件未变 | 通过 |
| MediaStore `IS_PENDING` 判定 | `ApkExtractRepository.kt:403` 由 `if (updated < 0)` 改为 `if (updated <= 0) throw IllegalStateException("MediaStore 更新 IS_PENDING=0 未生效（updated=$updated），改用直写兜底 uri=$uri")`：返回 0 即抛异常 → `finally`（`:406-411`）在 `!completed` 时 `contentResolver.delete(uri)` 清理 pending → `writeToDownload`（`:338-341`）捕获并记 `E` 堆栈 → 按 `writeStrategyOrder` 回退公共 `Download/AppLens/` 直写 + MediaScanner（或应用外部目录），避免 pending 文件在文件管理器不可见 | 通过 |
| 隐私文案去重 | `strings.xml:291` `settings_log_note` 改为「记录应用运行关键操作与错误，仅供排查问题；仅存本地，不自动上传，仅在用户主动导出时离开本应用。」，去除 §27 O-1 所指与 `settings_privacy_3`（`:285`）的整句语义重复；`strings.xml` 相对 HEAD 仍 28/15（该行本就是 1.2.6 新增行，改内容不改增删行数） | 通过 |

### 28.2 构建、产物与文档复现

命令：`printf 'sdk.dir=/tmp/android-sdk\n' > local.properties && GRADLE_USER_HOME=/tmp/applens-gradle ./gradlew clean :core:test :app:testDebugUnitTest assembleDebug --no-daemon`（结束删 `local.properties`）。

| 项 | 实测 | 结论 |
|---|---|---|
| 构建 / 单测 | **BUILD SUCCESSFUL in 10s，49 tasks**（22 executed, 27 from cache）；XML 汇总 **79/79 通过，0 failures / 0 errors / 0 skipped** | 通过 |
| APK 与哈希 | 根目录 `AppLens-debug.apk` 与 `app/build/outputs/apk/debug/app-debug.apk` 均 **10,196,158 B**、SHA-256 **`7e68b396cad9242a42e3d81a70e2336d9b97781077a7c6b1837e73a002d7e03b`**，`cmp` 逐字节一致，与工程师自述完全一致 | 通过 |
| badging / 签名 | `aapt2 dump badging`：**versionCode='16' versionName='1.2.6'**（minSdk 26 / targetSdk 35）；`apksigner verify --verbose`：**Verifies，v2=true**（1 signer） | 通过 |
| 文档与范围 | `git diff --numstat -- CHANGELOG.md` 仍 **13 / 0**（旧条目零改）；`git status --short` 无 `local.properties` 或临时文件；未 commit/push，未改产品代码/资源 | 通过 |

### 28.3 结论

§27 O-1 的文案重复与 O-2 的 MediaStore 零返回边界均已关闭；§27 O-2 中 `SettingsViewModel.kt:73-74`「关闭开关瞬间日志按停写设计被抑制」与 §27 O-3「无真机回退/视觉实测」仍为非阻塞观察。**R17 补验智能路由：`NoOne`**，无 Known Issues。

---

## 29. §29 R17 三次补验（提取成功浮窗区分 APK / ZIP 并显示真实保存位置）

| 项 | 内容 |
|---|---|
| 验证对象 | 用户反馈「1.2.6 提取 APK 成功了，但必须告诉用户提取出的是 APK 还是压缩包」的小修（同版本替换，不升版）：`ApkExtractResult.savedLocation` + `ApkExtractFiles.savedLocationFor`、`strings.xml` 两条成功文案、`AppDetailViewModel.exportApk` 格式化与日志、`VersionHighlights` 验收点 1、`CHANGELOG.md` 追加 1 条、`ApkExtractRepositoryTest` 新增 1 项 |
| 轮次 | 轻量复核 1 轮（改动范围与口径审查 + 全量 `--rerun-tasks` 单测 + `clean` 构建/APK/签名复现 + 文档零删除），不重复 §27/§28 已通过的其余审查 |
| 约束 | 未改产品代码/资源/`VersionHighlights`/`CHANGELOG`、未 commit/push、未碰 `/workspace/AppLens-dev-stats`、未写令牌；临时 `local.properties` 已删；本轮仅追加本报告 §29 与顶部版本指针 |
| **最终路由** | **`NoOne`** — 改动范围与工程师自述一致，文案/纯函数/参数顺序/日志/文档口径全部通过；**80/80** 单测、APK 10,196,222 B / `e1eceea9…e01478` 一致、badging 1.2.6(16)、v2 签名、CHANGELOG 相对上一轮严格 +1 行零删除 |

### 29.1 改动范围核对（不采信自述，按 mtime 反查）

| 项 | 实测证据 | 结论 |
|---|---|---|
| 本轮仅 6 个文件变动 | `find app core CHANGELOG.md README.md docs -newermt "2026-12-28 09:40:00" -not -path "*/build/*"` 命中 `ApkExtractRepository.kt`、`VersionHighlights.kt`、`AppDetailViewModel.kt`、`strings.xml`、`ApkExtractRepositoryTest.kt`、`CHANGELOG.md`（均 09:59）；`AppDetailScreen.kt`/`README.md` 为 09:24–09:26 未被触碰 | 通过 |
| `DetailMessageOverlay` 未改 | `AppDetailScreen.kt:275-306` 仍是 `SmartisanText(maxLines = 10, overflow = TextOverflow.Visible, marquee = false)`，文件 mtime 09:26 早于本轮改动 | 通过 |
| `splitCount` 仍不含 base | `ApkExtractRepository.kt:48` `(entryCount - 1).coerceAtLeast(0)`；`ApkExtractRepositoryTest.kt:48-51` 断言 `entryCount=1 → 0`、`entryCount=3 → 2`（base.apk + split-1 + split-2） | 通过 |

### 29.2 文案与纯函数口径审查

| 项 | 实测 | 结论 |
|---|---|---|
| 一眼区分 APK / ZIP | `strings.xml:140` `已提取压缩包 ZIP（含 %1$d 个分包）：%2$s（已保存到 %3$s）`、`:141` `已提取 APK：%1$s（已保存到 %2$s）`：成品类型、括号内分包数、文件名、保存位置四项齐全，ZIP 与 APK 首词即可区分，不再出现仅有「已提取：…」的含糊表述 | 通过 |
| 参数顺序一致 | ZIP 分支 `getString(detail_apk_extract_success, splitCount(Int), displayName(String), savedLocation(String))` ↔ `%1$d / %2$s / %3$s`；单 APK 分支 `getString(detail_apk_extract_success_single, displayName, savedLocation)` ↔ `%1$s / %2$s`；两处调用仅在 `AppDetailViewModel.kt:119-131`，无他处复用 | 通过 |
| MediaStore / PUBLIC_DOWNLOAD | `savedLocationFor` 对 `MEDIASTORE.label`、`PUBLIC_DOWNLOAD.label` 直接返回常量 `Download/AppLens/`，与 `writeViaMediaStore` 的 `RELATIVE_PATH = "Download/AppLens/"`、`publicDownloadDir() = …/DIRECTORY_DOWNLOADS/AppLens` 实际落盘目录一致（`RELATIVE_PATH` 写入 `:417`、`publicDownloadDir` `:456-457`），对 `content://` uri 不误判为路径 | 通过 |
| APP_EXTERNAL 外部专属目录 | `file:///storage/emulated/0/Android/data/com.applens/files/Download/AppLens/demo-1.2.6.zip` → `应用专属目录 Android/data/com.applens/files/Download/AppLens/`：按 `/Android/data/` 标记裁掉 `/storage/emulated/0/`（多用户 `emulated/10` 同样成立），与 `appExternalDownloadDir()` 真实路径相符（`:460-463`） | 通过 |
| APP_EXTERNAL filesDir 兜底 | `file:///data/user/0/com.applens/files/Download/AppLens/demo.apk` → `应用专属目录 /data/user/0/com.applens/files/Download/AppLens/`（无 `Android/data` 标记时原样展示绝对路径，不假称公共 Download）；两分支均不返回 `Download/AppLens/` 常量 | 通过 |
| 不假称公共 Download | 公共常量仅在 `isPublic` 命中时才出现；`APP_EXTERNAL` 两条路径均带「应用专属目录」前缀，用户不会被引导去容器的公共 Download 找文件 | 通过 |
| 新增单测非空壳 | `ApkExtractRepositoryTest.kt:57-92` `savedLocationReflectsActualStrategyAndDirectory`：4 条 `savedLocationFor` 断言（MediaStore / PUBLIC_DOWNLOAD / APP_EXTERNAL 外部目录 / APP_EXTERNAL filesDir）+ `savedLocation` 默认可空兼容旧构造 + ZIP 侧 `splitCount=3` 与 `savedLocation` 透传 | 通过 |
| 浮窗容纳长文案（静态推算） | 浮窗 `fillMaxWidth + 20dp 边距 + 14dp 内边距`，13sp 正文、`softWrap` 默认 `true`（`SmartisanText.kt:31`）、`maxLines = 10`；最长用例（ZIP + 应用专属路径，约 100 字符）在 360dp 宽屏约 5 行，留有余量，不触发截断 | 通过（静态，未真机） |
| 日志记全 | 仓库成功日志 `:336-337` 含 `displayName/uri/bytes/isZip/strategy/savedLocation/entries`；ViewModel 成功日志 `:132-137` 含 `displayName/bytes/isZip/strategy/savedLocation/message`，与浮窗文案同源，排查时可直接对照 | 通过 |

### 29.3 构建、单测与产物复现

命令：`printf 'sdk.dir=/tmp/android-sdk\n' > local.properties && ANDROID_HOME=/tmp/android-sdk GRADLE_USER_HOME=/tmp/applens-gradle ./gradlew clean :core:test :app:testDebugUnitTest assembleDebug --no-daemon`（结束 `rm -f local.properties`），另加一轮 `./gradlew :core:test :app:testDebugUnitTest --rerun-tasks --no-daemon` 强制重跑（首轮测试任务为 `FROM-CACHE`，不采信缓存计数）。

| 项 | 实测 | 结论 |
|---|---|---|
| 构建 / 单测 | **BUILD SUCCESSFUL in 10s，49 tasks**（22 executed, 27 from cache）；`--rerun-tasks` **BUILD SUCCESSFUL in 33s，28 tasks 全 executed**；XML 汇总 **80/80 通过，0 failures / 0 errors / 0 skipped**（`:core` 59 + `:app` 21：`ApkExtractRepositoryTest` **10**（较 §27/§28 的 9 增 1）、`AppLoggerTest` 8、`VersionHighlightsContractTest` 2、`DevStatsRepositoryParseTest` 1） | 通过 |
| APK 与哈希 | 根目录 `AppLens-debug.apk` 与 `app/build/outputs/apk/debug/app-debug.apk` 均 **10,196,222 B**、SHA-256 **`e1eceea9d472460d7c62e77516e28683a700ca163198e1c7f24b62d9f2e01478`**，`cmp` 逐字节一致，与工程师自述完全一致且独立 `clean` 重建可复现 | 通过 |
| badging / 签名 | `aapt2 dump badging`：`com.applens` **versionCode='16' versionName='1.2.6'**（minSdk 26 / targetSdk 35）；`apksigner verify --verbose`：**Verifies，v2=true**（v1/v3/v3.1/v4=false，1 signer） | 通过 |
| 工作区残留 | `git status --short` 为 24 M + 4 ??（与改动前完全一致，无新增临时文件），`local.properties` 已删除；未 commit/push、未碰 `/workspace/AppLens-dev-stats`、未写令牌 | 通过 |

### 29.4 文档口径核对

| 项 | 实测 | 结论 |
|---|---|---|
| CHANGELOG 严格纯追加 | `git diff --numstat -- CHANGELOG.md` = **14 / 0**（§27/§28 记录为 13 / 0）→ 本轮相对工程师改动前**恰 +1 行、0 删除**；新增行为 `## 1.2.6` 节**末条**（插在 `## 1.2.5` 之前），内容即「提取成功浮窗一眼区分成品类型与保存位置…」，1.2.6 其余 4 条与 1.2.5 及更早条目一字未改 | 通过 |
| 版本一致性 | `VersionHighlights.kt:9` `version = "1.2.6"` == `app/build.gradle.kts:17` `versionName = "1.2.6"`（`VersionHighlightsContractTest` 通过）；`buildDate = "2026-12-28"` 未变；`acceptance[0]` 已改为新口径「…替换为「已提取 APK：xxx.apk（已保存到 Download/AppLens/）」或「已提取压缩包 ZIP（含 N 个分包）：xxx.zip（已保存到 Download/AppLens/）」（应用专属目录兜底时如实显示实际路径）」，与 `strings.xml:140-141` 与浮窗实际输出逐字一致 | 通过 |
| `changes` 无过期描述 | `VersionHighlights.changes` 仍为 2 条（提取修复 + 运行日志），未引用旧成功文案，旧表述无残留；首条「找不到文件」已覆盖本次改动语义 | 通过 |
| README 确实无需改 | `README.md` mtime 09:24（本轮未触碰）；全文 `grep 成功` 仅 `:140`「成功/失败文案显示 4 秒」，无任何旧成功文案引用，无需修改 | 通过 |
| QA-REPORT 只追加 | 本轮前 `docs/QA-REPORT.md` 相对 HEAD 为 191 / 1（顶部指针 1 行改写 + §25–§28 追加）；本轮仅追加 §29、并把指针末句续写 §29 结论，旧章节零删 | 通过 |

### 29.5 观察项与最终判定

**观察项（P3，非阻塞，不判 Engineer）**
- **O-1（无真机，视觉未实测）**：无真机/模拟器，根层浮窗长文案的真实换行行数、居中留白与 4 秒时序仅经 `maxLines = 10 / softWrap = true` 静态推算，未实测（同 §21–§28）。
- **O-2（历史章节引用旧文案）**：§26 表格内引用的 `strings.xml:139`「已提取：%1$s（含 %2$d 个分包）」已随本轮改为新文案；按「只追加不删除」纪律不改历史章节，后续查阅请以 §29 为准。
- **O-3（`savedLocationFor` 兜底分支不可达）**：若 `APP_EXTERNAL` 的 uri 无目录段（`substringBeforeLast('/')` 为空），会回落为「应用专属目录 Download/AppLens/」，理论上会误称公共路径；实际 uri 一律来自 `Uri.fromFile(File(dir, name))`，父目录必存在，调用路径不可达，且不影响现有 4 条断言。
- **O-4（filesDir 兜底展示读感）**：「应用专属目录 /data/user/0/com.applens/files/Download/AppLens/」前缀与绝对路径直接拼接，读感略重，但信息真实（不假称公共下载目录），符合本轮要求，属文案取舍。

**R17 三次补验智能路由：`NoOne`。** ①文案：ZIP / 单 APK 首词即可区分、分包数仍为 `entryCount - 1`（不含 base）、保存位置内嵌同一句，`strings` 占位符与 `AppDetailViewModel.kt:119-131` 实参顺序逐位对齐；②纯函数：`savedLocationFor` 对 MEDIASTORE / PUBLIC_DOWNLOAD 返回 `Download/AppLens/`，对 APP_EXTERNAL 按真实目录返回「应用专属目录 Android/data/…」或 filesDir 绝对路径，不假称公共 Download，4 条断言 + 默认可空兼容覆盖；③日志补 `isZip`/`savedLocation`/`strategy` 与浮窗同源；④文档：`CHANGELOG.md` 相对上一轮 13/0 → **14/0**（+1 行、0 删），`VersionHighlights.version` == `BuildConfig.VERSION_NAME`、验收点 1 已同步，`README.md` 无旧文案故未改；**80/80** 单测（`--rerun-tasks` 强制重跑）、APK 10,196,222 B / `e1eceea9d472460d7c62e77516e28683a700ca163198e1c7f24b62d9f2e01478` 逐字节可复现、badging 1.2.6(16)、v2 签名，工作区无残留。无 Known Issues，无需返工。

## 30. §30 R18 同步复核（v1.2.6 GitHub Release / 数据站 / 文档同步动作独立复核）

> 本轮性质为**同步动作复核**（用户真机验收 1.2.6 后要求「同步 GitHub 和文档」）。全程只读验证 + 追加本节，**未改动产品代码、未 commit、未 push、未写令牌**。

### 30.1 复核范围、环境与令牌纪律

| 项 | 实测 | 结论 |
|---|---|---|
| 复核对象 | 主仓库 `/workspace/AppLens`（`ODDSTEP/AppLens`）+ 数据站 `/workspace/AppLens-dev-stats`（`ODDSTEP/AppLens-dev-stats`）+ GitHub Release `v1.2.6` + 两仓库 `origin/main` + `docs/QA-REPORT.md` 文档口径 | — |
| 环境 | `GRADLE_USER_HOME=/tmp/applens-gradle`、`ANDROID_HOME=/tmp/android-sdk`（build-tools/35.0.0）、JDK 20；与 §21–§29 同环境 | 与历史轮次一致 |
| 令牌纪律 | 仅以 `export GH_TOKEN=$(cat /tmp/.ghtok)` 在单条命令的进程内使用；**未打印、未写入任何文件/日志、未提交进仓库**；`git status` 全程无令牌残留 | 通过 |
| 线上可达性 | `gh api` / `gh release view` / `gh release list` / `git ls-remote` 全部正常返回，无 403、无 secondary rate limit、无超时 | 通过（本轮**无**因网络/限流产生的「未验证项」） |

### 30.2 本地仓库状态与三提交序列

| 项 | 实测 | 结论 |
|---|---|---|
| `git log --oneline -4` | `165a026` CHANGELOG 追加 1.2.6 兜底数据与数据站同步说明（纯追加）→ `554139e` 同步应用内离线兜底开发数据快照至 1.2.6 → `dfae23f` v1.2.6 新增提取 APK 功能、实时运行日志 → `882fcaf` CHANGELOG 补回 1.2.3 历史条目 | 与自述**完全一致**，顺序与内容均符 |
| `git status --short` | 空（另加 `--untracked-files=all` 复核仍为空） | 仓库**干净**，无残留临时文件 |
| 分支跟踪 | `main` → `[origin/main]`，HEAD = `165a026` | 一致 |
| `local.properties` | 不存在（`.gitignore` 已含 `local.properties`） | 通过（无 SDK 路径泄露入库） |

### 30.3 CHANGELOG 纯追加纪律（零删除）

| 项 | 实测 | 结论 |
|---|---|---|
| 累计 `git diff --numstat 882fcaf..HEAD -- CHANGELOG.md` | **16 / 0** | **只有新增、零删除** |
| 逐提交分解 | `dfae23f` **14 / 0**；`554139e` **未触碰 CHANGELOG**（diff 为空）；`165a026` **2 / 0** | 三个提交全部为纯追加 |
| 1.2.6 / 1.2.5 旧条目 | 差异块仅在纪律说明之后、`## 1.2.4` 之前**插入** `## 1.2.6 — 2026-12-28`（5 条）与 `## 1.2.5 — 2026-12-28`（3 条）；`## 1.2.4` 及更早全部条目**一字未改** | 通过：1.2.6/1.2.5 旧条目**零删除** |

### 30.4 开发数据站一致性（应用内兜底快照 ↔ 数据站）

| 项 | 实测 | 结论 |
|---|---|---|
| `app/src/main/assets/dev_stats.json` ↔ `AppLens-dev-stats/dev_stats.json` | 双方 sha256 均为 `185f7e84bb0c355795014eaba6b3fea50c91996dde1df6c911d57ca79240cb46`，`cmp` **逐字节一致** | 通过 |
| 关键字段 | `generated_at` = `2026-12-28 10:13`、`versions_count` = **14**、`code.main.lines` = **13,717**、`code.test_cases` = **80**、`code.test` = 15 文件 / 1,790 行、`commits` = 10、`user_messages` = 45、`tool_calls` = 846、`span_hours` = 120.7、`core_lines` = 2,216、`dev_days` = 3 | 通过（与 CHANGELOG:15「14 个版本 / 80 项测试 / 13717 行代码」逐项吻合） |
| 实测复核 | `@Test` 注解计数：`:core` **59** + `:app` **21** = **80**；测试 `.kt` 文件 **15** 个、行数 **1,790** 行 | 与 `dev_stats.json` 声称一致 |
| 数据站工作区 | `git status --short` 空；HEAD = `170c7e7363ac63ef6499567a771196e7612f49b6` == `git ls-remote origin refs/heads/main` | 通过 |
| `history.json` 长度 | **11** 条（`len(history) == 11`） | 通过 |
| `history.json` 只累加不覆盖 | 末次提交 `4230209..170c7e7` 的 numstat = **8 / 0**（纯追加）；**最早条目未被改写**：`{"at": "2026-12-23 18:49", "code_lines": 11670, "test_cases": 61, "versions": 7, "user_messages": 14, "tool_calls": 353}` 与首版一致；末条 `{"at": "2026-12-28 10:13", "code_lines": 13717, "test_cases": 80, "versions": 14, …}` | 通过 |
| 站点图标一致性 | `AppLens-dev-stats/assets/icon.png` 与 `AppLens/docs/icon-512.png` sha256 **均为** `b045eda463de87af02fd2602fc304efefbee486f3b0e659db9917866ee4b1e34`，`cmp` 逐字节一致 | 通过 |

### 30.5 线上核对（GitHub Release / 两仓库远端 / 发布 tag）

| 项 | 实测 | 结论 |
|---|---|---|
| `ODDSTEP/AppLens` 的 `origin/main` | `gh api repos/ODDSTEP/AppLens/commits/main` → `165a026ccb620d04623d138421aef4fd1be2cc34`；`git ls-remote origin refs/heads/main` 同值 == 本地 HEAD | 通过（远端与本地**完全一致**） |
| `gh release view v1.2.6` 资产 | 资产数 **1**：名称 **`AppLens.apk`**、size **10,199,326 B**、digest `sha256:2587f24ebeace6c6a376c387d28cd7a709f9367e7aa578f4bb78605f92ebf688`、state `uploaded` | 通过（size/digest 与本地产物**逐位一致**） |
| `AppLens-debug.apk` 是否残留 | 资产列表仅 `AppLens.apk` 一项，先前上传的 `AppLens-debug.apk` **已删除** | 通过 |
| 资产命名与 v1.2.4 一致 | `gh release view v1.2.4` → 唯一资产名 `AppLens.apk`（10,124,422 B） | 通过（命名口径一致） |
| `v1.2.5` 应不存在 | `gh release view v1.2.5` → **`release not found`**；`gh release list` 仅 v1.2.6 / v1.2.4 / v1.2.3 / v1.2.2 / v1.2.1 / v1.1.1；`git ls-remote --tags origin` 亦**无** `v1.2.5` tag | 通过：「1.2.5 从未对外发布」**成立** |
| `ODDSTEP/AppLens-dev-stats` 的 main | `gh api …/commits/main` → `170c7e7`（"同步 1.2.6 开发数据：80 项测试、13717 行代码、14 个版本、45 条需求沟通"），与本地 HEAD 一致 | 通过 |
| 发布时序 | `dfae23f` 提交 10:11:07 → tag `v1.2.6` 建立 10:11:07 → Release `created_at` 10:11:07 / `published_at` 10:11:48 → `554139e` 10:14:31 → `165a026` 10:14:51 | 已发布产物**晚于** tag 所在提交 2 个提交 → 见 **B-2** |

### 30.6 构建、产物与签名复现

| 项 | 实测 | 结论 |
|---|---|---|
| `clean :core:test :app:testDebugUnitTest assembleDebug` | **BUILD SUCCESSFUL in 10s，49 tasks**（22 executed、27 from cache）；但 `:app:testDebugUnitTest` 为 **`FROM-CACHE`**（未真实执行） | 构建通过；**测试计数不可采信**，见 B-1 |
| `--rerun-tasks` 强制重跑 | **BUILD FAILED in 26s**：`Execution failed for task ':app:testDebugUnitTest'` → `There were failing tests` | **失败**，见 B-1 |
| 强制重跑后 XML 汇总 | 14 个测试类合计 **80 tests / 1 failure / 0 errors / 0 skipped** → 实测 **79 通过 1 失败**（`:core` 59 全绿；`:app` 21 中 1 失败） | **"80/80 通过" 不成立** |
| 产物可复现性 | 独立 `clean` 重建的 `app/build/outputs/apk/debug/app-debug.apk` = **10,199,326 B**、sha256 `2587f24ebeace6c6a376c387d28cd7a709f9367e7aa578f4bb78605f92ebf688`，与已发布资产**逐字节一致**（`cmp` 无差异）；根目录 `AppLens-debug.apk` 同值 | 通过（**已发布二进制可由已提交源码逐字节复现**） |
| badging | `aapt2 dump badging`：`package: name='com.applens' versionCode='16' versionName='1.2.6'`，minSdk 26 / targetSdk 35 | 通过 |
| 签名 | `apksigner verify --verbose`：**Verifies**，**v2 = true**（v1/v3/v3.1/v4 = false），1 signer，CN=Android Debug | 通过 |
| APK 内兜底数据 | `unzip -p AppLens-debug.apk assets/dev_stats.json` → sha256 `185f7e84…`，`generated_at 2026-12-28 10:13` / `test_cases 80` / `versions 14` | 通过（APK 内为**新**数据，与数据站一致） |

### 30.7 缺陷清单（需 Engineer 修复）

| 编号 | 严重度 | 现象 | 证据 | 建议修复 |
|---|---|---|---|---|
| **B-1** | **高（阻塞 CI）** | `DevStatsRepositoryParseTest.bundledAssetDeserializesToRealStats` **失败**。该用例把 1.2.4 期的开发数据**硬编码**为期望值；`554139e` 刷新了 `app/src/main/assets/dev_stats.json` 却**未同步此用例** | 失败信息 `ComparisonFailure: expected:<2026-12-2[4 11:57]> but was:<2026-12-2[8 10:13]>`；该用例 7 条断言全部失配：`generated_at` `2026-12-24 11:57`→`2026-12-28 10:13`、`code.main.lines` 12322→13717、`code.test_cases` 62→80、`versions_count` 11→14、`commits` 6→10、`user_messages` 33→45、`span_hours` 26.4→120.7；`git log -- app/src/test/…/DevStatsRepositoryParseTest.kt` 最后一次改动在 **7030165（v1.2.4）**；`git diff --numstat 554139e^..554139e -- app/src/test/` **为空**（未随数据刷新同步） | ①把 7 条期望值更新为 1.2.6 快照；②更稳妥：改为断言「非零 + 结构不变式（`versions_count`/`code.test_cases` > 0、字段齐全）」，或与资产同源生成期望，消除每次同步开发数据即失配的脆性（见 O-3） |
| **B-2** | **高（发布可追溯性）** | GitHub 发布 tag `v1.2.6` → `dfae23f`，但**已发布 APK 内含的兜底数据只在 tag 之后 2 个提交才存在**，导致「按 tag 复现不出已发布产物」 | `gh api repos/ODDSTEP/AppLens/git/ref/tags/v1.2.6` → `dfae23fc792f378bc1b3b1b86f5ad20a7eeb1b6f`（type=commit，轻量 tag）；`git show dfae23f:app/src/main/assets/dev_stats.json` → sha256 `20d04da5e72dc29a5c98e7007d64b6b5b01461b5cb87546a827ffba82b3ade65`（`generated_at 2026-12-24 11:57` / `test_cases 62` / `versions 11`）；而已发布 APK 内为 `185f7e84…`（`2026-12-28 10:13` / `80` / `14`），即 `554139e`/`165a026` 的内容；`git log --oneline dfae23f..HEAD` → `165a026`、`554139e` | 将 `v1.2.6` tag **移到 `165a026`**（与已发布资产对应的提交），或另切 `v1.2.7` 重新发布；使「tag ⇒ 可复现已发布 APK」的不变量（v1.2.1–v1.2.4 均满足）恢复 |
| **B-3** | 中（文档口径） | 主仓库 `README.md:106` 构建章节仍写「`:core` 59 项 … + `:app` **3** 项（版本说明契约测试 2 项、开发数据快照解析回归 1 项），共 **62** 项」，与仓库现状不符 | `README.md:106` 原文 vs 实测 `:core` **59**（对）+ `:app` **21**（`ApkExtractRepositoryTest` 10、`AppLoggerTest` 8、`VersionHighlightsContractTest` 2、`DevStatsRepositoryParseTest` 1）、共 **80** | 改为「`:core` 59 项 + `:app` **21** 项（…），共 **80** 项」，并把 `:app` 3 项拆解补齐 |
| **B-4** | 低（数据站口径） | 数据站 `README.md:16` 统计卡「口径」列仍写「`:core` 59 + `:app` **2**（`@Test` 计数）」，与同行数值 80 项**自相矛盾**（59+2=61≠80）；该样板自数据站首版起即写 `:app` 2，历次同步只改数值未改口径 | `git log -p -- README.md` 显示该行从「62 项 \| `:core` 59 + `:app` 2」到「80 项 \| `:core` 59 + `:app` 2」只替换了数值；`index.html:79` 另显示「**80** 项 / 单元测试全部通过」 | 口径列改为「`:core` 59 + `:app` 21」；同时因 B-1，`index.html` 的「单元测试**全部通过**」表述亦需待 B-1 关闭后再成立 |

### 30.8 观察项与最终判定

**观察项（P3，非阻塞，不单独判 Engineer）**
- **O-1（Release 正文归因不准）**：Release 正文「单元测试由 **79** 项增至 **80** 项（新增 `ApkExtractRepositoryTest` 与 `AppLoggerTest`）」——括号归因有误：两个测试文件早在 §27（R17 终验，67→79）阶段即已引入，**79→80** 实为 §29 补验新增的那 **1** 条 `savedLocation` 断言（`ApkExtractRepositoryTest` 9→10）。建议改为「单元测试由 67 项增至 80 项（本轮新增 `ApkExtractRepositoryTest` 9 项、`AppLoggerTest` 8 项，另补 `savedLocation` 断言 1 项）」；且该句沿用了尚未真实验证的 80/80 口径（见 B-1）。
- **O-2（数据站卡片表述）**：`index.html:79` 卡片「**80** 项 / 单元测试**全部通过**」——总数 80 与站点数据正确，但「全部通过」在 B-1 关闭前与实测 79/80 不符（属 B-1/B-4 的连带表述）。
- **O-3（测试写法脆弱，根因同 B-1）**：`DevStatsRepositoryParseTest` 逐字段硬编码完整快照，任何一次开发数据同步都会使其失配（本次即然）。建议改为「非零 + 结构不变式」断言，或由资产文件反向生成期望值，从机制上消除 B-1 的复发路径。
- **O-4（环境缺陷，非本仓库问题，但直接导致了 B-1 被误判为绿灯）**：`/root/.gradle/init.gradle` 存在**语法错误**（`maven { url https://… }` 未加引号、`mavelCentral()` 拼写错误），任何以该 `GRADLE_USER_HOME` 发起的 Gradle 命令都会在初始化阶段直接失败（实测 `BUILD FAILED`）；必须使用 `GRADLE_USER_HOME=/tmp/applens-gradle`（该 home 的 init.gradle 正常）。**更关键**：`clean` **不会**清除 Gradle build cache——实测 `./gradlew :app:testDebugUnitTest` 返回 `FROM-CACHE` → **BUILD SUCCESSFUL（陈旧绿灯）**，加 `--rerun-tasks` 才真实执行并 FAILED。这正是「80/80 单测通过」被误报的机制；后续所有轮次**必须**以 `--rerun-tasks` 的 XML 汇总为准。
- **O-5（无真机）**：本轮仍无真机/模拟器，浮窗 4 秒时序、真实换行与视觉留白未实测（沿用 §21–§29 同口径），与本轮同步复核范围无关、不阻塞。
- **O-6（未验证项，如实标注）**：①已发布资产**在 GitHub CDN 上实际下载的字节**未做下载级逐字节比对（仅核对 API 报告的 size/digest，与本地 sha256 一致）；②数据站**线上页面渲染**未访问（仅核对了仓库内容与 `origin/main`）；③无真机安装验证。以上三项因本轮不涉及/无环境而**未验证**，非失败。

**R18 同步复核智能路由：`Engineer`。**

**逐项结论**：本地仓库状态与三提交序列 ✅ · CHANGELOG 纯追加（16/0，逐提交 14/0 · 0 · 2/0）✅ · `dev_stats.json` 应用内 ↔ 数据站逐字节一致（`185f7e84…`，14 版本 / 80 测试 / 13,717 行）✅ · 数据站工作区干净、`history.json` 长度 11 且末次提交 8/0 纯追加、最早条目未被改写 ✅ · 站点图标 ↔ `docs/icon-512.png` 同哈希 ✅ · `origin/main` == 本地 HEAD `165a026` ✅ · Release `v1.2.6` 唯一资产 `AppLens.apk` 10,199,326 B / `2587f24e…` 与本地产物一致、`AppLens-debug.apk` 已删、命名与 v1.2.4 一致 ✅ · `v1.2.5` Release 与 tag 均不存在（"从未对外发布"成立）✅ · 数据站 `main` == `170c7e7` ✅ · 产物独立 clean 重建**逐字节可复现**、badging 1.2.6(16)、apksigner v2=true、`local.properties` 已删 ✅ · 文档版本口径一致（`VersionHighlights.version` == `BuildConfig.VERSION_NAME` == 1.2.6(16)；Release「相较 v1.2.4（含尚未对外发布的 1.2.5 与 1.2.6 全部改动）」与 CHANGELOG 1.2.5/1.2.6 两节一致；「约 18 个文件、140+ 处」埋点 ↔ 实测 18 文件 / 148 处）✅

**失败项**：**B-1**（`DevStatsRepositoryParseTest` 因 `554139e` 刷新兜底数据而未同步 → 强制重跑实测 **79/80**，1 失败，「80/80 通过」不成立；`clean` 不清 build cache 导致 `FROM-CACHE` 陈旧绿灯，是误报机制）· **B-2**（发布 tag `v1.2.6` → `dfae23f`，其内置资产为旧快照 `20d04da5…`，而已发布 APK 内为 `185f7e84…`，tag **不可复现已发布产物**，差 2 个提交）· **B-3**（`README.md:106` 仍写 `:app` 3 项 / 共 62 项，实为 21 项 / 80 项）· **B-4**（数据站 `README.md:16` 口径列仍写 `:app` 2，59+2≠80）

**已知遗留（不在本轮修复范围，Engineer 修复后需回归）**：B-1 修复后需重跑 `--rerun-tasks` 确认恢复 80/80；B-2 修复（tag 移位）后需重新核对 tag ↔ 资产 ↔ `origin/main` 三者一致；B-3/B-4 属纯文档数值，须按「只追加不覆盖」纪律改写而非删改历史条目。

**同步动作本身的评价**：主理人执行的 4 组同步动作（提交推送、Release 单资产、数据站推送、兜底数据重建）中，**除 B-2 的 tag 位置与 B-3/B-4 两处陈旧数值外，其余全部核对通过**——尤其是「CHANGELOG 严格纯追加」「`dev_stats.json` 双端逐字节一致」「`history.json` 只累加不覆盖且最早条目未被改写」「Release 仅保留 `AppLens.apk` 一个资产且与本地产物逐字节一致」「`v1.2.5` 确未对外发布」五项纪律性要求均实测达标。**已发布的 APK 本身无缺陷**（可由已提交源码逐字节复现、版本号与签名正确、内置兜底数据为新值）；缺陷集中于**仓库测试快照未随数据刷新同步**、**发布 tag 未指向实际发布产物**、**两处文档测试数口径陈旧**。本轮未改动产品代码与仓库任何其他文件、未 commit、未 push。

## 31. §31 R19 收尾复核（v1.2.6：§30 的 B-1 / B-2 / B-3 / B-4 修复后独立复核）

> 本轮性质为**修复后收尾复核**：不采信「已修复」自述，逐项独立取证。全程只读验证 + 临时变异验证（改完即还原），**最终仅追加本节并更新顶部版本指针**，未改产品代码、未 commit、未 push、未动 tag 与 Release。

### 31.1 复核范围、环境与令牌纪律

| 项 | 实测 | 结论 |
|---|---|---|
| 复核对象 | 主仓库 `/workspace/AppLens`（`ODDSTEP/AppLens`，HEAD `69434b1`）+ 数据站 `/workspace/AppLens-dev-stats`（`ODDSTEP/AppLens-dev-stats`，HEAD `b24be13`）+ 远端 `origin/main` × 2 + tag `v1.2.6` + Release `v1.2.6` + GitHub Pages 线上站点 + `docs/QA-REPORT.md` | — |
| 环境 | `GRADLE_USER_HOME=/tmp/applens-gradle`、`ANDROID_HOME=/tmp/android-sdk`（build-tools/35.0.0）、JDK 20（Zulu 20.28） | 与 §30 同环境；**未使用** `/root/.gradle`（§30 O-4 记录的 `init.gradle` 语法错误仍在，该 home 不可用） |
| 令牌纪律 | 仅以 `export GH_TOKEN=$(cat /tmp/.ghtok)` 在单条命令的进程内使用；**未打印、未写入任何文件、未提交进仓库**；`git status --porcelain --untracked-files=all` 全程无令牌残留 | 通过 |
| 本轮改动范围 | 仅 `docs/QA-REPORT.md`（追加 §31 + 顶部版本指针一行）；变异验证临时改坏 `app/src/main/assets/dev_stats.json`，**6 轮全部还原**并核对 sha256 与工作区 | 通过（见 31.3 还原确认） |
| 线上可达性 | `gh api` / `gh release view` / `git ls-remote` / `curl`（Release CDN + GitHub Pages）全部正常返回，无 403、无 secondary rate limit、无超时 | 通过（本轮**无**因限流/网络产生的未验证项） |

### 31.2 本地仓库状态与工作区

| 项 | 实测 | 结论 |
|---|---|---|
| `git log --oneline -3` | `69434b1` 修复开发数据快照解析测试硬编码快照问题，并同步 README 与数据站统计口径 → `165a026` CHANGELOG 追加 → `554139e` 同步应用内离线兜底开发数据快照 | 与自述**完全一致** |
| 分支跟踪 | `main`，HEAD = `origin/main` = `69434b1384490e011a7fec27d992c8659972ac91` | 一致 |
| `git status --short` | 仅 ` M docs/QA-REPORT.md`（即本报告自身的追加）；加 `--untracked-files=all` 复核**仍只有这一项** | 仓库除本报告外**干净**，无残留临时文件 |
| `local.properties` | 不存在（`.gitignore` 已含） | 通过（无 SDK 路径泄露入库） |
| 根目录 `AppLens-debug.apk` | 存在，10,199,430 B，但被 `.gitignore:6 *.apk` 忽略 | 非脏文件（构建产物），不计入 `git status` |
| CHANGELOG 累计 | `git diff --numstat 882fcaf..HEAD -- CHANGELOG.md` = **16 / 0** | **只有新增、零删除**（与 §30 同值，`69434b1` 未触碰 CHANGELOG） |
| CHANGELOG 逐提交 | `dfae23f` 14/0；`554139e` 未触碰；`165a026` 2/0；`69434b1` 未触碰 | 四个提交全为**纯追加**，旧条目零删除 |
| 数据站工作区 | `git status --short` 空；HEAD = `origin/main` = `b24be13bb4333bfd0bbd1552dde11a607464a277` | 通过 |
| `history.json` 长度 | **12** 条 | 通过（11 → 12） |
| `history.json` 只追加不改写 | `git diff --numstat 170c7e7..HEAD -- history.json` = **8 / 0**；**最早条目逐字未改**：`{"at": "2026-12-23 18:49", "code_lines": 11670, "test_cases": 61, "versions": 7, "user_messages": 14, "tool_calls": 353}`；末条 `{"at": "2026-12-28 10:29", "code_lines": 13717, "test_cases": 80, "versions": 14, "user_messages": 45, "tool_calls": 864}` | 通过 |
| `dev_stats.json` 双端 | 主仓库 `app/src/main/assets/dev_stats.json` 与数据站 `dev_stats.json` sha256 **同为** `b1808d3782a2b4bd0838befb2c95ced6e24b2acfd2600368eb83b5e6fcab4eaf`（17,855 B / 179 行），`cmp` **逐字节一致** | 通过 |
| 快照关键字段 | `generated_at` = `2026-12-28 10:29`、`versions_count` = **14**（数组实长 14）、`code.main.lines` = **13,717** / files = 78、`code.test_cases` = **80**、`commits` = 13、`user_messages` = 45、`tool_calls` = 864、`span_hours` = 120.7、`dev_days` = 3 | 通过 |
| 独立实测复核 | `@Test` 注解计数：`:core` **59** + `:app` **21** = **80**（`ApkExtractRepositoryTest` 10 + `AppLoggerTest` 8 + `VersionHighlightsContractTest` 2 + `DevStatsRepositoryParseTest` 1）；`app/src/main` + `core/src/main` 下 `.kt` 文件 **78** 个 / **13,717** 行 | 与 `dev_stats.json`、两处 README **逐项吻合** |

### 31.3 B-1 复核：断言改造审查 + 强制重跑 + 变异验证（重点）

**改造后的断言结构（`app/src/test/kotlin/com/applens/data/repository/DevStatsRepositoryParseTest.kt`，用例 `bundledAssetDeserializesToConsistentRealStats`）**

| 断言组 | 内容 | 守住的回归点 |
|---|---|---|
| 1 结构 | 5 个字符串字段 + 5 个整数字段 + `span_hours` 数值 + `code` 对象 + `versions` 数组的**类型**逐一校验 | 资产结构漂移 / 字段丢失 |
| 2 **非零** | `generated_at` 非空；`code.main.lines` / `code.main.files` / `code.test_cases` / `versions_count` / `commits` / `user_messages` **> 0**；`span_hours` **> 0 且非 NaN** | **正是「`@Serializable` 插件缺失 → `loadLocal/fetchRemote` 静默回退全零 `DevStats()`」的核心守卫** |
| 3 自洽 | 8 个字段「反序列化结果 == 资源文件原始 JSON」逐条相等 | 解析器静默丢字段 / 错位 |
| 4 版本列表 | `versions.size == versions_count`；逐条校验 `version` 非空、`date` 匹配 `yyyy-MM-dd`、`summary` 非空、`points` 非空且元素为非空字符串、**版本号唯一** | 快照自相矛盾 / 结构残缺 |
| 5 **契约** | `versions[0].version == BuildConfig.VERSION_NAME`（`1.2.6`） | 发版后忘记刷新快照 |
| 6 展示 | `DevStatsRepository.formatHours(span_hours)` 输出回转 `toDouble()` 与 `span_hours` 误差 ≤ 0.05 | 展示层与数据层脱节 |

**非空壳判定**

| 判据 | 实测 | 结论 |
|---|---|---|
| 是否残留历史数值硬编码 | 全文件 grep `20\d\d-\d\d-\d\d` / `13717` / `1\.2\.[0-9]` / `== ?\d{2,}` → **零命中**；1.2.4 期的 7 条期望值（`2026-12-24 11:57`、12322、62、11、6、33、26.4）**已全部移除** | 通过（不是把硬编码换成另一组硬编码） |
| 期望值来源 | 全部来自**被测资产自身**或 `BuildConfig.VERSION_NAME`（随构建产物变化），**无任何外部冻结常量** | 通过（恒真？否） |
| 资产定位 | `locateAsset()` 自 Gradle 工作目录逐级上溯，兼容 `:app` 模块目录与仓库根目录两种 cwd | 通过 |

**强制重跑实测**（`GRADLE_USER_HOME=/tmp/applens-gradle`，`ANDROID_HOME=/tmp/android-sdk`）

| 项 | 实测 | 结论 |
|---|---|---|
| `clean :core:test :app:testDebugUnitTest assembleDebug --rerun-tasks --no-daemon` | **BUILD SUCCESSFUL in 26s，49 actionable tasks / 49 executed**（无 `FROM-CACHE`、无 `UP-TO-DATE`；变异验证后**再次独立 clean 重跑**仍 BUILD SUCCESSFUL in 25s / 49 executed） | 构建与执行均真实发生 |
| XML 汇总（`:core`） | 10 个测试类，**59 tests / 0 failures / 0 errors / 0 skipped** | 全绿 |
| XML 汇总（`:app`） | 4 个测试类，**21 tests / 0 failures / 0 errors / 0 skipped** | 全绿 |
| 合计 | **80 / 80 通过，0 失败、0 错误、0 跳过** | **B-1 关闭**：§30 的 79/80 已恢复为真实 80/80 |

**变异验证（6 轮，临时改坏快照 → 确认测试失败 → 立即还原）**

| # | 变异内容 | 命中断言（实测失败信息） | 结果 |
|---|---|---|---|
| A | `code.main.lines` → `0` | `AssertionError: code.main.lines 应大于 0，实际 0` | ✅ 被拦截 |
| B | **全字段归零**（`lines`/`files`/`test_cases`/`versions_count`/`commits`/`user_messages`/`tool_calls`/`span_hours`/`dev_days` 全 0 —— **模拟「`@Serializable` 插件缺失 → 全零回退」**） | `AssertionError: code.main.lines 应大于 0，实际 0` | ✅ **核心回归点被守住** |
| C | `versions[0].version` → `1.2.5`（与既有条目重复） | `AssertionError: 版本号重复：1.2.5` | ✅ 被拦截 |
| D | `versions_count` → 15（数组实长 14） | `AssertionError: versions_count 应与 versions 数组长度一致 expected:<14> but was:<15>` | ✅ 被拦截 |
| E | `versions[0].points` → `[]` | `AssertionError: versions[0].points 不应为空` | ✅ 被拦截 |
| F | `versions[0].version` → `1.2.9`（唯一且 ≠ `1.2.6`，隔离版本契约断言） | `ComparisonFailure: 快照最新版本应与当前应用版本一致 expected:<1.2.6> but was:<1.2.9>` | ✅ **版本契约断言单独被验证** |

> **还原确认**：6 轮变异后 `app/src/main/assets/dev_stats.json` sha256 恢复为 `b1808d3782a2b4bd0838befb2c95ced6e24b2acfd2600368eb83b5e6fcab4eaf`（与 `HEAD` 版本逐字节相同），`git status --porcelain --untracked-files=all` 仅剩 ` M docs/QA-REPORT.md`；临时脚本与备份已删除于 `/tmp`，**仓库内无任何残留**。

**结论**：B-1 **已关闭**。断言**非空壳**——6 类变异全部被对应断言精确捕获（变异 B 即「全零回退」场景，**未被放过**），且**不含任何历史数值硬编码**，从机制上消除了 §30 O-3 的复发路径。

### 31.4 B-2 复核：tag ↔ 已发布产物 ↔ `origin/main` 三者一致

| 项 | 实测 | 结论 |
|---|---|---|
| tag 类型与指向 | `git ls-remote --tags origin 'v1.2.6*'` → `937c6e15c16c9632e19aa94a04d500c756287697  refs/tags/v1.2.6` 与 `69434b1384490e011a7fec27d992c8659972ac91  refs/tags/v1.2.6^{}`；`gh api …/git/ref/tags/v1.2.6` → `object.type = tag`、`sha = 937c6e1`；`git cat-file -p v1.2.6` → `object 69434b1384490e011a7fec27d992c8659972ac91` / `type commit` | **annotated tag `937c6e1` 正确解引用到 `69434b1`**（§30 时指向 `dfae23f`） |
| tag 所在树的资产 | `git show 69434b1:app/src/main/assets/dev_stats.json` → sha256 `b1808d3782a2b4bd0838befb2c95ced6e24b2acfd2600368eb83b5e6fcab4eaf` | 与当前工作区、APK 内资产、数据站、Pages 线上**五方同哈希** |
| tag 所在树的测试 | `git show 69434b1:…/DevStatsRepositoryParseTest.kt` → 断言调用 **39** 处 | 断言改造**已包含在 tag 指向的提交内**（tag 内涵盖修复，非修复前的旧测试） |
| **tag ⇒ 可复现已发布产物** | 由 `69434b1` 源码 `clean` + `--rerun-tasks` 独立重建 → `app/build/outputs/apk/debug/app-debug.apk` = **10,199,430 B**、sha256 `f01cd6c4a806b30b19550c9cb9a3a15e1b1cb10964eba2b9148ed259e7388207` | 与 Release 资产 digest **逐位一致** |
| **下载级逐字节比对**（关闭 §30 O-6①） | 以令牌 `curl` 从 Release CDN 下载 `AppLens.apk` 至 `/tmp`（**未写入仓库**）→ 10,199,430 B、sha256 `f01cd6c4…`，与本地重建产物 `cmp` **无差异** | **通过**：线上真实下载字节 == 本地由 tag 重建字节 |

**结论**：B-2 **已关闭**。「tag ⇒ 可复现已发布 APK」的不变量恢复，且首次做到**下载级**（而非仅 API 报告级）验证。

### 31.5 B-3 / B-4 复核：两处文档口径

| 项 | 实测 | 结论 |
|---|---|---|
| **B-3** 主仓库 `README.md:106` | 现文：「测试：`:core` **59** 项（…）+ `:app` **21** 项（APK 提取与文件名清理 **10** 项、运行日志 **8** 项、版本说明契约测试 **2** 项、开发数据快照解析回归 **1** 项），共 **80** 项。当前版本 **1.2.6**（versionCode **16**），主代码 **13,717** 行（`app/src/main` + `core/src/main` 下 Kotlin 源文件），版本迭代 **14** 个。」 | **已修复**：59 + 21 = 80 自洽；拆解 10/8/2/1 与实测**逐类**吻合；版本/行数/版本数同时补齐 |
| **B-4** 数据站 `README.md:16` | 现文：「\| 测试用例 \| **80** 项 \| `:core` **59** + `:app` **21**（`@Test` 计数）\|」 | **已修复**：59 + 21 = 80，与同行数值**自洽**（原为 59 + 2 ≠ 80） |
| 数据站 README diff | `git diff 170c7e7..HEAD -- README.md` = 3/3，**仅**落在 `<!-- STATS -->` 统计卡块内（`:app` 2→21、工具调用 846→864、同步时间 10:13→10:29）；**版本时间线表与其余正文零改动** | 通过：统计卡为脚本重生成区（数值本应刷新），**历史内容未被删改** |
| 生成脚本机制修复 | `scripts/gen_stats.py` 新增 `count_test_cases_by_module(repo)`，README 口径由 `test_split = f"`:core` {core} + `:app` {app}"` **按真实分项动态渲染**；并加入硬断言 `if sum(test_by_module.values()) != code["test_cases"]: raise SystemExit(...)` | **已修复**：口径不再是写死字符串，且分项与总数不符时**构建即失败**（从机制上杜绝复发） |
| 线上 Pages 数据站 | `gh api repos/ODDSTEP/AppLens-dev-stats/pages` → `status: built`、`html_url: https://oddstep.github.io/AppLens-dev-stats/`；实测抓取线上 `README.md` → 第 16 行「`:core` 59 + `:app` 21（`@Test` 计数）」；线上 `index.html` 卡片 13,717 / 80 / 14 / 45 / 864 / 120.7；线上 `dev_stats.json` sha256 `b1808d3782a2b4bd0838befb2c95ced6e24b2acfd2600368eb83b5e6fcab4eaf` | **通过**：线上已生效，且与仓库、应用内资产**三方同哈希**（关闭 §30 O-6②） |

### 31.6 线上核对汇总

| 项 | 实测 | 结论 |
|---|---|---|
| `ODDSTEP/AppLens` 的 `origin/main` | `git ls-remote origin refs/heads/main` = `69434b1384490e011a7fec27d992c8659972ac91`；`gh api repos/ODDSTEP/AppLens/commits/main` 同值 == 本地 HEAD | 通过（远端与本地**完全一致**） |
| `gh release view v1.2.6` 资产 | 资产数 **1**：名称 **`AppLens.apk`**、size **10,199,430 B**、digest `sha256:f01cd6c4a806b30b19550c9cb9a3a15e1b1cb10964eba2b9148ed259e7388207`、state `uploaded`、type `application/vnd.android.package-archive` | 通过（size/digest 与本地产物**逐位一致**） |
| Release 资产命名 | 仅 `AppLens.apk` 一项，无 `AppLens-debug.apk` 残留；与 `v1.2.4` 命名口径一致 | 通过 |
| tag `v1.2.6` 解引用 | `937c6e1`（annotated tag）→ `69434b1`（commit） | 通过 |
| `ODDSTEP/AppLens-dev-stats` 的 main | `git ls-remote` 与 `gh api …/commits/main` 均为 `b24be13bb4333bfd0bbd1552dde11a607464a277` == 本地 HEAD | 通过 |
| Release 正文版本口径 | 正文标题「## 应用洞察 **1.2.6 (build 16)**」、正文「单元测试由 79 项增至 **80** 项」 | 版本号/测试数与实测一致（归因措辞见 31.9 O-1） |

### 31.7 构建、产物与签名复现

| 项 | 实测 | 结论 |
|---|---|---|
| `clean :core:test :app:testDebugUnitTest assembleDebug --rerun-tasks --no-daemon` | **BUILD SUCCESSFUL**，**49 actionable tasks / 49 executed**（变异前后各一次，均为真实执行） | 通过 |
| 产物一致性 | `cmp app/build/outputs/apk/debug/app-debug.apk AppLens-debug.apk` → **逐字节一致**；两者 sha256 均 `f01cd6c4a806b30b19550c9cb9a3a15e1b1cb10964eba2b9148ed259e7388207`、均 **10,199,430 B** | 通过（与 Release 资产同值） |
| badging | `aapt2 dump badging` → `package: name='com.applens' versionCode='16' versionName='1.2.6'`，minSdk 26 / targetSdk 35 | 通过（1.2.6(16)） |
| 签名 | `apksigner verify --verbose` → **Verified using v2 scheme: true**（v1 / v3 / v3.1 = false），1 signer（CN=Android Debug） | 通过 |
| APK 内兜底数据 | `unzip -p app-debug.apk assets/dev_stats.json` → sha256 `b1808d3782a2b4bd0838befb2c95ced6e24b2acfd2600368eb83b5e6fcab4eaf` | 通过（APK 内为**新**快照，与双端仓库同哈希） |
| 版本契约 | `VersionHighlights.version` = `1.2.6` == `BuildConfig.VERSION_NAME` = `1.2.6`；`versionCode` = 16 | 通过 |

### 31.8 文档口径五方交叉核对（版本号 / 测试数 / 行数 / 版本数）

| 口径 | 主仓库 README | 数据站 README | `dev_stats.json`（双端 + APK 内 + 线上） | Release 说明 | CHANGELOG 1.2.6 | 独立实测 | 结论 |
|---|---|---|---|---|---|---|---|
| 版本 | 1.2.6（16） | 1.2.6（14 个版本） | `versions[0].version` = 1.2.6 / `versions_count` = 14 | 1.2.6 (build 16) | 「版本升至 1.2.6（versionCode 16）」 | `versionName` 1.2.6 / `versionCode` 16 / 14 条版本 | 一致 |
| 测试数 | `:core` 59 + `:app` 21 = **80** | `:core` 59 + `:app` 21 = **80** | `code.test_cases` = **80** | **80** 项 | **80** 项测试 | `@Test` 计数 59 + 21 = **80**；XML 80/80 | 一致 |
| 代码行数 | **13,717** 行 | **13,717** 行 | `code.main.lines` = **13717** / files 78 | 未涉及 | **13717** 行代码 | `app/src/main` + `core/src/main` `.kt` = **13,717** 行 / 78 文件 | 一致 |
| 版本数 | **14** 个 | **14** 个 | `versions_count` = **14**（实长 14） | 未涉及 | **14** 个版本 | CHANGELOG 版本条目 14 | 一致 |

### 31.9 遗留观察项（P3，非阻塞）

| 编号 | 状态 | 内容 |
|---|---|---|
| **O-1（§30 延续，仍未关闭）** | **保留** | Release `v1.2.6` 正文仍写「单元测试由 **79** 项增至 **80** 项（新增 `ApkExtractRepositoryTest` 与 `AppLoggerTest`）」——**归因仍不准**：实测 `git log --diff-filter=A` 确认 `ApkExtractRepositoryTest.kt` 与 `AppLoggerTest.kt` **均在 `dfae23f` 引入**（对应 §27 的 67→79 步），79→80 实为 `ApkExtractRepositoryTest` 9→10 的 1 条 `savedLocation` 断言。**「80 项」这一数字本身现已实测成立**，仅括号归因失准。修复需改 Release 正文，而本轮明确禁止改动 Release，故**如实保留为遗留观察**。 |
| **O-2（§30）** | **关闭** | 数据站 `index.html` 卡片「**80** 项 / 单元测试**全部通过**」—— §30 时因 B-1 实为 79/80 而与实测不符；本轮 `--rerun-tasks` 实测 **80/80、0 failures**，「全部通过」现已**真实成立**（仓库版与 Pages 线上版均核对）。 |
| **O-3（§30）** | **关闭** | 「测试写法脆弱」根因已消除：断言改为「结构 / 非零 / 自洽 / 版本契约」不变式，期望值随被测资产动态取值，不再因每次开发数据同步而失配。 |
| **O-4（§30，环境缺陷）** | **保留** | `/root/.gradle/init.gradle` 的语法错误**未修复**（非本仓库问题）：任何以该 `GRADLE_USER_HOME` 发起的 Gradle 命令仍在初始化阶段失败；且 `clean` **不清 build cache**（`FROM-CACHE` 陈旧绿灯）这一误报机制依然存在。**本轮全程使用 `GRADLE_USER_HOME=/tmp/applens-gradle` 且强制 `--rerun-tasks`**，未受影响。 |
| **O-5（§30，无真机）** | **保留** | 本轮仍无真机/模拟器；浮窗 4 秒时序、真实换行与视觉留白未实测。与本轮复核范围（测试/产物/发布/文档一致性）无关，不阻塞。 |
| **O-6（§30 未验证项）** | **①② 关闭，③ 保留** | ①Release 资产**下载级逐字节比对**——已实测通过（见 31.4）；②数据站**线上页面渲染**——已访问 GitHub Pages 并核对 README / index.html / dev_stats.json（见 31.5）；③真机安装验证——环境不具备，仍未验证（非失败）。 |

### 31.10 最终判定与路由

**R19 收尾复核智能路由：`NoOne`。**

**逐项结论**：本地仓库状态与提交序列（`69434b1` / `165a026` / `554139e`）✅ · 工作区除本报告外干净、无 `local.properties` ✅ · CHANGELOG 纯追加（累计 **16/0**，逐提交 14/0 · 未触碰 · 2/0 · 未触碰，旧条目零删除）✅ · 数据站工作区干净、HEAD == `origin/main` == `b24be13` ✅ · `history.json` 长度 **12**、diff **8/0** 纯追加、最早条目逐字未改写 ✅ · `dev_stats.json` **双端 + APK 内 + Pages 线上四方同哈希** `b1808d37…`（17,855 B / 179 行，14 版本 / 80 测试 / 13,717 行 / 78 文件）✅ · 独立实测 `@Test` 59 + 21 = 80、`.kt` 78 文件 / 13,717 行与快照吻合 ✅ · `--rerun-tasks` 强制重跑 **BUILD SUCCESSFUL / 49 tasks 全部 executed**，XML 汇总 **core 59 + app 21 = 80 tests、0 failures、0 errors、0 skipped** ✅ · 产物 10,199,430 B / `f01cd6c4a806b30b19550c9cb9a3a15e1b1cb10964eba2b9148ed259e7388207`，`cmp` 与根目录副本及 Release 资产、CDN 下载件**四方逐字节一致** ✅ · badging 1.2.6(16)、apksigner v2=true ✅ · `origin/main` == `69434b1` ✅ · Release `v1.2.6` 唯一资产 `AppLens.apk` size/digest 与本地产物一致 ✅ · tag `v1.2.6`（annotated `937c6e1`）正确解引用到 `69434b1` ✅ · 数据站 main == `b24be13` ✅ · GitHub Pages `built` 且线上口径已生效 ✅ · 文档口径**五方交叉核对全部一致** ✅

**B-1 ~ B-4 关闭状态**：**B-1 已关闭**（断言改造为结构 / 非零 / 自洽 / 版本契约四类不变式，零历史数值硬编码；**6 轮变异全部被对应断言精确拦截**，含「全字段归零」这一「`@Serializable` 插件缺失 → 全零回退」场景；实测 80/80）· **B-2 已关闭**（tag 由 `dfae23f` 移至 `69434b1`，源码可**逐字节**复现已发布 APK，并首次完成 CDN 下载级比对）· **B-3 已关闭**（主仓库 README 改为 `:core` 59 + `:app` 21 = 80 并补齐 1.2.6 / 13,717 行 / 14 个版本，拆解 10/8/2/1 与实测逐类吻合）· **B-4 已关闭**（数据站 README 口径列改为 `:core` 59 + `:app` 21，且 `gen_stats.py` 改为按真实分项动态渲染并对「分项和 = 总数」加硬断言，线上 Pages 亦已生效）

**遗留观察**：O-1（Release 正文「79→80」括号归因失准 —— 数字已成立，仅措辞；因禁止改 Release 而保留）· O-4（`/root/.gradle/init.gradle` 语法错误与 `FROM-CACHE` 陈旧绿灯机制，非本仓库问题）· O-5（无真机）· O-6③（无真机安装验证）

**本轮改动**：仅 `docs/QA-REPORT.md` 追加 §31 并更新顶部版本指针一行；变异验证用的临时改动**全部还原**并经 sha256 + `git status --porcelain --untracked-files=all` 双重确认；未改产品代码、未 commit、未 push、未动 tag 与 Release、未写入令牌。

---

## 32. R20 终验：v1.2.7（build 17）「卸载已安装应用 + 安装本机 APK」

### 32.1 本轮范围与依据

| 项 | 内容 |
|---|---|
| 验证对象 | 工作区未提交改动（T01–T05 实现）：新增 7 文件（`core` InstallModels/UninstallOutcome 及两测试；`app` PackageActionRunner/ApkInstallRepository/AppMessageOverlay）、修改 17 文件 |
| 输入依据 | `docs/PRD-UNINSTALL-INSTALL.md`（PRD §9 验收标准清单）、`docs/ARCH-UNINSTALL-INSTALL.md`（§3 接口 / §5 UI 规格 / §8 测试策略，含 §8.3 断言口径更新） |
| 已拍板决策（验收基准，未放宽） | ① 安装：任意路径 APK 可装（`<external-path path="."/>` + staged 临时副本兜底，弹窗诚实告知临时授权）；② 卸载成功后**留在详情页**显示「已卸载」空态（按 ARCH §8.3 更新口径验收 QA-U-07/QA-U-11，不按 PRD REQ-005 原文「自动返回」）；③ 安装前必须先展示 APK 信息（七类字段含签名指纹）并确认 |
| 环境 | 同 §31（JDK 20 / Android SDK `/tmp/android-sdk` build-tools 35.0.0 / 无真机、无模拟器） |
| 独立性声明 | 全部结论来自本轮独立复跑与逐文件代码走查，不采信工程师自述（自述中「单测 99 项 0 失败」「APK 10,267,038 B / SHA-256 701b4a10…3d0d067」「badging 1.2.7(17)」「v2=true」「CHANGELOG 纯追加」经实测**全部属实**；自述「strings +38 key」实为 **39**（uninstall_* 16 + install_* 23，与 ARCH §5.6 清单逐字一致），自述计数偏差 1，不构成缺陷） |

### 32.2 独立复跑构建与单测（不采信工程师口头结论）

```bash
cd /workspace/AppLens && printf 'sdk.dir=/tmp/android-sdk\n' > local.properties
ANDROID_HOME=/tmp/android-sdk GRADLE_USER_HOME=/tmp/applens-gradle \
  ./gradlew clean :core:test :app:testDebugUnitTest assembleDebug --rerun-tasks --no-daemon
```

- **BUILD SUCCESSFUL in 40s，49 actionable tasks: 49 executed**（`--rerun-tasks` 强制全量重跑，规避 §31 O-4 记录的 `FROM-CACHE` 陈旧绿灯机制），结束后已 `rm -f local.properties`。
- **XML 汇总（逐文件核对，共 16 个报告）**：

| 模块 | 测试类 | tests | failures | errors | skipped |
|---|---|---:|---:|---:|---:|
| :app | ApkExtractRepositoryTest | 10 | 0 | 0 | 0 |
| :app | DevStatsRepositoryParseTest | 1 | 0 | 0 | 0 |
| :app | VersionHighlightsContractTest | 2 | 0 | 0 | 0 |
| :app | AppLoggerTest | 8 | 0 | 0 | 0 |
| :core | SignatureParserTest / ImageFormatEncoderTest / ResamplerTest / UnsharpMaskTest | 6+4+6+4 | 0 | 0 | 0 |
| :core | **ApkSummaryInfoTest（新增）** | **10** | 0 | 0 | 0 |
| :core | **UninstallOutcomeTest（新增）** | **9** | 0 | 0 | 0 |
| :core | AcceptanceVerificationTest / AppListFormatTest / AppSortingTest / PermissionGlossaryTest / UpdateVersionTest / BitmapVectorTracerTest | 18+5+5+2+4+5 | 0 | 0 | 0 |
| **合计** | | **99**（core 78 + app 21） | **0** | **0** | **0** |

- 与工程师自述「78 + 21 = 99 项 0 失败」一致。新增单测覆盖到位：`UninstallOutcomeTest` 9 项 = 判定矩阵 7 格（OK/存在性 4 格 + FIRST_USER 2 格 + 自卸载防御 1 格）+ `UninstallReasons` 三常量与 strings.xml 中文值逐字一致（防双源漂移）+ 结果码常量；`ApkSummaryInfoTest` 10 项 = isComplete 组合、签名方案标签序、failed() 工厂语义。
- `VersionHighlightsContractTest`（版本契约兜底）实测通过 → `VersionHighlights.version = "1.2.7"` 与 `BuildConfig.VERSION_NAME` 一致。

### 32.3 产物核对

| 检查项 | 结果 |
|---|---|
| 根目录 `AppLens-debug.apk` 与 `app/build/outputs/apk/debug/app-debug.apk` | `cmp` **逐字节一致** |
| SHA-256（完整） | **`701b4a10ef890d98bbc1571e6e08af63d7f9a2a64dc4765f560ad1d263d0d067`** |
| 字节数 | **10,267,038 B** |
| `aapt2 dump badging` | `package: name='com.applens' versionCode='17' versionName='1.2.7'`（targetSdk 35）✅ |
| 权限清单（aapt2 dump permissions） | `QUERY_ALL_PACKAGES` / `READ_EXTERNAL_STORAGE`(≤32) / `WRITE_EXTERNAL_STORAGE`(≤28) / `MANAGE_EXTERNAL_STORAGE` / `INTERNET` / `REQUEST_INSTALL_PACKAGES`（既有六项）+ **`REQUEST_DELETE_PACKAGES`（本轮唯一新增）** ✅（QA-C-05 通过；QA-U-14 通过） |
| `apksigner verify --verbose` | Verifies；**v2 scheme: true**（v1/v3/v3.1/v4/SourceStamp false，signers 1）✅ |

### 32.4 逐项代码审查（对照 PRD §9 验收标准清单）

> PRD §1 自述「38 项验收标准清单」，但 §9 三张表实际逐行清点为 **39 项**（QA-U-01~15 共 15 + QA-I-01~17 共 17 + QA-C-01~07 共 7）；按实际清单逐项验收，口径按 ARCH §8.3 更新。

**卸载链路（QA-U-01~15）**：

| # | 判定 | 依据 |
|---|---|---|
| QA-U-01 入口可见性 | ✅ | `AppDetailScreen.kt` 操作浮层 `apkPath == null` 时渲染 divider + `SmartisanButton(TEXT, textColorOverride = tokens.red)`，`heightIn(min=44.dp)`（REQ-001/§5.1 逐项吻合） |
| QA-U-02 入口不可见性 | ✅ | 条件仅 `apkPath == null`，安装包详情页整行不出现、无占位 |
| QA-U-03 确认弹窗内容 | ✅ | `UninstallConfirmDialog`：标题「卸载应用」+ `uninstall_dialog_body_format`（应用名书名号 + 包名）+ `uninstall_dialog_irreversible`（数据删除 + 无法通过 AppLens 恢复两要素齐全） |
| QA-U-04 系统应用提示 | ✅ | `isSystemApp` 时追加 11sp `tokens.red` 风险行；`SmartisanCenterDialog` 未传 `primaryEnabled=false`（默认 true），「卸载」按钮可点 |
| QA-U-05/06 取消与点外部 | ✅ | `onDismiss` 仅 `showUninstallDialog = false`，不发起任何卸载 |
| **QA-U-07 卸载自装应用** | **✗（D-32-1）** | 浮窗「已卸载 XX」与「已卸载」空态代码层正确；但更新口径断言「点『返回列表』后列表页该应用已消失（ON_RESUME 自动重载）」**不成立**，见 §32.5 |
| QA-U-08 卸载取消 | ✅ | `UninstallOutcome.Cancelled` → `uninstall_cancelled`（常规色），`uninstalled` 保持 false 留详情页 |
| QA-U-09 卸载系统应用 | ✅ | `resolveUninstallOutcome(OK, exists=true)` → `Failed(SYSTEM_DENIED)` → 红色浮窗，文案含具体原因、非笼统「操作失败」 |
| QA-U-10 结果判定不依赖返回码 | ✅ | 存在性 > 返回码判定矩阵下沉 `:core` 纯函数，9 项 JVM 单测逐格断言全绿 |
| **QA-U-11 列表刷新** | **✗（D-32-1）** | 同上：ON_RESUME「自动重载已安装列表」机制不存在 |
| QA-U-12 自卸载提示 | ✅ | `isSelf = packageName == context.packageName` → `uninstall_dialog_self_warning` 三要素齐全（自身 / 数据一并清除 / 可能来不及显示结果提示） |
| QA-U-13 自卸载不判崩溃 | ⏸ 真机观察 | 防御分支已测（selfUninstall → Confirmed）；进程被杀行为无法无真机验证 |
| QA-U-14 权限声明 | ✅ | 见 §32.3（APK 内实测存在） |
| QA-U-15 入口不因权限灰化 | ✅ | 卸载按钮无 `enabled` 条件、无任何运行时权限 gating |

**安装链路（QA-I-01~17）**：

| # | 判定 | 依据 |
|---|---|---|
| QA-I-01 入口可见性 | ✅ | `ArchiveRow` trailing 插槽传入「安装」文字按钮（13sp Medium，active ? onAccent : accent） |
| QA-I-02 手势不冲突 | ✅ | `AppListRow` 重构：`combinedClickable` 收窄到 weight(1f) 子 Row（图标+文本+指标区），trailing 位于热区外独立触控；点击「安装」仅 `openInstallConfirm`，不触发行点击 |
| QA-I-03 长按行仍复制路径 | ✅ | 行体 `combinedClickable` 长按链路未改动 |
| QA-I-04 长按安装按钮 | ✅ | trailing 用 `clickable`（无 onLongClick 回调，indication=null）→ 长按无任何动作 |
| QA-I-05 确认弹窗字段完整 | ✅ | `ReadyInstallContent`：应用名 / 包名 / `版本 %1$s (versionCode %2$d)` / 签名 SHA-256（+MD5）/ 签名方案 / 大小 / 路径七类齐全；`!isComplete` 顶部红字标注行；Loading 主按钮禁用、Failed 主按钮禁用 |
| QA-I-06 确认弹窗数据正确 | ⏸ 真机观察 | 指纹取 `ArchiveApkDataSource.parse()` 的 `signers.first()`（与既有详情页同源，`SignatureParserTest` 覆盖解析正确性）；与系统安装器界面 / `apksigner --print-certs` 的逐字比对需真机 |
| QA-I-07 取消不安装 | ✅ | `dismissInstallConfirm` 仅置 Hidden，无任何系统调用 |
| QA-I-08 正常安装 | ⏸ 真机观察 | 调起链路代码正确（ACTION_VIEW + package-archive + FLAG_GRANT_READ）；「返回后列表出现新应用」部分受 D-32-1 影响（归入 QA-I-16） |
| QA-I-09 未授权引导 | ✅ | `canRequestPackageInstalls()` false → `NeedPermission` 态 →「去设置」→ `ACTION_MANAGE_UNKNOWN_APP_SOURCES`；跳转失败红字手动路径提示 |
| QA-I-10 授权后不自动续装 | ✅ | 无任何自动续装代码路径（返回后状态机仍停在 NeedPermission/Hidden，须用户再点「安装」） |
| QA-I-11 安装器取消 | ✅ | ON_RESUME 复核 `lastInstallTarget` 未装 → `install_cancelled`「已取消安装」（不谎报成功） |
| QA-I-12 不谎报成功 | ✅ | strings.xml 全文检索无「安装成功」字样；唯一正向反馈 `install_recheck_installed_format` 仅在复核到包已安装后出现 |
| QA-I-13 损坏 APK | ✅ | `loadArchiveSummary` runCatching → `parseFailure` → `InstallConfirmState.Failed` →「无法解析该安装包：<原因>」+ 主按钮禁用 |
| QA-I-14 路径不可授权（按 §8.3 更新口径） | ✅ | `resolveInstallFile`：getUriForFile 探测 → Direct（零拷贝）→ IllegalArgumentException → 复制 `cacheDir/install_staging/<sha256 前 12 位>-<name>.apk` + 长度复核 → Staged → 复制失败才 `install_staging_failed_format` 红字 |
| QA-I-15 FileProvider 覆盖 | ✅（代码层） | `file_paths.xml` 最终内容与 ARCH §4.2 逐字一致（`cache-path "."` / `external-files-path` / `external-cache-path` 既有三条 + `files-path selected_apks/` + `<external-path path="."/>`）；真机调起观察项 |
| **QA-I-16 安装后刷新** | **✗（D-32-1）** | 见 §32.5 |
| QA-I-17 无网络 | ✅（代码层） | 卸载/安装链路（PackageActionRunner / ApkInstallRepository / 两 ViewModel / 两 Screen）无任何网络 API；真机抓包观察项 |

**文案与合规（QA-C-01~07）**：

| # | 判定 | 依据 |
|---|---|---|
| QA-C-01 夸大表述检索 | ✅ | strings.xml 全文检索「免 Root」「强制卸载」「静默卸载」「秒卸」「Root 卸载」「一键卸载」**零命中**；既有 `help_body` 的「免 Root」措辞已随本版修正（见 §32.6） |
| QA-C-02 隐藏性表述 | ✅ | 「已卸载 XX」仅在 `UninstallOutcome.Confirmed`（包不存在复核）分支出现；失败文案均为「系统拒绝卸载：…」「卸载未完成，原因未知」等含原因句式 |
| QA-C-03 系统边界告知 | ✅ | SYSTEM_DENIED 文案明确指向系统应用/设备管理策略 |
| **QA-C-04 手动确认告知** | **✗（D-32-2）** | 安装确认弹窗有 `install_dialog_system_note`「最终安装由系统安装器完成，需你在系统界面再次确认」✅；但**卸载确认弹窗**（普通应用路径）正文仅含「即将卸载…」+「卸载后该应用及其数据将被删除，且无法通过 AppLens 恢复」，**未明示「最终由系统卸载界面执行/需在系统界面确认」**，不满足 QA-C-04「两弹窗均明示」 |
| QA-C-05 权限清单 | ✅ | 仅新增 `REQUEST_DELETE_PACKAGES`（§32.3 实测） |
| QA-C-06 视觉一致性 | ✅ | 复用既有 `SmartisanCenterDialog`（仅新增 `primaryEnabled` 默认参数）/ `SmartisanButton`（仅新增 `textColorOverride` 默认 null）/ `AppMessageOverlay`（视觉参数与原 `DetailMessageOverlay` 逐字保留，含 `0xFFE6B32626`、maxLines 10、4 秒由调用方驱动）；危险态一律 `tokens.red`，无新颜色 |
| QA-C-07 浮窗时长 | ✅（代码层） | 两屏均 `LaunchedEffect { delay(4000) → consume }`；真机时序观察项 |

**架构规格核对（ARCH §2/§3/§5）**：新增/修改文件与任务清单 T01–T05 一一对应（N1–N7 / M1–M9 全部落地，无遗漏无越界）；`UninstallOutcome`/`ApkSummaryInfo` 签名与 §3.1/§3.2 一致；`PackageActionRunner`/`ApkInstallRepository` 与 §3.3/§3.4 一致（含 staging 清理三时机：ON_RESUME + `AppLensApplication.onCreate` 兜底 + 调起后不立即删）；`AppListRow` trailing 签名与 §3.6 一致，其余 3 个调用点（IconWorkbenchScreen ×2、InstalledAppRow）走默认 `trailing = null`，编译与单测验证零回归；strings key 与 §5.6 逐字一致（39/39）；日志 tag `DETAIL`/`DETAIL_UI`/`APP_LIST_UI`/`INSTALL` 与 §9.4 约定一致；异步模式（viewModelScope + Dispatchers.IO + runCatching + 失败缓存）与 §9.5 一致。

### 32.5 缺陷清单（本轮 Round 1 发现，路由 Engineer）

**D-32-1（P1，功能缺陷）：卸载成功 / 安装成功返回后，已安装应用列表不会自动重载。**

- **现象推演**：`AppListViewModel.load()` 仅在 `init {}` 调用一次；`listVm` 在 `AppLensNavHost.kt` L128 以 Activity 域创建（一次创建、跨页面存活）；`AppListScreen` 的 `ON_RESUME` 观察者（L148–L156）只调用 `viewModel.onAppResumed(context)`（复核消息 + 清理 staging）与 `onArchiveTabEntered()`（**仅重扫安装包分组，不重载已安装列表**）。
- **违反验收标准**：① ARCH §8.3 更新口径 QA-U-07/QA-U-11「点『返回列表』后列表页该应用已消失（ON_RESUME 自动重载）」——卸载后应用仍留在列表；② REQ-013 / QA-I-16「安装完成后回到列表页，已安装列表出现新应用，无需手动刷新」——仅浮窗提示「检测到 XX 已安装」，列表本身陈旧。
- **根因**：ARCH §5.3 写「应用列表将在返回列表页 ON_RESUME 时自动重载（既有 load() 机制，无需额外刷新代码）」，该「既有机制」实为架构文档的**错误假设**（既有代码 ON_RESUME 从未调用过 `load()`）；工程师按文档实现且未实测复核该假设。
- **修复建议**（Engineer）：在 `AppListViewModel.onAppResumed()` 内（或 `AppListScreen` ON_RESUME 分支）追加 `load()` 调用（注意避免与首次 init 的 `load()` 双重加载产生闪烁，可接受重复调用，现有实现幂等）。

**D-32-2（P3，文案合规缺陷）：卸载确认弹窗未按 QA-C-04 明示「最终由系统执行」。**

- 现象：普通应用卸载确认弹窗正文 = `uninstall_dialog_body_format` + `uninstall_dialog_irreversible`，无「最终由系统卸载界面执行，需你在系统界面确认」类文案；QA-C-04 要求安装与卸载两弹窗均明示。
- 修复建议（Engineer）：strings.xml 增加一行卸载系统执行说明（如 `uninstall_dialog_system_note`，仿 `install_dialog_system_note`）并在 `UninstallConfirmDialog` 正文底部渲染（11sp textSecondary，与安装弹窗同款式）。

### 32.6 文档一致性核对

| 检查项 | 结果 |
|---|---|
| CHANGELOG 1.2.7 段纯追加 | `git diff --numstat` = **8 增 0 删**；1.2.6 段及历史条目零改动 ✅ |
| VersionHighlights 契约 | `version = "1.2.7"`，契约测试实测通过；buildDate 2027-01-02 与 dev_stats/CHANGELOG 日期一致 ✅ |
| README 最小更新 | 首段「免 Root」措辞移除 + 功能/权限表/测试数（78+21=99）/行数（14,962）/版本迭代（15）同步；无「免 Root 卸载」类过度宣称 ✅ |
| `settings_privacy_2` / `help_body` 修正 | `settings_privacy_2` 原「不修改、卸载或冻结任何应用」已改为如实描述（卸载/安装仅在主动发起并二次确认后交由系统完成）；`help_body` 原「免 Root 查看」移除「免 Root」（QA-C-01 联动）✅ |
| dev_stats.json | 83 文件 / 14,962 行与 `find … -name '*.kt' | wc` 实测一致；test_cases 99 与 XML 汇总一致；1.2.7 版本条目纯追加 ✅ |
| QA-REPORT | 本轮前 `git status` 确认未动；§32 为本轮唯一追加，旧章节零删改 ✅ |

### 32.7 非阻塞观察项（无真机限制，如实标注）

| 编号 | 内容 |
|---|---|
| O-32-1 | 真机行为未实测（无真机/模拟器）：系统卸载确认界面、系统安装器调起与取消、`install_staging` 真实清理时序、外置 SD 卡二级卷 staged 兜底、浮窗 4 秒时序与长文案换行、自卸载进程结束（QA-U-13）、QA-I-06 指纹与 `apksigner --print-certs` 逐字比对、QA-I-17 抓包。相关项在 §32.4 已标注「⏸ 真机观察」，代码/产物层判定均通过 |
| O-32-2 | ARCH 文档内部矛盾（文档级，非代码缺陷）：§3.5 `onAppResumed` 规格「未安装→不提示」与 §8.4 / PRD REQ-012「安装器取消 → 浮窗『已取消安装』」不一致；实现取 PRD/§8.4 口径（取消如实提示），验收按更新后口径 |
| O-32-3 | 未签名 APK 的指纹展示：`mapToSummary` 对无签名者 APK 会落到 `signatureUnavailableReason = FieldReasons.APK_UNREADABLE`（或解析器原因），UI 显示「读取失败」——对「本来就没有签名」的 APK 措辞不精确（显示为失败而非「无签名」），但属罕见边角且不会空白/猜测，仅记录 |
| O-32-4 | CHANGELOG 写「判定矩阵含 7 项 JVM 单测」、dev_stats 写「9 项」：实测 `UninstallOutcomeTest` 共 9 个 `@Test`（7 矩阵格 + 2 常量校验），两处均为口径措辞差异，数字各自成立 |
| O-32-5 | P1（REQ-017~022）/ P2（REQ-023~025）未实现：ARCH §6 任务列表 T01–T05 仅覆盖 P0，属排期事实而非缺陷 |
| O-32-6 | 授权引导返回后 `NeedPermission` 弹窗仍驻留（显示「去设置/取消」），用户须取消后再点「安装」续装：满足 REQ-011「需再次点击」的硬约束，交互路径略长，记录供产品参考 |
| O-32-7（沿续 §31） | `/root/.gradle/init.gradle` 语法错误（非本仓库问题）与 `clean` 不清 build cache 机制仍存在；本轮已用独立 `GRADLE_USER_HOME` + `--rerun-tasks` 规避 |

### 32.8 最终判定与路由

**R20 终验智能路由：`Engineer`。**

**验收统计**：PRD §9 实际清单 **39 项**（PRD §1 自述 38 项与逐表清点差 1，如实记录）——**通过 34 / 未通过 2（D-32-1：QA-U-07、QA-U-11、QA-I-16 共 3 项归因同一缺陷）/ 真机观察项并入通过口径计 34**（QA-U-13、QA-I-06、QA-I-08、QA-I-15、QA-I-17、QA-C-07 等代码/产物层通过、真机行为标注观察）；另有 QA-C-04 未通过（D-32-2）。归并后：**34 项通过、5 项未通过（3 项归因 D-32-1 + QA-C-04 归因 D-32-2 + QA-I-08 的列表刷新子断言归因 D-32-1）**，其余全部通过或为非阻塞观察。

**本轮实测证据**：`clean + --rerun-tasks` BUILD SUCCESSFUL（49/49 executed）· XML 汇总 **99 tests / 0 failures / 0 errors / 0 skipped**（core 78 + app 21）· APK 两处 `cmp` 逐字节一致 · SHA-256 `701b4a10ef890d98bbc1571e6e08af63d7f9a2a64dc4765f560ad1d263d0d067`（10,267,038 B）· badging 1.2.7(17) · 权限仅新增 REQUEST_DELETE_PACKAGES · apksigner v2=true · CHANGELOG 8/0 纯追加 · strings 39 key 与 ARCH §5.6 逐字一致 · 文案禁词检索零命中 · 未 commit / 未 push / 未打印或写入任何令牌。

**Round 控制**：本轮为 Round 1（发现 2 项源码/文案缺陷，路由 Engineer 待修复后进入 Round 2 回归）；测试代码本轮零缺陷、无需自修。

---

## 33. R20.1 回归：v1.2.7（build 17）D-32-1 / D-32-2 修复回归（第 2 轮）

### 33.1 本轮范围与依据

| 项 | 内容 |
|---|---|
| 验证对象 | §32 终验路由 `Engineer` 后工程师提交的两项修复：① D-32-1 列表不刷新（新增 `core/.../InstalledListRefreshGate.kt` + `InstalledListRefreshGateTest`；改 `AppListViewModel.kt` / `AppListScreen.kt`）；② D-32-2 卸载弹窗明示（`strings.xml` 新 key + `AppDetailScreen.kt` 渲染） |
| 回归依据 | §32 的 39 项验收清单与 ARCH §3/§5/§8、PRD §9；§32 §32.5 两条缺陷的修复建议原文 |
| 独立性声明 | 全部结论来自本轮独立复跑 + 逐文件代码走查 + **对真实编译产物与依赖字节码的实证**，不采信工程师自述。自述「105 单测（core 84 + app 21）0 失败」「APK 10,267,850 B / SHA-256 `494d9202…c5ec225`」「badging 1.2.7(17)」「v2=true」「CHANGELOG 1.2.7 段纯追加 9 增 0 删」「QA-REPORT 未动」经实测**逐条属实**（含 mtime 佐证，见 §33.7） |
| 环境 | 同 §32（JDK 20 / Android SDK `/tmp/android-sdk` build-tools 35.0.0 / 无真机、无模拟器） |

### 33.2 独立复跑构建与单测（不采信工程师口头结论）

```bash
cd /workspace/AppLens && printf 'sdk.dir=/tmp/android-sdk\n' > local.properties
ANDROID_HOME=/tmp/android-sdk GRADLE_USER_HOME=/tmp/applens-gradle \
  ./gradlew clean :core:test :app:testDebugUnitTest assembleDebug --rerun-tasks --no-daemon
rm -f local.properties
```

- **BUILD SUCCESSFUL in 41s，49 actionable tasks: 49 executed**（`--rerun-tasks` 强制全量重跑，规避 §31 O-4 / §32 O-32-7 记录的 `FROM-CACHE` 陈旧绿灯机制）；结束后已 `rm -f local.properties`（实测确认文件不存在）。
- **XML 汇总（逐文件核对，共 17 个报告）**：

| 模块 | 测试类 | tests | failures | errors | skipped |
|---|---|---:|---:|---:|---:|
| :core | SignatureParserTest / ImageFormatEncoderTest / ResamplerTest / UnsharpMaskTest | 6+4+6+4 | 0 | 0 | 0 |
| :core | ApkSummaryInfoTest / UninstallOutcomeTest | 10+9 | 0 | 0 | 0 |
| :core | **InstalledListRefreshGateTest（本轮新增）** | **6** | 0 | 0 | 0 |
| :core | AcceptanceVerificationTest / AppListFormatTest / AppSortingTest / PermissionGlossaryTest / UpdateVersionTest / BitmapVectorTracerTest | 18+5+5+2+4+5 | 0 | 0 | 0 |
| :app | ApkExtractRepositoryTest / DevStatsRepositoryParseTest / VersionHighlightsContractTest / AppLoggerTest | 10+1+2+8 | 0 | 0 | 0 |
| **合计** | | **105**（core 84 + app 21） | **0** | **0** | **0** |

- 与工程师自述「105（core 84 + app 21）0 失败」**逐项一致**；较 §32 的 99 项净增 6 项，全部来自 `InstalledListRefreshGateTest`。
- `VersionHighlightsContractTest` 实测通过 → `VersionHighlights.version = "1.2.7"` 与 `BuildConfig.VERSION_NAME` 强制一致（版本契约未被本轮改动破坏）。

### 33.3 产物核对

| 检查项 | 结果 |
|---|---|
| 根目录 `AppLens-debug.apk` 与 `app/build/outputs/apk/debug/app-debug.apk` | `cmp` **逐字节一致**（两处 SHA-256 亦相同） |
| SHA-256（完整） | **`494d920245cadefbfa46e0497295c8fabeb358d5c59bd3816ca3f1642c5ec225`** |
| 字节数 | **10,267,850 B** |
| `aapt2 dump badging` | `package: name='com.applens' versionCode='17' versionName='1.2.7'`（minSdk 26 / targetSdk 35 / compileSdk 35）✅ |
| 权限清单 | `QUERY_ALL_PACKAGES` / `READ_EXTERNAL_STORAGE`(≤32) / `WRITE_EXTERNAL_STORAGE`(≤28) / `MANAGE_EXTERNAL_STORAGE` / `INTERNET` / `REQUEST_INSTALL_PACKAGES` / `REQUEST_DELETE_PACKAGES`（**较 §32 零新增**，另有 androidx 自动生成的 `DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`）✅ |
| `apksigner verify --verbose` | Verifies；**v2 scheme: true**（v1/v3/v3.1/v4/SourceStamp false，signers 1）✅ |

### 33.4 D-32-1 逻辑审查（重点：生命周期链路实证，非纸面推演）

> 本节结论依赖导航框架的**真实字节码语义**（navigation-compose **2.8.3** / navigation-runtime 2.8.3 / lifecycle-runtime 2.8.7），已从 Gradle 缓存中的 AAR 反编译取证，不依赖记忆或推测。

**(a) 刷新门禁并发语义 —— 对真实编译产物实测**

`InstalledListRefreshGate` 为纯 Kotlin 类（无 Android 依赖）。本轮以 JShell 直接加载**本轮构建产物** `core/build/classes/kotlin/main`，按 `AppListViewModel.startLoad()` 的协议逐条复刻（`beginLoad()` = 发起扫描；`endLoad()` = 其 `finally` 中的 `finish()` + 补刷）：

| 场景 | 实测 | 判定 |
|---|---|---|
| 1 次在途扫描期间并发到达 5 个刷新请求 | 扫描数 **1**（在途去重，无并发扫描） | ✅ |
| 在途扫描结束后 | 扫描数 **2**（**恰好一次**静默补刷，不多不少） | ✅ |
| 多余的一次 `finish()` | 返回 `false`，**无幽灵补刷** | ✅ |
| 补刷结束后门禁状态 | 回到空闲（可再次发起） | ✅ |
| 1000 轮「请求落在在途期间」突发 | 扫描数 **1001** = 1 初始 + 1000 补刷（**协议终止、无无限重放**） | ✅ |
| 结束后再次 `request()` | 返回 `true`，可发起新扫描 | ✅ |

结论：**在途去重、排队补一次、无死锁、无无限重放**四项均成立，无逻辑缺陷。门禁无锁、无挂起、无自锁；`request()`/`finish()` 的全部调用点均在主线程（`viewModelScope` = `Dispatchers.Main.immediate`；`load()`/`refreshInstalledApps()` 由 UI 事件与 lifecycle 回调触发），单线程语义成立。

**(b) ON_RESUME → `refreshInstalledAppsIfStale()` 链路的字节码实证**

| 环节 | 实测结论 | 依据（反编译取证） |
|---|---|---|
| 观察的 lifecycle 是谁 | **NavHost 目的地内 = `NavBackStackEntry`**（不是 Activity） | navigation-compose 2.8.3 `NavBackStackEntryProviderKt.LocalOwnersProvider` 提供目的地内容；`NavBackStackEntry implements LifecycleOwner`（含 `_lifecycle: LifecycleRegistry` / `maxLifecycle`） |
| Activity 退后台是否派发 ON_PAUSE | **会** | `NavController.setLifecycleOwner(host)` 把 `lifecycleObserver` 挂到宿主 Activity；其 lambda 执行 `hostLifecycleState = event.getTargetState()`（ON_PAUSE→`STARTED`、ON_RESUME→`RESUMED`）并对 backQueue 逐个 `entry.handleLifecycleEvent(event)`；`NavBackStackEntry.updateState()` 执行 `_lifecycle.setCurrentState(min(hostLifecycleState, maxLifecycle))` → 目的条目生命周期随宿主同步降级，**ON_PAUSE 被派发** |
| 已 RESUMED 时注册观察者是否立刻收到 ON_RESUME | **会** | `LifecycleRegistry.addObserver` → `sync()` → `forwardPass()`：对低于当前态的观察者按 `Lifecycle.Event.upFrom(state)` 逐级派发（INITIALIZED→ON_CREATE→ON_START→ON_RESUME） |
| 引擎时序是否正确 | **正确** | `AppListScreen` 先 `viewModel.onListScreenEntered()`（置 stale）**再** `addObserver(observer)`；顺序颠倒确实会漏刷，工程师的处理正确 |

**(c) 两个目标场景的覆盖判定**

| 场景 | 路径 | 判定 |
|---|---|---|
| **卸载后应用从列表消失**（QA-U-07 / QA-U-11） | 列表 → 详情 → 调起系统卸载界面 → 返回 →「返回列表」：列表目的地重新进入组合 → `DisposableEffect(lifecycleOwner)` 重跑 → `onListScreenEntered()`（进入次数>1 ⇒ `installedAppsStale=true`）→ 先标记后 `addObserver`（条目已 RESUMED ⇒ **立即派发 ON_RESUME**）→ `onAppResumed()` → `refreshInstalledAppsIfStale()` → `refreshInstalledApps()` → 静默重载 → **被卸载应用从列表消失** | ✅ |
| **安装后新应用出现**（QA-I-16） | 列表（安装包 Tab）→ 调起系统安装器（**列表页仍在组合中**，`DisposableEffect` 不重跑，故不能依赖 `onListScreenEntered()`）→ 依赖 **ON_PAUSE 路径**：宿主 Activity ON_PAUSE ⇒ 目的条目 ON_PAUSE ⇒ `markInstalledAppsStale()` ⇒ 返回后 ON_RESUME ⇒ `refreshInstalledAppsIfStale()` ⇒ 静默重载 → **新应用出现在列表** | ✅ |

**(d) 静默性与线程**

| 检查点 | 实测结论 |
|---|---|
| 是否切加载态 | `startLoad(showLoading=false)` 不执行 `isLoading=true`、失败不写 `error`、结束不动 `isLoading=false` → 列表页**全程不闪成「加载中」**，失败时保留既有列表内容 ✅ |
| 是否闪屏 | 成功才替换 `installedApps`；LazyColumn 使用稳定 key（`"app-$titleRes-${app.packageName}"`）→ 原地更新，不整体重建 ✅ |
| 是否在 IO 线程 | `withContext(Dispatchers.IO) { repository.getInstalledApps().first() }` → 扫描在 IO 线程，状态回写回主线程 ✅ |

**(e) 「列表页未离开又回来」是否被误判**

| 场景 | 实测结论 |
|---|---|
| 筛选切换 / 搜索 / 排序 / 滚动 / 主题切换 | `DisposableEffect` 键仅 `lifecycleOwner`，同目的地内身份稳定 → **不重跑、不置 stale、不产生多余重载** ✅ |
| 从详情页返回列表页 | 属「真的离开过列表页」→ 重载（正确），且经 §33.4(b) 证明 ON_RESUME 必然派发 ✅ |
| 切 Tab（应用洞察→工作台→应用洞察） | 属「真的离开过列表页」→ 重载（语义正确，代价是一次额外静默扫描，见 O-33-4） ✅ |
| 启动首帧 | `listScreenEnterCount` 首次为 1 ⇒ **不置 stale**；首屏仅由 `init{}` 的 `load()` 加载一次，无重复扫描 ✅ |

**(f) DisposableEffect 键改动的旧键行为回归**

旧键 `(lifecycleOwner, state.filter)`：切换筛选会**重注册观察者** → 立即派发一次 ON_RESUME → 重复执行安装结果复核与安装包扫描（冗余，且可能重复弹「已取消安装」）。新键 `(lifecycleOwner)` 消除该冗余；「切到安装包 Tab → 扫描」由既有 `LaunchedEffect(state.filter)` 独立承担，**扫描能力未丢失**（由重复 2 次降为 1 次，属去重而非回归）。**无旧键行为回归** ✅

**(g) 排队补刷是否丢刷新**

`refreshInstalledAppsIfStale()` 先清 `installedAppsStale` 再调 `refreshInstalledApps()`：若此刻有加载在途，`request()` 返回 `false` 并**排队**，在途结束后门禁按 §33.4(a) 补一次静默重载 → **刷新不丢失** ✅

**D-32-1 判定：✅ 关闭（逻辑审查 + 真实编译产物并发协议实证 + 生命周期链路字节码实证，未发现逻辑缺陷）。**

### 33.5 D-32-2 审查（卸载弹窗明示）

| 检查项 | 实测结论 |
|---|---|
| key 存在 | `app/src/main/res/values/strings.xml:359` `<string name="uninstall_dialog_system_hint">` ✅ |
| 文案口径 | 「确认后将调起系统卸载界面，由系统执行卸载，需你在系统界面再次确认；系统应用通常无法卸载，卸载成败以系统界面结果为准。」——**完整覆盖** §32 QA-C-04 要求的「明示最终由系统卸载界面执行」+「需在系统界面再次确认」，并与 §32 修复建议（仿 `install_dialog_system_note`）一致；另含「系统应用通常无法卸载」「以系统界面结果为准」两句诚实边界 ✅ |
| 渲染位置 | `AppDetailScreen.kt` `UninstallConfirmDialog` 内容 lambda **最底部**（`Spacer(8.dp)` 之后）；位于「自卸载 / 普通+系统应用」二分支**之外** ⇒ 三种场景（自卸载 / 普通应用 / 系统应用）**均渲染** ✅ |
| 渲染样式 | 11sp + `tokens.textSecondary` + lineHeight 16sp —— 与安装弹窗 `install_dialog_system_note`（同 11sp / textSecondary / 16sp）**同款式**；`marquee = false`、`maxLines = 6`、`overflow = Visible`（长文案完整换行，不截断） ✅ |
| 不影响既有按钮 | `SmartisanCenterDialog` 的 `primaryText`/`onPrimary`/`secondaryText`/`onSecondary`/`primaryEnabled` **均未改动**；新增内容为纯静态文本（无点击/长按/不抢焦点）→ 「卸载」「取消」按钮行为零变化 ✅ |
| 既有 §32 文案零回归 | 全文检索禁用词 9 项（免 Root / 免Root / 强制卸载 / 静默卸载 / 秒卸 / Root 卸载 / 一键卸载 / 安装成功 / 卸载成功）**零命中**；`uninstall_dialog_system_app_warning`（系统应用红字风险行，只告知不禁用）原样保留 ✅ |
| strings 总数 | 366 key（§32 为 365，净增 1 = 本轮新 key） ✅ |

**D-32-2 判定：✅ 关闭。**

### 33.6 回归面复查（§32 通过项抽查 + `trailing=null` 调用点）

**(a) §32 已通过项抽查 6 项**

| 抽查项 | 判定 | 依据 |
|---|---|---|
| QA-U-07 卸载自装应用 | ✅ | §33.4(c) 卸载场景链路：「已卸载 XX」浮窗 + 详情页「已卸载」空态 + 「返回列表」后列表已重载（`onListScreenEntered` → ON_RESUME → 静默重载） |
| QA-U-11 列表刷新 | ✅ | §33.4(c)/(d)/(g) |
| QA-I-16 安装后刷新 | ✅ | §33.4(c) 安装场景链路（ON_PAUSE 置过期 + ON_RESUME 消费） |
| QA-C-04 手动确认告知 | ✅ | §33.5（安装弹窗 `install_dialog_system_note` 保持；卸载弹窗补齐 `uninstall_dialog_system_hint`，两弹窗均明示） |
| QA-I-02 手势不冲突 | ✅ | `AppListRow`：`combinedClickable` 挂在 `weight(1f)` 子 Row（图标+文本+指标区），`trailing` 插槽位于热区外独立 Row；点击「安装」仅 `openInstallConfirm`，不进详情页 |
| QA-I-03 长按行仍复制路径 | ✅ | 行体 `onLongClick = hint.longClick`（→ `onCopyText(item.apkPath)`）链路未改动 |
| QA-I-04 长按安装按钮 | ✅ | trailing 用 `clickable`（无 `onLongClick` 回调、`indication = null`）且整体位于行体热区之外 → 长按无任何动作 |

**(b) `AppListRow` `trailing = null` 既有调用点零回归复查（实测全量枚举）**

| 调用点 | trailing | 判定 |
|---|---|---|
| `AppListScreen.kt:736` `InstalledAppRow`（列表页「已安装应用」行） | 默认 `null` | ✅ 零回归 |
| `AppListScreen.kt:769` `ArchiveRow`（列表页「安装包」行） | 传「安装」按钮 | ✅ 本轮未改动 |
| `IconWorkbenchScreen.kt:859`（工作台选择器） | 默认 `null` | ✅ 零回归 |
| `IconWorkbenchScreen.kt:943`（工作台选择器） | 默认 `null` | ✅ 零回归 |
| 详情页 / 设置页 | **不使用 `AppListRow`**（分别用 `SmartisanListRow` / `SmartisanGroupRow`） | ✅ 不受影响 |
| `trailing == null` 渲染路径 | `if (trailing != null)` 整块跳过 → `weight(1f)` 子 Row 撑满整行 → 布局与手势与既有版本一致 | ✅ 与 §32 同口径复核通过 |

### 33.7 文档一致性核对

| 检查项 | 结果 |
|---|---|
| CHANGELOG 1.2.7 段纯追加 | `git diff --numstat CHANGELOG.md` = **9 增 0 删**（§32 为 8/0 ⇒ 本轮**净增 1 行**）；新增条目为 1.2.7 段**最后一条**（「修复『卸载 / 安装后列表不刷新』…卸载确认弹窗补充明示…」），1.2.6 段及历史条目**零删改** ✅ |
| VersionHighlights 契约 | `version = "1.2.7"`、`buildDate = "2027-01-02"`；`VersionHighlightsContractTest` 实测通过（与 `BuildConfig.VERSION_NAME` 强制一致）✅ |
| dev_stats.json | `code.main.files = 84` / `code.main.lines = 15121`，与实测（`find app/src/main core/src/main -name '*.kt'` → **84 文件 / 15,121 行**）**完全一致**；`code.test.test_cases = 105` 与 XML 汇总一致；`versions[0]` = 1.2.7 且已追加本轮修复要点 ✅ |
| README | 测试数已同步为 `:core` 84 + `:app` 21 = **105** 项；主代码 **15,121** 行；版本迭代 **15** 个；无「免 Root 卸载」类过度宣称 ✅ |
| QA-REPORT | §33 为本轮唯一追加章节；§1–§32 **零删改**（追加前后对 `lines 14..EOF` 取 SHA-256 比对一致）；顶部版本指针按惯例补入 §33 指向（仅第 13 行指针句变更，属指针更新非章节改动）✅ |
| 「QA-REPORT 本轮未动」自述佐证 | mtime 实测：`docs/QA-REPORT.md` = **00:55:25**，而本轮工程师改动文件为 01:02–01:05（`InstalledListRefreshGate.kt` 01:02:19、`AppListScreen.kt` 01:03:44、`strings.xml` 01:04:07、`CHANGELOG.md` 01:04:20、`AppListViewModel.kt` 01:05:53）⇒ 工程师本轮**确实未触碰** QA-REPORT ✅ |
| 未 commit / 未 push | `git status` 全部改动仍为工作区未提交状态；本轮**未执行任何 commit / push**，未打印或写入任何令牌 ✅ |

### 33.8 非阻塞观察项（无真机限制，如实标注）

| 编号 | 内容 |
|---|---|
| O-33-1 | 真机行为本次**仍未实测**（无真机 / 模拟器）：系统卸载界面实际交互与返回码、系统安装器调起 / 取消 / 安装完成后的真实回流时序、返回列表页的可见刷新过程、浮窗 4 秒时长与长文案换行、自卸载进程结束（QA-U-13）、QA-I-06 指纹与 `apksigner --print-certs` 逐字比对、QA-I-17 抓包。相关项沿用 §32「⏸ 真机观察」口径，代码 / 产物层判定均通过 |
| O-33-2 | `uninstall_dialog_system_hint`（灰字，恒显）与 `uninstall_dialog_system_app_warning`（红字，仅系统应用）在「系统应用通常无法卸载」上语义轻微重复；不构成误导，记录供产品参考 |
| O-33-3 | 每次退到后台（ON_PAUSE 置过期）再回前台都会触发一次静默全量重扫；因静默无闪屏且门禁去重，实际影响可忽略，但频繁切后台属额外 IO |
| O-33-4 | 切 Tab（应用洞察→工作台→应用洞察）会重跑 `onListScreenEntered()` ⇒ 一次静默重扫；语义正确（确曾离开列表页），代价为额外 IO |
| O-33-5 | `InstalledListRefreshGate` 为 ViewModel 实例级、非线程安全（`var` 无 `volatile`）；当前所有调用点均在主线程故成立。若未来从后台线程调用 `load()` / `refreshInstalledApps()`，需改为原子操作（记录，**不构成当前缺陷**） |
| O-33-6 | `viewModelScope` 被取消（VM 销毁）时 `startLoad` 内的 `launch` 不执行 ⇒ `finish()` 不回调 ⇒ 门禁停留 `loading = true`；此时 VM 本身已销毁，实际无影响（记录） |
| O-33-7 | §32 O-32-2（ARCH 文档内部矛盾）、O-32-5（P1/P2 属排期事实）等历史项沿续，本轮未涉及，结论不变 |
| O-33-8 | §32 O-32-7：`/root/.gradle/init.gradle` 语法错误（非本仓库问题）与 `clean` 不清 build cache 机制仍存在；本轮继续用独立 `GRADLE_USER_HOME` + `--rerun-tasks` 规避 |

### 33.9 最终判定与路由

**R20.1 回归智能路由：`NoOne`。**

**缺陷关闭状态**：**D-32-1 ✅ 关闭**（逻辑审查 + 真实编译产物并发协议实证 + 生命周期链路字节码实证，未发现逻辑缺陷）；**D-32-2 ✅ 关闭**（key / 文案口径 / 渲染位置 / 样式 / 按钮零影响全部核对通过）。

**验收统计**：§32 的 39 项验收清单中，上一轮未通过的 **5 项（QA-U-07、QA-U-11、QA-I-16 归 D-32-1；QA-I-08 的列表刷新子断言归 D-32-1；QA-C-04 归 D-32-2）本轮全部关闭**；§32 已通过的 34 项经 6 项抽查（QA-U-07 / QA-U-11 / QA-I-16 / QA-C-04 / QA-I-02~04）+ `trailing = null` 全部 4 个调用点复查，**零回归**。本轮**未发现新的源码 Bug**（无需路由 Engineer），**测试代码零缺陷**（无需自修）。

**本轮实测证据**：`clean + --rerun-tasks` BUILD SUCCESSFUL（49/49 executed）· XML 汇总 **105 tests / 0 failures / 0 errors / 0 skipped**（core 84 + app 21）· APK 两处 `cmp` 逐字节一致 · SHA-256 `494d920245cadefbfa46e0497295c8fabeb358d5c59bd3816ca3f1642c5ec225`（**10,267,850 B**）· badging 1.2.7(17) targetSdk 35 · 权限较 §32 零新增 · apksigner Verifies / **v2 = true** · CHANGELOG **9 增 0 删** 纯追加 · strings 366 key · 禁用词 9 项零命中 · 门禁并发协议对真实产物实测（去重 / 恰好补一次 / 1000 轮终止 / 无死锁）· 未 commit / 未 push。

**Round 控制**：本轮为 §32 终验后的 **Round 2（最终轮）**；按硬上限不再进入 Round 3。
