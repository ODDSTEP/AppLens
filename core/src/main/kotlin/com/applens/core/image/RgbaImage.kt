package com.applens.core.image

import com.applens.core.error.AppError
import kotlin.math.roundToInt

/** 裁剪矩形（左上闭、右下开）。 */
data class IntRect(val left: Int, val top: Int, val right: Int, val bottom: Int) {
    val width: Int get() = (right - left).coerceAtLeast(0)
    val height: Int get() = (bottom - top).coerceAtLeast(0)
}

/**
 * ARGB_8888 图像中间表示（0xAARRGGBB），全链路像素格式统一。
 * 所有操作均在副本上进行，不修改输入图像。
 */
class RgbaImage(val width: Int, val height: Int, val pixels: IntArray) {

    init {
        require(width > 0 && height > 0) { "RgbaImage dimensions must be positive" }
        require(pixels.size == width * height) { "Pixel array size must equal width * height" }
    }

    /** 边界安全读取；越界返回全透明黑。 */
    fun get(x: Int, y: Int): Int =
        if (x in 0 until width && y in 0 until height) pixels[y * width + x] else 0

    /** 边界安全写入；越界忽略。 */
    fun set(x: Int, y: Int, color: Int) {
        if (x in 0 until width && y in 0 until height) {
            pixels[y * width + x] = color
        }
    }

    fun copy(): RgbaImage = RgbaImage(width, height, pixels.copyOf())

    fun crop(rect: IntRect): RgbaImage {
        val clamped = IntRect(
            rect.left.coerceIn(0, width),
            rect.top.coerceIn(0, height),
            rect.right.coerceIn(0, width),
            rect.bottom.coerceIn(0, height),
        )
        if (clamped.width <= 0 || clamped.height <= 0) {
            throw AppError.ImageDecode("裁剪区域为空")
        }
        val out = IntArray(clamped.width * clamped.height)
        for (y in 0 until clamped.height) {
            val srcStart = (clamped.top + y) * width + clamped.left
            System.arraycopy(pixels, srcStart, out, y * clamped.width, clamped.width)
        }
        return RgbaImage(clamped.width, clamped.height, out)
    }

    /** 将本图按 alpha 合成到 [bg] 之上，返回新图像。 */
    fun compositeOver(bg: RgbaImage): RgbaImage {
        if (bg.width != width || bg.height != height) {
            throw AppError.ImageDecode("合成尺寸不一致")
        }
        val out = IntArray(pixels.size)
        for (i in pixels.indices) {
            out[i] = blendOver(pixels[i], bg.pixels[i])
        }
        return RgbaImage(width, height, out)
    }

    /** 与纯色背景合成（用于 JPEG 填白）。 */
    fun compositeOverColor(bgArgb: Int): RgbaImage {
        val out = IntArray(pixels.size)
        for (i in pixels.indices) {
            out[i] = blendOver(pixels[i], bgArgb)
        }
        return RgbaImage(width, height, out)
    }

    companion object {
        fun fromArgb(width: Int, height: Int, argb: Int = 0): RgbaImage {
            require(width > 0 && height > 0) { "RgbaImage dimensions must be positive" }
            val pixels = IntArray(width * height)
            if (argb != 0) pixels.fill(argb)
            return RgbaImage(width, height, pixels)
        }

        fun fromArgb(width: Int, height: Int, pixels: IntArray): RgbaImage =
            RgbaImage(width, height, pixels.copyOf())

        fun alpha(color: Int): Int = (color ushr 24) and 0xFF

        fun red(color: Int): Int = (color ushr 16) and 0xFF

        fun green(color: Int): Int = (color ushr 8) and 0xFF

        fun blue(color: Int): Int = color and 0xFF

        fun argb(a: Int, r: Int, g: Int, b: Int): Int =
            ((a and 0xFF) shl 24) or ((r and 0xFF) shl 16) or ((g and 0xFF) shl 8) or (b and 0xFF)

        fun clampByte(value: Int): Int = value.coerceIn(0, 255)

        /** 四舍五入后钳制到 0..255；NaN → 0，-Inf → 0，+Inf → 255。 */
        fun clampByte(value: Float): Int = if (value.isNaN()) 0 else value.roundToInt().coerceIn(0, 255)

        /** 标准 source-over 合成。 */
        fun blendOver(src: Int, dst: Int): Int {
            val sa = alpha(src)
            if (sa == 0) return dst
            if (sa == 255) return src or 0xFF000000.toInt()
            val da = alpha(dst)
            val outA = sa + (da * (255 - sa) + 127) / 255
            if (outA == 0) return 0
            val sr = red(src) * sa
            val sg = green(src) * sa
            val sb = blue(src) * sa
            val dr = red(dst) * da * (255 - sa)
            val dg = green(dst) * da * (255 - sa)
            val db = blue(dst) * da * (255 - sa)
            return argb(
                outA,
                (sr + dr + outA / 2) / outA,
                (sg + dg + outA / 2) / outA,
                (sb + db + outA / 2) / outA,
            )
        }
    }
}
