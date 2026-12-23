package com.applens.core.format

import com.applens.core.error.AppError

/**
 * ICO 封装：ICONDIR(6B) + ICONDIRENTRY(16B) + PNG 帧。
 * 文件头固定 00 00 01 00；尺寸 256 及以上按规范记为 0。
 */
object IcoEncoder {

    private const val HEADER_SIZE = 6
    private const val ENTRY_SIZE = 16

    fun encodePngFrame(png: ByteArray, width: Int, height: Int): ByteArray {
        if (png.isEmpty() || width <= 0 || height <= 0) {
            throw AppError.EncodeFailed("ICO 编码失败：PNG 帧或尺寸无效")
        }
        val out = ByteArray(HEADER_SIZE + ENTRY_SIZE + png.size)
        // ICONDIR: reserved=0, type=1 (icon), count=1
        out[2] = 1
        out[4] = 1

        val entry = HEADER_SIZE
        out[entry] = icoDimension(width)
        out[entry + 1] = icoDimension(height)
        out[entry + 2] = 0 // color count
        out[entry + 3] = 0 // reserved
        out[entry + 4] = 1 // color planes
        out[entry + 5] = 0
        out[entry + 6] = 32 // bits per pixel
        out[entry + 7] = 0
        writeIntLE(out, entry + 8, png.size)
        writeIntLE(out, entry + 12, HEADER_SIZE + ENTRY_SIZE)

        System.arraycopy(png, 0, out, HEADER_SIZE + ENTRY_SIZE, png.size)
        return out
    }

    private fun icoDimension(value: Int): Byte = if (value >= 256) 0 else value.toByte()

    private fun writeIntLE(target: ByteArray, offset: Int, value: Int) {
        target[offset] = (value and 0xFF).toByte()
        target[offset + 1] = ((value ushr 8) and 0xFF).toByte()
        target[offset + 2] = ((value ushr 16) and 0xFF).toByte()
        target[offset + 3] = ((value ushr 24) and 0xFF).toByte()
    }
}
