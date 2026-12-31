package com.bookverse.contacts.integration

import com.google.zxing.BarcodeFormat
import com.google.zxing.Binarizer
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.LuminanceSource
import com.google.zxing.MultiFormatReader
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.ReaderException
import com.google.zxing.Result
import com.google.zxing.client.result.ParsedResultType
import com.google.zxing.client.result.ResultParser
import com.google.zxing.common.GlobalHistogramBinarizer
import com.google.zxing.common.HybridBinarizer

class ZxingQrReader(tryHarder: Boolean) {
    private val reader = MultiFormatReader().apply {
        setHints(
            buildMap {
                put(DecodeHintType.POSSIBLE_FORMATS, listOf(BarcodeFormat.QR_CODE))
                if (tryHarder) put(DecodeHintType.TRY_HARDER, true)
            },
        )
    }

    fun decodeLuminance(
        data: ByteArray,
        dataWidth: Int,
        dataHeight: Int,
        width: Int,
        height: Int,
        tryInverted: Boolean = true,
    ): DecodedQrCode? = decode(
        PlanarYUVLuminanceSource(data, dataWidth, dataHeight, 0, 0, width, height, false),
        tryInverted,
    )

    fun decodeArgb(
        pixels: IntArray,
        width: Int,
        height: Int,
        tryInverted: Boolean = true,
    ): DecodedQrCode? = decode(RGBLuminanceSource(width, height, pixels), tryInverted)

    private fun decode(source: LuminanceSource, tryInverted: Boolean): DecodedQrCode? =
        decodeAtBothScales(source) ?: if (tryInverted) decodeAtBothScales(source.invert()) else null

    private fun decodeAtBothScales(source: LuminanceSource): DecodedQrCode? =
        decodeSource(source) ?: decodeSource(source.halved())

    private fun decodeSource(source: LuminanceSource): DecodedQrCode? {
        val result = decodeWith(HybridBinarizer(source))
            ?: decodeWith(GlobalHistogramBinarizer(source))
            ?: return null
        val rawValue = result.text ?: return null
        return DecodedQrCode(rawValue = rawValue, isUrl = result.isWebAddress())
    }

    private fun decodeWith(binarizer: Binarizer): Result? = try {
        reader.decodeWithState(BinaryBitmap(binarizer))
    } catch (_: ReaderException) {
        null
    } finally {
        reader.reset()
    }

    private fun Result.isWebAddress(): Boolean {
        if (ResultParser.parseResult(this).type != ParsedResultType.URI) return false
        val beforeColon = text.substringBefore(':', missingDelimiterValue = "").lowercase()
        return beforeColon.isEmpty() ||
            beforeColon in WEB_SCHEMES ||
            ('.' in beforeColon && STARTS_WITH_PORT.containsMatchIn(text.substringAfter(':')))
    }

    private fun LuminanceSource.halved(): LuminanceSource {
        val sourceWidth = width
        val halfWidth = (sourceWidth / 2).coerceAtLeast(1)
        val halfHeight = (height / 2).coerceAtLeast(1)
        val luminance = matrix
        val halved = ByteArray(halfWidth * halfHeight) { index ->
            val left = index % halfWidth * 2
            val top = index / halfWidth * 2
            val right = minOf(left + 1, sourceWidth - 1)
            val bottom = minOf(top + 1, height - 1)
            val sum = (luminance[top * sourceWidth + left].toInt() and 0xFF) +
                (luminance[top * sourceWidth + right].toInt() and 0xFF) +
                (luminance[bottom * sourceWidth + left].toInt() and 0xFF) +
                (luminance[bottom * sourceWidth + right].toInt() and 0xFF)
            (sum / 4).toByte()
        }
        return PlanarYUVLuminanceSource(halved, halfWidth, halfHeight, 0, 0, halfWidth, halfHeight, false)
    }

    private companion object {
        val WEB_SCHEMES = setOf("http", "https")
        val STARTS_WITH_PORT = Regex("^\\d{1,5}(?:[/?#]|$)")
    }
}
