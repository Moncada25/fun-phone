package com.bookverse.contacts.domain.call

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

data class CallArtStop(val position: Float, val color: Long)

data class CallArtStar(val x: Float, val y: Float, val radius: Float, val alpha: Float)

sealed interface CallArtLayer {
    data class Glow(
        val x: Float,
        val y: Float,
        val radius: Float,
        val color: Long,
        val alpha: Float,
    ) : CallArtLayer {
        val verticalRadius: Float = radius * GLOW_HEIGHT_PER_WIDTH

        fun alphaAt(distance: Float): Float = alpha * falloff(distance)

        companion object {
            fun falloff(distance: Float): Float =
                if (distance >= 1f) 0f else cos(distance * PI.toFloat() / 2f).pow(2)
        }
    }

    data class Disc(
        val x: Float,
        val y: Float,
        val radius: Float,
        val color: Long,
    ) : CallArtLayer

    data class Ridge(
        val heights: List<Float>,
        val rounded: Boolean,
        val topColor: Long,
        val bottomColor: Long,
        val bottom: Float,
    ) : CallArtLayer {
        val top: Float = heights.min()

        fun heightAt(x: Float): Float {
            val position = x.coerceIn(0f, 1f) * (heights.size - 1)
            val index = position.toInt().coerceAtMost(heights.size - 2)
            val linear = position - index
            val fraction = if (rounded) linear * linear * (3f - 2f * linear) else linear
            return heights[index] + (heights[index + 1] - heights[index]) * fraction
        }
    }

    data class Stars(val stars: List<CallArtStar>) : CallArtLayer

    data class Contours(
        val x: Float,
        val y: Float,
        val rings: Int,
        val spacing: Float,
        val phase: Float,
        val color: Long,
        val alpha: Float,
    ) : CallArtLayer {
        fun radiusAt(ring: Int, angle: Float): Float =
            ring * spacing * (1f + 0.20f * sin(2f * angle + phase) + 0.11f * sin(3f * angle + 2f * phase + ring * 0.07f))

        fun alphaOf(ring: Int): Float = if (ring > rings) 0f else alpha * (1f - 0.8f * ring / rings)

        companion object {
            const val STRETCH = 1.25f
        }
    }
}

data class CallBackgroundArt(
    val base: List<CallArtStop>,
    val layers: List<CallArtLayer> = emptyList(),
) {
    companion object {
        const val MAX_GRADIENT_COLORS = 3
    }
}

