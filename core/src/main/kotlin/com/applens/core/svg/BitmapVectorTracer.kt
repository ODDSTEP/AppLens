package com.applens.core.svg

import com.applens.core.error.AppError
import com.applens.core.format.SvgPath
import com.applens.core.format.SvgSerializer
import com.applens.core.image.RgbaImage
import com.applens.core.model.SvgTraceParams
import com.applens.core.model.SvgTraceResult
import java.util.Locale

/**
 * 位图转 SVG 四阶段总编排：量化 → 轮廓 → RDP/贝塞尔 → 序列化。
 * 协作式超时（默认 10s）与协程取消检查，超出即抛出 [AppError.Cancelled] / [AppError.EncodeFailed]。
 */
object BitmapVectorTracer {

    fun trace(
        image: RgbaImage,
        params: SvgTraceParams = SvgTraceParams(),
        cancellationCheck: (() -> Boolean)? = null,
    ): SvgTraceResult {
        val startNs = System.nanoTime()
        if (image.width <= 0 || image.height <= 0 || image.pixels.isEmpty()) {
            throw AppError.ImageDecode("源位图为空，无法转换 SVG")
        }
        val timeoutNs = params.timeoutMs.coerceAtLeast(1000).toLong() * 1_000_000L
        fun checkDeadline() {
            if (cancellationCheck?.invoke() == true) throw AppError.Cancelled()
            if (System.nanoTime() - startNs > timeoutNs) throw AppError.EncodeFailed(AppError.SVG_TIMEOUT_MESSAGE)
        }

        checkDeadline()
        // 阶段 1：中位切分量化
        val paletteResult = ColorQuantizer.quantize(image, params.maxColors, params.threshold)
        if (paletteResult.palette.isEmpty()) {
            throw AppError.ImageDecode("源位图为空或全透明，无法转换 SVG")
        }
        checkDeadline()

        val paths = mutableListOf<SvgPath>()
        val order = paletteResult.colorCounts.indices.sortedByDescending { paletteResult.colorCounts[it] }
        var colorCount = 0

        for (colorIndex in order) {
            checkDeadline()
            if (paletteResult.colorCounts[colorIndex] <= 0) continue
            colorCount++
            val mask = BooleanArray(image.pixels.size)
            for (i in paletteResult.indices.indices) {
                if (paletteResult.indices[i] == colorIndex) mask[i] = true
            }
            val color = paletteResult.palette[colorIndex]
            val fill = String.format(
                Locale.US, "#%02X%02X%02X",
                RgbaImage.red(color), RgbaImage.green(color), RgbaImage.blue(color)
            )
            val opacity = RgbaImage.alpha(color) / 255f
            // 阶段 2：Moore 邻域轮廓提取
            val contours = ContourTracer.traceMask(
                mask, image.width, image.height, params.minRegionPixels.coerceAtLeast(1)
            )
            for (contour in contours) {
                checkDeadline()
                // 阶段 3：RDP 简化 + 二次贝塞尔拟合
                paths.add(PathSimplifier.toSvgPath(contour, params.simplifyEpsilon, fill, opacity))
            }
        }

        checkDeadline()
        // 阶段 4：SVG 文档序列化
        val svgText = SvgSerializer.serialize(paths, image.width, image.height)
        return SvgTraceResult(
            svgText = svgText,
            pathCount = paths.size,
            colorCount = colorCount,
            durationMs = (System.nanoTime() - startNs) / 1_000_000L,
        )
    }
}
