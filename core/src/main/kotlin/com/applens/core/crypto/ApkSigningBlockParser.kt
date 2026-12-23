package com.applens.core.crypto

import com.applens.core.model.FieldReasons
import com.applens.core.model.FieldValue
import com.applens.core.model.SignatureScheme
import com.applens.core.model.SignatureSchemeResult
import java.io.File
import java.io.RandomAccessFile
import java.nio.charset.StandardCharsets
import java.util.Locale

/**
 * 精确解析 APK 签名方案（不做证书特征猜测）：
 * EOCD → ZIP64（可选）→ Central Directory（v1: META-INF 下的 .SF 与 .RSA/.DSA/.EC）
 * → APK Signing Block（尾部魔数 "APK Sig Block 42"，ID 0x7109871a=v2、
 * 0xf05368c0=v3、0x1b93ad61=v3.1）。
 */
object ApkSigningBlockParser {

    private const val EOCD_SIG = 0x06054b50
    private const val ZIP64_LOCATOR_SIG = 0x07064b50
    private const val ZIP64_EOCD_SIG = 0x06064b50
    private const val CD_ENTRY_SIG = 0x02014b50
    private const val V2_ID = 0x7109871a
    private val V3_ID = 0xf05368c0L.toInt()
    private const val V3_1_ID = 0x1b93ad61
    private const val TAIL_READ_LIMIT = 65_557
    private const val MAX_CD_BYTES = 64L * 1024 * 1024
    private const val MAX_BLOCK_BYTES = 32L * 1024 * 1024
    private val MAGIC = "APK Sig Block 42".toByteArray(StandardCharsets.US_ASCII)

    fun detect(file: File): SignatureSchemeResult {
        if (!file.isFile || file.length() < 22L) return unreadable()
        return try {
            RandomAccessFile(file, "r").use { raf -> parse(raf) }
        } catch (_: Exception) {
            unreadable()
        }
    }

    private fun parse(raf: RandomAccessFile): SignatureSchemeResult {
        val fileLength = raf.length()
        val tailLen = minOf(fileLength, TAIL_READ_LIMIT.toLong()).toInt()
        val tail = ByteArray(tailLen)
        raf.seek(fileLength - tailLen)
        raf.readFully(tail)

        val eocd = findEocd(tail) ?: return unreadable()
        var cdSize = uint32(tail, eocd + 12)
        var cdOffset = uint32(tail, eocd + 16)

        if (cdSize == 0xFFFFFFFFL || cdOffset == 0xFFFFFFFFL) {
            val locator = eocd - 20
            if (locator < 0 || int32(tail, locator) != ZIP64_LOCATOR_SIG) return unreadable()
            val zip64Offset = int64(tail, locator + 8)
            if (zip64Offset < 0 || zip64Offset + 56 > fileLength) return unreadable()
            val record = ByteArray(56)
            raf.seek(zip64Offset)
            raf.readFully(record)
            if (int32(record, 0) != ZIP64_EOCD_SIG) return unreadable()
            cdSize = int64(record, 40)
            cdOffset = int64(record, 48)
        }

        if (cdOffset < 0 || cdSize < 0 || cdOffset > fileLength || cdOffset + cdSize > fileLength) {
            return unreadable()
        }

        val detected = LinkedHashSet<SignatureScheme>()
        val evidence = LinkedHashMap<SignatureScheme, String>()
        val v1Evidence = readCentralDirectory(raf, cdOffset, cdSize)
        if (v1Evidence != null) {
            detected.add(SignatureScheme.V1)
            evidence[SignatureScheme.V1] = v1Evidence
        }

        val blockEvidence = readSigningBlock(raf, cdOffset)
        for ((scheme, text) in blockEvidence) {
            detected.add(scheme)
            evidence[scheme] = text
        }

        return SignatureSchemeResult(
            detected = detected,
            evidence = evidence,
            unreadableReason = FieldValue.Available("已读取 APK 签名块"),
        )
    }

    private fun findEocd(tail: ByteArray): Int? {
        for (i in tail.size - 22 downTo 0) {
            if (int32(tail, i) != EOCD_SIG) continue
            val commentLen = uint16(tail, i + 20)
            if (i + 22 + commentLen <= tail.size) return i
        }
        return null
    }

