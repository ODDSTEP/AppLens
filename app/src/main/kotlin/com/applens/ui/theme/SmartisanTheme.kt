package com.applens.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

/**
 * 仅通过 CompositionLocal 切换色板，不重建 Activity / ViewModel / 导航栈，页面状态全部保留。
 * 同时同步系统栏图标深浅（isDark ⇔ 浅色图标关闭），日夜切换即时生效。
 * mode: -1 跟随系统 / 0 日间 / 1 夜间。
 */
@Composable
fun SmartisanTheme(themeMode: Int, content: @Composable () -> Unit) {
    val systemDark = isSystemInDarkTheme()
    val dark = when (themeMode) {
        1 -> true
        0 -> false
        else -> systemDark
    }
    val tokens = if (dark) DarkSmartisanTokens else LightSmartisanTokens
    val view = LocalView.current

    DisposableEffect(dark) {
        val window = (view.context as? android.app.Activity)?.window
        if (window != null) {
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !dark
            controller.isAppearanceLightNavigationBars = !dark
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                window.isNavigationBarContrastEnforced = false
            }
        }
        onDispose { }
    }

    CompositionLocalProvider(
        LocalSmartisanTokens provides tokens,
        LocalSmartisanDims provides SmartisanDims,
        content = content,
    )
}

/** 背景亮度感知（阈值 0.62），供全屏预览系统栏图标明暗适配。 */
fun luminance(color: Color): Float =
    0.2126f * color.red + 0.7152f * color.green + 0.0722f * color.blue
