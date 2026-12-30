package com.bookverse.contacts.integration

import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.common.BitMatrix
import com.google.zxing.common.PerspectiveTransform
import com.google.zxing.qrcode.QRCodeWriter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.cos
import kotlin.math.sin

class ZxingQrReaderTest {
    private val size = 240

    @Test
    fun decodesPlainTextFromLuminancePlaneWithRowPadding() {
        val rowStride = size + 16
        val luminance = ByteArray(rowStride * size) { WHITE }
        val matrix = encode("Hola Fun Phone")
        for (y in 0 until size) {
            for (x in 0 until size) {
                luminance[y * rowStride + x] = if (matrix[x, y]) BLACK else WHITE
            }
        }

        val decoded = ZxingQrReader(tryHarder = false).decodeLuminance(
            data = luminance,
            dataWidth = rowStride,
            dataHeight = size,
            width = size,
            height = size,
        )

        assertEquals("Hola Fun Phone", decoded?.rawValue)
        assertFalse(decoded!!.isUrl)
    }

    @Test
    fun flagsUrlsFromArgbPixels() {
        val decoded = ZxingQrReader(tryHarder = true).decodeArgb(
            pixels = argbPixels("https://example.com/fun-phone", inverted = false),
            width = size,
            height = size,
        )

        assertEquals("https://example.com/fun-phone", decoded?.rawValue)
        assertTrue(decoded!!.isUrl)
    }

    @Test
    fun decodesInvertedCodesOnlyWhenRequested() {
        val pixels = argbPixels("inverted", inverted = true)
        val reader = ZxingQrReader(tryHarder = true)

        assertNull(reader.decodeArgb(pixels, size, size, tryInverted = false))
        assertEquals("inverted", reader.decodeArgb(pixels, size, size, tryInverted = true)?.rawValue)
    }

    @Test
    fun readsInvertedCodesFromCameraFrames() {
        val matrix = encode(TOTP)
        val luminance = ByteArray(size * size) { index ->
            if (matrix[index % size, index / size]) WHITE else BLACK
        }

        val decoded = ZxingQrReader(tryHarder = false).decodeLuminance(luminance, size, size, size, size)

        assertEquals(TOTP, decoded?.rawValue)
    }

    @Test
    fun returnsNullWhenNoCodeIsPresent() {
        val blank = IntArray(size * size) { WHITE_ARGB }

        assertNull(ZxingQrReader(tryHarder = true).decodeArgb(blank, size, size))
    }

    @Test
    fun flagsOnlyWebAddressesAsUrls() {
        val expectations = mapOf(
            "https://example.com/fun-phone" to true,
            "www.example.com/activate" to true,
            "example.com:8080/activate" to true,
            WIFI to false,
            VCARD to false,
            TOTP to false,
            "Meeting:5pm" to false,
            "v1.2:stable" to false,
        )

        expectations.forEach { (content, isUrl) ->
            val decoded = ZxingQrReader(tryHarder = true).decodeArgb(argbPixels(content, inverted = false), size, size)
            assertEquals(content, decoded?.rawValue)
            assertEquals(content, isUrl, decoded?.isUrl)
        }
    }

    @Test
    fun readsTiltedCodesFromCameraFrames() {
        val reader = ZxingQrReader(tryHarder = false)
        val missed = listOf(WIFI, TOTP, VCARD).flatMap { content ->
            FRAME_SIDES.flatMap { side ->
                FRAME_ANGLES.map { angle ->
                    val decoded = reader.decodeLuminance(
                        data = cameraFrame(content, side, angle),
                        dataWidth = FRAME_WIDTH,
                        dataHeight = FRAME_HEIGHT,
                        width = FRAME_WIDTH,
                        height = FRAME_HEIGHT,
                    )
                    "${content.take(8)} side=$side angle=$angle".takeIf { decoded?.rawValue != content }
                }
            }
        }.filterNotNull()

        assertEquals(emptyList<String>(), missed)
    }

