package com.applens.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.applens.ui.theme.LocalSmartisanDims
import com.applens.ui.theme.LocalSmartisanTokens

data class BottomTabItem(val label: String, val icon: SmartisanIconKind)

/**
 * 真沉浸顶栏（R3 结构，照 SmartisanTitleBar）：
 * Column 背景与状态栏同色 → 状态栏区域 Spacer → 50dp 内容行（左右 6dp、标题绝对居中 20sp Bold）→ 0.5dp 分隔线。
 * 本组件自身不画阴影；R7-B 起由 AppLensNavHost 根层 Canvas 在顶栏底边下叠 14dp 阴影覆盖层，
 * 剖面取自锤子音乐 9-patch 实测（BarShadowProfile：贴边 34/255≈13.3% → t=0.2 为 14/255≈5.5%
 * → 远端 0，非线性；非占位、不拦截触摸）。
 */
@Composable
fun SmartisanTopBar(
    title: String,
    onToggleTheme: () -> Unit,
    onHelp: () -> Unit,
    modifier: Modifier = Modifier,
    isDark: Boolean = false,
    onBack: (() -> Unit)? = null,
    onAction: (() -> Unit)? = null,
    actionIcon: SmartisanIconKind = SmartisanIconKind.SHARE,
    actionTooltip: String? = null,
    themeTooltip: String? = null,
    helpTooltip: String? = null,
    backTooltip: String? = null,
) {
    val tokens = LocalSmartisanTokens.current
    val dims = LocalSmartisanDims.current
    Column(modifier = modifier.fillMaxWidth().background(tokens.titleBar)) {
        Spacer(Modifier.fillMaxWidth().windowInsetsTopHeight(WindowInsets.statusBars))
        Box(
            modifier = Modifier.fillMaxWidth().height(dims.TopBarHeight),
            contentAlignment = Alignment.Center,
        ) {
            SmartisanText(
                text = title,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 88.dp),
                style = TextStyle(
                    fontSize = dims.TopBarTitleSize,
                    fontFamily = FontFamily.SansSerif,
                    fontWeight = FontWeight.Bold,
                    color = tokens.titleText,
                    textAlign = TextAlign.Center,
                ),
            )
            Row(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = dims.TopBarEdgeMargin),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (onBack != null) {
                    SmartisanIconButton(
                        kind = SmartisanIconKind.BACK,
                        tooltip = backTooltip,
                        onClick = onBack,
                        modifier = Modifier.size(dims.TopBarIconButton),
                        iconSize = dims.TopBarIconSize,
                    )
                } else {
                    SmartisanIconButton(
                        kind = if (isDark) SmartisanIconKind.SUN else SmartisanIconKind.MOON,
                        tooltip = themeTooltip,
                        onClick = onToggleTheme,
                        modifier = Modifier.size(dims.TopBarIconButton),
                        iconSize = dims.TopBarIconSize,
                    )
                }
            }
            Row(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = dims.TopBarEdgeMargin),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (onAction != null) {
                    SmartisanIconButton(
                        kind = actionIcon,
                        tooltip = actionTooltip,
                        onClick = onAction,
                        modifier = Modifier.size(dims.TopBarIconButton),
                        iconSize = dims.TopBarIconSize,
                    )
                }
                SmartisanIconButton(
                    kind = SmartisanIconKind.HELP,
                    tooltip = helpTooltip,
                    onClick = onHelp,
                    modifier = Modifier.size(dims.TopBarIconButton),
                    // R7-A：问号圆环在 24dp 下视觉偏大，缩至 22dp 与月亮/返回等光学大小一致
                    iconSize = dims.TopBarHelpIconSize,
                )
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(dims.BarDivider)
                .background(tokens.divider),
        )
    }
}

/**
 * 真沉浸底栏：0.5dp 顶部分隔线 + 61dp Tab 行 + 导航栏区域 Spacer（与 bar 同色延伸）。
 * Tab 图标 26dp、文字 11sp；选中 accent，未选中 #999999（夜间 token 对应色）。
 * 本组件自身不画阴影；R7-B 起底栏阴影由 AppLensNavHost 根层 Canvas 在底栏顶边向上叠 14dp 覆盖层，
 * 与顶栏同一份 9-patch 实测剖面（贴栏处最深 34/255，向上渐隐到 0）。
 */
@Composable
fun SmartisanBottomBar(
    tabs: List<BottomTabItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalSmartisanTokens.current
    val dims = LocalSmartisanDims.current
    Column(modifier = modifier.fillMaxWidth().background(tokens.bar)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(dims.BarDivider)
                .background(tokens.divider),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(dims.BottomBarHeight),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            tabs.forEachIndexed { index, tab ->
                val source = remember { MutableInteractionSource() }
                val pressed by source.collectIsPressedAsState()
                val selected = index == selectedIndex
                val color = if (selected) tokens.accent else tokens.tabInactive
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .height(dims.BottomBarHeight)
                        .scale(if (pressed) 0.94f else 1f)
                        .background(if (pressed) tokens.accentSoft else Color.Transparent)
                        .clickable(interactionSource = source, indication = null) { onSelect(index) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    SmartisanIcon(kind = tab.icon, tint = color, modifier = Modifier.size(dims.TabIcon))
                    Spacer(Modifier.height(2.dp))
                    SmartisanText(
                        text = tab.label,
                        style = TextStyle(fontSize = dims.TabText, color = color),
                    )
                }
            }
        }
        Spacer(Modifier.fillMaxWidth().windowInsetsBottomHeight(WindowInsets.navigationBars))
    }
}
