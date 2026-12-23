package com.applens.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.applens.ui.theme.LocalSmartisanDims
import kotlinx.coroutines.delay

/**
 * 长按提示气泡控制器（照 Smartisan Music 的 IconNameHint / ColorStudio IconHint）：
 * 根层 [IconHintLayer] 用 Popup 绘制，不受按钮 clip/scale 影响。
 */
class IconHintController {
    var label by mutableStateOf<String?>(null)
        private set
    var anchorX by mutableIntStateOf(0)
        private set
    var anchorY by mutableIntStateOf(0)
        private set
    var anchorW by mutableIntStateOf(0)
        private set
    var anchorH by mutableIntStateOf(0)
        private set

    fun show(label: String, x: Int, y: Int, width: Int, height: Int) {
        this.label = label
        anchorX = x
        anchorY = y
        anchorW = width
        anchorH = height
    }

    fun hide() {
        label = null
    }
}

/** 应用根层注入的控制器；未注入时 [rememberIconHint] 返回未启用的句柄。 */
val LocalIconHintController = staticCompositionLocalOf<IconHintController?> { null }

/**
 * 长按提示句柄（R6）：
 * - [modifier]：仅做 `onGloballyPositioned` 锚点跟踪，**不挂任何 pointerInput**，不抢手势；
 * - [longClick]：直接交给 `Modifier.combinedClickable(onLongClick = ...)` 使用，
 *   长按只触发「轻震 + 气泡 + 业务 onLongPress」，绝不会再触发 onClick；
 * - 未注入控制器且无回调时 [active] = false、[longClick] = null。
 */
class IconHintHandle internal constructor(
    private val anchorModifier: Modifier,
    private val onTrigger: () -> Unit,
    val active: Boolean,
) {
    val modifier: Modifier get() = anchorModifier
    val longClick: (() -> Unit)? get() = if (active) onTrigger else null
}

/**
 * 为控件准备长按气泡：返回锚点修饰符 + 可直接塞给 combinedClickable 的 onLongClick。
 * 由 combinedClickable 统一仲裁点击/长按/滚动，避免手写 pointerInput 与 clickable 抢手势。
 */
@Composable
fun rememberIconHint(label: String?, onLongPress: (() -> Unit)? = null): IconHintHandle {
    val controller = LocalIconHintController.current
    val enabled = controller != null && (!label.isNullOrBlank() || onLongPress != null)
    if (!enabled) {
        return remember { IconHintHandle(Modifier, {}, false) }
    }
    val haptic = LocalHapticFeedback.current
    var offset by remember { mutableStateOf(IntOffset.Zero) }
    var size by remember { mutableStateOf(IntSize.Zero) }
    val anchor = remember {
        Modifier.onGloballyPositioned { coordinates ->
            val position = coordinates.positionInWindow()
            offset = IntOffset(position.x.toInt(), position.y.toInt())
            size = coordinates.size
        }
    }
    return remember(label, onLongPress, controller) {
        IconHintHandle(
            anchorModifier = anchor,
            onTrigger = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                if (!label.isNullOrBlank()) {
                    controller.show(label, offset.x, offset.y, size.width, size.height)
                }
                onLongPress?.invoke()
            },
            active = true,
        )
    }
}

/**
 * 根层提示气泡（Popup，不抢焦点）：
 * #F2333333、6dp 圆角、12sp 白字、10×5dp 内边距、按钮下方 6dp、水平居中并钳制在屏内 8dp、120ms 淡入、2.2s 消失。
 */
@Composable
fun IconHintLayer(controller: IconHintController, modifier: Modifier = Modifier) {
    val label = controller.label ?: return
    val anchorX = controller.anchorX
    val anchorY = controller.anchorY
    val anchorW = controller.anchorW
    val anchorH = controller.anchorH
    val dims = LocalSmartisanDims.current
    val density = LocalDensity.current
    val alpha = remember(label, anchorX, anchorY) { Animatable(0f) }
    LaunchedEffect(label, anchorX, anchorY, anchorW, anchorH) {
        alpha.snapTo(0f)
        alpha.animateTo(1f, tween(dims.TooltipFadeInMs))
        delay((dims.TooltipDurationMs - dims.TooltipFadeInMs).coerceAtLeast(0L))
        controller.hide()
    }
    val screenWidthPx = with(density) {
        LocalConfiguration.current.screenWidthDp.dp.toPx()
    }.toInt().coerceAtLeast(1)
    val edgePx = with(density) { dims.TooltipHorizontalInset.toPx() }.toInt()
    val gapPx = with(density) { dims.TooltipOffsetY.toPx() }.toInt()
    var bubbleWidth by remember { mutableIntStateOf(0) }
    val maxBubbleWidth = (screenWidthPx - 2 * edgePx).coerceAtLeast(1)
    val popupX = (anchorX + (anchorW - bubbleWidth) / 2)
        .coerceIn(edgePx, (screenWidthPx - bubbleWidth - edgePx).coerceAtLeast(edgePx))
    val popupY = anchorY + anchorH + gapPx

    Popup(
        offset = IntOffset(popupX, popupY),
        onDismissRequest = controller::hide,
        properties = PopupProperties(
            focusable = false,
            dismissOnBackPress = false,
            dismissOnClickOutside = false,
        ),
    ) {
        Box(
            modifier = modifier
                .onSizeChanged { bubbleWidth = it.width }
                .graphicsLayer { this.alpha = alpha.value }
                .background(dims.TooltipBubbleColor, RoundedCornerShape(dims.TooltipRadius))
                .padding(horizontal = dims.TooltipPaddingH, vertical = dims.TooltipPaddingV),
            contentAlignment = Alignment.Center,
        ) {
            SmartisanText(
                text = label,
                modifier = Modifier.widthIn(max = with(density) { maxBubbleWidth.toDp() }),
                style = TextStyle(
                    color = Color.White,
                    fontSize = dims.TooltipTextSize,
                    platformStyle = PlatformTextStyle(includeFontPadding = true),
                ),
            )
        }
    }
}
