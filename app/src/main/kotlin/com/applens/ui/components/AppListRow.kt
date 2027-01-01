package com.applens.ui.components

import android.content.Context
import android.graphics.drawable.Drawable
import android.view.ViewConfiguration
import android.widget.ImageView
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.applens.R
import com.applens.core.model.AppListFormat
import com.applens.core.model.AppSorting
import com.applens.ui.theme.LocalSmartisanDims
import com.applens.ui.theme.LocalSmartisanTokens
import kotlinx.coroutines.delay
import java.time.ZoneId

/** 已安装应用图标（PackageManager Drawable）。 */
@Composable
fun rememberAppIcon(packageName: String): Drawable? {
    val context = LocalContext.current
    return remember(packageName) {
        runCatching { context.packageManager.getApplicationIcon(packageName) }.getOrNull()
    }
}

/** 列表/选择器共用的应用图标视图（42dp，FIT_CENTER）。 */
@Composable
fun AppIconView(drawable: Drawable?, modifier: Modifier = Modifier) {
    val dims = LocalSmartisanDims.current
    AndroidView(
        factory = { ctx: Context ->
            ImageView(ctx).apply { scaleType = ImageView.ScaleType.FIT_CENTER }
        },
        update = { view -> view.setImageDrawable(drawable) },
        modifier = modifier.size(dims.AppRowIconSize),
    )
}

/** ABI 徽章：10sp、4dp 圆角、浅蓝底（tokens.accentSoft）+ 蓝字 tokens.accent、4×1.5dp 内边距。 */
@Composable
fun AbiBadge(label: String, active: Boolean = false) {
    val tokens = LocalSmartisanTokens.current
    val dims = LocalSmartisanDims.current
    SmartisanText(
        text = label,
        modifier = Modifier
            .clip(RoundedCornerShape(dims.AbiBadgeCorner))
            .background(if (active) Color.White.copy(alpha = 0.24f) else tokens.accentSoft)
            .padding(horizontal = dims.AbiBadgePaddingH, vertical = dims.AbiBadgePaddingV),
        maxLines = 1,
        style = TextStyle(
            fontSize = dims.AbiBadgeTextSize,
            fontWeight = FontWeight.Medium,
            color = if (active) tokens.onAccent else tokens.accent,
        ),
    )
}

