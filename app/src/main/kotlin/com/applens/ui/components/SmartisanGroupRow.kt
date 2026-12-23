package com.applens.ui.components

import android.graphics.BlurMaskFilter
import android.graphics.Paint
import android.graphics.RectF
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import com.applens.ui.theme.LocalSmartisanDims
import com.applens.ui.theme.LocalSmartisanTokens

/** 组内行的位置：单行 / 组首 / 组中 / 组尾。 */
enum class GroupPosition { SINGLE, TOP, MIDDLE, BOTTOM }

/** 依据索引与总数推导组内位置。 */
fun groupPositionOf(index: Int, count: Int): GroupPosition = when {
    count <= 1 -> GroupPosition.SINGLE
    index <= 0 -> GroupPosition.TOP
    index >= count - 1 -> GroupPosition.BOTTOM
    else -> GroupPosition.MIDDLE
}

// R4 真实模糊阴影参数（对照 list_content_item_single_shadow.9.png 实测：整卡平滑投影、中心 alpha 24/255）：
// 底部向下偏移后以 BlurMaskFilter(NORMAL) 羽化约 10–12dp，外露峰值 ≈6%；顶部极淡 ≈1.5%；两侧不单独画。
private const val SHADOW_BOTTOM_BLUR_DP = 10f   // 模糊半径（σ ≈ 0.577r ≈ 6.3dp）
private const val SHADOW_BOTTOM_SHIFT_DP = 5f   // 形状下移量：让露出段的近端 alpha 更接近峰值
private const val SHADOW_BOTTOM_CLIP_DP = 14f  // 只在卡片底边以下 14dp 内可见（羽化尾 0.6%，≤14dp）
private const val SHADOW_BOTTOM_MAX_ALPHA = 0.08f
private const val SHADOW_TOP_BLUR_DP = 3f
private const val SHADOW_TOP_SHIFT_DP = 1f
private const val SHADOW_TOP_CLIP_DP = 3f
private const val SHADOW_TOP_MAX_ALPHA = 0.022f

/**
 * 锤子音乐式「一组行 = 一张卡片」（R4：真实 BlurMaskFilter 模糊投影；R5：沿圆角贴合）：
 * - 底部（组尾/单行）：完整卡片圆角形状（10dp 圆角）下移 5dp 后以 10dp 半径模糊，
 *   裁剪上边界=0（不向上污染上一行）、下边界=底边+14dp；卡片内部由 clip(shape)+card 背景覆盖，
 *   左右下角外侧沿圆角弧度露出阴影，近端峰值 ≈6%、10dp 处 ≈1.7%、14dp 处 ≈0.6%，无硬边、无平底条带；
 * - 顶部（组首/单行）：完整圆角形状上移 1dp 后以 3dp 半径模糊，仅保留 y<0 的上缘区域，峰值 ≈1.5%（≤2%）；
 * - 组中行不画阴影；API < 28 硬件画布不支持 BlurMaskFilter，直接不画（避免硬边灰条）；
 * - 颜色取 tokens.shadow（仅夹紧 alpha 上限），不硬编码色值；
 * - 组首/组尾 10dp 圆角，中间行直角；0.5dp tokens.border 轮廓（仅外轮廓，不画行间内边）；
 * - 左右距屏 12dp，内容 clip 到圆角（按下变蓝不溢出）。
 */
@Composable
fun SmartisanGroupRow(
    position: GroupPosition,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val tokens = LocalSmartisanTokens.current
    val dims = LocalSmartisanDims.current
    val rounded = dims.CardCorner
    val isTop = position == GroupPosition.TOP || position == GroupPosition.SINGLE
    val isBottom = position == GroupPosition.BOTTOM || position == GroupPosition.SINGLE
    val shape = RoundedCornerShape(
        topStart = if (isTop) rounded else 0.dp,
        topEnd = if (isTop) rounded else 0.dp,
        bottomStart = if (isBottom) rounded else 0.dp,
        bottomEnd = if (isBottom) rounded else 0.dp,
    )

    Box(modifier = modifier.fillMaxWidth().padding(horizontal = dims.CardEdgeMargin)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .drawBehind {
                    drawGroupShadow(position = position, shadow = tokens.shadow, corner = rounded.toPx())
                }
                .clip(shape)
                .background(tokens.card)
                .drawBehind {
                    drawGroupBorder(
                        color = tokens.border,
                        position = position,
                        strokeWidth = dims.CardBorder.toPx(),
                        corner = rounded.toPx(),
                    )
                },
        ) {
            content()
        }
    }
}

/**
 * 真实模糊投影（R5）：用 `BlurMaskFilter(NORMAL)` 绘制**完整圆角卡片形状**（圆角=卡片 10dp）并整体下/上偏移，
 * 只裁剪到卡片外侧方向（底部 y∈[0, h+14dp]、顶部 y∈[-3dp, 0]），圆角外侧（y<h / y>0 的角部缺口）保留阴影，
 * 由卡片背景覆盖内部，阴影沿圆角弧度自然渐隐；横向不裁切让模糊自然溢出、无硬切边。组中行不画。
 */
