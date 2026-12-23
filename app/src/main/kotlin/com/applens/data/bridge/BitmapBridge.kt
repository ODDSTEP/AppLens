package com.applens.data.bridge

import android.graphics.Bitmap
import com.applens.core.error.AppError
import com.applens.core.format.IcoEncoder
import com.applens.core.format.PngEncoder
import com.applens.core.image.RgbaImage
import com.applens.core.model.OutputFormat
import com.applens.core.svg.BitmapVectorTracer
import java.io.ByteArrayOutputStream

/** Bitmap ↔ RgbaImage 桥接与 Android 原生格式编码（WebP / JPEG）。 */
object BitmapBridge {

    fun toRgbaImage(bitmap: Bitmap): RgbaImage {
        val argb = if (bitmap.config == Bitmap.Config.ARGB_8888) {
            bitmap
        } else {
            bitmap.copy(Bitmap.Config.ARGB_8888, false)
        }
        val pixels = IntArray(argb.width * argb.height)
        argb.getPixels(pixels, 0, argb.width, 0, 0, argb.width, argb.height)
        return RgbaImage.fromArgb(argb.width, argb.height, pixels)
    }

    fun toBitmap(image: RgbaImage): Bitmap =
        Bitmap.createBitmap(image.width, image.height, Bitmap.Config.ARGB_8888).apply {
            setPixels(image.pixels, 0, image.width, 0, 0, image.width, image.height)
        }

    /** 统一编码入口：PNG/ICO/SVG 走 :core，WebP/JPEG 走 Bitmap.compress。 */
    fun compress(image: RgbaImage, format: OutputFormat, quality: Int = 92): ByteArray = when (format) {
        OutputFormat.PNG -> PngEncoder.encode(image)
        OutputFormat.ICO -> IcoEncoder.encodePngFrame(PngEncoder.encode(image), image.width, image.height)
        OutputFormat.SVG -> BitmapVectorTracer.trace(image).svgText.toByteArray(Charsets.UTF_8)
        OutputFormat.TXT -> image.toString().toByteArray(Charsets.UTF_8)
        OutputFormat.WEBP, OutputFormat.JPEG -> {
            val source = if (format == OutputFormat.JPEG) {
                image.compositeOverColor(0xFFFFFFFF.toInt())
            } else {
                image
            }
            val bitmap = toBitmap(source)
            val stream = ByteArrayOutputStream()
            val androidFormat = if (format == OutputFormat.JPEG) Bitmap.CompressFormat.JPEG else Bitmap.CompressFormat.WEBP
            val ok = bitmap.compress(androidFormat, quality.coerceIn(0, 100), stream)
            bitmap.recycle()
            if (!ok) throw AppError.EncodeFailed("${format.name} 编码失败")
            stream.toByteArray()
        }
    }
}
