package com.bookverse.contacts.utils

import android.graphics.Bitmap
import androidx.compose.runtime.Immutable
import androidx.core.graphics.createBitmap
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import com.google.zxing.qrcode.encoder.Encoder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.floor
import kotlin.math.pow

enum class QrModuleShape {
    SQUARE,
    ROUNDED,
    DOTS,
}

enum class QrPresetColor(val argb: Int) {
    BLACK(0xFF000000.toInt()),
    NAVY(0xFF0D47A1.toInt()),
    GREEN(0xFF1B5E20.toInt()),
    RED(0xFFB71C1C.toInt()),
    PURPLE(0xFF4A148C.toInt()),
    TEAL(0xFF004D40.toInt()),
    BROWN(0xFF4E342E.toInt()),
    SLATE(0xFF37474F.toInt()),
}

@Immutable
data class QrStyle(
    val colorArgb: Int = QrPresetColor.BLACK.argb,
    val moduleShape: QrModuleShape = QrModuleShape.SQUARE,
)

const val QR_MIN_CONTRAST_RATIO = 4.5
const val QR_QUIET_ZONE_MODULES = 4
const val QR_DEFAULT_SIZE = 1024
private const val FINDER_MODULES = 7
private const val SUBSAMPLES = 3

fun qrContrastAgainstWhite(colorArgb: Int): Double =
    (1.0 + 0.05) / (relativeLuminance(colorArgb) + 0.05)

fun isScannableQrColor(colorArgb: Int): Boolean =
    colorArgb ushr 24 == 0xFF && qrContrastAgainstWhite(colorArgb) >= QR_MIN_CONTRAST_RATIO

private fun relativeLuminance(colorArgb: Int): Double {
    val red = linearChannel((colorArgb shr 16) and 0xFF)
    val green = linearChannel((colorArgb shr 8) and 0xFF)
    val blue = linearChannel(colorArgb and 0xFF)
    return 0.2126 * red + 0.7152 * green + 0.0722 * blue
}

private fun linearChannel(value: Int): Double {
    val normalized = value / 255.0
    return if (normalized <= 0.04045) normalized / 12.92 else ((normalized + 0.055) / 1.055).pow(2.4)
}

class QrModuleMatrix(val size: Int, private val dark: BooleanArray) {
    fun isDark(x: Int, y: Int): Boolean =
        x in 0 until size && y in 0 until size && dark[y * size + x]

    fun isFinder(x: Int, y: Int): Boolean {
        val nearStart = x < FINDER_MODULES
        val nearTop = y < FINDER_MODULES
        val nearEnd = x >= size - FINDER_MODULES
        val nearBottom = y >= size - FINDER_MODULES
        return (nearStart && nearTop) || (nearEnd && nearTop) || (nearStart && nearBottom)
    }
}

fun encodeQrModules(content: String): QrModuleMatrix {
    val hints = mapOf(EncodeHintType.CHARACTER_SET to "UTF-8")
    val matrix = Encoder.encode(content, ErrorCorrectionLevel.H, hints).matrix
    val size = matrix.width
    val dark = BooleanArray(size * size) { index ->
        matrix.get(index % size, index / size).toInt() == 1
    }
    return QrModuleMatrix(size, dark)
}

fun renderQrPixels(content: String, style: QrStyle, size: Int = QR_DEFAULT_SIZE): IntArray {
    require(isScannableQrColor(style.colorArgb)) { "QR color has insufficient contrast" }
    val modules = encodeQrModules(content)
    val totalModules = modules.size + QR_QUIET_ZONE_MODULES * 2
    require(size >= totalModules * 2) { "QR size is too small for its content" }

    val sampleCount = size * SUBSAMPLES
    val sampleModule = IntArray(sampleCount)
    val sampleFraction = FloatArray(sampleCount)
    for (sample in 0 until sampleCount) {
        val position = (sample + 0.5f) * totalModules / sampleCount - QR_QUIET_ZONE_MODULES
        val module = floor(position).toInt()
        sampleModule[sample] = module
        sampleFraction[sample] = position - module
    }

    val blend = IntArray(SUBSAMPLES * SUBSAMPLES + 1) { covered ->
        blendOverWhite(style.colorArgb, covered.toFloat() / (SUBSAMPLES * SUBSAMPLES))
    }
    val pixels = IntArray(size * size)
    for (y in 0 until size) {
        for (x in 0 until size) {
            var covered = 0
            for (subY in 0 until SUBSAMPLES) {
                val sampleY = y * SUBSAMPLES + subY
                val moduleY = sampleModule[sampleY]
                for (subX in 0 until SUBSAMPLES) {
                    val sampleX = x * SUBSAMPLES + subX
                    val moduleX = sampleModule[sampleX]
                    if (modules.isDark(moduleX, moduleY) &&
                        coversSample(
                            modules = modules,
                            shape = style.moduleShape,
                            moduleX = moduleX,
                            moduleY = moduleY,
                            fractionX = sampleFraction[sampleX],
                            fractionY = sampleFraction[sampleY],
                        )
                    ) {
                        covered++
                    }
                }
            }
            pixels[y * size + x] = blend[covered]
        }
    }
    return pixels
}

private fun coversSample(
    modules: QrModuleMatrix,
    shape: QrModuleShape,
    moduleX: Int,
    moduleY: Int,
    fractionX: Float,
    fractionY: Float,
): Boolean {
    val effectiveShape = if (shape == QrModuleShape.DOTS && modules.isFinder(moduleX, moduleY)) {
        QrModuleShape.ROUNDED
    } else {
        shape
    }
    return when (effectiveShape) {
        QrModuleShape.SQUARE -> true
        QrModuleShape.DOTS -> insideCircle(fractionX, fractionY)
        QrModuleShape.ROUNDED -> {
            val neighborX = if (fractionX < 0.5f) moduleX - 1 else moduleX + 1
            val neighborY = if (fractionY < 0.5f) moduleY - 1 else moduleY + 1
            modules.isDark(neighborX, moduleY) ||
                modules.isDark(moduleX, neighborY) ||
                insideCircle(fractionX, fractionY)
        }
    }
}

private fun insideCircle(fractionX: Float, fractionY: Float): Boolean {
    val deltaX = fractionX - 0.5f
    val deltaY = fractionY - 0.5f
    return deltaX * deltaX + deltaY * deltaY <= 0.25f
}

private fun blendOverWhite(colorArgb: Int, coverage: Float): Int {
    fun channel(shift: Int): Int {
        val value = (colorArgb shr shift) and 0xFF
        return (255 + (value - 255) * coverage).toInt().coerceIn(0, 255)
    }
    return (0xFF shl 24) or (channel(16) shl 16) or (channel(8) shl 8) or channel(0)
}

suspend fun generateStyledQrBitmap(
    content: String,
    style: QrStyle,
    size: Int = QR_DEFAULT_SIZE,
): Bitmap = withContext(Dispatchers.Default) {
    val pixels = renderQrPixels(content, style, size)
    val bitmap = createBitmap(size, size)
    bitmap.setPixels(pixels, 0, size, 0, 0, size, size)
    bitmap
}