private fun DrawScope.drawGroupShadow(position: GroupPosition, shadow: Color, corner: Float) {
    if (position == GroupPosition.MIDDLE) return
    // API 26–27 的硬件画布不支持 BlurMaskFilter；不画阴影（保留 0.5dp 轮廓），避免出现硬边灰条。
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return
    val isTop = position == GroupPosition.TOP || position == GroupPosition.SINGLE
    val isBottom = position == GroupPosition.BOTTOM || position == GroupPosition.SINGLE
    val w = size.width
    val h = size.height
    val canvas = drawContext.canvas.nativeCanvas
    if (isBottom) {
        val blur = SHADOW_BOTTOM_BLUR_DP.dp.toPx()
        val shift = SHADOW_BOTTOM_SHIFT_DP.dp.toPx()
        val band = SHADOW_BOTTOM_CLIP_DP.dp.toPx()
        val spill = (SHADOW_BOTTOM_BLUR_DP * 2f).dp.toPx()
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = shadow.copy(alpha = minOf(shadow.alpha, SHADOW_BOTTOM_MAX_ALPHA)).toArgb()
            maskFilter = BlurMaskFilter(blur, BlurMaskFilter.Blur.NORMAL)
        }
        val save = canvas.save()
        // 上边界为 0：只裁掉向上溢出到上一行/上一组的部分，卡片圆角外侧（y<h）的阴影保留，
        // 由随后的 clip(shape)+background(tokens.card) 覆盖卡片内部，阴影沿圆角弧度自然渐隐。
        canvas.clipRect(-spill, 0f, w + spill, h + band)
        canvas.drawRoundRect(RectF(0f, shift, w, h + shift), corner, corner, paint)
        canvas.restoreToCount(save)
    }
    if (isTop) {
        val blur = SHADOW_TOP_BLUR_DP.dp.toPx()
        val shift = SHADOW_TOP_SHIFT_DP.dp.toPx()
        val band = SHADOW_TOP_CLIP_DP.dp.toPx()
        val spill = (SHADOW_TOP_BLUR_DP * 2f).dp.toPx()
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = shadow.copy(alpha = minOf(shadow.alpha, SHADOW_TOP_MAX_ALPHA)).toArgb()
            maskFilter = BlurMaskFilter(blur, BlurMaskFilter.Blur.NORMAL)
        }
        val save = canvas.save()
        // 只保留卡片上缘以上（y<0）的阴影，沿圆角弧度自然收边，不向下溢出到下一行
        canvas.clipRect(-spill, -band, w + spill, 0f)
        canvas.drawRoundRect(RectF(0f, -shift, w, h), corner, corner, paint)
        canvas.restoreToCount(save)
    }
}

/** 只描组外轮廓：圆角端用弧线，行间相邻边不描线。 */
private fun DrawScope.drawGroupBorder(
    color: Color,
    position: GroupPosition,
    strokeWidth: Float,
    corner: Float,
) {
    if (strokeWidth <= 0f) return
    val w = size.width
    val h = size.height
    val half = strokeWidth / 2f
    val r = (corner - half).coerceAtLeast(0f)
    val stroke = Stroke(width = strokeWidth)
    when (position) {
        GroupPosition.SINGLE -> drawRoundRect(
            color = color,
            topLeft = Offset(half, half),
            size = Size(w - strokeWidth, h - strokeWidth),
            cornerRadius = CornerRadius(r),
            style = stroke,
        )
        GroupPosition.TOP -> {
            drawLine(color, Offset(half, h), Offset(half, half + r), strokeWidth)
            drawArc(
                color, 180f, 90f, false,
                topLeft = Offset(half, half), size = Size(r * 2f, r * 2f), style = stroke,
            )
            drawLine(color, Offset(half + r, half), Offset(w - half - r, half), strokeWidth)
            drawArc(
                color, 270f, 90f, false,
                topLeft = Offset(w - half - r * 2f, half), size = Size(r * 2f, r * 2f), style = stroke,
            )
            drawLine(color, Offset(w - half, half + r), Offset(w - half, h), strokeWidth)
        }
        GroupPosition.MIDDLE -> {
            drawLine(color, Offset(half, 0f), Offset(half, h), strokeWidth)
            drawLine(color, Offset(w - half, 0f), Offset(w - half, h), strokeWidth)
        }
        GroupPosition.BOTTOM -> {
            drawLine(color, Offset(half, 0f), Offset(half, h - half - r), strokeWidth)
            drawArc(
                color, 90f, 90f, false,
                topLeft = Offset(half, h - half - r * 2f), size = Size(r * 2f, r * 2f), style = stroke,
            )
            drawLine(color, Offset(half + r, h - half), Offset(w - half - r, h - half), strokeWidth)
            drawArc(
                color, 0f, 90f, false,
                topLeft = Offset(w - half - r * 2f, h - half - r * 2f), size = Size(r * 2f, r * 2f), style = stroke,
            )
            drawLine(color, Offset(w - half, h - half - r), Offset(w - half, 0f), strokeWidth)
        }
    }
}
