package com.applens.ui.components

import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import android.graphics.Bitmap
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.view.WindowCompat
import com.applens.ui.theme.LocalSmartisanDims
import com.applens.ui.theme.LocalSmartisanTokens
import com.applens.ui.theme.luminance

/** 图标种类（R5 起由 Material 官方 24dp 矢量路径绘制，见 SmartisanIconVectors.kt）。 */
enum class SmartisanIconKind {
    SUN, MOON, HELP, BACK, SHARE, APPS, IMAGE, SETTINGS, COPY, EXPORT,
    SEARCH, CLOSE, CHECK, REFRESH, FULLSCREEN, SAVE, FILTER, SORT, INFO,
    WARNING, FOLDER, DELETE, COMPARE, TUNE, ANDROID, CHEVRON,
}

/** Material 官方矢量图标（R5）：按 kind 取 24dp ImageVector，用 ColorFilter 着色到 22dp / 26dp 等目标尺寸。 */
@Composable
fun SmartisanIcon(
    kind: SmartisanIconKind,
    tint: Color,
    modifier: Modifier = Modifier,
) {
    val vector = remember(kind) { smartisanIconVector(kind) }
    Image(
        painter = rememberVectorPainter(vector),
        contentDescription = null,
        modifier = modifier,
        colorFilter = ColorFilter.tint(tint),
    )
}

/** 36dp 热区，按下轻微放大 1.12x（90ms 放大 / 120ms 还原）+ accentSoft 圆角底；长按只弹气泡不触发点击。 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SmartisanIconButton(
    kind: SmartisanIconKind,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tooltip: String? = null,
    enabled: Boolean = true,
    tintOverride: Color? = null,
    /** R7-A：图标绘制尺寸（默认 IconInnerSize 22dp；顶栏统一 24dp）。 */
    iconSize: Dp? = null,
) {
    val tokens = LocalSmartisanTokens.current
    val dims = LocalSmartisanDims.current
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 1.12f else 1f,
        animationSpec = tween(if (pressed) 90 else 120),
        label = "iconButtonScale",
    )
    val hint = rememberIconHint(tooltip)
    Box(
        modifier = modifier
            .size(dims.IconHotspot)
            .then(hint.modifier)
            .scale(scale)
            .clip(RoundedCornerShape(dims.IconHotspotCorner))
            .background(if (pressed && enabled) tokens.accentSoft else Color.Transparent)
            .combinedClickable(
                interactionSource = source,
                indication = null,
                enabled = enabled,
                onClick = { onClick() },
                onLongClick = hint.longClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        SmartisanIcon(
            kind = kind,
            tint = tintOverride ?: if (pressed && enabled) tokens.accent else tokens.textSecondary,
            modifier = Modifier.size(iconSize ?: dims.IconInnerSize),
        )
    }
}

/**
 * 锤子风格开关（R7-A）：选中 = 主题色轨道 + 白色圆点，未选中 = 灰轨道；仅点击切换（无拖拽），
 * 不自行处理点击——由所在行统一 onClick 切换，避免行与开关重复触发。
 */
@Composable
fun SmartisanSwitch(
    checked: Boolean,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalSmartisanTokens.current
    val dims = LocalSmartisanDims.current
    Box(
        modifier = modifier
            .size(dims.SwitchWidth, dims.SwitchHeight)
            .clip(RoundedCornerShape(dims.SwitchHeight / 2))
            .background(if (checked) tokens.accent else tokens.switchTrackOff),
        contentAlignment = if (checked) Alignment.CenterEnd else Alignment.CenterStart,
    ) {
        Box(
            modifier = Modifier
                .padding(dims.SwitchThumbPadding)
                .size(dims.SwitchThumb)
                .clip(RoundedCornerShape(dims.SwitchThumb / 2))
                .background(Color.White),
        )
    }
}

enum class SmartisanButtonStyle { PRIMARY, SECONDARY, TEXT }