internal fun callBackgroundArt(preset: CallBackgroundPreset): CallBackgroundArt = when (preset) {
    CallBackgroundPreset.BLACK -> CallBackgroundArt(evenly(0xFF000000, 0xFF000000))
    CallBackgroundPreset.AURORA -> CallBackgroundArt(
        base = evenly(0xFF0C1230, 0xFF0A0E24, 0xFF060814),
        layers = listOf(
            CallArtLayer.Glow(0.05f, 0.10f, 1.15f, 0xFF2B3F9E, 0.85f),
            CallArtLayer.Glow(1.0f, 0.34f, 1.0f, 0xFF5A2E96, 0.75f),
            CallArtLayer.Glow(0.10f, 0.62f, 1.0f, 0xFF0C5A66, 0.65f),
        ),
    )
    CallBackgroundPreset.SUNSET -> CallBackgroundArt(
        base = evenly(0xFF24112B, 0xFF3A1530, 0xFF170A14),
        layers = listOf(
            CallArtLayer.Glow(0.90f, 0.06f, 1.0f, 0xFF54255F, 0.8f),
            CallArtLayer.Glow(0.15f, 0.42f, 1.15f, 0xFF8E2F47, 0.75f),
            CallArtLayer.Glow(0.95f, 0.60f, 0.9f, 0xFF93492A, 0.65f),
        ),
    )
    CallBackgroundPreset.OCEAN -> CallBackgroundArt(
        base = evenly(0xFF06182C, 0xFF07203A, 0xFF040D18),
        layers = listOf(
            CallArtLayer.Glow(0.10f, 0.08f, 1.1f, 0xFF1B5C96, 0.75f),
            CallArtLayer.Glow(1.0f, 0.45f, 1.1f, 0xFF0F5E78, 0.8f),
            CallArtLayer.Glow(0.10f, 0.85f, 0.9f, 0xFF0B4A5E, 0.45f),
        ),
    )
    CallBackgroundPreset.FOREST -> CallBackgroundArt(
        base = evenly(0xFF0B1F18, 0xFF0C241B, 0xFF06100C),
        layers = listOf(
            CallArtLayer.Glow(0.95f, 0.08f, 1.1f, 0xFF2C6148, 0.8f),
            CallArtLayer.Glow(0.05f, 0.48f, 1.1f, 0xFF1C5145, 0.75f),
            CallArtLayer.Glow(0.90f, 0.85f, 0.9f, 0xFF33502F, 0.5f),
        ),
    )
    CallBackgroundPreset.MIDNIGHT -> CallBackgroundArt(
        base = evenly(0xFF0C0E1C, 0xFF0A0B17, 0xFF050509),
        layers = listOf(
            CallArtLayer.Glow(0.50f, 0.0f, 1.2f, 0xFF2D3266, 0.8f),
            CallArtLayer.Glow(1.0f, 0.52f, 1.0f, 0xFF33285C, 0.6f),
        ),
    )
    CallBackgroundPreset.EMBER -> CallBackgroundArt(
        base = evenly(0xFF1C0E0C, 0xFF1F0F0C, 0xFF0B0504),
        layers = listOf(
            CallArtLayer.Glow(0.95f, 0.05f, 0.9f, 0xFF40201C, 0.7f),
            CallArtLayer.Glow(0.05f, 0.50f, 1.0f, 0xFF6B2219, 0.6f),
            CallArtLayer.Glow(0.50f, 1.14f, 1.2f, 0xFF7E3518, 0.8f),
        ),
    )
    CallBackgroundPreset.GRAPHITE -> CallBackgroundArt(
        base = evenly(0xFF1B1D21, 0xFF141518, 0xFF0A0B0C),
        layers = listOf(
            CallArtLayer.Glow(0.15f, 0.05f, 1.2f, 0xFF4A4F58, 0.7f),
            CallArtLayer.Glow(1.0f, 0.55f, 1.0f, 0xFF2C3036, 0.7f),
        ),
    )
    CallBackgroundPreset.STEEL -> CallBackgroundArt(
        base = evenly(0xFF12202D, 0xFF101B26, 0xFF080D13),
        layers = listOf(
            CallArtLayer.Glow(0.90f, 0.05f, 1.2f, 0xFF4A6A85, 0.75f),
            CallArtLayer.Glow(0.05f, 0.60f, 1.0f, 0xFF2A4358, 0.65f),
        ),
    )
    CallBackgroundPreset.PLUM -> CallBackgroundArt(
        base = evenly(0xFF1F1024, 0xFF1C0F21, 0xFF0D0710),
        layers = listOf(
            CallArtLayer.Glow(0.10f, 0.10f, 1.2f, 0xFF6A3568, 0.8f),
            CallArtLayer.Glow(1.0f, 0.55f, 1.0f, 0xFF4A2350, 0.7f),
        ),
    )
    CallBackgroundPreset.BRONZE -> CallBackgroundArt(
        base = evenly(0xFF211911, 0xFF1C150E, 0xFF0C0906),
        layers = listOf(
            CallArtLayer.Glow(0.85f, 0.06f, 1.2f, 0xFF7A5B38, 0.8f),
            CallArtLayer.Glow(0.05f, 0.58f, 1.0f, 0xFF4C3722, 0.7f),
        ),
    )
    CallBackgroundPreset.ROSE -> CallBackgroundArt(
        base = evenly(0xFF2A151B, 0xFF241218, 0xFF10080B),
        layers = listOf(
            CallArtLayer.Glow(0.15f, 0.08f, 1.2f, 0xFF8A4A58, 0.8f),
            CallArtLayer.Glow(1.0f, 0.60f, 1.0f, 0xFF5A2B3A, 0.7f),
        ),
    )
    CallBackgroundPreset.LAGOON -> CallBackgroundArt(
        base = evenly(0xFF07211F, 0xFF071C1B, 0xFF030D0D),
        layers = listOf(
            CallArtLayer.Glow(0.95f, 0.10f, 1.2f, 0xFF1E6F68, 0.8f),
            CallArtLayer.Glow(0.05f, 0.62f, 1.0f, 0xFF17494F, 0.7f),
        ),
    )
    CallBackgroundPreset.DUNES -> dunes()
    CallBackgroundPreset.PEAKS -> peaks()
    CallBackgroundPreset.STARRY -> starry()
    CallBackgroundPreset.WAVES -> waves()
    CallBackgroundPreset.CONTOUR -> contour()
}

