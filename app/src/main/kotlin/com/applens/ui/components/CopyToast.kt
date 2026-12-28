package com.applens.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.applens.R
import com.applens.ui.theme.LocalSmartisanDims
import com.applens.ui.theme.LocalSmartisanTokens
import com.applens.util.AppLogger
import com.applens.util.ClipboardHelper
import kotlinx.coroutines.delay

/** 根层「已复制」文字提示控制器（R7-A）：#CC000000 圆角 8dp 白字 13sp，显示 1.5s 后淡出，不拦截触摸。 */
class CopyToastController {
    var message by mutableStateOf<String?>(null)
        private set
    var seq by mutableIntStateOf(0)
        private set

    fun show(message: String) {
        this.message = message
        seq++
    }

    fun hide() {
        message = null
    }
}

val LocalCopyToastController = staticCompositionLocalOf<CopyToastController?> { null }

/** 复制文本并弹出「已复制：xxx」提示；剪贴板写入复用 [ClipboardHelper]。 */
@Composable
fun rememberCopyText(): (String) -> Unit {
    val context = LocalContext.current
    val controller = LocalCopyToastController.current
    return { text ->
        ClipboardHelper.copy(context, text)
        AppLogger.i("COPY", "复制文本 length=${text.length} preview=${text.take(48)}")
        val preview = if (text.length > 24) text.take(24) + "…" else text
        controller?.show(context.getString(R.string.copy_toast_format, preview))
    }
}

/** 根层 overlay：底中位置小气泡提示，无 pointerInput，不拦截任何触摸。 */
@Composable
fun CopyToastHost(controller: CopyToastController) {
    val message = controller.message ?: return
    val seq = controller.seq
    val tokens = LocalSmartisanTokens.current
    val dims = LocalSmartisanDims.current
    val alpha = remember(seq) { Animatable(0f) }
    LaunchedEffect(seq) {
        alpha.animateTo(1f, tween(dims.CopyToastFadeMs))
        delay(dims.CopyToastDurationMs)
        alpha.animateTo(0f, tween(dims.CopyToastFadeMs))
        controller.hide()
    }
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
        Box(
            modifier = Modifier
                .padding(bottom = dims.CopyToastBottomInset)
                .graphicsLayer { this.alpha = alpha.value }
                .clip(RoundedCornerShape(dims.CopyToastCorner))
                .background(tokens.copyToastBg)
                .padding(horizontal = dims.CopyToastPaddingH, vertical = dims.CopyToastPaddingV),
        ) {
            SmartisanText(
                text = message,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                marquee = false,
                style = TextStyle(fontSize = dims.CopyToastTextSize, color = Color.White),
            )
        }
    }
}