    /** 扫描 Central Directory 文件名，判定 v1 JAR 签名证据。 */
    private fun readCentralDirectory(raf: RandomAccessFile, cdOffset: Long, cdSize: Long): String? {
        if (cdSize <= 0 || cdSize > MAX_CD_BYTES) return null
        val data = ByteArray(cdSize.toInt())
        raf.seek(cdOffset)
        raf.readFully(data)
        var pos = 0
        var hasSf = false
        var hasSignatureBlock = false
        val sfNames = mutableListOf<String>()
        val sigNames = mutableListOf<String>()
        while (pos + 46 <= data.size) {
            if (int32(data, pos) != CD_ENTRY_SIG) break
            val nameLen = uint16(data, pos + 28)
            val extraLen = uint16(data, pos + 30)
            val commentLen = uint16(data, pos + 32)
            if (pos + 46 + nameLen > data.size) break
            val name = String(data, pos + 46, nameLen, StandardCharsets.UTF_8)
            val upper = name.uppercase(Locale.ROOT)
            if (upper.startsWith("META-INF/") && upper.indexOf('/', 9) < 0) {
                if (upper.endsWith(".SF")) {
                    hasSf = true
                    sfNames.add(name)
                } else if (upper.endsWith(".RSA") || upper.endsWith(".DSA") || upper.endsWith(".EC")) {
                    hasSignatureBlock = true
                    sigNames.add(name)
                }
            }
            pos += 46 + nameLen + extraLen + commentLen
        }
        return if (hasSf && hasSignatureBlock) {
            "Central Directory: ${sfNames.first()} + ${sigNames.first()}"
        } else null
    }

    /** 读取 APK Signing Block 中的 ID-value 对，返回 v2/v3/v3.1 证据。 */
    private fun readSigningBlock(
        raf: RandomAccessFile,
        cdOffset: Long,
    ): Map<SignatureScheme, String> {
        if (cdOffset < 40L) return emptyMap()
        val footer = ByteArray(24)
        raf.seek(cdOffset - 24L)
        raf.readFully(footer)
        if (!footer.copyOfRange(8, 24).contentEquals(MAGIC)) return emptyMap()

        val blockSize = int64(footer, 0)
        // 尾部 size + magic 共 24 字节；首部 8 字节 size 不计入 blockSize
        val pairsLength = blockSize - 24L
        if (pairsLength <= 0 || pairsLength > MAX_BLOCK_BYTES) return emptyMap()
        // size 字段不含首部 8 字节，含 pairs + 8 字节尾部 size + 16 字节魔数
        val pairsStart = cdOffset - blockSize
        if (pairsStart < 0) return emptyMap()

        val pairs = ByteArray(pairsLength.toInt())
        raf.seek(pairsStart)
        raf.readFully(pairs)

        val evidence = LinkedHashMap<SignatureScheme, String>()
        var offset = 0
        while (offset + 8 <= pairs.size) {
            val pairLength = int64(pairs, offset)
            if (pairLength < 4L || offset + 8L + pairLength > pairs.size) break
            val id = int32(pairs, offset + 8)
            val valueLength = pairLength - 4
            val scheme = when (id) {
                V2_ID -> SignatureScheme.V2
                V3_ID -> SignatureScheme.V3
                V3_1_ID -> SignatureScheme.V3_1
                else -> null
            }
            if (scheme != null) {
                val existing = evidence[scheme]
                val entry = String.format(Locale.US, "0x%08x (%d B)", id, valueLength)
                evidence[scheme] = if (existing == null) entry else "$existing, $entry"
            }
            offset = (offset + 8L + pairLength).toInt()
        }
        return evidence
    }

    private fun unreadable(): SignatureSchemeResult = SignatureSchemeResult(
        detected = emptySet(),
        evidence = emptyMap(),
        unreadableReason = FieldValue.Unavailable(FieldReasons.APK_UNREADABLE),
    )

    private fun uint16(buf: ByteArray, offset: Int): Int =
        (buf[offset].toInt() and 0xFF) or ((buf[offset + 1].toInt() and 0xFF) shl 8)

    private fun int32(buf: ByteArray, offset: Int): Int =
        (buf[offset].toInt() and 0xFF) or
            ((buf[offset + 1].toInt() and 0xFF) shl 8) or
            ((buf[offset + 2].toInt() and 0xFF) shl 16) or
            ((buf[offset + 3].toInt() and 0xFF) shl 24)

    private fun uint32(buf: ByteArray, offset: Int): Long =
        int32(buf, offset).toLong() and 0xFFFFFFFFL

    private fun int64(buf: ByteArray, offset: Int): Long =
        (uint32(buf, offset)) or (uint32(buf, offset + 4) shl 32)
}
