package com.applens.core.format

import com.applens.core.error.AppError
import com.applens.core.image.RgbaImage
import java.io.ByteArrayOutputStream
import java.util.zip.CRC32
import java.util.zip.Deflater

/** 纯 Kotlin RGBA8 PNG 编码器（IHDR / IDAT / IEND + CRC32 + zlib Deflater）。 */
object PngEncoder {

    private val SIGNATURE = byteArrayOf(
        0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A
    )

    fun encode(image: RgbaImage): ByteArray {
        if (image.width <= 0 || image.height <= 0) {
            throw AppError.EncodeFailed("PNG 编码失败：图像尺寸无效")
        }
        val out = ByteArrayOutputStream()
        out.write(SIGNATURE)
        writeChunk(out, "IHDR", buildIhdr(image.width, image.height))
        val raw = buildScanlines(image)
        val compressed = zlibCompress(raw)
        writeChunk(out, "IDAT", compressed)
        writeChunk(out, "IEND", ByteArray(0))
        return out.toByteArray()
    }

    private fun buildIhdr(width: Int, height: Int): ByteArray {
        val data = ByteArray(13)
        writeIntBE(data, 0, width)
        writeIntBE(data, 4, height)
        data[8] = 8 // bit depth
        data[9] = 6 // color type RGBA
        data[10] = 0 // compression method
        data[11] = 0 // filter method
        data[12] = 0 // interlace method
        return data
    }

    private fun buildScanlines(image: RgbaImage): ByteArray {
        val stride = image.width * 4
        val raw = ByteArray((stride + 1) * image.height)
        var pos = 0
        for (y in 0 until image.height) {
            raw[pos++] = 0 // filter type None
            val rowStart = y * image.width
            for (x in 0 until image.width) {
                val c = image.pixels[rowStart + x]
                raw[pos++] = ((c ushr 16) and 0xFF).toByte()
                raw[pos++] = ((c ushr 8) and 0xFF).toByte()
                raw[pos++] = (c and 0xFF).toByte()
                raw[pos++] = ((c ushr 24) and 0xFF).toByte()
            }
        }
        return raw
    }

    private fun zlibCompress(data: ByteArray): ByteArray {
        val deflater = Deflater(Deflater.DEFAULT_COMPRESSION)
        return try {
            deflater.setInput(data)
            deflater.finish()
            val buffer = ByteArray(8192)
            val out = ByteArrayOutputStream()
            while (!deflater.finished()) {
                val count = deflater.deflate(buffer)
                if (count <= 0) break
                out.write(buffer, 0, count)
            }
            out.toByteArray()
        } finally {
            deflater.end()
        }
    }

    private fun writeChunk(out: ByteArrayOutputStream, type: String, data: ByteArray) {
        writeIntBE(out, data.size)
        val typeBytes = type.toCharArray().map { it.code.toByte() }.toByteArray()
        out.write(typeBytes)
        out.write(data)
        val crc = CRC32()
        crc.update(typeBytes)
        crc.update(data)
        writeIntBE(out, crc.value.toInt())
    }

    private fun writeIntBE(out: ByteArrayOutputStream, value: Int) {
        out.write((value ushr 24) and 0xFF)
        out.write((value ushr 16) and 0xFF)
        out.write((value ushr 8) and 0xFF)
        out.write(value and 0xFF)
    }

    private fun writeIntBE(target: ByteArray, offset: Int, value: Int) {
        target[offset] = ((value ushr 24) and 0xFF).toByte()
        target[offset + 1] = ((value ushr 16) and 0xFF).toByte()
        target[offset + 2] = ((value ushr 8) and 0xFF).toByte()
        target[offset + 3] = (value and 0xFF).toByte()
    }
}
