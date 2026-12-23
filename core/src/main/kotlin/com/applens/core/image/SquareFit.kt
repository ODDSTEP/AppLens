package com.applens.core.image

import com.applens.core.model.ResampleAlgorithm
import com.applens.core.model.SurfaceFit
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * 长边适配 512（保持宽高比）+ 居中透明补齐；不裁切、不拉伸。
 * 输出恒为 size×size；FIT_CENTER_WHITE 用于 JPEG 填白。
 */
object SquareFit {

    fun fit(
        src: RgbaImage,
        size: Int,
        fit: SurfaceFit = SurfaceFit.FIT_CENTER_TRANSPARENT,
        algorithm: ResampleAlgorithm = ResampleAlgorithm.LANCZOS3,
    ): RgbaImage {
        require(size > 0) { "Target size must be positive" }
        val scale = minOf(size.toDouble() / src.width, size.toDouble() / src.height)
        val innerW = max(1, (src.width * scale).roundToInt()).coerceAtMost(size)
        val innerH = max(1, (src.height * scale).roundToInt()).coerceAtMost(size)
        val resized = Resampler.resize(src, innerW, innerH, algorithm)
        val background = if (fit == SurfaceFit.FIT_CENTER_WHITE) 0xFFFFFFFF.toInt() else 0
        val canvas = RgbaImage.fromArgb(size, size, background)
        val offsetX = (size - innerW) / 2
        val offsetY = (size - innerH) / 2
        for (y in 0 until innerH) {
            for (x in 0 until innerW) {
                val c = resized.get(x, y)
                if (RgbaImage.alpha(c) == 0) continue
                val dst = background == 0 || RgbaImage.alpha(c) == 255
                canvas.set(offsetX + x, offsetY + y, if (dst) c else RgbaImage.blendOver(c, background))
            }
        }
        return canvas
    }
}
