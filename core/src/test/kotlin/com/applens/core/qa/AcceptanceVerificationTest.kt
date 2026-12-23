package com.applens.core.qa

import com.applens.core.crypto.ApkSigningBlockParser
import com.applens.core.crypto.CertificateLike
import com.applens.core.crypto.FingerprintFormatter
import com.applens.core.error.AppError
import com.applens.core.fixtures.ApkFixtureBuilder
import com.applens.core.format.IcoEncoder
import com.applens.core.format.PngEncoder
import com.applens.core.image.IconPipeline
import com.applens.core.image.RgbaImage
import com.applens.core.image.Resampler
import com.applens.core.image.SquareFit
import com.applens.core.model.FieldReasons
import com.applens.core.model.FieldValue
import com.applens.core.model.HonestCopy
import com.applens.core.model.IconProcessingParams
import com.applens.core.model.OutputFormat
import com.applens.core.model.ResampleAlgorithm
import com.applens.core.model.SignatureScheme
import com.applens.core.model.SvgTraceParams
import com.applens.core.model.displayText
import com.applens.core.model.map
import com.applens.core.model.unavailableReasonOrNull
import com.applens.core.model.valueOrNull
import com.applens.core.svg.BitmapVectorTracer
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.w3c.dom.Element
import java.io.ByteArrayInputStream
import java.io.File
import java.nio.file.Files
import java.security.MessageDigest
import java.util.zip.CRC32
import java.util.zip.InflaterInputStream
import javax.xml.parsers.DocumentBuilderFactory

/** QA 独立补充验收用例：覆盖 PRD/架构中高风险验收点，不依赖 Android SDK。 */
class AcceptanceVerificationTest {

    // ---------- 1. 512×512 输出尺寸、非正方形透明补齐、不拉伸不裁切 ----------

    @Test
    fun `non square asymmetric icon keeps aspect ratio and is centered without cropping`() {
        // Arrange: 120×60 (2:1) 红色矩形，左上蓝色标记、右下绿色标记用于检测裁切与拉伸
        val src = RgbaImage.fromArgb(120, 60, 0xFFFF0000.toInt())
        for (y in 0 until 20) for (x in 0 until 20) src.set(x, y, 0xFF0000FF.toInt())
        for (y in 40 until 60) for (x in 100 until 120) src.set(x, y, 0xFF00FF00.toInt())

        // Act
        val fitted = SquareFit.fit(src, 512, algorithm = ResampleAlgorithm.LANCZOS3)
        val result = IconPipeline.process(src, IconProcessingParams(unsharpEnabled = false))

        // Assert: 输出恒为 512×512，内容区 512×256，上下各 128 px 全透明
        assertEquals(512, fitted.width)
        assertEquals(512, fitted.height)
        assertEquals(512, result.enhanced.width)
        assertEquals(512, result.enhanced.height)
        assertEquals(0, RgbaImage.alpha(fitted.get(256, 0)))
        assertEquals(0, RgbaImage.alpha(fitted.get(256, 127)))
        assertEquals(0, RgbaImage.alpha(fitted.get(256, 384)))
        assertEquals(0, RgbaImage.alpha(fitted.get(256, 511)))
        assertEquals(255, RgbaImage.alpha(fitted.get(256, 128)))
        // 内容区末行 y=383 受 Lanczos3 边缘克制的轻微振铃影响，alpha 接近但不恒等于 255
        assertTrue(RgbaImage.alpha(fitted.get(256, 383)) >= 250)
        // 宽高比保持 2:1（内容宽 512、内容高 256），无拉伸；
        // Lanczos3 负旁瓣会使部分内容像素 alpha 落在 250..255，故以 >240 判定有效内容
        val contentHeight = (0 until 512).count { RgbaImage.alpha(fitted.get(256, it)) > 240 }
        assertEquals(256, contentHeight)
        // 左上/右下标记均保留，无裁切（允许重采样导致 ±2 级通道误差）
        assertArgbClose(0xFF0000FF.toInt(), fitted.get(10, 138), 2)
        assertArgbClose(0xFF00FF00.toInt(), fitted.get(500, 373), 2)
        assertArgbClose(0xFF0000FF.toInt(), result.enhanced.get(10, 138), 2)
        assertArgbClose(0xFF00FF00.toInt(), result.enhanced.get(500, 373), 2)
        // 输入原图未被修改
        assertEquals(0xFFFF0000.toInt(), src.get(60, 30))
    }