    private fun cameraFrame(content: String, side: Int, angleDegrees: Int): ByteArray {
        val modules = QRCodeWriter().encode(
            content,
            BarcodeFormat.QR_CODE,
            1,
            1,
            mapOf(EncodeHintType.MARGIN to 4, EncodeHintType.CHARACTER_SET to "UTF-8"),
        )
        val toModules = frameToModules(modules.width.toFloat(), side, angleDegrees)
        val points = FloatArray(2 * SUBSAMPLES * SUBSAMPLES)
        return ByteArray(FRAME_WIDTH * FRAME_HEIGHT) { index ->
            for (sample in 0 until SUBSAMPLES * SUBSAMPLES) {
                points[2 * sample] = index % FRAME_WIDTH + (sample % SUBSAMPLES + 0.5f) / SUBSAMPLES
                points[2 * sample + 1] = index / FRAME_WIDTH + (sample / SUBSAMPLES + 0.5f) / SUBSAMPLES
            }
            toModules.transformPoints(points)
            var luminance = 0
            for (sample in 0 until SUBSAMPLES * SUBSAMPLES) {
                luminance += modules.luminanceAt(points[2 * sample], points[2 * sample + 1])
            }
            (luminance / (SUBSAMPLES * SUBSAMPLES)).toByte()
        }
    }

    private fun frameToModules(modules: Float, side: Int, angleDegrees: Int): PerspectiveTransform {
        val half = side / 2f
        val inset = side * TILT
        val angle = Math.toRadians(angleDegrees.toDouble())
        val corners = listOf(
            -half + inset to -half + inset / 2,
            half - inset to -half + inset / 2,
            half to half,
            -half to half,
        ).flatMap { (x, y) ->
            listOf(
                (FRAME_WIDTH / 2 + x * cos(angle) - y * sin(angle)).toFloat(),
                (FRAME_HEIGHT / 2 + x * sin(angle) + y * cos(angle)).toFloat(),
            )
        }
        return PerspectiveTransform.quadrilateralToQuadrilateral(
            corners[0], corners[1], corners[2], corners[3], corners[4], corners[5], corners[6], corners[7],
            0f, 0f, modules, 0f, modules, modules, 0f, modules,
        )
    }

    private fun BitMatrix.luminanceAt(x: Float, y: Float): Int = when {
        x < 0 || y < 0 || x >= width || y >= height -> 145
        this[x.toInt(), y.toInt()] -> 20
        else -> 235
    }

    private fun encode(content: String) = QRCodeWriter().encode(
        content,
        BarcodeFormat.QR_CODE,
        size,
        size,
        mapOf(EncodeHintType.MARGIN to 4, EncodeHintType.CHARACTER_SET to "UTF-8"),
    )

    private fun argbPixels(content: String, inverted: Boolean): IntArray {
        val matrix = encode(content)
        return IntArray(size * size) { index ->
            val dark = matrix[index % size, index / size] != inverted
            if (dark) BLACK_ARGB else WHITE_ARGB
        }
    }

    private companion object {
        const val FRAME_WIDTH = 1280
        const val FRAME_HEIGHT = 960
        const val SUBSAMPLES = 2
        const val TILT = 0.05f
        val FRAME_SIDES = listOf(400, 560, 720)
        val FRAME_ANGLES = listOf(0, 4, 10, 90)
        const val WIFI = "WIFI:T:WPA;S:Casa Ñandú;P:contraseña-segura-123;;"
        const val TOTP = "otpauth://totp/Example:alice@example.com?secret=JBSWY3DPEHPK3PXP" +
            "&issuer=Example&algorithm=SHA1&digits=6&period=30"
        const val VCARD = "BEGIN:VCARD\nVERSION:3.0\nN:Pérez;Ana;;;\nFN:Ana Pérez\n" +
            "TEL;TYPE=CELL:+573001234567\nEMAIL:ana.perez@example.com\nEND:VCARD"
        const val BLACK: Byte = 0
        const val WHITE: Byte = -1
        const val BLACK_ARGB = 0xFF000000.toInt()
        const val WHITE_ARGB = 0xFFFFFFFF.toInt()
    }
}
