package com.applens.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.applens.ui.theme.LocalSmartisanDims
import com.applens.ui.theme.LocalSmartisanTokens
import kotlinx.coroutines.launch

/** 弹层内容最大高度占可用高度的比例（其余留出顶部背景，长内容整体滚动）。 */
private const val SHEET_MAX_HEIGHT_FRACTION = 0.86f

/**
 * 底部弹层控制器（R7-A：改为应用根层 overlay，彻底摆脱 Dialog 窗口高度/inset 限制）。
 * 任意界面调用 [SmartisanAnimatedSheet] 注册内容，由根层 [SheetHost] 统一绘制：
 * 全屏遮罩 + BottomCenter 卡片 + 返回键/点遮罩关闭 + 300ms 上滑淡入。
 */
class SheetController {
    /** 当前拥有者令牌（多个 sheet 同时存在于组合树时，仅一个生效）。 */
    var owner: Any? by mutableStateOf(null)
        private set
    var content: (@Composable ColumnScope.() -> Unit)? by mutableStateOf(null)
        private set
    var dismissHandler: (() -> Unit)? by mutableStateOf(null)
        private set

    /** 每次打开递增，用于重新触发入场动画。 */
    var session: Int by mutableIntStateOf(0)
        private set

    fun show(owner: Any, content: @Composable ColumnScope.() -> Unit, onDismiss: () -> Unit) {
        // D-R7-3：仅「持有者变化 / 从隐藏到显示」才递增 session 重播入场动画；
        // 上层重组导致 content lambda 或 onDismiss 变化时只更新字段（rememberUpdatedState 语义），
        // 不重启 300ms 上滑（避免拖动弹层内 Slider 时整层反复跳）。
        val ownerChanged = this.owner !== owner
        val wasHidden = this.content == null
        this.owner = owner
        this.content = content
        this.dismissHandler = onDismiss
        if (ownerChanged || wasHidden) session++
    }

    fun hideIfOwner(owner: Any) {
        if (this.owner === owner) {
            this.owner = null
            this.content = null
            this.dismissHandler = null
        }
    }

    /** 用户主动关闭（遮罩/返回键）：调用持有者的 onDismiss，由调用方把 visible 置 false。 */
    fun dismiss() {
        dismissHandler?.invoke()
    }
}

/** 应用根层注入的弹层控制器；未注入时 [SmartisanAnimatedSheet] 不生效。 */
val LocalSheetController = staticCompositionLocalOf<SheetController?> { null }

/**
 * 底部弹层（R7-A：通过根层 [SheetHost] 绘制，非 Dialog）：
 * 调用签名保持 `(visible, onDismiss, content)`；内容超长时整块可滚动、底部按钮永远可见。
 */
@Composable
fun SmartisanAnimatedSheet(
    visible: Boolean,
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val controller = LocalSheetController.current ?: return
    val token = remember { Any() }
    SideEffect {
        if (visible) controller.show(token, content, onDismiss) else controller.hideIfOwner(token)
    }
    DisposableEffect(token) {
        onDispose { controller.hideIfOwner(token) }
    }
}

/**
 * 根层弹层宿主（放在 AppLensNavHost 根 Box 最上层）：
 * 全屏遮罩（#99000000，点击关闭）+ BottomCenter 卡片（顶部 10dp 圆角、navigationBars inset、
 * 高 ≤ 86% 屏高、可垂直滚动）+ BackHandler 关闭 + 300ms 上滑 400dp / 遮罩淡入。
 */
@Composable
fun SheetHost(controller: SheetController) {
    val content = controller.content ?: return
    val dims = LocalSmartisanDims.current
    val tokens = LocalSmartisanTokens.current
    val session = controller.session
    val slide = remember(session) { Animatable(1f) }
    val scrimAlpha = remember(session) { Animatable(0f) }
    val easing = CubicBezierEasing(0.0f, 0.0f, 0.58f, 1.0f) // 1-(1-t)^2 近似
    LaunchedEffect(session) {
        launch { slide.animateTo(0f, animationSpec = tween(dims.SheetDurationMs, easing = easing)) }
        launch { scrimAlpha.animateTo(1f, animationSpec = tween(dims.SheetDurationMs, easing = easing)) }
    }
    BackHandler(enabled = true) { controller.dismiss() }

    Box(modifier = Modifier.fillMaxSize()) {
        // 遮罩铺满整屏（覆盖状态栏/导航栏），点击外部关闭
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = scrimAlpha.value }
                .background(dims.SheetScrimColor)
                .pointerInput(Unit) { detectTapGestures { controller.dismiss() } },
        )
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val maxSheetHeight = maxHeight * SHEET_MAX_HEIGHT_FRACTION
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .offset { IntOffset(0, (slide.value * 400.dp.toPx()).toInt()) }
                    .clip(RoundedCornerShape(topStart = dims.CardCorner, topEnd = dims.CardCorner))
                    .background(tokens.card)
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .heightIn(max = maxSheetHeight)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                content = content,
            )
        }
    }
}