    @Test
    fun `pipeline outputs exact 512 for wide tall and square sources`() {
        val shapes = listOf(48 to 48, 200 to 100, 100 to 200, 37 to 91, 512 to 512)
        for ((w, h) in shapes) {
            val src = RgbaImage.fromArgb(w, h, 0xFF336699.toInt())
            val result = IconPipeline.process(src)
            assertEquals(512, result.enhanced.width, "source=${w}x${h} width")
            assertEquals(512, result.enhanced.height, "source=${w}x${h} height")
            assertEquals(512, result.scaled.width, "source=${w}x${h} scaled width")
            assertEquals(512, result.scaled.height, "source=${w}x${h} scaled height")
        }
    }

    private fun assertArgbClose(expected: Int, actual: Int, tolerance: Int, hint: String = "") {
        for (shift in listOf(24, 16, 8, 0)) {
            val e = (expected ushr shift) and 0xFF
            val a = (actual ushr shift) and 0xFF
            assertTrue(
                kotlin.math.abs(e - a) <= tolerance,
                "$hint 通道偏移 $shift: 期望 $e 实际 $a（ARGB 期望 ${expected.toString(16)} 实际 ${actual.toString(16)}）",
            )
        }
    }

    // ---------- 2. Lanczos3 / Bicubic / USM 梯度能量与确定性 ----------

    /**
     * 灰度亮度梯度能量（Sobel 近似）：边缘越清晰数值越高。
     * 仅在边缘感兴趣区（默认 100..411）统计，避免远离边缘的均匀区因 8bit 截断产生的
     * ±1 级直流漂移淹没真实的边缘清晰度差异。
     */
    private fun gradientEnergy(
        image: RgbaImage,
        roiStart: Int = 100,
        roiEnd: Int = 411,
    ): Long {
        var sum = 0L
        for (y in roiStart until roiEnd) {
            for (x in roiStart until roiEnd) {
                val a = luma(image.get(x, y))
                val b = luma(image.get(x + 1, y))
                val c = luma(image.get(x, y + 1))
                sum += kotlin.math.abs(b - a) + kotlin.math.abs(c - a)
            }
        }
        return sum
    }

    private fun luma(argb: Int): Long {
        val alpha = RgbaImage.alpha(argb)
        if (alpha == 0) return 0L
        val r = RgbaImage.red(argb).toLong()
        val g = RgbaImage.green(argb).toLong()
        val b = RgbaImage.blue(argb).toLong()
        return (299 * r + 587 * g + 114 * b) * alpha / 255L
    }

    private fun sharpEdgeSource(): RgbaImage {
        val src = RgbaImage.fromArgb(64, 64, 0xFF101010.toInt())
        for (y in 16 until 48) for (x in 16 until 48) src.set(x, y, 0xFFF0F0F0.toInt())
        return src
    }

    @Test
    fun `usm sharpening measurably increases gradient energy`() {
        val src = sharpEdgeSource()
        val plain = IconPipeline.process(src, IconProcessingParams(unsharpEnabled = false)).enhanced
        val sharpened = IconPipeline.process(src, IconProcessingParams(unsharpEnabled = true)).enhanced
        val energyPlain = gradientEnergy(plain)
        val energySharp = gradientEnergy(sharpened)
        assertTrue(
            energySharp > energyPlain,
            "USM 应提升梯度能量：plain=$energyPlain sharpened=$energySharp",
        )
        assertFalse(plain.pixels.contentEquals(sharpened.pixels))
    }

    @Test
    fun `lanczos3 yields higher gradient energy than bicubic on edge source`() {
        val src = RgbaImage.fromArgb(32, 32, 0xFF101010.toInt())
        for (y in 8 until 24) for (x in 8 until 24) src.set(x, y, 0xFFF0F0F0.toInt())
        val lanczos = Resampler.resize(src, 512, 512, ResampleAlgorithm.LANCZOS3)
        val bicubic = Resampler.resize(src, 512, 512, ResampleAlgorithm.BICUBIC)
        val energyL = gradientEnergy(lanczos)
        val energyB = gradientEnergy(bicubic)
        assertTrue(
            energyL > energyB,
            "Lanczos3 梯度能量应高于 Bicubic：lanczos=$energyL bicubic=$energyB",
        )
        assertFalse(lanczos.pixels.contentEquals(bicubic.pixels))
    }

