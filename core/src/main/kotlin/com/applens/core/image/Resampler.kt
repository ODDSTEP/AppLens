package com.applens.core.image

import com.applens.core.model.ResampleAlgorithm
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.PI

/**
 * 两遍分离式卷积重采样（Lanczos3 / Bicubic Catmull-Rom）。
 * 使用预乘 alpha 累加，避免透明边缘出现黑边；边缘钳制采样；权重表预计算。
 */
object Resampler {

    fun resize(
        src: RgbaImage,
        dstWidth: Int,
        dstHeight: Int,
        algorithm: ResampleAlgorithm = ResampleAlgorithm.LANCZOS3,
    ): RgbaImage {
        require(dstWidth > 0 && dstHeight > 0) { "Target dimensions must be positive" }
        if (src.width == dstWidth && src.height == dstHeight) return src.copy()

        val horizontal = resizePass(src, dstWidth, src.height, algorithm, horizontal = true)
        return if (src.height == dstHeight) horizontal else resizePass(horizontal, dstWidth, dstHeight, algorithm, horizontal = false)
    }

    private fun resizePass(
        src: RgbaImage,
        outWidth: Int,
        outHeight: Int,
        algorithm: ResampleAlgorithm,
        horizontal: Boolean,
    ): RgbaImage {
        val inLen = if (horizontal) src.width else src.height
        val outLen = if (horizontal) outWidth else outHeight
        val scale = inLen.toDouble() / outLen.toDouble()
        val baseSupport = when (algorithm) {
            ResampleAlgorithm.LANCZOS3 -> 3.0
            ResampleAlgorithm.BICUBIC -> 2.0
        }
        // 缩小图像时放大卷积核以抑制混叠
        val support = baseSupport * max(1.0, scale)
        val taps = (ceil(support).toInt() * 2 + 2).coerceAtLeast(4)
        val weights = FloatArray(outLen * taps)
        val starts = IntArray(outLen)

        for (i in 0 until outLen) {
            val center = (i + 0.5) * scale - 0.5
            val start = max(0, floorInt(center - support))
            starts[i] = start
            var sum = 0.0
            for (k in 0 until taps) {
                val x = start + k
                val distance = abs(x - center)
                val w = kernel(distance, support, algorithm)
                weights[i * taps + k] = w.toFloat()
                sum += w
            }
            // 归一化权重，防止明暗漂移
            if (sum != 0.0) {
                val inv = (1.0 / sum).toFloat()
                for (k in 0 until taps) weights[i * taps + k] *= inv
            }
        }

        val out = IntArray(outWidth * outHeight)
        for (y in 0 until outHeight) {
            for (x in 0 until outWidth) {
                val rowOffset = y * outWidth + x
                val (a, r, g, b) = if (horizontal) {
                    convolveHorizontal(src, x, y, taps, starts, weights, inLen)
                } else {
                    convolveVertical(src, x, y, taps, starts, weights, inLen)
                }
                out[rowOffset] = unpremultiply(a, r, g, b)
            }
        }
        return RgbaImage(outWidth, outHeight, out)
    }

    private fun convolveHorizontal(
        src: RgbaImage,
        x: Int,
        y: Int,
        taps: Int,
        starts: IntArray,
        weights: FloatArray,
        inLen: Int,
    ): FloatArray {
        val start = starts[x]
        val base = x * taps
        var a = 0f; var r = 0f; var g = 0f; var b = 0f
        for (k in 0 until taps) {
            val sx = min(start + k, inLen - 1).coerceAtLeast(0)
            val w = weights[base + k]
            if (w == 0f) continue
            val c = src.get(sx, y)
            val sa = RgbaImage.alpha(c) / 255f
            a += w * sa * 255f
            r += w * RgbaImage.red(c) * sa
            g += w * RgbaImage.green(c) * sa
            b += w * RgbaImage.blue(c) * sa
        }
        return floatArrayOf(a, r, g, b)
    }

    private fun convolveVertical(
        src: RgbaImage,
        x: Int,
        y: Int,
        taps: Int,
        starts: IntArray,
        weights: FloatArray,
        inLen: Int,
    ): FloatArray {
        val start = starts[y]
        val base = y * taps
        var a = 0f; var r = 0f; var g = 0f; var b = 0f
        for (k in 0 until taps) {
            val sy = min(start + k, inLen - 1).coerceAtLeast(0)
            val w = weights[base + k]
            if (w == 0f) continue
            val c = src.get(x, sy)
            val sa = RgbaImage.alpha(c) / 255f
            a += w * sa * 255f
            r += w * RgbaImage.red(c) * sa
            g += w * RgbaImage.green(c) * sa
            b += w * RgbaImage.blue(c) * sa
        }
        return floatArrayOf(a, r, g, b)
    }

    private fun unpremultiply(a: Float, r: Float, g: Float, b: Float): Int {
        val outA = RgbaImage.clampByte(a)
        if (outA == 0) return 0
        val scale = 255f / a
        return RgbaImage.argb(
            outA,
            RgbaImage.clampByte(r * scale),
            RgbaImage.clampByte(g * scale),
            RgbaImage.clampByte(b * scale),
        )
    }

    private fun kernel(distance: Double, support: Double, algorithm: ResampleAlgorithm): Double {
        if (distance >= support) return 0.0
        return when (algorithm) {
            ResampleAlgorithm.LANCZOS3 -> {
                val x = distance
                if (x == 0.0) return 1.0
                val pix = PI * x
                (sin(pix) / pix) * (sin(pix / 3.0) / (pix / 3.0))
            }
            ResampleAlgorithm.BICUBIC -> {
                // Catmull-Rom
                val x = distance
                when {
                    x < 1.0 -> 1.5 * x * x * x - 2.5 * x * x + 1.0
                    x < 2.0 -> -0.5 * x * x * x + 2.5 * x * x - 4.0 * x + 2.0
                    else -> 0.0
                }
            }
        }
    }

    private fun floorInt(value: Double): Int {
        val rounded = value.roundToInt()
        return if (rounded.toDouble() > value) rounded - 1 else rounded
    }
}
