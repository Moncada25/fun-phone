package com.bookverse.contacts.ui.screens.games

import androidx.compose.ui.graphics.Color

internal data class FunBirdCloudLayer(
    val heightFactor: Float,
    val sizeFactor: Float,
    val spacingFraction: Float,
    val speedMultiplier: Float,
    val alpha: Float = 1f,
    val phaseOffset: Float = 0f
)

internal data class FunBirdStar(
    val xFactor: Float,
    val yFactor: Float,
    val radiusFactor: Float,
    val alpha: Float,
    val color: Color = Color.White
)

internal data class FunBirdSkyOverlay(
    val colors: List<Color>,
    val heightFraction: Float,
    val alpha: Float = 1f
)

internal data class FunBirdLevelStyle(
    val skyColors: List<Color>,
    val hillLightColor: Color,
    val hillDarkColor: Color,
    val cloudColor: Color,
    val stripeColor: Color,
    val pipeColor: Color,
    val pipeHighlight: Color,
    val pipeShadow: Color,
    val sunColor: Color? = Color(0xFFFFF59D),
    val sunGlowColor: Color? = Color(0x66FFF59D),
    val moonColor: Color? = null,
    val cloudLayers: List<FunBirdCloudLayer> = emptyList(),
    val stars: List<FunBirdStar> = emptyList(),
    val overlay: FunBirdSkyOverlay? = null
)

private val funBirdThemeOrder = intArrayOf(0, 1, 5, 2, 6, 3, 7, 4)

internal fun funBirdThemeFor(level: Int): FunBirdLevelStyle =
    funBirdThemes[funBirdThemeOrder[(level - 1).mod(funBirdThemeOrder.size)]]

