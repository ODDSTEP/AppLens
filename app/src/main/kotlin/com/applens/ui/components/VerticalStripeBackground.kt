package com.applens.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.dp
import com.applens.ui.theme.LocalSmartisanTokens

/** 空白区竖向纹理底纹：周期 16/3 dp，宽度比 7:1:7:1。 */
@Composable
fun Modifier.verticalStripeBackground(): Modifier {
    val tokens = LocalSmartisanTokens.current
    return drawBehind {
        val widths = floatArrayOf(7f / 3f, 1f / 3f, 7f / 3f, 1f / 3f)
            .map { it.dp.toPx() }
        var x = 0f
        var index = 0
        while (x < size.width) {
            val w = widths[index % 4]
            val color = tokens.stripeColors[index % 4]
            drawRect(
                color = color,
                topLeft = Offset(x, 0f),
                size = Size(minOf(w, size.width - x), size.height),
            )
            x += w
            index++
        }
    }
}
