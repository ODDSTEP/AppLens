package com.applens.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.applens.R
import com.applens.ui.theme.LocalSmartisanDims
import com.applens.ui.theme.LocalSmartisanTokens

/**
 * 锤子风格搜索框（R3：高 36dp、10dp 圆角、无阴影；左侧放大镜，右侧清除按钮）。
 * 应用列表页与工作台应用选择器共用。
 */
@Composable
fun SmartisanSearchField(
    value: String,
    placeholder: String,
    onValueChange: (String) -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalSmartisanTokens.current
    val dims = LocalSmartisanDims.current
    val shape = RoundedCornerShape(dims.SearchCorner)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = dims.CardEdgeMargin)
            .height(dims.SearchHeight)
            .clip(shape)
            .background(tokens.card)
            .border(dims.CardBorder, tokens.border, shape),
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SmartisanIcon(
                kind = SmartisanIconKind.SEARCH,
                tint = tokens.textTertiary,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(6.dp))
            Box(modifier = Modifier.weight(1f)) {
                if (value.isEmpty()) {
                    SmartisanText(
                        text = placeholder,
                        style = TextStyle(fontSize = 14.sp, color = tokens.textDisabled),
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    textStyle = TextStyle(fontSize = 14.sp, color = tokens.textPrimary),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text, imeAction = ImeAction.Search),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (value.isNotEmpty()) {
                SmartisanIconButton(
                    kind = SmartisanIconKind.CLOSE,
                    tooltip = stringResource(R.string.tooltip_clear),
                    onClick = onClear,
                )
            }
        }
    }
}
