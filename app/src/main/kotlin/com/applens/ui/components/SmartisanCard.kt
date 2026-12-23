package com.applens.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * 单张独立卡片：等同 [SmartisanGroupRow] 的 SINGLE 位置，
 * 只有上下阴影与 10dp 圆角，不再使用四周九宫格阴影；优先用 [SmartisanGroupRow] 表达一组行。
 */
@Composable
fun SmartisanCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    SmartisanGroupRow(position = GroupPosition.SINGLE, modifier = modifier) {
        Column(modifier = Modifier.fillMaxWidth(), content = content)
    }
}
