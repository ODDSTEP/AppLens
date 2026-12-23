package com.applens.util

import android.content.Context
import com.applens.R
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** 安装/更新时间与证书有效期本地化格式化。 */
object TimeFormatter {

    private val DATE_TIME = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.CHINA)
    private val DATE_ONLY = SimpleDateFormat("yyyy-MM-dd", Locale.CHINA)

    fun formatTimestamp(millis: Long): String =
        if (millis <= 0L) "" else DATE_TIME.format(Date(millis))

    fun formatDate(date: Date): String = DATE_ONLY.format(date)

    fun formatDate(date: String): String = date

    fun formatBytes(context: Context, bytes: Long): String = when {
        bytes < 1024 -> context.getString(R.string.common_bytes, bytes)
        bytes < 1024 * 1024 -> context.getString(R.string.common_kb, bytes / 1024.0)
        else -> context.getString(R.string.common_mb, bytes / (1024.0 * 1024.0))
    }
}
