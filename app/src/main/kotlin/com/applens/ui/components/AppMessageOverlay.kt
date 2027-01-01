package com.applens.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.applens.ui.theme.LocalSmartisanDims
import com.applens.ui.theme.LocalSmartisanTokens

/**
 * 根层底部消息浮窗（1.2.7 由 AppDetailScreen 私有的 DetailMessageOverlay 抽取，两屏共用）：
 * 仿 CopyToastHost 无焦点悬浮样式；失败态红色底 `0xFFE6B32626` + 粗体、最多 10 行完整展示原因；
 * 4 秒自动消失由调用方 LaunchedEffect 驱动（与现状一致，本组件不内嵌计时）。
 */
@Composable
fun AppMessageOverlay(message: String?, isError: Boolean) {
    val message = message ?: return
    val tokens = LocalSmartisanTokens.current
    val dims = LocalSmartisanDims.current
    val alpha = remember(message) { Animatable(0f) }
    LaunchedEffect(message) { alpha.animateTo(1f, tween(180)) }
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, bottom = dims.CopyToastBottomInset)
                .graphicsLayer { this.alpha = alpha.value }
                .clip(RoundedCornerShape(dims.CopyToastCorner))
                .background(if (isError) Color(0xFFE6B32626) else tokens.copyToastBg)
                .padding(horizontal = dims.CopyToastPaddingH, vertical = dims.CopyToastPaddingV),
        ) {
            SmartisanText(
                text = message,
                marquee = false,
                maxLines = 10,
                overflow = TextOverflow.Visible,
                style = TextStyle(
                    fontSize = dims.CopyToastTextSize,
                    fontWeight = if (isError) FontWeight.Bold else FontWeight.Medium,
                    color = Color.White,
                    lineHeight = 19.sp,
                ),
            )
        }
    }
}