internal val funBirdThemes: List<FunBirdLevelStyle> = listOf(
    FunBirdLevelStyle(
        skyColors = listOf(Color(0xFFB3E5FC), Color(0xFFE0F7FA)),
        hillLightColor = Color(0xFF81C784),
        hillDarkColor = Color(0xFF66BB6A),
        cloudColor = Color(0xFFFFFFFF),
        stripeColor = Color(0x40FFFFFF),
        pipeColor = Color(0xFF4CAF50),
        pipeHighlight = Color(0xFFA5D6A7),
        pipeShadow = Color(0xFF2E7D32),
        cloudLayers = listOf(
            FunBirdCloudLayer(0.22f, 0.14f, 0.42f, 0.35f),
            FunBirdCloudLayer(
                0.32f,
                0.12f,
                0.46f,
                0.28f,
                alpha = 0.85f,
                phaseOffset = 0.45f
            ),
            FunBirdCloudLayer(0.26f, 0.1f, 0.38f, 0.42f, alpha = 0.75f, phaseOffset = 0.2f),
        ),
    ),
    FunBirdLevelStyle(
        skyColors = listOf(Color(0xFFFFE0B2), Color(0xFFFFF8E1)),
        hillLightColor = Color(0xFFFFCC80),
        hillDarkColor = Color(0xFFFFB74D),
        cloudColor = Color(0xFFFFF3E0),
        stripeColor = Color(0x4DFFE082),
        pipeColor = Color(0xFFFFA726),
        pipeHighlight = Color(0xFFFFCC80),
        pipeShadow = Color(0xFFF57C00),
        cloudLayers = listOf(
            FunBirdCloudLayer(0.18f, 0.11f, 0.5f, 0.3f),
            FunBirdCloudLayer(0.3f, 0.09f, 0.45f, 0.36f, alpha = 0.8f, phaseOffset = 0.35f),
            FunBirdCloudLayer(
                0.24f,
                0.12f,
                0.58f,
                0.28f,
                alpha = 0.9f,
                phaseOffset = 0.18f
            ),
        ),
        overlay = FunBirdSkyOverlay(
            colors = listOf(Color(0x66FF8F00), Color.Transparent),
            heightFraction = 0.55f,
            alpha = 0.8f
        ),
    ),
    FunBirdLevelStyle(
        skyColors = listOf(Color(0xFFBA68C8), Color(0xFFFFCDD2)),
        hillLightColor = Color(0xFF90CAF9),
        hillDarkColor = Color(0xFF64B5F6),
        cloudColor = Color(0xFFFCE4EC),
        stripeColor = Color(0x40FFFFFF),
        pipeColor = Color(0xFF7E57C2),
        pipeHighlight = Color(0xFFB39DDB),
        pipeShadow = Color(0xFF5E35B1),
        cloudLayers = listOf(
            FunBirdCloudLayer(0.2f, 0.13f, 0.36f, 0.33f, alpha = 0.85f),
            FunBirdCloudLayer(0.28f, 0.1f, 0.42f, 0.37f, alpha = 0.75f, phaseOffset = 0.5f),
            FunBirdCloudLayer(
                0.34f,
                0.09f,
                0.48f,
                0.4f,
                alpha = 0.65f,
                phaseOffset = 0.25f
            ),
        ),
        overlay = FunBirdSkyOverlay(
            colors = listOf(Color(0x66EC407A), Color.Transparent),
            heightFraction = 0.6f,
            alpha = 0.9f
        ),
    ),
    FunBirdLevelStyle(
        skyColors = listOf(Color(0xFF0D1B2A), Color(0xFF1B263B)),
        hillLightColor = Color(0xFF394B63),
        hillDarkColor = Color(0xFF223043),
        cloudColor = Color(0xFFCFD8DC),
        stripeColor = Color(0x4015C3D6),
        pipeColor = Color(0xFF26C6DA),
        pipeHighlight = Color(0xFF80DEEA),
        pipeShadow = Color(0xFF0097A7),
        sunColor = null,
        sunGlowColor = null,
        moonColor = Color(0xFFE0F7FA),
        cloudLayers = listOf(
            FunBirdCloudLayer(0.22f, 0.12f, 0.46f, 0.2f, alpha = 0.7f),
            FunBirdCloudLayer(0.3f, 0.1f, 0.52f, 0.24f, alpha = 0.6f, phaseOffset = 0.5f),
        ),
        stars = listOf(
            FunBirdStar(0.15f, 0.18f, 0.007f, 0.9f),
            FunBirdStar(0.28f, 0.12f, 0.005f, 0.65f),
            FunBirdStar(0.42f, 0.2f, 0.009f, 0.8f),
            FunBirdStar(0.58f, 0.1f, 0.0065f, 0.7f),
            FunBirdStar(0.72f, 0.17f, 0.0075f, 0.9f),
            FunBirdStar(0.85f, 0.08f, 0.0055f, 0.75f),
            FunBirdStar(0.33f, 0.25f, 0.006f, 0.62f),
            FunBirdStar(0.64f, 0.28f, 0.008f, 0.85f),
        ),
    ),
    FunBirdLevelStyle(
        skyColors = listOf(Color(0xFF162447), Color(0xFF1F4068)),
        hillLightColor = Color(0xFF374785),
        hillDarkColor = Color(0xFF24305E),
        cloudColor = Color(0xFFB3E5FC),
        stripeColor = Color(0x40FFFFFF),
        pipeColor = Color(0xFF7E57C2),
        pipeHighlight = Color(0xFFB388FF),
        pipeShadow = Color(0xFF5E35B1),
        sunColor = null,
        sunGlowColor = null,
        moonColor = Color(0xFFB2EBF2),
        cloudLayers = listOf(
            FunBirdCloudLayer(0.18f, 0.11f, 0.38f, 0.24f, alpha = 0.85f),
            FunBirdCloudLayer(
                0.27f,
                0.09f,
                0.42f,
                0.3f,
                alpha = 0.75f,
                phaseOffset = 0.45f
            ),
            FunBirdCloudLayer(0.34f, 0.1f, 0.48f, 0.28f, alpha = 0.7f, phaseOffset = 0.2f),
        ),
        stars = listOf(
            FunBirdStar(0.12f, 0.16f, 0.006f, 0.9f, color = Color(0xFFB2EBF2)),
            FunBirdStar(0.22f, 0.08f, 0.0045f, 0.7f),
            FunBirdStar(0.38f, 0.18f, 0.0075f, 0.85f, color = Color(0xFFE1BEE7)),
            FunBirdStar(0.55f, 0.1f, 0.0055f, 0.75f),
            FunBirdStar(0.7f, 0.22f, 0.0065f, 0.82f, color = Color(0xFFB2EBF2)),
            FunBirdStar(0.83f, 0.14f, 0.005f, 0.78f),
        ),
        overlay = FunBirdSkyOverlay(
            colors = listOf(Color(0x8038E0D0), Color(0x803A60A9), Color.Transparent),
            heightFraction = 0.6f,
            alpha = 1f
        ),
    ),
    FunBirdLevelStyle(
        skyColors = listOf(Color(0xFFB2DFDB), Color(0xFFFFF9C4)),
        hillLightColor = Color(0xFF4DB6AC),
        hillDarkColor = Color(0xFF00897B),
        cloudColor = Color(0xFFFFFFFF),
        stripeColor = Color(0x40FFFFFF),
        pipeColor = Color(0xFF26A69A),
        pipeHighlight = Color(0xFF80CBC4),
        pipeShadow = Color(0xFF00695C),
        sunColor = Color(0xFFFFF176),
        sunGlowColor = Color(0x55FFF176),
        cloudLayers = listOf(
            FunBirdCloudLayer(0.16f, 0.1f, 0.4f, 0.4f, alpha = 0.9f),
            FunBirdCloudLayer(0.27f, 0.13f, 0.52f, 0.3f, alpha = 0.8f, phaseOffset = 0.3f),
        ),
        overlay = FunBirdSkyOverlay(
            colors = listOf(Color(0x664DD0E1), Color.Transparent),
            heightFraction = 0.5f,
            alpha = 0.7f,
        ),
    ),
    FunBirdLevelStyle(
        skyColors = listOf(Color(0xFFB71C1C), Color(0xFFFFAB91)),
        hillLightColor = Color(0xFF6D4C41),
        hillDarkColor = Color(0xFF4E342E),
        cloudColor = Color(0xFFFFCCBC),
        stripeColor = Color(0x40FFAB91),
        pipeColor = Color(0xFF5D4037),
        pipeHighlight = Color(0xFFA1887F),
        pipeShadow = Color(0xFF3E2723),
        sunColor = Color(0xFFFFE082),
        sunGlowColor = Color(0x66FFCA28),
        cloudLayers = listOf(
            FunBirdCloudLayer(0.2f, 0.12f, 0.44f, 0.34f, alpha = 0.7f),
            FunBirdCloudLayer(0.31f, 0.09f, 0.5f, 0.42f, alpha = 0.6f, phaseOffset = 0.4f),
            FunBirdCloudLayer(0.25f, 0.1f, 0.62f, 0.3f, alpha = 0.55f, phaseOffset = 0.15f),
        ),
        overlay = FunBirdSkyOverlay(
            colors = listOf(Color(0x80FF6F00), Color.Transparent),
            heightFraction = 0.7f,
            alpha = 0.9f,
        ),
    ),
    FunBirdLevelStyle(
        skyColors = listOf(Color(0xFF37474F), Color(0xFF78909C)),
        hillLightColor = Color(0xFF546E7A),
        hillDarkColor = Color(0xFF37474F),
        cloudColor = Color(0xFF90A4AE),
        stripeColor = Color(0x40CFD8DC),
        pipeColor = Color(0xFFFFB300),
        pipeHighlight = Color(0xFFFFE082),
        pipeShadow = Color(0xFFFF8F00),
        sunColor = null,
        sunGlowColor = null,
        cloudLayers = listOf(
            FunBirdCloudLayer(0.14f, 0.16f, 0.34f, 0.5f, alpha = 0.9f),
            FunBirdCloudLayer(0.24f, 0.14f, 0.4f, 0.42f, alpha = 0.85f, phaseOffset = 0.5f),
            FunBirdCloudLayer(0.33f, 0.12f, 0.46f, 0.36f, alpha = 0.7f, phaseOffset = 0.2f),
        ),
        overlay = FunBirdSkyOverlay(
            colors = listOf(Color(0x66263238), Color.Transparent),
            heightFraction = 0.6f,
            alpha = 1f,
        ),
    ),
)
