package com.applens.core.model

import com.applens.core.image.RgbaImage

enum class OutputFormat(val mime: String, val ext: String) {
    PNG("image/png", "png"),
    WEBP("image/webp", "webp"),
    JPEG("image/jpeg", "jpg"),
    ICO("image/x-icon", "ico"),
    SVG("image/svg+xml", "svg"),
    TXT("text/plain", "txt"), // 应用信息文本导出（REQ-014）
}

enum class ResampleAlgorithm { LANCZOS3, BICUBIC }

enum class SurfaceFit { FIT_CENTER_TRANSPARENT, FIT_CENTER_WHITE }

enum class EnhancerMode { LOCAL_LANCZOS_USM, AI_NCNN }

enum class AdaptiveLayer { FOREGROUND, BACKGROUND, COMPOSITE }

enum class ExportTarget { GALLERY, DOWNLOADS, SHARE, SAF }

/** 图标处理参数；默认 512×512 + Lanczos3 + USM。 */
data class IconProcessingParams(
    val algorithm: ResampleAlgorithm = ResampleAlgorithm.LANCZOS3,
    val targetSize: Int = 512,
    val fit: SurfaceFit = SurfaceFit.FIT_CENTER_TRANSPARENT,
    val unsharpEnabled: Boolean = true,
    val usmAmount: Float = 0.65f,
    val usmRadius: Float = 1.2f,
    val format: OutputFormat = OutputFormat.PNG,
    val jpegQuality: Int = 92,
    val layer: AdaptiveLayer = AdaptiveLayer.COMPOSITE,
    val enhancer: EnhancerMode = EnhancerMode.LOCAL_LANCZOS_USM,
)

/** 保留原图 / 适配缩放 / 增强三个阶段快照供对比与重置。 */
data class IconProcessingResult(
    val original: RgbaImage,
    val scaled: RgbaImage,
    val enhanced: RgbaImage,
    val meta: IconMeta,
    val durationMs: Long,
    val warning: FieldValue<String>,
)

/** 矢量描摹参数（Q6 固定默认阈值，UI 可调）。 */
data class SvgTraceParams(
    val maxColors: Int = 8,
    val threshold: Int = 128,
    val minRegionPixels: Int = 16,
    val simplifyEpsilon: Float = 1.2f,
    val timeoutMs: Int = 10_000,
)

data class SvgTraceResult(
    val svgText: String,
    val pathCount: Int,
    val colorCount: Int,
    val durationMs: Long,
)

data class ExportRequest(
    val fileName: String,
    val format: OutputFormat,
    val bytes: ByteArray,
    val target: ExportTarget,
)

data class ExportResult(
    val displayName: String,
    val uri: String,
    val byteCount: Long,
    val format: OutputFormat,
)

/** 自适应图标分层结果。 */
data class AdaptiveIconLayers(
    val foreground: FieldValue<RgbaImage>,
    val background: FieldValue<RgbaImage>,
    val composite: FieldValue<RgbaImage>,
    val sourceType: IconSourceType,
)
