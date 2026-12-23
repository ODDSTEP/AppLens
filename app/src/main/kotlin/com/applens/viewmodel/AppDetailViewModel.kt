package com.applens.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.applens.R
import com.applens.core.model.AppInfo
import com.applens.core.model.ComponentBundle
import com.applens.core.model.displayText
import com.applens.core.model.unavailableReasonOrNull
import com.applens.core.model.valueOrNull
import com.applens.data.repository.AppInfoRepository
import com.applens.data.repository.ExportRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

data class AppDetailUiState(
    val appInfo: AppInfo? = null,
    val isLoading: Boolean = false,
    val message: String? = null,
)

/** 单应用详情加载与 JSON/TXT 导出（REQ-014）。 */
class AppDetailViewModel(
    private val repository: AppInfoRepository,
    private val exportRepository: ExportRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(AppDetailUiState())
    val uiState: StateFlow<AppDetailUiState> = _uiState

    /** apkPath 非空时读取本地安装包（R2），否则读取已安装应用。 */
    fun load(packageName: String, apkPath: String? = null) {
        viewModelScope.launch {
            _uiState.value = AppDetailUiState(isLoading = true)
            runCatching {
                withContext(Dispatchers.IO) {
                    if (!apkPath.isNullOrBlank()) repository.getArchiveInfo(apkPath) else repository.getAppInfo(packageName)
                }
            }.fold(
                onSuccess = { _uiState.value = AppDetailUiState(appInfo = it) },
                onFailure = { _uiState.value = AppDetailUiState(message = it.message ?: "应用信息读取失败") },
            )
        }
    }

    fun exportJson(context: Context) {
        val info = _uiState.value.appInfo ?: return
        val json = Json { prettyPrint = true }.encodeToString(buildInfoJson(info))
        exportText(context, "AppLens-${info.packageName}.json", json, "application/json")
    }

    fun exportTxt(context: Context) {
        val info = _uiState.value.appInfo ?: return
        exportText(context, "AppLens-${info.packageName}.txt", buildInfoText(info), "text/plain")
    }

    fun consumeMessage() {
        _uiState.value = _uiState.value.copy(message = null)
    }

    private fun exportText(context: Context, fileName: String, content: String, mime: String) {
        viewModelScope.launch {
            runCatching {
                withContext(Dispatchers.IO) { exportRepository.exportInfoText(fileName, content, mime) }
            }.fold(
                onSuccess = {
                    _uiState.value = _uiState.value.copy(
                        message = context.getString(R.string.detail_export_success, it.displayName)
                    )
                },
                onFailure = {
                    _uiState.value = _uiState.value.copy(
                        message = context.getString(R.string.detail_export_failed, it.message ?: "")
                    )
                },
            )
        }
    }

    private fun buildInfoJson(info: AppInfo): JsonObject = buildJsonObject {
        put("packageName", info.packageName)
        put("basic", buildJsonObject {
            val b = info.basic.valueOrNull()
            if (b == null) put("unavailable", info.basic.unavailableReasonOrNull() ?: "")
            else {
                put("appName", b.appName.displayText())
                put("versionName", b.versionName.displayText())
                put("versionCode", b.versionCode.displayText())
                put("minSdk", b.minSdk.displayText())
                put("targetSdk", b.targetSdk.displayText())
                put("uid", b.uid.displayText())
                put("isSystemApp", b.isSystemApp)
                put("mainActivity", b.mainActivity.displayText())
                put("applicationClassName", b.applicationClassName.displayText())
                put("primaryAbi", b.primaryAbi.displayText())
                put("installSource", b.installSource.displayText())
                put("compileSdk", b.compileSdk.displayText())
            }
        })
        put("data", buildJsonObject {
            val d = info.data.valueOrNull()
            if (d == null) put("unavailable", info.data.unavailableReasonOrNull() ?: "")
            else {
                put("sourceDir", d.sourceDir.displayText())
                put("apkSize", d.apkSize.displayText())
                put("nativeLibraryDir", d.nativeLibraryDir.displayText())
                put("dataDir", d.dataDir.displayText())
                put("apkSha256", d.apkSha256.displayText())
                put("splits", buildJsonArray {
                    d.splits.forEach { split ->
                        add(buildJsonObject {
                            put("path", split.path)
                            put("size", split.size.displayText())
                            put("sha256", split.sha256.displayText())
                        })
                    }
                })
            }
        })
        put("install", buildJsonObject {
            val i = info.install.valueOrNull()
            if (i == null) put("unavailable", info.install.unavailableReasonOrNull() ?: "")
            else {
                put("firstInstallTime", i.firstInstallTime.displayText())
                put("lastUpdateTime", i.lastUpdateTime.displayText())
            }
        })
        put("signature", buildJsonObject {
            val s = info.signature.valueOrNull()
            if (s == null) put("unavailable", info.signature.unavailableReasonOrNull() ?: "")
            else {
                put("signingInfoApi", s.signingInfoApi)
                put("scheme", s.scheme.displayText())
                put("signers", buildJsonArray {
                    s.signers.forEach { c ->
                        add(buildJsonObject {
                            put("index", c.index)
                            put("md5", c.md5)
                            put("sha1", c.sha1)
                            put("sha256", c.sha256)
                            put("owner", c.owner)
                            put("subject", c.subject)
                            put("serialNumber", c.serialNumber)
                            put("sigAlgName", c.sigAlgName)
                            put("notBefore", c.notBefore)
                            put("notAfter", c.notAfter)
                            put("publicKeyInfo", c.publicKeyInfo.displayText())
                        })
                    }
                })
            }
        })
        put("permissions", buildJsonArray {
            info.permissions.valueOrNull()?.forEach { p ->
                add(buildJsonObject {
                    put("name", p.name)
                    put("protectionLevel", p.protectionLevel.displayText())
                    put("granted", p.granted.displayText())
                })
            }
        })
        put("components", buildJsonObject {
            val c = info.components.valueOrNull()
            if (c == null) put("unavailable", info.components.unavailableReasonOrNull() ?: "")
            else putComponents(this, c)
        })
        put("icon", buildJsonObject {
            val ic = info.icon.valueOrNull()
            if (ic == null) put("unavailable", info.icon.unavailableReasonOrNull() ?: "")
            else {
                put("originalWidth", ic.originalWidth)
                put("originalHeight", ic.originalHeight)
                put("density", ic.density.displayText())
                put("sourceType", ic.sourceType.name)
            }
        })
    }

    private fun putComponents(target: kotlinx.serialization.json.JsonObjectBuilder, c: ComponentBundle) {
        target.put("activities", buildJsonArray { c.activities.forEach { add(componentJson(it)) } })
        target.put("services", buildJsonArray { c.services.forEach { add(componentJson(it)) } })
        target.put("receivers", buildJsonArray { c.receivers.forEach { add(componentJson(it)) } })
        target.put("providers", buildJsonArray { c.providers.forEach { add(componentJson(it)) } })
    }

    private fun componentJson(c: com.applens.core.model.ComponentEntry): JsonObject = buildJsonObject {
        put("name", c.name)
        put("type", c.type.name)
        put("exported", c.exported.displayText())
        put("enabled", c.enabled.displayText())
        put("permission", c.permission.displayText())
        put("launchMode", c.launchMode.displayText())
        put("intentFilters", buildJsonArray {
            c.intentFilters.forEach { filter ->
                add(buildJsonObject {
                    put("actions", buildJsonArray { filter.actions.forEach { add(JsonPrimitive(it)) } })
                    put("categories", buildJsonArray { filter.categories.forEach { add(JsonPrimitive(it)) } })
                    put("data", buildJsonArray { filter.data.forEach { add(JsonPrimitive(it)) } })
                })
            }
        })
    }

    private fun buildInfoText(info: AppInfo): String = buildString {
        appendLine("应用洞察 应用信息")
        appendLine("packageName = ${info.packageName}")
        info.basic.valueOrNull()?.let { b ->
            appendLine("[基本信息]")
            appendLine("appName = ${b.appName.displayText()}")
            appendLine("versionName = ${b.versionName.displayText()}")
            appendLine("versionCode = ${b.versionCode.displayText()}")
            appendLine("minSdk = ${b.minSdk.displayText()}")
            appendLine("targetSdk = ${b.targetSdk.displayText()}")
            appendLine("uid = ${b.uid.displayText()}")
            appendLine("isSystemApp = ${b.isSystemApp}")
            appendLine("mainActivity = ${b.mainActivity.displayText()}")
            appendLine("applicationClassName = ${b.applicationClassName.displayText()}")
            appendLine("primaryAbi = ${b.primaryAbi.displayText()}")
            appendLine("installSource = ${b.installSource.displayText()}")
            appendLine("compileSdk = ${b.compileSdk.displayText()}")
        }
        info.data.valueOrNull()?.let { d ->
            appendLine("[数据信息]")
            appendLine("sourceDir = ${d.sourceDir.displayText()}")
            appendLine("apkSize = ${d.apkSize.displayText()}")
            appendLine("nativeLibraryDir = ${d.nativeLibraryDir.displayText()}")
            appendLine("dataDir = ${d.dataDir.displayText()}")
            appendLine("apkSha256 = ${d.apkSha256.displayText()}")
            d.splits.forEach { appendLine("split: ${it.path} / ${it.size.displayText()} / ${it.sha256.displayText()}") }
        }
        info.install.valueOrNull()?.let { i ->
            appendLine("[安装升级]")
            appendLine("firstInstallTime = ${i.firstInstallTime.displayText()}")
            appendLine("lastUpdateTime = ${i.lastUpdateTime.displayText()}")
        }
        info.signature.valueOrNull()?.let { s ->
            appendLine("[签名信息]")
            appendLine("signingInfoApi = ${s.signingInfoApi}")
            appendLine("scheme = ${s.scheme.displayText()}")
            s.signers.forEach { c ->
                appendLine("签名者 #${c.index}: MD5=${c.md5} SHA-1=${c.sha1} SHA-256=${c.sha256}")
                appendLine("  owner=${c.owner} subject=${c.subject} serial=${c.serialNumber}")
                appendLine("  sigAlgName=${c.sigAlgName} validity=${c.notBefore} ~ ${c.notAfter}")
                appendLine("  publicKey=${c.publicKeyInfo.displayText()}")
            }
        }
        appendLine("[权限]")
        info.permissions.valueOrNull()?.forEach { p ->
            appendLine("${p.name} | ${p.protectionLevel.displayText()} | ${p.granted.displayText()}")
        } ?: appendLine(info.permissions.unavailableReasonOrNull() ?: "无")
        appendLine("[四大组件]")
        info.components.valueOrNull()?.let { c ->
            (c.activities + c.services + c.receivers + c.providers).forEach {
                appendLine("${it.type} ${it.name} exported=${it.exported.displayText()} enabled=${it.enabled.displayText()} permission=${it.permission.displayText()}")
                it.intentFilters.forEach { f -> appendLine("  intent-filter: ${f.actions} ${f.categories} ${f.data}") }
            }
        } ?: appendLine(info.components.unavailableReasonOrNull() ?: "无")
    }
}