private fun dunes() = CallBackgroundArt(
    base = listOf(
        CallArtStop(0f, 0xFF1E1830),
        CallArtStop(0.4f, 0xFF432840),
        CallArtStop(0.64f, 0xFF74403F),
    ),
    layers = listOf(
        CallArtLayer.Glow(0.84f, 0.17f, 0.6f, 0xFFC07A5A, 0.3f),
        CallArtLayer.Disc(0.84f, 0.17f, 0.045f, 0xFFD8AC90),
        CallArtLayer.Ridge(
            heights = listOf(0.63f, 0.605f, 0.62f, 0.585f, 0.61f),
            rounded = true,
            topColor = 0xFF6A3A3C,
            bottomColor = 0xFF4A2830,
            bottom = 0.75f,
        ),
        CallArtLayer.Ridge(
            heights = listOf(0.655f, 0.69f, 0.64f, 0.70f, 0.675f),
            rounded = true,
            topColor = 0xFF4E2B31,
            bottomColor = 0xFF331C26,
            bottom = 0.82f,
        ),
        CallArtLayer.Ridge(
            heights = listOf(0.80f, 0.735f, 0.785f, 0.75f),
            rounded = true,
            topColor = 0xFF2C1822,
            bottomColor = 0xFF150B12,
            bottom = 1f,
        ),
    ),
)

private fun peaks() = CallBackgroundArt(
    base = listOf(
        CallArtStop(0f, 0xFF0B1730),
        CallArtStop(0.45f, 0xFF1C385A),
        CallArtStop(0.66f, 0xFF3F627F),
    ),
    layers = listOf(
        CallArtLayer.Stars(starField(count = 60, seed = 5, bottom = 0.34f)),
        CallArtLayer.Ridge(
            heights = listOf(
                0.655f, 0.63f, 0.64f, 0.60f, 0.615f, 0.585f, 0.625f, 0.61f, 0.645f, 0.62f, 0.63f, 0.59f, 0.60f, 0.565f, 0.605f, 0.62f,
            ),
            rounded = false,
            topColor = 0xFF34546F,
            bottomColor = 0xFF3A5B76,
            bottom = 0.72f,
        ),
        CallArtLayer.Ridge(
            heights = listOf(
                0.68f, 0.665f, 0.63f, 0.645f, 0.685f, 0.67f, 0.70f, 0.72f, 0.70f, 0.71f, 0.675f, 0.685f, 0.65f, 0.69f, 0.71f,
            ),
            rounded = false,
            topColor = 0xFF223E58,
            bottomColor = 0xFF24415B,
            bottom = 0.80f,
        ),
        CallArtLayer.Ridge(
            heights = listOf(0.755f, 0.765f, 0.74f, 0.75f, 0.715f, 0.73f, 0.70f, 0.735f, 0.725f, 0.755f, 0.745f, 0.765f, 0.755f, 0.77f),
            rounded = false,
            topColor = 0xFF15293F,
            bottomColor = 0xFF0C1828,
            bottom = 0.90f,
        ),
        CallArtLayer.Ridge(
            heights = listOf(0.86f, 0.875f, 0.865f, 0.885f, 0.88f, 0.90f, 0.875f, 0.885f, 0.85f, 0.86f, 0.83f, 0.85f, 0.84f),
            rounded = false,
            topColor = 0xFF091422,
            bottomColor = 0xFF050B14,
            bottom = 1f,
        ),
    ),
)