    @Test
    fun `uniform color upscaled with lanczos3 has no dc luma drift`() {
        val expected = 0xFF7B6351.toInt() // 非对称 RGB，便于捕捉单通道 ±1 级漂移
        val src = RgbaImage.fromArgb(64, 64, expected)
        val scaled = Resampler.resize(src, 512, 512, ResampleAlgorithm.LANCZOS3)
        val enhanced = IconPipeline.process(
            src,
            IconProcessingParams(algorithm = ResampleAlgorithm.LANCZOS3, unsharpEnabled = true),
        ).enhanced

        for (image in listOf(scaled, enhanced)) {
            assertEquals(512, image.width)
            assertEquals(512, image.height)
            assertArgbClose(expected, image.get(256, 256), 1, "中心像素直流漂移")
            // 均匀色区域的采样点（避开外边缘）同样不应出现亮度漂移
            for (y in 64 until 448 step 64) {
                for (x in 64 until 448 step 64) {
                    assertArgbClose(expected, image.get(x, y), 1, "均匀色区 ($x,$y) 直流漂移")
                }
            }
        }
        // clampByte 四舍五入且 NaN/Infinity 仍安全钳制
        assertEquals(128, RgbaImage.clampByte(127.5f))
        assertEquals(0, RgbaImage.clampByte(Float.NaN))
        assertEquals(0, RgbaImage.clampByte(Float.NEGATIVE_INFINITY))
        assertEquals(255, RgbaImage.clampByte(Float.POSITIVE_INFINITY))
    }

    @Test
    fun `all enhancement combinations are deterministic`() {
        val src = sharpEdgeSource()
        for (algorithm in ResampleAlgorithm.entries) {
            for (usm in listOf(false, true)) {
                val params = IconProcessingParams(algorithm = algorithm, unsharpEnabled = usm)
                val a = IconPipeline.process(src, params)
                val b = IconPipeline.process(src, params)
                assertTrue(
                    a.enhanced.pixels.contentEquals(b.enhanced.pixels),
                    "algorithm=$algorithm usm=$usm 输出不确定",
                )
            }
        }
        val u1 = unsharpMaskDirect(src, 0.65f, 1.2f)
        val u2 = unsharpMaskDirect(src, 0.65f, 1.2f)
        assertTrue(u1.pixels.contentEquals(u2.pixels))
    }

    private fun unsharpMaskDirect(src: RgbaImage, amount: Float, radius: Float): RgbaImage =
        com.applens.core.image.UnsharpMask.sharpen(src, amount, radius)

    // ---------- 3. PNG / ICO 文件头、尺寸字段与内嵌 PNG 帧 ----------

    private fun readIntBE(data: ByteArray, offset: Int): Int =
        ((data[offset].toInt() and 0xFF) shl 24) or
            ((data[offset + 1].toInt() and 0xFF) shl 16) or
            ((data[offset + 2].toInt() and 0xFF) shl 8) or
            (data[offset + 3].toInt() and 0xFF)

    private fun readIntLE(data: ByteArray, offset: Int): Int =
        (data[offset].toInt() and 0xFF) or
            ((data[offset + 1].toInt() and 0xFF) shl 8) or
            ((data[offset + 2].toInt() and 0xFF) shl 16) or
            ((data[offset + 3].toInt() and 0xFF) shl 24)

