package com.bookverse.contacts.domain.call

import com.bookverse.contacts.ui.theme.CallAcceptColor
import com.bookverse.contacts.ui.theme.CallRejectColor
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CallBackgroundArtTest {
    private val screens = listOf(Screen(360f, 800f), Screen(800f, 360f), Screen(800f, 1280f))

    @Test
    fun blackPresetIsPureBlack() {
        val art = CallBackgroundPreset.BLACK.art

        assertEquals(setOf(0xFF000000), art.base.map { it.color }.toSet())
        assertTrue(art.layers.isEmpty())
    }

    @Test
    fun gradientsKeepFewEnoughColorsForSoftwareRendering() {
        assertTrue(CallBackgroundArt.MAX_GRADIENT_COLORS <= 3)
        CallBackgroundPreset.entries.forEach { preset ->
            assertTrue("$preset has too many colors", preset.art.base.size <= CallBackgroundArt.MAX_GRADIENT_COLORS)
        }
    }

    @Test
    fun secondaryTextIsReadableAnywhereOnEveryPreset() {
        forEachPixel(0f..1f) { preset, screen, x, y, pixel ->
            val text = White.over(pixel, SECONDARY_TEXT_ALPHA)
            assertContrast("$preset text at $x, $y on $screen", text, pixel, MIN_TEXT_CONTRAST)
        }
    }

    @Test
    fun answerAndRejectIconsStandOutWhereTheControlsSit() {
        val icons = mapOf("answer" to CallAcceptColor, "reject" to CallRejectColor)
            .mapValues { (_, color) -> Rgb(color.red.toDouble(), color.green.toDouble(), color.blue.toDouble()) }

        forEachPixel(CONTROLS_BAND) { preset, screen, x, y, pixel ->
            icons.forEach { (name, color) ->
                assertContrast("$preset $name icon at $x, $y on $screen", color, pixel, MIN_ICON_CONTRAST)
            }
        }
    }

    @Test
    fun starsStayFaintBehindTheCallerName() {
        CallBackgroundPreset.entries.forEach { preset ->
            preset.art.layers.filterIsInstance<CallArtLayer.Stars>().flatMap { it.stars }
                .filter { it.x in 0.2f..0.8f }
                .forEach { star ->
                    val pixel = White.over(preset.art.colorAt(star.x, star.y, screens.first()), star.alpha.toDouble())
                    assertContrast("$preset star at ${star.x}, ${star.y}", White, pixel, MIN_TEXT_CONTRAST)
                }
        }
    }

    @Test
    fun brightDiscsStayAwayFromTheAvatarAndTheCallerName() {
        val discs = CallBackgroundPreset.entries.flatMap { it.art.layers }.filterIsInstance<CallArtLayer.Disc>()

        discs.forEach { disc ->
            assertTrue("$disc reaches the text column", disc.x - disc.radius > 0.75f || disc.x + disc.radius < 0.25f)
        }
    }

    @Test
    fun ridgesPassThroughTheirHeights() {
        val ridge = CallArtLayer.Ridge(listOf(0.6f, 0.4f, 0.5f), rounded = true, topColor = 0, bottomColor = 0, bottom = 1f)

        assertEquals(0.6f, ridge.heightAt(0f), 0.0001f)
        assertEquals(0.5f, ridge.heightAt(0.25f), 0.0001f)
        assertEquals(0.4f, ridge.heightAt(0.5f), 0.0001f)
        assertEquals(0.5f, ridge.heightAt(1f), 0.0001f)
        assertEquals(0.4f, ridge.top, 0f)
    }

    private fun forEachPixel(
        band: ClosedFloatingPointRange<Float>,
        check: (CallBackgroundPreset, Screen, Float, Float, Rgb) -> Unit,
    ) {
        CallBackgroundPreset.entries.forEach { preset ->
            screens.forEach { screen ->
                for (row in 0..GRID_ROWS) {
                    val y = band.start + (band.endInclusive - band.start) * row / GRID_ROWS
                    for (column in 0..GRID_COLUMNS) {
                        val x = column / GRID_COLUMNS.toFloat()
                        check(preset, screen, x, y, preset.art.colorAt(x, y, screen))
                    }
                }
            }
        }
    }

    private fun CallBackgroundArt.colorAt(x: Float, y: Float, screen: Screen): Rgb =
        layers.fold(gradientAt(base, y)) { pixel, layer ->
            when (layer) {
                is CallArtLayer.Glow -> {
                    val distance = hypot((x - layer.x) / layer.radius, (y - layer.y) / layer.verticalRadius)
                    layer.color.toRgb().over(pixel, layer.alphaAt(distance).toDouble())
                }
                is CallArtLayer.Ridge -> if (y < layer.heightAt(x)) {
                    pixel
                } else {
                    val stops = listOf(CallArtStop(0f, layer.topColor), CallArtStop(1f, layer.bottomColor))
                    gradientAt(stops, (y - layer.top) / (layer.bottom - layer.top))
                }
                is CallArtLayer.Contours -> {
                    val offsetX = x - layer.x
                    val offsetY = (y - layer.y) * screen.height / screen.width / CallArtLayer.Contours.STRETCH
                    val ring = (hypot(offsetX, offsetY) / layer.radiusAt(1, atan2(offsetY, offsetX))).roundToInt()
                    layer.color.toRgb().over(pixel, layer.alphaOf(ring.coerceAtLeast(1)).toDouble())
                }
                is CallArtLayer.Disc, is CallArtLayer.Stars -> pixel
            }
        }

    private fun gradientAt(stops: List<CallArtStop>, position: Float): Rgb {
        val clamped = position.coerceIn(0f, stops.last().position)
        val end = stops.indexOfFirst { it.position >= clamped }.coerceAtLeast(1)
        val from = stops[end - 1]
        val to = stops[end]
        val fraction = (clamped - from.position) / (to.position - from.position)
        return to.color.toRgb().over(from.color.toRgb(), fraction.toDouble())
    }

    private fun assertContrast(what: String, first: Rgb, second: Rgb, minimum: Double) {
        val lighter = maxOf(first.luminance, second.luminance)
        val darker = min(first.luminance, second.luminance)
        val contrast = (lighter + 0.05) / (darker + 0.05)
        assertTrue("$what has contrast $contrast", contrast >= minimum)
    }

    private fun Long.toRgb() = Rgb(channel(16), channel(8), channel(0))

    private fun Long.channel(shift: Int): Double = ((this shr shift) and 0xFF) / 255.0

    private data class Screen(val width: Float, val height: Float)

    private data class Rgb(val red: Double, val green: Double, val blue: Double) {
        val luminance: Double
            get() = 0.2126 * linear(red) + 0.7152 * linear(green) + 0.0722 * linear(blue)

        fun over(background: Rgb, alpha: Double) = Rgb(
            red = red * alpha + background.red * (1 - alpha),
            green = green * alpha + background.green * (1 - alpha),
            blue = blue * alpha + background.blue * (1 - alpha),
        )

        private fun linear(value: Double): Double =
            if (value <= 0.03928) value / 12.92 else ((value + 0.055) / 1.055).pow(2.4)
    }

    private companion object {
        val White = Rgb(1.0, 1.0, 1.0)
        val CONTROLS_BAND = 0.78f..0.95f
        const val SECONDARY_TEXT_ALPHA = 0.8
        const val MIN_TEXT_CONTRAST = 4.5
        const val MIN_ICON_CONTRAST = 3.0
        const val GRID_ROWS = 80
        const val GRID_COLUMNS = 40
    }
}
