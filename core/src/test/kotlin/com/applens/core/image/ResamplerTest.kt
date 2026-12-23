package com.applens.core.image

import com.applens.core.model.IconProcessingParams
import com.applens.core.model.OutputFormat
import com.applens.core.model.ResampleAlgorithm
import com.applens.core.model.SurfaceFit
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ResamplerTest {

    @Test
    fun `process outputs exact 512 by 512 with fit center transparent padding`() {
        val src = RgbaImage.fromArgb(200, 100, 0xFFFF0000.toInt())
        val result = IconPipeline.process(src, IconProcessingParams())

        assertEquals(512, result.enhanced.width)
        assertEquals(512, result.enhanced.height)
        assertEquals(512, result.scaled.width)
        assertEquals(512, result.scaled.height)
        // 原图宽高比 2:1 → 缩放后 512×256，上下各透明补齐 128 px
        assertEquals(0, RgbaImage.alpha(result.enhanced.get(256, 0)))
        assertEquals(0, RgbaImage.alpha(result.enhanced.get(256, 127)))
        assertEquals(255, RgbaImage.alpha(result.enhanced.get(256, 256)))
        assertEquals(255, RgbaImage.red(result.enhanced.get(256, 256)))
        assertEquals(0, RgbaImage.alpha(result.enhanced.get(256, 511)))
    }

    @Test
    fun `non square icon is not stretched`() {
        val src = RgbaImage.fromArgb(100, 200)
        // 在源图中绘制居中 50×50 蓝色方块
        for (y in 75 until 125) {
            for (x in 25 until 75) src.set(x, y, 0xFF0000FF.toInt())
        }
        val result = IconPipeline.process(src, IconProcessingParams(unsharpEnabled = false))
        // 缩放比例 512/200 = 2.56，方块应变为 128×128，居中于 512×512
        assertEquals(0xFF0000FF.toInt(), result.enhanced.get(256, 256))
        assertEquals(0xFF0000FF.toInt(), result.enhanced.get(200, 200))
        assertEquals(0xFF0000FF.toInt(), result.enhanced.get(312, 312))
        assertEquals(0, RgbaImage.alpha(result.enhanced.get(180, 256)))
        assertEquals(0, RgbaImage.alpha(result.enhanced.get(332, 256)))
    }

    @Test
    fun `square 512 input still runs enhancement deterministically`() {
        val src = RgbaImage.fromArgb(512, 512, 0xFF336699.toInt())
        for (y in 100 until 400) for (x in 100 until 400) src.set(x, y, 0xFFFFFFFF.toInt())
        val a = IconPipeline.process(src, IconProcessingParams(unsharpEnabled = true))
        val b = IconPipeline.process(src, IconProcessingParams(unsharpEnabled = true))
        assertEquals(512, a.enhanced.width)
        assertEquals(512, a.enhanced.height)
        assertTrue(a.enhanced.pixels.contentEquals(b.enhanced.pixels))
    }

    @Test
    fun `lanczos3 and bicubic produce different but valid 512 output`() {
        val src = RgbaImage.fromArgb(32, 32, 0xFF000000.toInt())
        for (y in 8 until 24) for (x in 8 until 24) src.set(x, y, 0xFFFFFFFF.toInt())
        val lanczos = Resampler.resize(src, 512, 512, ResampleAlgorithm.LANCZOS3)
        val bicubic = Resampler.resize(src, 512, 512, ResampleAlgorithm.BICUBIC)
        assertEquals(512, lanczos.width)
        assertEquals(512, bicubic.height)
        assertTrue(!lanczos.pixels.contentEquals(bicubic.pixels))
    }

    @Test
    fun `fit center white fills transparent padding for jpeg`() {
        val src = RgbaImage.fromArgb(128, 64, 0xFF00FF00.toInt())
        val fitted = SquareFit.fit(src, 512, SurfaceFit.FIT_CENTER_WHITE)
        assertEquals(0xFFFFFFFF.toInt(), fitted.get(256, 0))
        assertEquals(0xFF00FF00.toInt(), fitted.get(256, 256))
    }

    @Test
    fun `upscale performance baseline stays under three seconds`() {
        val src = RgbaImage.fromArgb(48, 48, 0xFF4A90E2.toInt())
        val start = System.currentTimeMillis()
        val result = IconPipeline.process(src, IconProcessingParams(format = OutputFormat.PNG))
        val elapsed = System.currentTimeMillis() - start
        assertEquals(512, result.enhanced.width)
        assertTrue(elapsed < 3000L, "48x48 -> 512x512 took ${elapsed}ms")
    }
}
