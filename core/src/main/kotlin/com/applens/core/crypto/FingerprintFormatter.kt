package com.applens.core.crypto

import com.applens.core.model.FieldReasons
import com.applens.core.model.FieldValue
import com.applens.core.model.SignerCertificate
import java.security.MessageDigest

/** 不依赖 X509Certificate 的证书等价数据接口，由 Android 侧 SignatureDataSource 填充。 */
data class CertificateLike(
    val encoded: ByteArray,
    val owner: String = "",
    val subject: String = "",
    val serialNumber: String = "",
    val sigAlgName: String = "",
    val notBefore: String = "",
    val notAfter: String = "",
    val publicKeyAlgorithm: String = "",
    val publicKeyBits: Int = 0,
)

/** 证书指纹与文本格式化（纯 JVM 可测）。 */
object FingerprintFormatter {

    private val HEX = "0123456789abcdef".toCharArray()

    fun formatHex(bytes: ByteArray): String {
        val sb = StringBuilder(bytes.size * 2)
        for (b in bytes) {
            val v = b.toInt() and 0xFF
            sb.append(HEX[v ushr 4]).append(HEX[v and 0x0F])
        }
        return sb.toString()
    }

    fun formatColon(bytes: ByteArray): String =
        formatHex(bytes).uppercase().chunked(2).joinToString(":")

    fun formatCertificate(cert: CertificateLike, index: Int = 1): SignerCertificate {
        val publicKey = if (cert.publicKeyAlgorithm.isNotBlank() && cert.publicKeyBits > 0) {
            FieldValue.Available("${cert.publicKeyAlgorithm} ${cert.publicKeyBits} bit")
        } else {
            FieldValue.Unavailable(FieldReasons.SYSTEM_NOT_PROVIDED)
        }
        return SignerCertificate(
            index = index,
            md5 = digestHex(cert.encoded, "MD5"),
            sha1 = digestHex(cert.encoded, "SHA-1"),
            sha256 = digestHex(cert.encoded, "SHA-256"),
            owner = cert.owner,
            subject = cert.subject,
            serialNumber = cert.serialNumber,
            sigAlgName = cert.sigAlgName,
            notBefore = cert.notBefore,
            notAfter = cert.notAfter,
            publicKeyInfo = publicKey,
        )
    }

    private fun digestHex(input: ByteArray, algorithm: String): String =
        formatHex(MessageDigest.getInstance(algorithm).digest(input))
}
