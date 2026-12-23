package com.applens.core.image

import com.applens.core.error.AppError
import com.applens.core.format.IcoEncoder
import com.applens.core.format.PngEncoder
import com.applens.core.model.FieldReasons
import com.applens.core.model.FieldValue
import com.applens.core.model.HonestCopy
import com.applens.core.model.IconMeta
import com.applens.core.model.IconProcessingParams
import com.applens.core.model.IconProcessingResult
import com.applens.core.model.IconSourceType
import com.applens.core.model.OutputFormat
import com.applens.core.model.SurfaceFit
import com.applens.core.svg.BitmapVectorTracer

/** 无状态图标处理流水线：适配 → 重采样 → USM 增强 → 编码。 */
object IconPipeline {

    fun process(
        input: RgbaImage,
        params: IconProcessingParams = IconProcessingParams(),
        sourceMeta: IconMeta? = null,
    ): IconProcessingResult {
        val startNs = System.nanoTime()
        val size = params.targetSize.coerceIn(16, 2048)
        val fit = if (params.format == OutputFormat.JPEG) SurfaceFit.FIT_CENTER_WHITE else params.fit
        // 阶段 1：长边适配 + 居中补齐，输出方形
        val scaled = SquareFit.fit(input, size, fit, params.algorithm)
        // 阶段 2：Lanczos3 / Bicubic 高清放大（尺寸相同时直接返回副本）
        val resized = Resampler.resize(scaled, size, size, params.algorithm)
        // 阶段 3：智能超分增强（USM）
        val enhanced = if (params.unsharpEnabled) {
            UnsharpMask.sharpen(resized, params.usmAmount, params.usmRadius)
        } else {
            resized
        }
        val warning = when (params.format) {
            OutputFormat.JPEG -> FieldValue.Available(HonestCopy.JPEG_NOTICE)
            OutputFormat.SVG -> FieldValue.Available(HonestCopy.SVG_BOUNDARY)
            else -> FieldValue.Unavailable("无附加提示")
        }
        val meta = sourceMeta ?: IconMeta(
            originalWidth = input.width,
            originalHeight = input.height,
            density = FieldValue.Unavailable(FieldReasons.SYSTEM_NOT_PROVIDED),
            sourceType = IconSourceType.NORMAL,
        )
        return IconProcessingResult(
            original = input,
            scaled = scaled,
            enhanced = enhanced,
            meta = meta,
            durationMs = (System.nanoTime() - startNs) / 1_000_000L,
            warning = warning,
        )
    }

    /** 纯 Kotlin 编码：PNG / ICO / SVG；WebP 与 JPEG 由 Android Bitmap.compress 处理。 */
    fun encode(image: RgbaImage, format: OutputFormat, quality: Int = 92): ByteArray {
        // quality 对 PNG/ICO/SVG 无意义；WebP/JPEG 由平台编码器按 quality 压缩
        return when (format) {
            OutputFormat.PNG -> PngEncoder.encode(image)
            OutputFormat.ICO -> {
                val png = PngEncoder.encode(image)
                IcoEncoder.encodePngFrame(png, image.width, image.height)
            }
            OutputFormat.SVG -> BitmapVectorTracer.trace(image).svgText.toByteArray(Charsets.UTF_8)
            OutputFormat.WEBP, OutputFormat.JPEG -> throw AppError.EncodeFailed(
                "WebP/JPEG 需通过 Android Bitmap.compress 编码"
            )
            OutputFormat.TXT -> throw AppError.EncodeFailed("TXT 由平台文本导出处理")
        }
    }
}
