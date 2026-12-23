package com.applens.ui.components

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import com.applens.ui.theme.LocalSmartisanDims
import com.applens.ui.theme.LocalSmartisanTokens

/** 13.5sp 加粗静态灰字分组标题：无展开三角、不折叠。 */
@Composable
fun SmartisanSectionTitle(
    text: String,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalSmartisanTokens.current
    val dims = LocalSmartisanDims.current
    SmartisanText(
        text = text,
        modifier = modifier.padding(
            start = dims.SectionTitleStart,
            top = dims.SectionTitleTop,
            bottom = dims.SectionTitleBottom,
        ),
        style = TextStyle(
            fontSize = dims.SectionTitleSize,
            fontWeight = FontWeight.Bold,
            color = tokens.sectionText,
        ),
    )
}
