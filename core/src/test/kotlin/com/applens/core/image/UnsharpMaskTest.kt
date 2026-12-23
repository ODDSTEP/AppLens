package com.applens.core.image

import com.applens.core.model.IconProcessingParams
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class UnsharpMaskTest {

    private fun edgeImage(): RgbaImage {
        val img = RgbaImage.fromArgb(64, 64, 0xFF101010.toInt())
        for (y in 16 until 48) for (x in 16 until 48) img.set(x, y, 0xFFF0F0F0.toInt())
        return img
    }

    @Test
    fun `amount change produces different pixels`() {
        val src = edgeImage()
        val soft = UnsharpMask.sharpen(src, amount = 0.1f, radius = 1.2f)
        val strong = UnsharpMask.sharpen(src, amount = 1.5f, radius = 1.2f)
        assertEquals(src.width, strong.width)
        assertEquals(src.height, strong.height)
        assertFalse(soft.pixels.contentEquals(strong.pixels))
        // 边缘附近对比度应增强
        assertTrue(RgbaImage.red(strong.get(15, 32)) <= RgbaImage.red(src.get(15, 32)))
    }

    @Test
    fun `sharpen is deterministic and keeps transparency`() {
        val src = edgeImage()
        src.set(0, 0, 0x00000000)
        val a = UnsharpMask.sharpen(src, 0.65f, 1.2f)
        val b = UnsharpMask.sharpen(src, 0.65f, 1.2f)
        assertTrue(a.pixels.contentEquals(b.pixels))
        assertEquals(0, RgbaImage.alpha(a.get(0, 0)))
    }

    @Test
    fun `pipeline with different usm amount changes output`() {
        val src = edgeImage()
        val low = IconPipeline.process(src, IconProcessingParams(usmAmount = 0.1f))
        val high = IconPipeline.process(src, IconProcessingParams(usmAmount = 1.2f))
        assertFalse(low.enhanced.pixels.contentEquals(high.enhanced.pixels))
    }

    @Test
    fun `disabled enhancement returns copy of scaled image`() {
        val src = edgeImage()
        val result = IconPipeline.process(src, IconProcessingParams(unsharpEnabled = false))
        assertTrue(result.scaled.pixels.contentEquals(result.enhanced.pixels))
    }
}
