package com.applens

import android.app.Application
import android.content.Context
import android.os.Build
import com.applens.data.repository.ApkInstallRepository
import com.applens.data.repository.DataStoreSettingsRepository
import com.applens.util.AppLogger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 全局实时运行日志与崩溃捕获：日志落盘到应用私有 `filesDir/logs/applens-runtime.log`，
 * 崩溃时以 `E/CRASH` 写完整堆栈并保留「下次启动提示」标记文件。
 * 不上传任何日志，仅在用户主动复制或导出时离开本应用。
 */
class AppLensApplication : Application() {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onCreate() {
        super.onCreate()
        val enabled = DataStoreSettingsRepository.readLogEnabledSync(this)
        AppLogger.initialize(this, enabled)
        AppLogger.i(
            "APP",
            "onCreate version=${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE}) " +
                "sdk=${Build.VERSION.SDK_INT} device=${Build.MANUFACTURER} ${Build.MODEL} " +
                "logEnabled=$enabled",
        )
        // 与 DataStore 持久化开关保持同步（关闭后立即停止写盘）
        appScope.launch {
            runCatching {
                DataStoreSettingsRepository(this@AppLensApplication).logEnabled.collect { value ->
                    AppLogger.setEnabled(value)
                    AppLogger.i("LOG", "logEnabled changed=$value")
                }
            }.onFailure { AppLogger.e("LOG", "观察 logEnabled 失败", it) }
        }
        // 1.2.7：兜底清理安装临时副本（进程在系统安装器内被杀后可能残留，ARCH §3.4 ③）
        appScope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    ApkInstallRepository(this@AppLensApplication).cleanupStaging()
                }
            }.onFailure { AppLogger.e("INSTALL", "启动时清理 install_staging 失败", it) }
        }
        installCrashHandler()
    }

    private fun installCrashHandler() {
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            runCatching {
                AppLogger.e(
                    AppLogger.TAG_CRASH,
                    "未捕获异常 thread=${thread.name} message=${throwable.message}",
                    throwable,
                )
                writeCrashLog(this, thread, throwable)
                AppLogger.i("CRASH", "已记录崩溃摘要并保存下次启动提示标记")
            }
            previous?.uncaughtException(thread, throwable)
        }
    }

    companion object {
        private const val PREFS_NAME = "applens_runtime"
        private const val KEY_CRASH_PATH = "last_crash_log_path"
        private const val CRASH_DIR = "crash"

        /** 读取并保留上次崩溃摘要；调用方展示后可调用 [clearPendingCrashLog]。 */
        fun readPendingCrashLog(context: Context): String? {
            val path = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getString(KEY_CRASH_PATH, null) ?: return null
            return runCatching { File(path).takeIf { it.isFile }?.readText() }.getOrNull()
        }

        /** 清除上次崩溃标记，避免反复弹出提示。 */
        fun clearPendingCrashLog(context: Context) {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val path = prefs.getString(KEY_CRASH_PATH, null)
            if (!path.isNullOrBlank()) {
                runCatching { File(path).delete() }
            }
            prefs.edit().remove(KEY_CRASH_PATH).apply()
        }

        private fun writeCrashLog(context: Context, thread: Thread, throwable: Throwable) {
            val dir = File(context.filesDir, CRASH_DIR)
            if (!dir.exists() && !dir.mkdirs()) return
            val file = File(dir, "crash-${timestampSuffix()}.log")
            val header = buildString {
                append("AppLens crash report\n")
                append("version=").append(BuildConfig.VERSION_NAME)
                append(" (").append(BuildConfig.VERSION_CODE).append(")\n")
                append("time=").append(SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.CHINA).format(Date())).append('\n')
                append("thread=").append(thread.name).append('\n')
                append("android=").append(Build.VERSION.RELEASE).append(" (API ").append(Build.VERSION.SDK_INT).append(")\n")
                append("device=").append(Build.MANUFACTURER).append(' ').append(Build.MODEL).append('\n')
            }
            file.writeText(header + "\n" + throwable.stackTraceToString())
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit().putString(KEY_CRASH_PATH, file.absolutePath).apply()
        }

        private fun timestampSuffix(): String =
            SimpleDateFormat("yyyyMMdd-HHmmss", Locale.CHINA).format(Date())
    }
}
