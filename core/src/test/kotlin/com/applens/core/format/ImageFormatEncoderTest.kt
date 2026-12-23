package com.applens.core.format

import com.applens.core.error.AppError
import com.applens.core.image.IconPipeline
import com.applens.core.image.RgbaImage
import com.applens.core.model.IconProcessingParams
import com.applens.core.model.OutputFormat
import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ImageFormatEncoderTest {

    @Test
    fun `png has valid signature and IHDR 512 by 512`() {
        val image = IconPipeline.process(RgbaImage.fromArgb(64, 64, 0xFF112233.toInt())).enhanced
        val png = PngEncoder.encode(image)
        assertArrayEquals(
            byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A),
            png.copyOfRange(0, 8),
        )
        assertEquals("IHDR", String(png, 12, 4, Charsets.US_ASCII))
        assertEquals(512, intBE(png, 16))
        assertEquals(512, intBE(png, 20))
        assertEquals(8, png[24].toInt())
        assertEquals(6, png[25].toInt())
        assertEquals("IEND", String(png, png.size - 8, 4, Charsets.US_ASCII))
    }

    @Test
    fun `ico has header 00 00 01 00 and embedded png frame`() {
        val image = IconPipeline.process(RgbaImage.fromArgb(64, 64, 0xFF445566.toInt())).enhanced
        val png = PngEncoder.encode(image)
        val ico = IcoEncoder.encodePngFrame(png, 512, 512)
        assertEquals(0, ico[0].toInt())
        assertEquals(0, ico[1].toInt())
        assertEquals(1, ico[2].toInt())
        assertEquals(0, ico[3].toInt())
        assertEquals(1, ico[4].toInt())
        assertEquals(0, ico[5].toInt())
        assertEquals(0, ico[6].toInt()) // 512 记为 0
        assertEquals(0, ico[7].toInt())
        assertEquals(32, ico[12].toInt())
        assertEquals(png.size, intLE(ico, 14))
        assertEquals(22, intLE(ico, 18))
        assertArrayEquals(png, ico.copyOfRange(22, ico.size))
    }

    @Test
    fun `pipeline encode supports png ico svg and rejects platform formats`() {
        val image = RgbaImage.fromArgb(32, 32, 0xFF0000FF.toInt())
        assertTrue(IconPipeline.encode(image, OutputFormat.PNG).isNotEmpty())
        assertEquals(0x00010000, intLE(IconPipeline.encode(image, OutputFormat.ICO), 0))
        val svg = String(IconPipeline.encode(image, OutputFormat.SVG), Charsets.UTF_8)
        assertTrue(svg.contains("<svg") && svg.contains("<path"))
        assertThrows(AppError.EncodeFailed::class.java) { IconPipeline.encode(image, OutputFormat.JPEG) }
        assertThrows(AppError.EncodeFailed::class.java) { IconPipeline.encode(image, OutputFormat.WEBP) }
    }

    @Test
    fun `params format jpeg emits honest warning`() {
        val result = IconPipeline.process(
            RgbaImage.fromArgb(64, 64, 0x800000FF.toInt()),
            IconProcessingParams(format = OutputFormat.JPEG),
        )
        when (val warning = result.warning) {
            is com.applens.core.model.FieldValue.Available ->
                assertTrue(warning.value.contains("JPEG"))
            is com.applens.core.model.FieldValue.Unavailable ->
                throw AssertionError("Expected JPEG transparency warning")
        }
    }

    private fun intBE(data: ByteArray, offset: Int): Int =
        ((data[offset].toInt() and 0xFF) shl 24) or
            ((data[offset + 1].toInt() and 0xFF) shl 16) or
            ((data[offset + 2].toInt() and 0xFF) shl 8) or
            (data[offset + 3].toInt() and 0xFF)

    private fun intLE(data: ByteArray, offset: Int): Int =
        (data[offset].toInt() and 0xFF) or
            ((data[offset + 1].toInt() and 0xFF) shl 8) or
            ((data[offset + 2].toInt() and 0xFF) shl 16) or
            ((data[offset + 3].toInt() and 0xFF) shl 24)
}