    private fun verifyPngStructure(png: ByteArray, expectedWidth: Int, expectedHeight: Int) {
        assertArrayBytes(
            byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A),
            png.copyOfRange(0, 8),
            "PNG 魔数",
        )
        var pos = 8
        var idat = ByteArray(0)
        var sawIhdr = false
        var sawIend = false
        while (pos + 12 <= png.size) {
            val length = readIntBE(png, pos)
            val type = String(png, pos + 4, 4, Charsets.US_ASCII)
            val data = png.copyOfRange(pos + 8, pos + 8 + length)
            val crc = CRC32()
            crc.update(png, pos + 4, 4)
            crc.update(data)
            assertEquals(readIntBE(png, pos + 8 + length), crc.value.toInt(), "CRC32 of $type")
            when (type) {
                "IHDR" -> {
                    sawIhdr = true
                    assertEquals(expectedWidth, readIntBE(data, 0), "IHDR width")
                    assertEquals(expectedHeight, readIntBE(data, 4), "IHDR height")
                    assertEquals(8, data[8].toInt(), "bit depth")
                    assertEquals(6, data[9].toInt(), "color type RGBA")
                    assertEquals(0, data[10].toInt(), "compression")
                    assertEquals(0, data[11].toInt(), "filter")
                    assertEquals(0, data[12].toInt(), "interlace")
                }
                "IDAT" -> idat += data
                "IEND" -> {
                    sawIend = true
                    assertEquals(0, length)
                }
            }
            pos += 12 + length
            if (type == "IEND") break
        }
        assertEquals(png.size, pos, "PNG 尾部应为 IEND")
        assertTrue(sawIhdr && sawIend && idat.isNotEmpty())
        val inflated = InflaterInputStream(ByteArrayInputStream(idat)).use { it.readBytes() }
        assertEquals((expectedWidth * 4 + 1) * expectedHeight, inflated.size, "zlib 解压后扫描行字节数")
    }

    private fun assertArrayBytes(expected: ByteArray, actual: ByteArray, message: String) {
        assertTrue(expected.contentEquals(actual), message)
    }

    @Test
    fun `png chunks have valid crc and declared 512 by 512 dimensions`() {
        val image = IconPipeline.process(RgbaImage.fromArgb(48, 48, 0xFF112233.toInt())).enhanced
        val png = IconPipeline.encode(image, OutputFormat.PNG)
        verifyPngStructure(png, 512, 512)
    }

    @Test
    fun `ico header entry fields and embedded png frame are consistent`() {
        val image = IconPipeline.process(RgbaImage.fromArgb(48, 48, 0xFF445566.toInt())).enhanced
        val png = PngEncoder.encode(image)
        val ico = IconPipeline.encode(image, OutputFormat.ICO)

        assertEquals(0, ico[0].toInt())
        assertEquals(0, ico[1].toInt())
        assertEquals(1, ico[2].toInt()) // type = icon
        assertEquals(1, ico[4].toInt()) // count = 1
        assertEquals(0, ico[6].toInt()) // 512 按 ICO 规范记为 0
        assertEquals(0, ico[7].toInt())
        assertEquals(1, ico[10].toInt()) // color planes
        assertEquals(32, ico[12].toInt()) // bpp
        assertEquals(png.size, readIntLE(ico, 14), "PNG 帧字节数")
        assertEquals(22, readIntLE(ico, 18), "PNG 帧偏移 = ICONDIR + ICONDIRENTRY")
        assertEquals(ico.size, 22 + png.size)
        val frame = ico.copyOfRange(22, ico.size)
        assertTrue(png.contentEquals(frame), "ICO 内嵌帧应与 PNG 编码逐字节一致")
        verifyPngStructure(frame, 512, 512)
    }

    @Test
    fun `ico dimension byte stores value below 256 directly`() {
        val png = PngEncoder.encode(RgbaImage.fromArgb(32, 32, 0xFF0000FF.toInt()))
        val ico = IcoEncoder.encodePngFrame(png, 32, 48)
        assertEquals(32, ico[6].toInt())
        assertEquals(48, ico[7].toInt())
        assertThrows(AppError.EncodeFailed::class.java) { IcoEncoder.encodePngFrame(ByteArray(0), 32, 32) }
    }

    // ---------- 4. SVG XML 合法性、viewBox、path/颜色、透明背景、轮廓还原、取消/超时 ----------

    private fun parseSvg(svg: String): Element {
        val factory = DocumentBuilderFactory.newInstance().apply { isNamespaceAware = true }
        val doc = factory.newDocumentBuilder().parse(ByteArrayInputStream(svg.toByteArray(Charsets.UTF_8)))
        assertEquals("svg", doc.documentElement.localName)
        assertEquals("http://www.w3.org/2000/svg", doc.documentElement.namespaceURI)
        return doc.documentElement
    }

    private fun svgPaths(root: Element): List<Element> {
        val nodes = root.getElementsByTagNameNS("http://www.w3.org/2000/svg", "path")
        return (0 until nodes.length).map { nodes.item(it) as Element }
    }

    @Test
    fun `svg is well formed xml with expected viewBox path syntax and color count`() {
        val image = RgbaImage.fromArgb(64, 64, 0xFF0000FF.toInt())
        for (y in 16 until 48) for (x in 16 until 48) image.set(x, y, 0xFFFF0000.toInt())
        val result = BitmapVectorTracer.trace(
            image,
            SvgTraceParams(maxColors = 2, threshold = 64, minRegionPixels = 16, simplifyEpsilon = 0.5f),
        )
        val root = parseSvg(result.svgText)
        assertEquals("64", root.getAttribute("width"))
        assertEquals("64", root.getAttribute("height"))
        assertEquals("0 0 64 64", root.getAttribute("viewBox"))
        val paths = svgPaths(root)
        assertEquals(result.pathCount, paths.size)
        val fills = mutableSetOf<String>()
        for (path in paths) {
            val d = path.getAttribute("d")
            assertTrue(d.startsWith("M") && d.contains("Q") && d.endsWith("Z"), "path d 非法: $d")
            val fill = path.getAttribute("fill")
            assertTrue(fill.matches(Regex("#[0-9A-F]{6}")), "fill 非法: $fill")
            val opacity = path.getAttribute("fill-opacity").toFloat()
            assertTrue(opacity in 0f..1f, "fill-opacity 越界: $opacity")
            fills.add(fill)
        }
        assertEquals(result.colorCount, fills.size)
        assertEquals(2, fills.size)
        assertTrue(fills.containsAll(listOf("#FF0000", "#0000FF")))
    }

    @Test
    fun `transparent background is not emitted as a colored path`() {
        val image = RgbaImage.fromArgb(64, 64, 0x00000000) // 全透明背景
        for (y in 16 until 48) for (x in 16 until 48) image.set(x, y, 0xFFFF0000.toInt())
        val result = BitmapVectorTracer.trace(
            image,
            SvgTraceParams(maxColors = 8, threshold = 64, minRegionPixels = 16, simplifyEpsilon = 0.5f),
        )
        val root = parseSvg(result.svgText)
        assertEquals("0 0 64 64", root.getAttribute("viewBox"))
        assertEquals(1, result.colorCount, "透明背景不应产生色类")
        assertEquals(1, result.pathCount, "仅红色方块应生成 1 条 path")
        val paths = svgPaths(root)
        assertEquals("#FF0000", paths.single().getAttribute("fill"))
        assertFalse(result.svgText.contains("#FFFFFF"), "不应为透明补齐生成白色背景 path")
    }

    @Test
    fun `flat icon contour bbox matches source square within two pixels`() {
        val image = RgbaImage.fromArgb(64, 64, 0x00000000)
        for (y in 16 until 48) for (x in 16 until 48) image.set(x, y, 0xFFFF0000.toInt())
        val result = BitmapVectorTracer.trace(
            image,
            SvgTraceParams(maxColors = 4, threshold = 64, minRegionPixels = 16, simplifyEpsilon = 0.5f),
        )
        val path = svgPaths(parseSvg(result.svgText)).single()
        val nums = Regex("-?\\d+(?:\\.\\d+)?").findAll(path.getAttribute("d"))
            .map { it.value.toFloat() }.toList()
        // M x y Q x y x y ...：偶数位为 x、奇数位为 y
        val xs = nums.filterIndexed { index, _ -> index % 2 == 0 }
        val ys = nums.filterIndexed { index, _ -> index % 2 == 1 }
        val minX = xs.minOrNull()!!; val maxX = xs.maxOrNull()!!
        val minY = ys.minOrNull()!!; val maxY = ys.maxOrNull()!!
        assertTrue(kotlin.math.abs(minX - 16f) <= 2f && kotlin.math.abs(maxX - 47f) <= 2f,
            "轮廓 x 范围应接近 [16,47]，实际 [$minX,$maxX]")
        assertTrue(kotlin.math.abs(minY - 16f) <= 2f && kotlin.math.abs(maxY - 47f) <= 2f,
            "轮廓 y 范围应接近 [16,47]，实际 [$minY,$maxY]")
        val areaRatio = ((maxX - minX + 1) * (maxY - minY + 1)) / (32f * 32f)
        assertTrue(areaRatio >= 0.90f, "轮廓还原率应 ≥90%，实际 $areaRatio")
    }

    @Test
    fun `cancellation and timeout both produce explicit errors`() {
        val image = RgbaImage.fromArgb(64, 64, 0xFF123456.toInt())
        val cancelled = assertThrows(AppError.Cancelled::class.java) {
            BitmapVectorTracer.trace(image, SvgTraceParams()) { true }
        }
        assertEquals("操作已取消", cancelled.userMessage)

        // timeoutMs 最小钳制为 1000ms；通过协作检查人为跨越期限，确定性触发超时分支
        val timedOut = assertThrows(AppError.EncodeFailed::class.java) {
            BitmapVectorTracer.trace(image, SvgTraceParams(timeoutMs = 1000)) {
                Thread.sleep(1050)
                false
            }
        }
        assertEquals(AppError.SVG_TIMEOUT_MESSAGE, timedOut.userMessage)
    }

    // ---------- 5. 签名指纹格式化与 APK Signing Block v1/v2/v3/v3.1 ----------

    @Test
    fun `fingerprints have exact digest lengths lowercase hex and uppercase colon grouping`() {
        val bytes = ByteArray(16) { (it * 17 + 0xAB).toByte() }
        val cert = CertificateLike(encoded = bytes, publicKeyAlgorithm = "EC", publicKeyBits = 256)
        val formatted = FingerprintFormatter.formatCertificate(cert, 2)

        fun expected(alg: String) = FingerprintFormatter.formatHex(MessageDigest.getInstance(alg).digest(bytes))
        assertEquals(expected("MD5"), formatted.md5)
        assertEquals(expected("SHA-1"), formatted.sha1)
        assertEquals(expected("SHA-256"), formatted.sha256)
        assertEquals(32, formatted.md5.length)
        assertEquals(40, formatted.sha1.length)
        assertEquals(64, formatted.sha256.length)
        for (fp in listOf(formatted.md5, formatted.sha1, formatted.sha256)) {
            assertTrue(fp.matches(Regex("[0-9a-f]+")), "十六进制指纹应为小写：$fp")
            assertFalse(fp.contains(":"), "formatCertificate 指纹不应含冒号")
        }
        for ((fp, count) in listOf(formatted.md5 to 16, formatted.sha1 to 20, formatted.sha256 to 32)) {
            val colon = FingerprintFormatter.formatColon(MessageDigest.getInstance(
                when (fp.length) { 32 -> "MD5"; 40 -> "SHA-1"; else -> "SHA-256" }
            ).digest(bytes))
            assertEquals(fp.uppercase().chunked(2).joinToString(":"), colon)
            assertEquals(count, colon.split(":").size)
            assertTrue(colon.matches(Regex("([0-9A-F]{2}:){${count - 1}}[0-9A-F]{2}")))
        }
        assertEquals(2, formatted.index)
    }

    @Test
    fun `detect all signing scheme combinations and ignore unknown ids`() {
        val v1Entries = listOf("META-INF/CERT.SF", "META-INF/CERT.RSA", "AndroidManifest.xml")
        val nonV1Entries = listOf("AndroidManifest.xml")
        val v2 = 0x7109871a
        val v3 = 0xf05368c0L.toInt()
        val v31 = 0x1b93ad61

        val v1V3 = ApkSigningBlockParser.detect(ApkFixtureBuilder.build(v1Entries, listOf(v3)))
        assertEquals(setOf(SignatureScheme.V1, SignatureScheme.V3), v1V3.detected)
        assertTrue(v1V3.evidence[SignatureScheme.V3]!!.contains("0xf05368c0"))

        val v1V31 = ApkSigningBlockParser.detect(ApkFixtureBuilder.build(v1Entries, listOf(v31)))
        assertEquals(setOf(SignatureScheme.V1, SignatureScheme.V3_1), v1V31.detected)

        val v3Only = ApkSigningBlockParser.detect(ApkFixtureBuilder.build(nonV1Entries, listOf(v3)))
        assertEquals(setOf(SignatureScheme.V3), v3Only.detected)

        val unknownOnly = ApkSigningBlockParser.detect(ApkFixtureBuilder.build(nonV1Entries, listOf(0xdeadbeef.toInt())))
        assertTrue(unknownOnly.detected.isEmpty())
        assertTrue(unknownOnly.unreadableReason is FieldValue.Available, "合法 ZIP 但无已知签名方案不应报不可读")

        val all = ApkSigningBlockParser.detect(ApkFixtureBuilder.build(v1Entries, listOf(v2, v3, v31, 0x42726577)))
        assertEquals(setOf(SignatureScheme.V1, SignatureScheme.V2, SignatureScheme.V3, SignatureScheme.V3_1), all.detected)
        assertTrue(all.evidence[SignatureScheme.V2]!!.contains("24 B"))
    }

    @Test
    fun `corrupt truncated and non file apk inputs degrade to unavailable`() {
        val empty = tempFile("empty"); empty.writeBytes(ByteArray(0))
        val short = tempFile("short"); short.writeBytes(ByteArray(21))
        val junk = tempFile("junk"); junk.writeBytes(ByteArray(512) { it.toByte() })
        val fakeEocd = tempFile("fake-eocd")
        fakeEocd.writeBytes(ByteArray(64) { 0x41.toByte() }.also {
            it[42] = 0x50; it[43] = 0x4B; it[44] = 0x05; it[45] = 0x06
        })
        val valid = ApkFixtureBuilder.build(listOf("META-INF/CERT.SF", "META-INF/CERT.RSA"), listOf(0x7109871a))
        val truncated = tempFile("truncated")
        truncated.writeBytes(valid.readBytes().copyOfRange(0, valid.length().toInt() - 30))

        val cases = listOf(
            empty, short, junk, fakeEocd, truncated,
            File("/nonexistent/applens-qa-missing.apk"),
            Files.createTempDirectory("applens-qa-dir-").toFile(),
        )
        for (file in cases) {
            val result = ApkSigningBlockParser.detect(file)
            assertTrue(result.detected.isEmpty(), "损坏输入 ${file.name} 不应检出方案")
            assertEquals(
                FieldReasons.APK_UNREADABLE,
                (result.unreadableReason as? FieldValue.Unavailable)?.reason,
                "损坏输入 ${file.name} 应返回明确不可用原因",
            )
        }
    }

    private fun tempFile(tag: String): File =
        Files.createTempFile("applens-qa-$tag-", ".apk").toFile().also { it.deleteOnExit() }

    // ---------- 6. FieldValue.Unavailable 与诚实文案 ----------

    @Test
    fun `unavailable never returns zero or empty placeholder`() {
        val field: FieldValue<Int> = FieldValue.Unavailable(FieldReasons.SYSTEM_NOT_PROVIDED)
        assertNull(field.valueOrNull())
        assertEquals(FieldReasons.SYSTEM_NOT_PROVIDED, field.unavailableReasonOrNull())
        assertEquals("不可用（系统未提供）", field.displayText())
        assertNotEquals("0", field.displayText())
        assertNotEquals("", field.displayText())
        assertNotEquals("null", field.displayText())
        assertEquals(field, field.map { it + 1 })

        val zero: FieldValue<Int> = FieldValue.Available(0)
        assertEquals("0", zero.displayText())
        assertNull(zero.unavailableReasonOrNull())
        assertTrue(FieldReasons.SYSTEM_NOT_PROVIDED.isNotBlank())
        assertTrue(FieldReasons.APK_UNREADABLE.isNotBlank())
    }

    @Test
    fun `honest copy states boundary and never claims lossless detail restoration`() {
        assertTrue(HonestCopy.BOUNDARY.contains("512×512"))
        assertTrue(HonestCopy.BOUNDARY.contains("不代表数学意义无损恢复原始细节"))
        assertFalse(HonestCopy.BOUNDARY.contains("无损放大还原细节"))
        assertTrue(HonestCopy.SVG_BOUNDARY.contains("扁平图标效果最佳"))
        assertTrue(HonestCopy.JPEG_NOTICE.contains("白色"))
    }
}
