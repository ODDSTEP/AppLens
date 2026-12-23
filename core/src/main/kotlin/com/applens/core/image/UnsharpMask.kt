package com.applens.core.image

import kotlin.math.ceil
import kotlin.math.exp
import kotlin.math.sqrt

/**
 * 可分离高斯模糊 + 非锐化掩模（USM）：out = clamp(src + amount * (src - blur))。
 * 在预乘 alpha 空间执行以避免透明边缘光晕；参数化强度与半径。
 */
object UnsharpMask {

    fun sharpen(src: RgbaImage, amount: Float = 0.65f, radius: Float = 1.2f): RgbaImage {
        if (amount <= 0f) return src.copy()
        val sigma = radius.coerceIn(0.3f, 6f).toDouble()
        val kernelRadius = maxOf(1, ceil(3.0 * sigma).toInt())
        val kernel = gaussianKernel(sigma, kernelRadius)
        val blurred = separableGaussian(src, kernel, kernelRadius)

        val out = IntArray(src.pixels.size)
        val gain = amount.coerceIn(0f, 3f)
        for (i in src.pixels.indices) {
            val s = src.pixels[i]
            val b = blurred[i]
            val sa = RgbaImage.alpha(s) / 255f
            val ba = RgbaImage.alpha(b) / 255f
            val outA = RgbaImage.alpha(s)
            val outR = RgbaImage.red(s).toFloat() * sa + gain * (RgbaImage.red(s).toFloat() * sa - RgbaImage.red(b).toFloat() * ba)
            val outG = RgbaImage.green(s).toFloat() * sa + gain * (RgbaImage.green(s).toFloat() * sa - RgbaImage.green(b).toFloat() * ba)
            val outB = RgbaImage.blue(s).toFloat() * sa + gain * (RgbaImage.blue(s).toFloat() * sa - RgbaImage.blue(b).toFloat() * ba)
            if (outA == 0) {
                out[i] = 0
            } else {
                val inv = 255f / outA
                out[i] = RgbaImage.argb(
                    outA,
                    RgbaImage.clampByte(outR * inv),
                    RgbaImage.clampByte(outG * inv),
                    RgbaImage.clampByte(outB * inv),
                )
            }
        }
        return RgbaImage(src.width, src.height, out)
    }

    private fun separableGaussian(src: RgbaImage, kernel: FloatArray, radius: Int): IntArray {
        val preR = FloatArray(src.pixels.size)
        val preG = FloatArray(src.pixels.size)
        val preB = FloatArray(src.pixels.size)
        val preA = FloatArray(src.pixels.size)

        for (y in 0 until src.height) {
            for (x in 0 until src.width) {
                val c = src.get(x, y)
                val sa = RgbaImage.alpha(c) / 255f
                val i = y * src.width + x
                preA[i] = RgbaImage.alpha(c).toFloat()
                preR[i] = RgbaImage.red(c) * sa
                preG[i] = RgbaImage.green(c) * sa
                preB[i] = RgbaImage.blue(c) * sa
            }
        }

        val tmpA = FloatArray(preA.size)
        val tmpR = FloatArray(preR.size)
        val tmpG = FloatArray(preG.size)
        val tmpB = FloatArray(preB.size)
        convolve(preA, tmpA, src.width, src.height, kernel, radius, horizontal = true)
        convolve(preR, tmpR, src.width, src.height, kernel, radius, horizontal = true)
        convolve(preG, tmpG, src.width, src.height, kernel, radius, horizontal = true)
        convolve(preB, tmpB, src.width, src.height, kernel, radius, horizontal = true)

        val outA = FloatArray(preA.size)
        val outR = FloatArray(preR.size)
        val outG = FloatArray(preG.size)
        val outB = FloatArray(preB.size)
        convolve(tmpA, outA, src.width, src.height, kernel, radius, horizontal = false)
        convolve(tmpR, outR, src.width, src.height, kernel, radius, horizontal = false)
        convolve(tmpG, outG, src.width, src.height, kernel, radius, horizontal = false)
        convolve(tmpB, outB, src.width, src.height, kernel, radius, horizontal = false)

        val out = IntArray(src.pixels.size)
        for (i in out.indices) {
            val a = RgbaImage.clampByte(outA[i])
            out[i] = if (a == 0) 0 else {
                val scale = 255f / outA[i].coerceAtLeast(1f)
                RgbaImage.argb(a, RgbaImage.clampByte(outR[i] * scale), RgbaImage.clampByte(outG[i] * scale), RgbaImage.clampByte(outB[i] * scale))
            }
        }
        return out
    }

    private fun convolve(
        src: FloatArray,
        dst: FloatArray,
        width: Int,
        height: Int,
        kernel: FloatArray,
        radius: Int,
        horizontal: Boolean,
    ) {
        val len = if (horizontal) width else height
        for (y in 0 until height) {
            for (x in 0 until width) {
                val center = if (horizontal) x else y
                var sum = 0f
                var k = -radius
                while (k <= radius) {
                    val idx = (center + k).coerceIn(0, len - 1)
                    val sampleIndex = if (horizontal) y * width + idx else idx * width + x
                    sum += src[sampleIndex] * kernel[k + radius]
                    k++
                }
                dst[y * width + x] = sum
            }
        }
    }

    private fun gaussianKernel(sigma: Double, radius: Int): FloatArray {
        val size = radius * 2 + 1
        val kernel = FloatArray(size)
        val denom = 2.0 * sigma * sigma
        var sum = 0.0
        for (i in 0 until size) {
            val x = (i - radius).toDouble()
            val v = exp(-(x * x) / denom) / (sqrt(2.0 * PI) * sigma)
            kernel[i] = v.toFloat()
            sum += v
        }
        for (i in 0 until size) kernel[i] = (kernel[i] / sum).toFloat()
        return kernel
    }

    private const val PI = Math.PI
}
