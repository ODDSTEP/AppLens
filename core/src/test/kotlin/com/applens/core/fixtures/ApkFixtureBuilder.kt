package com.applens.core.fixtures

import java.io.File
import java.nio.charset.StandardCharsets
import java.nio.file.Files

/** 合成 ZIP / APK Signing Block 测试夹具，供 JVM 单元测试精确校验 v1/v2/v3/v3.1。 */
object ApkFixtureBuilder {

    private val MAGIC = "APK Sig Block 42".toByteArray(StandardCharsets.US_ASCII)

    fun build(
        entries: List<String> = listOf("META-INF/CERT.SF", "META-INF/CERT.RSA", "AndroidManifest.xml"),
        signingBlockIds: List<Int> = emptyList(),
    ): File {
        val file = Files.createTempFile("applens-fixture-", ".apk").toFile()
        file.deleteOnExit()
        val out = java.io.ByteArrayOutputStream()
        val cd = java.io.ByteArrayOutputStream()
        var offset = 0L

        for (name in entries) {
            val nameBytes = name.toByteArray(StandardCharsets.UTF_8)
            val data = ("payload:" + name).toByteArray(StandardCharsets.UTF_8)
            val local = ByteArray(30)
            writeIntLE(local, 0, 0x04034b50)
            writeShortLE(local, 4, 20)
            writeShortLE(local, 6, 0)
            writeShortLE(local, 8, 0) // stored
            writeIntLE(local, 14, crc32(data))
            writeIntLE(local, 18, data.size)
            writeIntLE(local, 22, data.size)
            writeShortLE(local, 26, nameBytes.size)
            out.write(local)
            out.write(nameBytes)
            out.write(data)

            val entry = ByteArray(46)
            writeIntLE(entry, 0, 0x02014b50)
            writeShortLE(entry, 4, 20)
            writeShortLE(entry, 6, 20)
            writeShortLE(entry, 10, 0)
            writeIntLE(entry, 16, crc32(data))
            writeIntLE(entry, 20, data.size)
            writeIntLE(entry, 24, data.size)
            writeShortLE(entry, 28, nameBytes.size)
            writeIntLE(entry, 42, offset.toInt())
            cd.write(entry)
            cd.write(nameBytes)
            offset += local.size + nameBytes.size + data.size
        }

        val signingBlock = buildSigningBlock(signingBlockIds)
        out.write(signingBlock)
        val cdOffset = offset + signingBlock.size
        val cdBytes = cd.toByteArray()
        out.write(cdBytes)

        val eocd = ByteArray(22)
        writeIntLE(eocd, 0, 0x06054b50)
        writeShortLE(eocd, 8, entries.size)
        writeShortLE(eocd, 10, entries.size)
        writeIntLE(eocd, 12, cdBytes.size)
        writeIntLE(eocd, 16, cdOffset.toInt())
        out.write(eocd)

        file.writeBytes(out.toByteArray())
        return file
    }

    private fun buildSigningBlock(ids: List<Int>): ByteArray {
        if (ids.isEmpty()) return ByteArray(0)
        val pairs = java.io.ByteArrayOutputStream()
        for (id in ids) {
            val value = ByteArray(24) { (it xor (id ushr (8 * (it % 4)))).toByte() }
            val pairLen = 4L + value.size
            pairs.write(longLE(pairLen))
            pairs.write(intLE(id))
            pairs.write(value)
        }
        val pairsBytes = pairs.toByteArray()
        val blockSize = pairsBytes.size + 24L
        val block = java.io.ByteArrayOutputStream()
        block.write(longLE(blockSize))
        block.write(pairsBytes)
        block.write(longLE(blockSize))
        block.write(MAGIC)
        return block.toByteArray()
    }

    private fun crc32(data: ByteArray): Int {
        val crc = java.util.zip.CRC32()
        crc.update(data)
        return crc.value.toInt()
    }

    private fun writeShortLE(target: ByteArray, offset: Int, value: Int) {
        target[offset] = (value and 0xFF).toByte()
        target[offset + 1] = ((value ushr 8) and 0xFF).toByte()
    }

    private fun writeIntLE(target: ByteArray, offset: Int, value: Int) {
        target[offset] = (value and 0xFF).toByte()
        target[offset + 1] = ((value ushr 8) and 0xFF).toByte()
        target[offset + 2] = ((value ushr 16) and 0xFF).toByte()
        target[offset + 3] = ((value ushr 24) and 0xFF).toByte()
    }

    private fun intLE(value: Int): ByteArray = ByteArray(4).also { writeIntLE(it, 0, value) }

    private fun longLE(value: Long): ByteArray = ByteArray(8).also { target ->
        for (i in 0 until 8) target[i] = ((value ushr (8 * i)) and 0xFF).toByte()
    }
}
