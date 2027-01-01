package com.applens.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.applens.ui.theme.LocalSmartisanDims
import com.applens.ui.theme.LocalSmartisanTokens

/**
 * 居中说明弹窗（R7-A，照锤子音乐 NewEngineRiskDialog 样式）：
 * Dialog 默认宽 + 系统 dim；24dp 圆角卡片；padding 24×22；标题 17sp Bold；正文 13sp（由调用方给行高 21sp）；
 * 正文区可滚动（最大 360dp）；底部右对齐文字按钮 15sp Medium（次按钮灰、主按钮主题色）；点外部/返回关闭。
 */
@Composable
fun SmartisanCenterDialog(
    visible: Boolean,
    title: String,
    onDismiss: () -> Unit,
    primaryText: String,
    /** 主按钮动作（默认等同 onDismiss，如「知道了」）；「下载并安装 / 立即安装」等可单独指定。 */
    onPrimary: () -> Unit = onDismiss,
    secondaryText: String? = null,
    onSecondary: (() -> Unit)? = null,
    /** 1.2.7：主按钮可禁用（如安装确认弹窗的加载/失败态），禁用时置灰不可点；默认 true 既有调用零回归。 */
    primaryEnabled: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    if (!visible) return
    val tokens = LocalSmartisanTokens.current
    val dims = LocalSmartisanDims.current
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(dismissOnBackPress = true, dismissOnClickOutside = true),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(dims.CenterDialogCorner))
                .background(tokens.card)
                .padding(horizontal = dims.CenterDialogPaddingH, vertical = dims.CenterDialogPaddingV),
        ) {
            SmartisanText(
                text = title,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                style = TextStyle(
                    fontSize = dims.CenterDialogTitleSize,
                    fontWeight = FontWeight.Bold,
                    color = tokens.textEmphasis,
                ),
            )
            Spacer(Modifier.height(14.dp))
            Column(
                modifier = Modifier
                    .heightIn(max = dims.CenterDialogMaxBodyHeight)
                    .verticalScroll(rememberScrollState()),
                content = content,
            )
            Spacer(Modifier.height(18.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (secondaryText != null && onSecondary != null) {
                    SmartisanText(
                        text = secondaryText,
                        modifier = Modifier
                            .clip(RoundedCornerShape(dims.ButtonCorner))
                            .clickable { onSecondary() }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        style = TextStyle(
                            fontSize = dims.CenterDialogButtonSize,
                            fontWeight = FontWeight.Medium,
                            color = tokens.textSecondary,
                        ),
                    )
                    Spacer(Modifier.width(6.dp))
                }
                SmartisanText(
                    text = primaryText,
                    modifier = Modifier
                        .clip(RoundedCornerShape(dims.ButtonCorner))
                        .clickable(enabled = primaryEnabled) { onPrimary() }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    style = TextStyle(
                        fontSize = dims.CenterDialogButtonSize,
                        fontWeight = FontWeight.Medium,
                        color = if (primaryEnabled) tokens.accent else tokens.textDisabled,
                    ),
                )
            }
        }
    }
}
