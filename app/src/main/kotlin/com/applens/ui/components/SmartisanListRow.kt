package com.applens.ui.components

import android.view.ViewConfiguration
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import com.applens.ui.theme.LocalSmartisanDims
import com.applens.ui.theme.LocalSmartisanTokens
import kotlinx.coroutines.delay

/**
 * 锤子风格通用行（R6）：最小高度 60dp；标题 16sp #353539、副文/值 12.5sp；
 * 分割线 0.67dp tokens.divider **通栏（整宽无缩进）**，组尾不画；
 * 手势由 `combinedClickable` 统一仲裁：单击只 onClick，长按只气泡 + onLongClick，绝不同时触发；
 * 按下整行变蓝（被组卡片圆角裁剪）。
 * 设置行可通过 [labelSize] / [valueSize] / [valueColor] / [horizontalStart] / [horizontalEnd] 覆写为 17sp / 13.5sp / 蓝色值 / 18dp-8dp。
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SmartisanListRow(
    label: String,
    modifier: Modifier = Modifier,
    value: String? = null,
    subtitle: String? = null,
    monoValue: Boolean = true,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    tooltip: String? = null,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    /** 组内最后一行（BOTTOM/SINGLE）不画底部分割线。 */
    showDivider: Boolean = true,
    labelSize: TextUnit? = null,
    valueSize: TextUnit? = null,
    valueColor: Color? = null,
    horizontalStart: Dp? = null,
    horizontalEnd: Dp? = null,
    /** 值最多显示行数（超出省略号）；详情页长文本沿用 4 行。 */
    valueMaxLines: Int = 4,
) {
    val tokens = LocalSmartisanTokens.current
    val dims = LocalSmartisanDims.current
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    var holdPressed by remember { mutableStateOf(false) }
    val minPressedMs = ViewConfiguration.getPressedStateDuration().toLong()

    LaunchedEffect(pressed) {
        if (pressed) {
            holdPressed = true
        } else if (holdPressed) {
            delay(minPressedMs)
            holdPressed = false
        }
    }

    val hint = rememberIconHint(tooltip, onLongClick)
    val interactive = onClick != null || hint.longClick != null
    // 仅可点击行显示按下变蓝；只支持长按复制的行不闪蓝
    val active = holdPressed && onClick != null
    val labelColor = if (active) tokens.onAccent else tokens.listTitle
    val secondaryColor = if (active) tokens.onAccent.copy(alpha = 0.85f) else tokens.listSubtitle
    val resolvedValueColor = if (active) tokens.onAccent else (valueColor ?: tokens.listSubtitle)
    val resolvedLabelSize = labelSize ?: dims.ListRowTitleSize
    val resolvedValueSize = valueSize ?: dims.ListRowSubtitleSize
    val startPad = horizontalStart ?: dims.RowHorizontalPadding
    val endPad = horizontalEnd ?: dims.RowHorizontalPadding

    Column(modifier = modifier.fillMaxWidth()) {
        // R6：BoxWithConstraints 取整行可用宽度，value 限宽（≤58%）紧贴右侧内边距 / trailing，
        // 剩余空间全部留给 label 列（weight(1f)），避免 label/value 同权重被平分。
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = dims.RowMinHeight)
                .then(hint.modifier)
                // R8：行不可抢焦点（避免外部返回/窗口重获焦点时 focus bringIntoView 把列表滚到该行）
                .focusProperties { canFocus = false }
                .background(if (active) tokens.accent else Color.Transparent)
                .then(
                    if (interactive) {
                        Modifier.combinedClickable(
                            interactionSource = source,
                            indication = null,
                            onClick = { onClick?.invoke() },
                            onLongClick = hint.longClick,
                        )
                    } else {
                        Modifier
                    }
                )
                .padding(start = startPad, end = endPad, top = dims.RowVerticalPadding, bottom = dims.RowVerticalPadding),
            contentAlignment = Alignment.CenterStart,
        ) {
            val valueMaxWidth = maxWidth * VALUE_MAX_WIDTH_FRACTION
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (leading != null) {
                    Box(
                        modifier = Modifier
                            .width(dims.RowIconSize)
                            .padding(end = 12.dp),
                        contentAlignment = Alignment.Center,
                    ) { leading() }
                }
                Column(modifier = Modifier.weight(1f)) {
                    SmartisanText(
                        text = label,
                        maxLines = if (subtitle == null) 2 else 1,
                        overflow = TextOverflow.Ellipsis,
                        style = TextStyle(
                            fontSize = resolvedLabelSize,
                            fontWeight = FontWeight.Normal,
                            color = labelColor,
                        ),
                    )
                    if (subtitle != null) {
                        SmartisanText(
                            text = subtitle,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = TextStyle(
                                fontSize = dims.ListRowSubtitleSize,
                                color = secondaryColor,
                                fontFamily = FontFamily.Monospace,
                            ),
                        )
                    }
                }
                if (value != null) {
                    Spacer(Modifier.width(8.dp))
                    SmartisanText(
                        text = value,
                        modifier = Modifier.widthIn(max = valueMaxWidth),
                        maxLines = valueMaxLines,
                        overflow = TextOverflow.Ellipsis,
                        style = TextStyle(
                            fontSize = resolvedValueSize,
                            fontFamily = if (monoValue) FontFamily.Monospace else FontFamily.SansSerif,
                            color = resolvedValueColor,
                            textAlign = TextAlign.End,
                        ),
                    )
                }
                if (trailing != null) {
                    Spacer(Modifier.width(6.dp))
                    trailing()
                } else if (value != null) {
                    // R7-A：无 trailing 的 value 也保留与 chevron 同宽的右侧槽（10dp 箭头 + 6dp 间距 = 16dp），
                    // 使同一卡片内「带箭头行 / 无箭头行」的 value 右边缘统一对齐
                    Spacer(Modifier.width(dims.ValueTrailingSlot))
                }
            }
        }
        if (showDivider) {
            // R6：通栏分隔线（整宽无缩进），1px 级 tokens.divider
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(dims.Divider)
                    .background(tokens.divider),
            )
        }
    }
}

/** value 最大宽度占行内容宽度的比例：留 ≥40% 给标题列，长值在自身宽度内换行/省略。 */
private const val VALUE_MAX_WIDTH_FRACTION = 0.58f
