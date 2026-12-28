package com.applens.update

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.applens.R
import com.applens.core.model.UpdateVersion
import com.applens.util.AppLogger
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.io.File

/**
 * 更新状态机（R7-B，对应参考实现里的 UpdateRepository，本工程放 ViewModel 层以复用 viewModelScope）：
 * `Idle / Checking / UpToDate / Available(release) / Downloading(percent) / ReadyToInstall / Installing / Error`
 * - 同一时刻只允许一个检查/下载任务（`job?.isActive` 门禁）；
 * - 网络与文件操作都在 [UpdateChecker]/[UpdateDownloader] 内切到 Dispatchers.IO，不阻塞主线程；
 * - 全部流程只在用户点击「检查更新」时发生；
 * - R7-D：新增一次性结果标记 [notice]（D-R7-2）：进入 UpToDate / Available / ReadyToInstall / Error 时置 true，
 *   UI 只在 notice=true 时自动弹窗；用户关闭弹窗调用 [consumeNotice] 后置 false（状态保留，行文案仍可见），
 *   重进设置页不会再自动弹；再次点击行仍可打开对应弹窗或重新触发检查/下载。
 */
sealed interface UpdateState {
    data object Idle : UpdateState
    data object Checking : UpdateState
    data object UpToDate : UpdateState
    data class Available(val release: ReleaseInfo) : UpdateState
    data class Downloading(val percent: Int) : UpdateState
    data class ReadyToInstall(val apkPath: String, val tag: String, val hint: String? = null) : UpdateState
    data object Installing : UpdateState
    data class Error(val reason: String) : UpdateState
}

class UpdateViewModel(application: Application) : AndroidViewModel(application) {

    private val _state = MutableStateFlow<UpdateState>(UpdateState.Idle)
    val state: StateFlow<UpdateState> = _state

    private val _notice = MutableStateFlow(false)
    /** 是否有尚未向用户展示的一次性结果（UpToDate / Available / ReadyToInstall / Error）。 */
    val notice: StateFlow<Boolean> = _notice

    private var job: Job? = null

    /** 用户已看过/关闭弹窗：清除一次性提示标记（不改变当前状态，行文案继续显示）。 */
    fun consumeNotice() {
        _notice.value = false
    }

    /** 「检查更新」：查询 GitHub Releases，与当前版本比较；仅当远端更大才 Available。 */
    fun checkForUpdate(currentVersionName: String) {
        AppLogger.i("UPDATE", "用户触发检查更新 currentVersionName=$currentVersionName")
        if (job?.isActive == true) return
        job = viewModelScope.launch {
            _state.value = UpdateState.Checking
            _notice.value = false
            val current = UpdateVersion.parse(currentVersionName)
            if (current == null) {
                publish(UpdateState.Error("当前版本号无法解析"))
                return@launch
            }
            publish(
                when (val result = UpdateChecker.check(current)) {
                    is UpdateChecker.CheckResult.UpdateAvailable -> UpdateState.Available(result.release)
                    UpdateChecker.CheckResult.UpToDate -> UpdateState.UpToDate
                    is UpdateChecker.CheckResult.Error -> UpdateState.Error(result.reason)
                }
            )
        }
    }

    /** 对已发现的版本开始下载（Available → Downloading → ReadyToInstall）。 */
    fun downloadAvailable() {
        val available = _state.value as? UpdateState.Available ?: return
        AppLogger.i("UPDATE", "用户触发下载更新 tag=${available.release.tag}")
        if (job?.isActive == true) return
        job = viewModelScope.launch { downloadRelease(available.release) }
    }

    /** 安装已下载的 APK；无权限时打开系统授权页并留在 ReadyToInstall（带提示，notice 重新置 true）。 */
    fun installReady() {
        val ready = _state.value as? UpdateState.ReadyToInstall ?: return
        AppLogger.i("UPDATE", "安装更新包 tag=${ready.tag} path=${ready.apkPath}")
        _state.value = UpdateState.Installing
        _notice.value = false
        val app = getApplication<Application>()
        when (val result = UpdateInstaller.install(app, File(ready.apkPath))) {
            UpdateInstaller.InstallResult.Launched -> {
                AppLogger.i("UPDATE", "已拉起系统安装器 tag=${ready.tag}")
                _state.value = UpdateState.Idle
            }
            UpdateInstaller.InstallResult.NeedPermission -> {
                AppLogger.w("UPDATE", "缺少安装未知应用权限 tag=${ready.tag}")
                publish(
                    ready.copy(hint = app.getString(R.string.update_need_install_permission))
                )
            }
            is UpdateInstaller.InstallResult.Failure -> {
                AppLogger.e("UPDATE", "安装更新包失败 reason=${result.reason}")
                publish(UpdateState.Error(result.reason))
            }
        }
    }

    /** 关闭失败提示：回到 Idle（行显示「未检查」）。 */
    fun dismissError() {
        if (_state.value is UpdateState.Error) {
            _state.value = UpdateState.Idle
            _notice.value = false
        }
    }

    private suspend fun downloadRelease(release: ReleaseInfo) {
        val app = getApplication<Application>()
        val asset = release.apkAsset
        if (asset == null) {
            publish(UpdateState.Error("该版本没有 APK 附件"))
            return
        }
        val dest = UpdateDownloader.apkFile(app, release.tag, asset.name)
        _state.value = UpdateState.Downloading(0)
        _notice.value = false
        val outcome = UpdateDownloader.download(
            url = asset.downloadUrl,
            dest = dest,
            expectedSha256 = asset.sha256Hex,
            expectedSize = asset.size,
        ) { percent -> publishProgress(percent) }
        publish(
            when (outcome) {
                is UpdateDownloader.Outcome.Success -> UpdateState.ReadyToInstall(outcome.file.absolutePath, release.tag)
                is UpdateDownloader.Outcome.Failure -> UpdateState.Error(outcome.reason)
            }
        )
    }

    private fun publishProgress(percent: Int) {
        if (_state.value is UpdateState.Downloading) {
            _state.value = UpdateState.Downloading(percent)
        }
    }

    /** 写入终态；需要用户知晓的结果同时置 notice=true，触发 UI 一次性弹窗。 */
    private fun publish(state: UpdateState) {
        AppLogger.i("UPDATE", "状态变更 state=$state")
        _state.value = state
        _notice.value = when (state) {
            is UpdateState.UpToDate,
            is UpdateState.Available,
            is UpdateState.ReadyToInstall,
            is UpdateState.Error,
            -> true
            else -> false
        }
    }
}
