package com.applens.util

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context

/** 剪贴板复制（包名、指纹、任意字段值）。 */
object ClipboardHelper {

    fun copy(context: Context, text: String): Boolean = runCatching {
        val manager = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        manager.setPrimaryClip(ClipData.newPlainText("AppLens", text))
        true
    }.getOrDefault(false)
}
