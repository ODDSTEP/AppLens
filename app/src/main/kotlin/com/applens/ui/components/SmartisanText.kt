package com.applens.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/** 全局「长文字滚动显示」开关（R7-A）：由设置页写入 DataStore，根层 provide 到组合树。 */
val LocalMarqueeEnabled = staticCompositionLocalOf { true }

/**
 * 全应用统一文本组件（R7-A）：
 * 行为等价于 `BasicText`，但当文本是**单行省略**（maxLines == 1 且溢出为 Ellipsis）且全局
 * [LocalMarqueeEnabled] 打开、且 [marquee] 未被关闭时，改用 `basicMarquee` 滚动显示
 * （`initialDelayMillis = 600 / repeatDelayMillis = 1400（1.7.5 无 maxDelayMillis 参数） / velocity = 40dp / iterations = MAX`），
 * 开关关闭或非单行时回退普通 Ellipsis 省略。
 * 多行正文（帮助/隐私/日志等）调用方传 `marquee = false`，不受开关影响。
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SmartisanText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = TextStyle.Default,
    maxLines: Int = Int.MAX_VALUE,
    softWrap: Boolean = maxLines != 1,
    overflow: TextOverflow = if (maxLines != Int.MAX_VALUE) TextOverflow.Ellipsis else TextOverflow.Clip,
    marquee: Boolean = true,
) {
    val marqueeEnabled = LocalMarqueeEnabled.current
    val useMarquee = marquee && marqueeEnabled && maxLines == 1 && overflow == TextOverflow.Ellipsis
    if (useMarquee) {
        BasicText(
            text = text,
            modifier = modifier.basicMarquee(
                iterations = Int.MAX_VALUE,
                repeatDelayMillis = 1400,
                initialDelayMillis = 600,
                velocity = 40.dp,
            ),
            style = style,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Clip,
        )
    } else {
        BasicText(
            text = text,
            modifier = modifier,
            style = style,
            maxLines = maxLines,
            softWrap = softWrap,
            overflow = overflow,
        )
    }
}
