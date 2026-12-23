package com.applens.data.repository

import com.applens.core.error.AppError
import com.applens.core.image.IconPipeline
import com.applens.core.image.RgbaImage
import com.applens.core.model.AdaptiveIconLayers
import com.applens.core.model.FieldValue
import com.applens.core.model.IconMeta
import com.applens.core.model.IconProcessingParams
import com.applens.core.model.IconProcessingResult
import com.applens.core.model.OutputFormat
import com.applens.core.model.SvgTraceParams
import com.applens.core.model.SvgTraceResult
import com.applens.data.bridge.BitmapBridge
import com.applens.data.source.IconExtractor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

interface IconWorkbenchRepository {
    suspend fun extract(packageName: String, apkPath: String? = null): FieldValue<RgbaImage>
    suspend fun extractMeta(packageName: String, apkPath: String? = null): FieldValue<IconMeta>
    suspend fun extractLayers(packageName: String, apkPath: String? = null): AdaptiveIconLayers
    suspend fun process(
        input: RgbaImage,
        params: IconProcessingParams,
        sourceMeta: IconMeta? = null,
    ): IconProcessingResult
    suspend fun encode(image: RgbaImage, format: OutputFormat, quality: Int): ByteArray
    suspend fun traceSvg(image: RgbaImage, params: SvgTraceParams, isActive: () -> Boolean): SvgTraceResult
}

/** 串联图标提取 → 512×512 放大 → USM 增强 → 编码 → SVG 描摹。 */
class AndroidIconWorkbenchRepository(
    private val iconExtractor: IconExtractor,
) : IconWorkbenchRepository {

    override suspend fun extract(packageName: String, apkPath: String?): FieldValue<RgbaImage> =
        withContext(Dispatchers.IO) { iconExtractor.extract(packageName, apkPath) }

    override suspend fun extractMeta(packageName: String, apkPath: String?): FieldValue<IconMeta> =
        withContext(Dispatchers.IO) { iconExtractor.extractMeta(packageName, apkPath) }

    override suspend fun extractLayers(packageName: String, apkPath: String?): AdaptiveIconLayers =
        withContext(Dispatchers.IO) { iconExtractor.extractLayers(packageName, apkPath) }

    override suspend fun process(
        input: RgbaImage,
        params: IconProcessingParams,
        sourceMeta: IconMeta?,
    ): IconProcessingResult = withContext(Dispatchers.Default) {
        try {
            IconPipeline.process(input, params, sourceMeta)
        } catch (oom: OutOfMemoryError) {
            throw AppError.OutOfMemory()
        }
    }

    override suspend fun encode(image: RgbaImage, format: OutputFormat, quality: Int): ByteArray =
        withContext(Dispatchers.Default) {
            try {
                BitmapBridge.compress(image, format, quality)
            } catch (oom: OutOfMemoryError) {
                throw AppError.OutOfMemory()
            }
        }

    override suspend fun traceSvg(
        image: RgbaImage,
        params: SvgTraceParams,
        isActive: () -> Boolean,
    ): SvgTraceResult = withContext(Dispatchers.Default) {
        try {
            com.applens.core.svg.BitmapVectorTracer.trace(image, params, isActive)
        } catch (oom: OutOfMemoryError) {
            throw AppError.OutOfMemory()
        }
    }
}
