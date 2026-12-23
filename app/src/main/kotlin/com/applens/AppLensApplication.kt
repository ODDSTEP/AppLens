package com.applens

import android.app.Application
import android.content.Context
import android.os.Build
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 全局崩溃日志捕获：异常信息落盘到应用私有目录，下次启动时供 CrashLogDialog 提示。
 * 不上传任何日志，仅在用户主动复制或导出时离开本应用。
 */
class AppLensApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        installCrashHandler()
    }

    private fun installCrashHandler() {
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            runCatching { writeCrashLog(this, thread, throwable) }
            previous?.uncaughtException(thread, throwable)
        }
    }

    companion object {
        private const val PREFS_NAME = "applens_runtime"
        private const val KEY_CRASH_PATH = "last_crash_log_path"
        private const val CRASH_DIR = "crash"

        /** 读取并保留上次崩溃日志；调用方展示后可调用 [clearPendingCrashLog]。 */
        fun readPendingCrashLog(context: Context): String? {
            val path = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getString(KEY_CRASH_PATH, null) ?: return null
            return runCatching { File(path).takeIf { it.isFile }?.readText() }.getOrNull()
        }

        /** 清除上次崩溃日志，避免反复弹出提示。 */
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
