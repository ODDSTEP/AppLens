package com.applens.core.svg

import com.applens.core.error.AppError
import com.applens.core.image.RgbaImage
import com.applens.core.model.SvgTraceParams
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class BitmapVectorTracerTest {

    @Test
    fun `flat two color icon produces valid svg with matching color count`() {
        val image = RgbaImage.fromArgb(64, 64, 0xFF0000FF.toInt())
        for (y in 16 until 48) for (x in 16 until 48) image.set(x, y, 0xFFFF0000.toInt())
        val result = BitmapVectorTracer.trace(
            image,
            SvgTraceParams(maxColors = 2, threshold = 64, minRegionPixels = 16, simplifyEpsilon = 0.5f),
        )
        assertTrue(result.svgText.startsWith("<?xml"))
        assertTrue(result.svgText.contains("<svg xmlns=\"http://www.w3.org/2000/svg\""))
        assertTrue(result.svgText.contains("viewBox=\"0 0 64 64\""))
        assertTrue(result.svgText.contains("<path d=\"M"))
        assertTrue(result.svgText.contains("Q") && result.svgText.contains("Z"))
        assertTrue(result.svgText.trimEnd().endsWith("</svg>"))
        assertEquals(2, result.colorCount)
        assertTrue(result.pathCount >= 2)
        assertTrue(result.svgText.contains("#FF0000"))
        assertTrue(result.svgText.contains("#0000FF"))
    }

    @Test
    fun `ring with hole yields extra inner contour`() {
        val image = RgbaImage.fromArgb(64, 64, 0xFF0000FF.toInt())
        for (y in 8 until 56) for (x in 8 until 56) image.set(x, y, 0xFFFF0000.toInt())
        for (y in 20 until 44) for (x in 20 until 44) image.set(x, y, 0xFF0000FF.toInt())
        val result = BitmapVectorTracer.trace(
            image,
            SvgTraceParams(maxColors = 2, threshold = 64, minRegionPixels = 16, simplifyEpsilon = 0.6f),
        )
        // 蓝色外背景 + 红色圆环外轮廓 + 蓝色内圆（按面积降序叠加绘制）
        assertTrue(result.pathCount >= 3, "pathCount=${result.pathCount}")
        assertTrue(result.svgText.contains("#FF0000") && result.svgText.contains("#0000FF"))
    }

    @Test
    fun `noise smaller than minRegionPixels is filtered`() {
        val image = RgbaImage.fromArgb(64, 64, 0xFF000000.toInt())
        image.set(10, 10, 0xFFFF0000.toInt()) // 单像素噪点
        for (y in 24 until 40) for (x in 24 until 40) image.set(x, y, 0xFFFF0000.toInt())
        val result = BitmapVectorTracer.trace(
            image,
            SvgTraceParams(maxColors = 2, minRegionPixels = 16, simplifyEpsilon = 0.5f),
        )
        assertEquals(2, result.pathCount)
    }

    @Test
    fun `cooperative cancellation stops tracing`() {
        val image = RgbaImage.fromArgb(128, 128, 0xFF123456.toInt())
        var calls = 0
        assertThrows(AppError.Cancelled::class.java) {
            BitmapVectorTracer.trace(image, SvgTraceParams(maxColors = 4)) {
                calls++
                calls > 0
            }
        }
    }

    @Test
    fun `empty source is rejected`() {
        val image = RgbaImage.fromArgb(8, 8, 0)
        assertThrows(AppError.ImageDecode::class.java) { BitmapVectorTracer.trace(image) }
    }
}