private fun starry() = CallBackgroundArt(
    base = evenly(0xFF050816, 0xFF0D1636, 0xFF16224A),
    layers = List(MILKY_WAY_GLOWS) { index ->
        val fraction = index / (MILKY_WAY_GLOWS - 1f)
        CallArtLayer.Glow(-0.1f + 1.2f * fraction, 0.50f - 0.40f * fraction, 0.42f, 0xFF5A5FA8, 0.17f)
    } + listOf(
        CallArtLayer.Stars(starField(count = 200, seed = 9, bottom = 0.84f)),
        CallArtLayer.Ridge(
            heights = listOf(0.885f, 0.85f, 0.87f, 0.84f, 0.88f),
            rounded = true,
            topColor = 0xFF080C1C,
            bottomColor = 0xFF03050C,
            bottom = 1f,
        ),
    ),
)

private fun waves() = CallBackgroundArt(
    base = evenly(0xFF0A2036, 0xFF0D2C46, 0xFF0A2036),
    layers = listOf(
        CallArtLayer.Glow(0.80f, 0.10f, 1.0f, 0xFF2F6E92, 0.6f),
        swell(y = 0.57f, amplitude = 0.022f, turns = 1.1f, phase = 0.4f, color = 0xFF1A5270),
        swell(y = 0.635f, amplitude = 0.026f, turns = 0.9f, phase = 2.6f, color = 0xFF16485F),
        swell(y = 0.705f, amplitude = 0.024f, turns = 1.2f, phase = 4.4f, color = 0xFF113D53),
        swell(y = 0.785f, amplitude = 0.028f, turns = 0.8f, phase = 0.9f, color = 0xFF0C3044),
        swell(y = 0.87f, amplitude = 0.022f, turns = 1.0f, phase = 3.4f, color = 0xFF082433),
    ),
)

private fun contour() = CallBackgroundArt(
    base = evenly(0xFF16211F, 0xFF0F1716, 0xFF080C0C),
    layers = listOf(
        CallArtLayer.Glow(0.80f, 0.20f, 1.1f, 0xFF2E5A52, 0.55f),
        CallArtLayer.Contours(0.88f, 0.16f, 15, 0.053f, 1.1f, 0xFFBEE1D6, 0.18f),
        CallArtLayer.Contours(0.02f, 0.80f, 13, 0.053f, 2.7f, 0xFFBEE1D6, 0.18f),
    ),
)

private fun swell(y: Float, amplitude: Float, turns: Float, phase: Float, color: Long) = CallArtLayer.Ridge(
    heights = List(SWELL_POINTS) { index ->
        val angle = 2f * PI.toFloat() * turns * index / (SWELL_POINTS - 1) + phase
        y + amplitude * (sin(angle) + 0.35f * sin(2f * angle + phase))
    },
    rounded = false,
    topColor = color,
    bottomColor = 0xFF071A28,
    bottom = y + 0.2f,
)

private fun evenly(vararg colors: Long): List<CallArtStop> =
    colors.mapIndexed { index, color -> CallArtStop(index / (colors.size - 1f), color) }

private fun starField(count: Int, seed: Int, bottom: Float): List<CallArtStar> {
    val random = Random(seed)
    return List(count) {
        val x = random.nextFloat()
        val y = random.nextFloat() * bottom
        val dimming = if (x in TEXT_COLUMN) 0.35f else 1f
        CallArtStar(
            x = x,
            y = y,
            radius = 0.0011f + 0.0025f * random.nextFloat(),
            alpha = dimming * (0.15f + 0.55f * random.nextFloat()) * (1f - 0.6f * y / bottom),
        )
    }
}

private val TEXT_COLUMN = 0.2f..0.8f
private const val GLOW_HEIGHT_PER_WIDTH = 0.45f
private const val MILKY_WAY_GLOWS = 9
private const val SWELL_POINTS = 65
