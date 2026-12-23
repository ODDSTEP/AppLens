package com.applens.data.source

import android.content.Context
import android.content.pm.PackageManager
import android.content.pm.Signature
import com.applens.core.crypto.CertificateLike
import com.applens.core.crypto.FingerprintFormatter
import com.applens.core.model.FieldReasons
import com.applens.core.model.SignerCertificate
import com.applens.util.TimeFormatter
import java.io.ByteArrayInputStream
import java.security.KeyFactory
import java.security.cert.CertificateFactory
import java.security.cert.X509Certificate
import java.security.interfaces.DSAPublicKey
import java.security.interfaces.ECPublicKey
import java.security.interfaces.RSAPublicKey
import java.security.spec.X509EncodedKeySpec

/** 签名证书读取：API 28+ GET_SIGNING_CERTIFICATES，API 26–27 GET_SIGNATURES 兼容分支。 */
class SignatureDataSource(private val context: Context) {

    private val pm: PackageManager = context.packageManager

    /** 返回签名者列表、实际调用的公开 API 与受限原因（无签名 / 读取失败）。 */
    fun readSignatures(packageName: String): SignatureReadResult = runCatching {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
            val info = pm.getPackageInfo(packageName, PackageManager.GET_SIGNING_CERTIFICATES)
            val signers: Array<Signature> = info.signingInfo?.apkContentsSigners ?: emptyArray()
            buildResult(signers, "GET_SIGNING_CERTIFICATES (API 28+)")
        } else {
            @Suppress("DEPRECATION")
            val info = pm.getPackageInfo(packageName, PackageManager.GET_SIGNATURES)
            @Suppress("DEPRECATION")
            val signatures: Array<Signature> = info.signatures ?: emptyArray()
            buildResult(signatures, "GET_SIGNATURES (API 26-27)")
        }
    }.getOrDefault(
        SignatureReadResult(emptyList(), "未知", FieldReasons.READ_FAILED)
    )

    private fun buildResult(signatures: Array<Signature>, api: String): SignatureReadResult {
        if (signatures.isEmpty()) {
            return SignatureReadResult(emptyList(), api, FieldReasons.NO_SIGNATURE)
        }
        return SignatureReadResult(toSignerCertificates(signatures), api, null)
    }

    companion object {
        /** 供已安装应用与本地 APK 共用的 X509 → SignerCertificate 映射。 */
        fun toSignerCertificates(signatures: Array<Signature>): List<SignerCertificate> =
            signatures.mapIndexedNotNull { index, signature ->
                val x509 = toX509(signature) ?: return@mapIndexedNotNull null
                val encoded = runCatching { x509.encoded }.getOrDefault(signature.toByteArray())
                FingerprintFormatter.formatCertificate(
                    CertificateLike(
                        encoded = encoded,
                        owner = runCatching { x509.issuerX500Principal.name }.getOrDefault(""),
                        subject = runCatching { x509.subjectX500Principal.name }.getOrDefault(""),
                        serialNumber = runCatching { x509.serialNumber.toString(16) }.getOrDefault(""),
                        sigAlgName = runCatching { x509.sigAlgName }.getOrDefault(""),
                        notBefore = runCatching { TimeFormatter.formatDate(x509.notBefore) }.getOrDefault(""),
                        notAfter = runCatching { TimeFormatter.formatDate(x509.notAfter) }.getOrDefault(""),
                        publicKeyAlgorithm = publicKeyAlgorithm(x509),
                        publicKeyBits = publicKeyBits(x509),
                    ),
                    index + 1,
                )
            }

        private fun toX509(signature: Signature): X509Certificate? = runCatching {
            val factory = CertificateFactory.getInstance("X.509")
            factory.generateCertificate(ByteArrayInputStream(signature.toByteArray())) as X509Certificate
        }.getOrNull()

        private fun publicKeyAlgorithm(cert: X509Certificate): String = runCatching {
            val key = cert.publicKey
            when (key) {
                is RSAPublicKey -> "RSA"
                is ECPublicKey -> "EC"
                is DSAPublicKey -> "DSA"
                else -> key.algorithm
            }
        }.getOrDefault("")

        private fun publicKeyBits(cert: X509Certificate): Int = runCatching {
            when (val key = cert.publicKey) {
                is RSAPublicKey -> key.modulus.bitLength()
                is ECPublicKey -> key.params.order.bitLength()
                is DSAPublicKey -> key.params.p.bitLength()
                else -> runCatching {
                    val spec = X509EncodedKeySpec(key.encoded)
                    KeyFactory.getInstance(key.algorithm).generatePublic(spec).encoded.size * 8
                }.getOrDefault(key.encoded.size * 8)
            }
        }.getOrDefault(0)
    }
}

data class SignatureReadResult(
    val signers: List<SignerCertificate>,
    val api: String,
    val unavailableReason: String? = null,
)