/**
 * 应用列表紧凑行（R6，已安装应用与本地安装包共用）：
 * 行高 ≥64dp、左图标 42dp、左右 12dp；
 * 中间（weight 1f）：第一行「名称 15sp（优先宽度，超长省略）+ ABI 徽章紧跟其后」，第二行「包名 11.5sp mono 单行省略」；
 * 右侧（68–76dp，右对齐）：主指标 13sp（当前排序字段）+ 副指标 11sp（另一项）；
 * 手势 combinedClickable：单击 onClick、长按气泡 + onLongClick，互不串触发；
 * 分隔线通栏 0.67dp tokens.divider（组尾不画）。
 *
 * 1.2.7（M7）：[trailing] 非 null 时 combinedClickable 热区收窄到「图标+文本+指标区」（weight(1f) 子 Row），
 * trailing 插槽置于热区之外成为独立触控区——点击/长按 trailing 不触发行点击与路径复制（REQ-007 / QA-I-02~04）。
 * trailing = null 时布局与手势和既有版本逐像素一致（列表页/详情页/工作台选择器零回归）。
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppListRow(
    name: String,
    packageName: String,
    abiLabel: String?,
    primary: String? = null,
    secondary: String? = null,
    position: GroupPosition,
    leading: @Composable () -> Unit,
    onClick: () -> Unit,
    /** R8：选择器等场景可无长按动作；为 null 时不做长按气泡/复制。 */
    onLongClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    tooltip: String? = null,
    /**
     * 行尾独立触控区（如安装包行尾「安装」按钮）。
     * @param active 行体是否处于按压高亮态（trailing 文字色随行反色，PRD §6.5）。
     */
    trailing: (@Composable (active: Boolean) -> Unit)? = null,
) {
    val tokens = LocalSmartisanTokens.current
    val dims = LocalSmartisanDims.current
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    // 与 SmartisanListRow 一致：极短点击也保持最小按下态时长，避免闪烁不一致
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
    val active = holdPressed
    val hint = rememberIconHint(tooltip, onLongClick)
    val divider = position == GroupPosition.TOP || position == GroupPosition.MIDDLE
    val titleColor = if (active) tokens.onAccent else tokens.listTitle
    val subColor = if (active) tokens.onAccent.copy(alpha = 0.85f) else tokens.listSubtitle

    SmartisanGroupRow(position, modifier) {
        Column(Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // 热区：仅图标 + 文本 + 指标区（combinedClickable 只挂在这一层）
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = dims.AppRowHeight)
                        .then(hint.modifier)
                        // R8：行不可抢焦点，避免从外部页面返回时焦点恢复触发 bringIntoView 把列表滚到底部
                        .focusProperties { canFocus = false }
                        .background(if (active) tokens.accent else Color.Transparent)
                        .combinedClickable(
                            interactionSource = source,
                            indication = null,
                            onClick = { onClick() },
                            onLongClick = hint.longClick,
                        )
                        .padding(horizontal = dims.AppRowHorizontalPadding, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(modifier = Modifier.size(dims.AppRowIconSize), contentAlignment = Alignment.Center) {
                        leading()
                    }
                    Spacer(Modifier.width(dims.AppRowIconSpacing))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            SmartisanText(
                                text = name,
                                modifier = Modifier.weight(1f, fill = false),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = TextStyle(fontSize = dims.AppRowTitleSize, color = titleColor),
                            )
                            if (abiLabel != null) {
                                Spacer(Modifier.width(6.dp))
                                AbiBadge(label = abiLabel, active = active)
                            }
                        }
                        Spacer(Modifier.height(2.dp))
                        SmartisanText(
                            text = packageName,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = TextStyle(
                                fontSize = dims.AppRowPackageSize,
                                fontFamily = FontFamily.Monospace,
                                color = subColor,
                            ),
                        )
                    }
                    if (primary != null || secondary != null) {
                        Spacer(Modifier.width(8.dp))
                        Column(
                            modifier = Modifier.widthIn(min = dims.AppRowMetricMinWidth, max = dims.AppRowMetricMaxWidth),
                            horizontalAlignment = Alignment.End,
                        ) {
                            if (primary != null) {
                                SmartisanText(
                                    text = primary,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                    style = TextStyle(
                                        fontSize = dims.AppRowMetricPrimarySize,
                                        fontWeight = FontWeight.Medium,
                                        color = titleColor,
                                        textAlign = TextAlign.End,
                                    ),
                                )
                            }
                            if (secondary != null) {
                                if (primary != null) Spacer(Modifier.height(2.dp))
                                SmartisanText(
                                    text = secondary,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                    style = TextStyle(
                                        fontSize = dims.AppRowMetricSecondarySize,
                                        color = subColor,
                                        textAlign = TextAlign.End,
                                    ),
                                )
                            }
                        }
                    }
                }
                // 热区外：独立触控插槽（无长按回调 → 长按不触发任何动作）
                if (trailing != null) {
                    Spacer(Modifier.width(8.dp))
                    trailing(active)
                }
            }
            if (divider) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(dims.Divider)
                        .background(tokens.divider),
                )
            }
        }
    }
}

/**
 * 按当前排序字段给出（主指标, 副指标）：
 * 名称 → (版本, 大小)；更新时间 → (日期, 大小)；大小 → (大小, 版本)。
 * 缺失字段显示「—」占位（排序仍由 AppSorting 把缺失值排末尾）。
 */
@Composable
fun appListMetrics(
    sortKey: Int,
    versionName: String?,
    updateAt: Long?,
    sizeBytes: Long?,
): Pair<String, String> {
    val dash = stringResource(R.string.common_dash)
    val zone = remember { ZoneId.systemDefault() }
    val now = remember { System.currentTimeMillis() }
    val version = AppListFormat.versionLabel(versionName) ?: dash
    val date = updateAt?.let { AppListFormat.formatDate(it, now, zone) } ?: dash
    val size = sizeBytes?.let { AppListFormat.formatSize(it) } ?: dash
    return when (AppSorting.sanitizeKey(sortKey)) {
        AppSorting.KEY_UPDATE -> date to size
        AppSorting.KEY_SIZE -> size to version
        else -> version to size
    }
}