/** 按钮：15sp 粗体，8dp 圆角，14dp/10dp 内边距，均有按下态；长按只弹气泡不触发点击。 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SmartisanButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: SmartisanButtonStyle = SmartisanButtonStyle.PRIMARY,
    tooltip: String? = null,
    enabled: Boolean = true,
    /** 1.2.7：文字色覆盖（如危险态「卸载应用」用 tokens.red）；null 时按 style 默认色，既有调用零回归。 */
    textColorOverride: Color? = null,
) {
    val tokens = LocalSmartisanTokens.current
    val dims = LocalSmartisanDims.current
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val bg = when (style) {
        SmartisanButtonStyle.PRIMARY -> if (pressed && enabled) tokens.accentPressed else tokens.accent
        SmartisanButtonStyle.SECONDARY -> if (pressed && enabled) tokens.raisedPressed else tokens.raised
        SmartisanButtonStyle.TEXT -> if (pressed && enabled) tokens.accentSoft else Color.Transparent
    }
    val fg = when (style) {
        SmartisanButtonStyle.PRIMARY -> tokens.onAccent
        SmartisanButtonStyle.SECONDARY -> tokens.textEmphasis
        SmartisanButtonStyle.TEXT -> tokens.accent
    }
    val resolvedFg = textColorOverride ?: fg
    val shape = RoundedCornerShape(dims.ButtonCorner)
    val hint = rememberIconHint(tooltip)
    Box(
        modifier = modifier
            .clip(shape)
            .background(bg)
            .border(if (style == SmartisanButtonStyle.SECONDARY) dims.CardBorder else 0.dp, tokens.border, shape)
            .then(hint.modifier)
            .combinedClickable(
                interactionSource = source,
                indication = null,
                enabled = enabled,
                onClick = { onClick() },
                onLongClick = hint.longClick,
            )
            .padding(horizontal = dims.ButtonPaddingH, vertical = dims.ButtonPaddingV),
        contentAlignment = Alignment.Center,
    ) {
        SmartisanText(
            text = text,
            style = TextStyle(
                fontSize = dims.ButtonTextSize,
                fontWeight = FontWeight.Bold,
                color = if (enabled) resolvedFg else tokens.textDisabled,
                textAlign = TextAlign.Center,
            ),
        )
    }
}

/**
 * 锤子音乐式联动分段控件（filter_btn_*）：
 * 整行等宽、30dp 高、5dp 圆角白底 + 0.5dp 细边 + 1dp 段间分隔线；
 * 选中/按下段为灰色填充 + 白字（按下略深 8%），不做涟漪。
 */
@Composable
fun SmartisanSegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    if (options.isEmpty()) return
    val tokens = LocalSmartisanTokens.current
    val dims = LocalSmartisanDims.current
    val shape = RoundedCornerShape(dims.SegmentCorner)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(dims.SegmentHeight)
            .clip(shape)
            .background(tokens.segmentTrack)
            .border(dims.CardBorder, tokens.segmentBorder, shape),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        options.forEachIndexed { index, label ->
            val selected = index == selectedIndex
            val source = remember { MutableInteractionSource() }
            val pressed by source.collectIsPressedAsState()
            val active = selected || pressed
            val bg = when {
                pressed -> tokens.segmentSelectedBg.darken(0.08f)
                selected -> tokens.segmentSelectedBg
                else -> Color.Transparent
            }
            val fg = if (active) tokens.segmentSelectedText else tokens.segmentText
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (index > 0) {
                    Box(
                        modifier = Modifier
                            .width(dims.SegmentDivider)
                            .fillMaxHeight()
                            .background(tokens.segmentBorder),
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .background(bg)
                        .clickable(
                            interactionSource = source,
                            indication = null,
                            enabled = enabled,
                        ) { onSelect(index) },
                    contentAlignment = Alignment.Center,
                ) {
                    SmartisanText(
                        text = label,
                        maxLines = 1,
                        style = TextStyle(
                            fontSize = dims.SegmentTextSize,
                            fontWeight = if (active) FontWeight.Medium else FontWeight.Normal,
                            color = if (enabled) fg else tokens.textDisabled,
                        ),
                    )
                }
            }
        }
    }
}

private fun Color.darken(fraction: Float): Color = Color(
    red = (red * (1f - fraction)).coerceIn(0f, 1f),
    green = (green * (1f - fraction)).coerceIn(0f, 1f),
    blue = (blue * (1f - fraction)).coerceIn(0f, 1f),
    alpha = alpha,
)

