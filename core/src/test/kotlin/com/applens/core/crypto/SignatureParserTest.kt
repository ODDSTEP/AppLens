package com.applens.core.crypto

import com.applens.core.fixtures.ApkFixtureBuilder
import com.applens.core.model.FieldReasons
import com.applens.core.model.FieldValue
import com.applens.core.model.SignatureScheme
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.File
import java.nio.file.Files
import java.security.MessageDigest

class SignatureParserTest {

    @Test
    fun `fingerprint hex and colon formatting`() {
        val bytes = byteArrayOf(0x48, 0x65, 0x6C, 0x6C, 0x6F)
        assertEquals("48656c6c6f", FingerprintFormatter.formatHex(bytes))
        assertEquals("48:65:6C:6C:6F", FingerprintFormatter.formatColon(bytes))
    }

    @Test
    fun `certificate fingerprints match message digest`() {
        val encoded = "test-certificate-bytes".toByteArray(Charsets.UTF_8)
        val cert = CertificateLike(
            encoded = encoded,
            owner = "CN=AppLens",
            subject = "CN=AppLens",
            serialNumber = "01",
            sigAlgName = "SHA256withRSA",
            notBefore = "2024-01-01",
            notAfter = "2034-01-01",
            publicKeyAlgorithm = "RSA",
            publicKeyBits = 2048,
        )
        val formatted = FingerprintFormatter.formatCertificate(cert, 1)
        assertEquals(1, formatted.index)
        assertEquals(32, formatted.md5.length)
        assertEquals(40, formatted.sha1.length)
        assertEquals(64, formatted.sha256.length)
        assertEquals(FingerprintFormatter.formatHex(MessageDigest.getInstance("SHA-256").digest(encoded)), formatted.sha256)
        assertEquals("CN=AppLens", formatted.owner)
        when (val pk = formatted.publicKeyInfo) {
            is FieldValue.Available -> assertEquals("RSA 2048 bit", pk.value)
            is FieldValue.Unavailable -> throw AssertionError("Expected public key info")
        }
        val noPk = FingerprintFormatter.formatCertificate(cert.copy(publicKeyAlgorithm = ""))
        assertTrue(noPk.publicKeyInfo is FieldValue.Unavailable)
    }

    @Test
    fun `detect v1 only from central directory`() {
        val apk = ApkFixtureBuilder.build(signingBlockIds = emptyList())
        val result = ApkSigningBlockParser.detect(apk)
        assertEquals(setOf(SignatureScheme.V1), result.detected)
        assertTrue(result.evidence[SignatureScheme.V1]!!.contains("CERT.SF"))
        assertTrue(result.unreadableReason is FieldValue.Available)
    }

    @Test
    fun `detect v2 v3 v3_1 from signing block`() {
        val apk = ApkFixtureBuilder.build(
            signingBlockIds = listOf(0x7109871a, 0xf05368c0L.toInt(), 0x1b93ad61),
        )
        val result = ApkSigningBlockParser.detect(apk)
        assertEquals(setOf(SignatureScheme.V1, SignatureScheme.V2, SignatureScheme.V3, SignatureScheme.V3_1), result.detected)
        assertTrue(result.evidence[SignatureScheme.V2]!!.contains("0x7109871a"))
        assertTrue(result.evidence[SignatureScheme.V3_1]!!.contains("0x1b93ad61"))
    }

    @Test
    fun `detect v2 only without v1 entries`() {
        val apk = ApkFixtureBuilder.build(
            entries = listOf("AndroidManifest.xml"),
            signingBlockIds = listOf(0x7109871a),
        )
        assertEquals(setOf(SignatureScheme.V2), ApkSigningBlockParser.detect(apk).detected)
    }

    @Test
    fun `corrupt or missing file returns explicit unreadable reason`() {
        val broken: File = Files.createTempFile("applens-corrupt-", ".apk").toFile()
        broken.deleteOnExit()
        broken.writeBytes(ByteArray(128) { it.toByte() })
        val result = ApkSigningBlockParser.detect(broken)
        assertTrue(result.detected.isEmpty())
        assertTrue(result.unreadableReason is FieldValue.Unavailable)
        assertEquals(
            FieldReasons.APK_UNREADABLE,
            (result.unreadableReason as FieldValue.Unavailable).reason,
        )
        val missing = ApkSigningBlockParser.detect(File("/nonexistent/applens-fixture.apk"))
        assertTrue(missing.unreadableReason is FieldValue.Unavailable)
    }
}