/** 滑块：渐变轨道高 8dp、圆角 4dp；白色 20dp 圆形 thumb + 2dp accent 描边。 */
@Composable
fun SmartisanSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    modifier: Modifier = Modifier,
    tooltip: String? = null,
) {
    val tokens = LocalSmartisanTokens.current
    val dims = LocalSmartisanDims.current
    var fraction by remember(value) {
        mutableFloatStateOf(((value - valueRange.start) / (valueRange.endInclusive - valueRange.start)).coerceIn(0f, 1f))
    }
    val hint = rememberIconHint(tooltip)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(28.dp)
            .then(hint.modifier)
            .pointerInput(valueRange) {
                detectDragGestures(
                    onDragStart = { offset -> fraction = (offset.x / size.width).coerceIn(0f, 1f) },
                    onDrag = { change, _ ->
                        fraction = (change.position.x / size.width).coerceIn(0f, 1f)
                        val newValue = valueRange.start + fraction * (valueRange.endInclusive - valueRange.start)
                        onValueChange(newValue)
                    },
                )
            }
            .pointerInput(valueRange, hint) {
                detectTapGestures(
                    onLongPress = { hint.longClick?.invoke() },
                    onTap = { offset ->
                        fraction = (offset.x / size.width).coerceIn(0f, 1f)
                        val newValue = valueRange.start + fraction * (valueRange.endInclusive - valueRange.start)
                        onValueChange(newValue)
                    },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxWidth().height(dims.SliderTrackHeight)) {
            val trackH = dims.SliderTrackHeight.toPx()
            drawRoundRect(
                brush = Brush.horizontalGradient(listOf(tokens.accent.copy(alpha = 0.45f), tokens.accent)),
                size = Size(size.width, trackH),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(4.dp.toPx()),
            )
            val thumbRadius = dims.SliderThumb.toPx() / 2f
            val thumbX = (thumbRadius + fraction.coerceIn(0f, 1f) * (size.width - thumbRadius * 2f)).coerceIn(thumbRadius, size.width - thumbRadius)
            drawCircle(Color.White, radius = thumbRadius, center = Offset(thumbX, trackH / 2f))
            drawCircle(
                tokens.accent,
                radius = thumbRadius,
                center = Offset(thumbX, trackH / 2f),
                style = Stroke(width = 2.dp.toPx()),
            )
        }
    }
}

/** 全屏预览：沉浸式铺满整屏，状态栏/导航栏图标按背景亮度（阈值 0.62）适配，点击任意处关闭。 */
@Composable
fun SmartisanFullscreenPreview(
    bitmap: Bitmap?,
    description: String,
    onDismiss: () -> Unit,
) {
    val bg = if (bitmap != null) sampledBackgroundColor(bitmap) else LocalSmartisanTokens.current.page
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnBackPress = true, dismissOnClickOutside = false),
    ) {
        val view = LocalView.current
        DisposableEffect(bg) {
            val window = (view.context as? android.app.Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                val lightIcons = luminance(bg) > 0.62f
                controller.isAppearanceLightStatusBars = lightIcons
                controller.isAppearanceLightNavigationBars = lightIcons
            }
            onDispose { }
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(bg)
                .pointerInput(Unit) { detectTapGestures { onDismiss() } },
            contentAlignment = Alignment.Center,
        ) {
            if (bitmap != null) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = description,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                SmartisanText(text = description, style = TextStyle(color = LocalSmartisanTokens.current.textSecondary))
            }
        }
    }
}

private fun sampledBackgroundColor(bitmap: Bitmap): Color {
    if (bitmap.width == 0 || bitmap.height == 0) return Color.White
    var r = 0L; var g = 0L; var b = 0L; var count = 0L
    val step = maxOf(1, minOf(bitmap.width, bitmap.height) / 16)
    for (y in 0 until bitmap.height step step) {
        for (x in 0 until bitmap.width step step) {
            val c = bitmap.getPixel(x, y)
            r += (c ushr 16) and 0xFF
            g += (c ushr 8) and 0xFF
            b += c and 0xFF
            count++
        }
    }
    if (count == 0L) return Color.White
    return Color((r / count).toInt(), (g / count).toInt(), (b / count).toInt())
}

/** 供行型布局共用的图标尺寸常量包装，避免各处魔法数字。 */
val SmartisanRowIconModifier: Modifier = Modifier
    .width(40.dp)
    .padding(end = 8.dp)
