package com.bookverse.contacts.ui.screens.games

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.bookverse.contacts.domain.games.FunBirdPickupKind
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

internal fun DrawScope.drawScenery(
    style: FunBirdLevelStyle,
    offset: Float,
    groundHeight: Float
) {
    drawRect(
        brush = Brush.verticalGradient(colors = style.skyColors),
        size = size
    )

    style.overlay?.let { overlay ->
        val overlayHeight = size.height * overlay.heightFraction
        if (overlayHeight > 0f) {
            val overlayColors = overlay.colors.map { color ->
                color.copy(alpha = color.alpha * overlay.alpha)
            }
            drawRect(
                brush = Brush.verticalGradient(colors = overlayColors),
                topLeft = Offset(0f, 0f),
                size = Size(size.width, overlayHeight)
            )
        }
    }

    style.sunColor?.let { sunColor ->
        val sunRadius = size.minDimension * 0.12f
        val sunCenter = Offset(size.width * 0.15f, size.height * 0.18f)
        drawCircle(
            color = sunColor,
            radius = sunRadius,
            center = sunCenter
        )
        style.sunGlowColor?.let { glowColor ->
            drawCircle(
                color = glowColor,
                radius = sunRadius * 1.6f,
                center = sunCenter
            )
        }
    }

    style.moonColor?.let { moonColor ->
        val moonRadius = size.minDimension * 0.09f
        val moonCenter = Offset(size.width * 0.78f, size.height * 0.2f)
        drawMoon(center = moonCenter, radius = moonRadius, color = moonColor)
    }

    if (style.stars.isNotEmpty()) {
        style.stars.forEach { star ->
            val starCenter = Offset(size.width * star.xFactor, size.height * star.yFactor)
            val starRadius = size.minDimension * star.radiusFactor
            drawCircle(
                color = star.color.copy(alpha = star.alpha),
                radius = starRadius,
                center = starCenter
            )
        }
    }

    if (style.cloudLayers.isNotEmpty()) {
        style.cloudLayers.forEach { layer ->
            val spacing = size.width * layer.spacingFraction
            if (spacing <= 0f) return@forEach
            val adjustedOffset = (-offset * layer.speedMultiplier) + spacing * layer.phaseOffset
            var baseX = ((adjustedOffset % spacing) + spacing) % spacing
            baseX -= spacing
            while (baseX < size.width + spacing) {
                drawCloud(
                    center = Offset(baseX, size.height * layer.heightFactor),
                    baseRadius = size.minDimension * layer.sizeFactor,
                    color = style.cloudColor.copy(alpha = layer.alpha)
                )
                baseX += spacing
            }
        }
    }

    val hillBaseline = size.height - groundHeight
    val hillHeight = groundHeight * 1.4f
    val hillPath = Path().apply {
        moveTo(-size.width * 0.1f, hillBaseline)
        cubicTo(
            size.width * 0.15f,
            hillBaseline - hillHeight,
            size.width * 0.4f,
            hillBaseline + hillHeight * 0.2f,
            size.width * 0.75f,
            hillBaseline - hillHeight * 0.7f
        )
        lineTo(size.width * 1.2f, hillBaseline)
        lineTo(size.width * 1.2f, size.height)
        lineTo(-size.width * 0.1f, size.height)
        close()
    }
    drawPath(hillPath, style.hillLightColor)

    val hillPath2 = Path().apply {
        moveTo(-size.width * 0.05f, hillBaseline + hillHeight * 0.2f)
        cubicTo(
            size.width * 0.25f,
            hillBaseline - hillHeight * 0.3f,
            size.width * 0.55f,
            hillBaseline,
            size.width * 0.95f,
            hillBaseline - hillHeight * 0.4f
        )
        lineTo(size.width * 1.1f, hillBaseline + hillHeight * 0.3f)
        lineTo(size.width * 1.1f, size.height)
        lineTo(-size.width * 0.05f, size.height)
        close()
    }
    drawPath(hillPath2, style.hillDarkColor)

    drawRect(
        color = style.hillDarkColor.copy(alpha = 0.12f),
        topLeft = Offset(0f, hillBaseline - 8f),
        size = Size(size.width, 8f)
    )

    drawRect(
        color = style.hillDarkColor.copy(alpha = 0.08f),
        topLeft = Offset(0f, hillBaseline - groundHeight * 0.3f),
        size = Size(size.width, groundHeight * 0.3f)
    )

    drawRect(
        color = style.hillDarkColor.copy(alpha = 0.22f),
        topLeft = Offset(0f, size.height - groundHeight),
        size = Size(size.width, groundHeight)
    )

    val stripeWidth = size.width / 18f
    var stripeX = (offset * 0.6f) % stripeWidth
    if (stripeX < 0f) stripeX += stripeWidth
    while (stripeX < size.width + stripeWidth) {
        drawRoundRect(
            color = style.stripeColor,
            topLeft = Offset(stripeX - stripeWidth, size.height - groundHeight + 6f),
            size = Size(stripeWidth * 0.45f, groundHeight - 12f),
            cornerRadius = CornerRadius(12f, 12f)
        )
        stripeX += stripeWidth
    }
}

internal fun DrawScope.drawCloud(center: Offset, baseRadius: Float, color: Color) {
    drawCircle(color = color, radius = baseRadius, center = center)
    drawCircle(
        color = color,
        radius = baseRadius * 0.75f,
        center = center + Offset(-baseRadius * 0.8f, baseRadius * 0.2f)
    )
    drawCircle(
        color = color,
        radius = baseRadius * 0.65f,
        center = center + Offset(baseRadius * 0.85f, baseRadius * 0.15f)
    )
    drawCircle(
        color = color,
        radius = baseRadius * 0.5f,
        center = center + Offset(0f, baseRadius * 0.45f)
    )
}

internal fun DrawScope.drawMoon(center: Offset, radius: Float, color: Color) {
    drawCircle(
        color = color.copy(alpha = 0.9f),
        radius = radius,
        center = center
    )
    drawCircle(
        color = color.copy(alpha = 0.35f),
        radius = radius * 1.35f,
        center = center
    )
    val craterColor = color.copy(alpha = 0.6f)
    drawCircle(
        color = craterColor,
        radius = radius * 0.24f,
        center = center + Offset(radius * 0.3f, radius * 0.05f)
    )
    drawCircle(
        color = craterColor,
        radius = radius * 0.18f,
        center = center + Offset(-radius * 0.28f, -radius * 0.22f)
    )
    drawCircle(
        color = craterColor,
        radius = radius * 0.15f,
        center = center + Offset(-radius * 0.1f, radius * 0.28f)
    )
}

internal fun DrawScope.drawObstacle(
    x: Float,
    width: Float,
    topEnd: Float,
    bottomStart: Float,
    groundHeight: Float,
    pipeColor: Color,
    pipeHighlight: Color,
    pipeShadow: Color
) {
    val topHeight = topEnd.coerceAtLeast(0f)
    if (topHeight > 0f) {
        val capHeight = width * 0.35f
        drawRoundRect(
            color = pipeColor,
            topLeft = Offset(x, 0f),
            size = Size(width, topHeight),
            cornerRadius = CornerRadius(26f, 26f)
        )
        drawRoundRect(
            color = pipeHighlight,
            topLeft = Offset(x + width * 0.12f, topHeight * 0.1f),
            size = Size(width * 0.76f, min(topHeight * 0.18f, 56f)),
            cornerRadius = CornerRadius(20f, 20f)
        )
        drawRoundRect(
            color = pipeShadow,
            topLeft = Offset(x, topHeight - 16f),
            size = Size(width, 20f),
            cornerRadius = CornerRadius(18f, 18f)
        )
        drawRoundRect(
            color = pipeColor,
            topLeft = Offset(x - width * 0.08f, topHeight - capHeight),
            size = Size(width * 1.16f, capHeight),
            cornerRadius = CornerRadius(26f, 26f)
        )
        drawRoundRect(
            color = pipeShadow.copy(alpha = 0.45f),
            topLeft = Offset(x - width * 0.08f, topHeight - capHeight),
            size = Size(width * 1.16f, capHeight * 0.4f),
            cornerRadius = CornerRadius(22f, 22f)
        )
    }

    val bottomHeight = (size.height - groundHeight - bottomStart).coerceAtLeast(0f)
    if (bottomHeight > 0f) {
        val capHeight = width * 0.35f
        drawRoundRect(
            color = pipeColor,
            topLeft = Offset(x, bottomStart),
            size = Size(width, bottomHeight),
            cornerRadius = CornerRadius(26f, 26f)
        )
        drawRoundRect(
            color = pipeHighlight,
            topLeft = Offset(x + width * 0.12f, bottomStart + bottomHeight * 0.45f),
            size = Size(width * 0.76f, min(bottomHeight * 0.18f, 56f)),
            cornerRadius = CornerRadius(20f, 20f)
        )
        drawRoundRect(
            color = pipeShadow,
            topLeft = Offset(x, bottomStart),
            size = Size(width, 20f),
            cornerRadius = CornerRadius(18f, 18f)
        )
        drawRoundRect(
            color = pipeColor,
            topLeft = Offset(x - width * 0.08f, bottomStart),
            size = Size(width * 1.16f, capHeight),
            cornerRadius = CornerRadius(26f, 26f)
        )
        drawRoundRect(
            color = pipeHighlight.copy(alpha = 0.4f),
            topLeft = Offset(x - width * 0.04f, bottomStart + capHeight * 0.35f),
            size = Size(width * 1.08f, capHeight * 0.35f),
            cornerRadius = CornerRadius(20f, 20f)
        )
    }
}

internal fun DrawScope.drawPickup(kind: FunBirdPickupKind, center: Offset, radius: Float, pulse: Float) {
    val scaled = radius * (0.92f + 0.08f * pulse)
    when (kind) {
        FunBirdPickupKind.COIN -> {
            drawCircle(color = Color(0x55FFD54F), radius = scaled * 1.45f, center = center)
            drawCircle(color = Color(0xFFFFC107), radius = scaled, center = center)
            drawCircle(color = Color(0xFFFFECB3), radius = scaled * 0.62f, center = center)
            drawCircle(color = Color(0xFFFFA000), radius = scaled * 0.62f, center = center, style = Stroke(scaled * 0.14f))
        }
        FunBirdPickupKind.GEM -> {
            val gem = Path().apply {
                moveTo(center.x, center.y - scaled * 1.25f)
                lineTo(center.x + scaled, center.y)
                lineTo(center.x, center.y + scaled * 1.25f)
                lineTo(center.x - scaled, center.y)
                close()
            }
            drawCircle(color = Color(0x5540C4FF), radius = scaled * 1.6f, center = center)
            drawPath(path = gem, color = Color(0xFF00B0FF))
            val facet = Path().apply {
                moveTo(center.x, center.y - scaled * 1.25f)
                lineTo(center.x + scaled * 0.45f, center.y)
                lineTo(center.x, center.y + scaled * 0.4f)
                lineTo(center.x - scaled * 0.45f, center.y)
                close()
            }
            drawPath(path = facet, color = Color(0xFFB3E5FC))
        }
        FunBirdPickupKind.SHIELD -> {
            drawCircle(color = Color(0x5564FFDA), radius = scaled * 1.6f, center = center)
            drawCircle(color = Color(0xFF1DE9B6), radius = scaled * 1.1f, center = center, style = Stroke(scaled * 0.34f))
            drawCircle(color = Color(0xFFE0F2F1), radius = scaled * 0.5f, center = center)
        }
        FunBirdPickupKind.DOUBLE -> {
            val star = Path()
            repeat(10) { point ->
                val reach = if (point % 2 == 0) scaled * 1.35f else scaled * 0.6f
                val angle = -PI / 2 + point * PI / 5
                val px = center.x + (reach * cos(angle)).toFloat()
                val py = center.y + (reach * sin(angle)).toFloat()
                if (point == 0) star.moveTo(px, py) else star.lineTo(px, py)
            }
            star.close()
            drawCircle(color = Color(0x55EA80FC), radius = scaled * 1.7f, center = center)
            drawPath(path = star, color = Color(0xFFE040FB))
            drawCircle(color = Color(0xFFF8BBD0), radius = scaled * 0.32f, center = center)
        }
    }
}

internal fun DrawScope.drawShieldAura(center: Offset, radius: Float, pulse: Float) {
    drawCircle(color = Color(0x3364FFDA), radius = radius * (1.02f + 0.05f * pulse), center = center)
    drawCircle(
        color = Color(0xFF1DE9B6),
        radius = radius * (1.02f + 0.05f * pulse),
        center = center,
        style = Stroke(radius * 0.09f),
    )
}

internal fun DrawScope.drawBird(
    center: Offset,
    bodyWidth: Float,
    bodyHeight: Float,
    headRadius: Float,
    wingWidth: Float,
    wingHeight: Float,
    bodyColor: Color,
    wingColor: Color,
    bellyColor: Color,
    beakColor: Color,
    eyeColor: Color,
    eyeHighlightColor: Color,
    crestColor: Color,
    cheekColor: Color
) {
    val bodyRect = Rect(
        left = center.x - bodyWidth / 2f,
        top = center.y - bodyHeight / 2f,
        right = center.x + bodyWidth / 2f,
        bottom = center.y + bodyHeight / 2f
    )
    drawOval(
        color = bodyColor,
        topLeft = Offset(bodyRect.left, bodyRect.top),
        size = Size(bodyRect.width, bodyRect.height)
    )

    val bellyRect = Rect(
        left = bodyRect.left + bodyWidth * 0.28f,
        top = center.y - bodyHeight * 0.05f,
        right = bodyRect.right - bodyWidth * 0.08f,
        bottom = bodyRect.bottom - bodyHeight * 0.08f
    )
    drawOval(
        color = bellyColor,
        topLeft = Offset(bellyRect.left, bellyRect.top),
        size = Size(bellyRect.width, bellyRect.height)
    )

    val tailPath = Path().apply {
        moveTo(bodyRect.left + bodyWidth * 0.05f, center.y - bodyHeight * 0.1f)
        lineTo(bodyRect.left - bodyWidth * 0.22f, center.y - bodyHeight * 0.38f)
        lineTo(bodyRect.left - bodyWidth * 0.28f, center.y)
        lineTo(bodyRect.left - bodyWidth * 0.2f, center.y + bodyHeight * 0.36f)
        lineTo(bodyRect.left + bodyWidth * 0.05f, center.y + bodyHeight * 0.1f)
        close()
    }
    drawPath(path = tailPath, color = wingColor.copy(alpha = 0.95f))

    val wingRect = Rect(
        left = center.x - wingWidth * 0.75f,
        top = center.y - wingHeight * 0.35f,
        right = center.x + wingWidth * 0.35f,
        bottom = center.y + wingHeight * 0.7f
    )
    drawOval(
        color = wingColor,
        topLeft = Offset(wingRect.left, wingRect.top),
        size = Size(wingRect.width, wingRect.height)
    )

    val headCenter = Offset(
        x = center.x + bodyWidth * 0.32f,
        y = center.y - bodyHeight * 0.12f
    )
    val crestPath = Path().apply {
        moveTo(headCenter.x - headRadius * 0.35f, headCenter.y - headRadius * 1.05f)
        quadraticTo(
            headCenter.x,
            headCenter.y - headRadius * 1.7f,
            headCenter.x + headRadius * 0.4f,
            headCenter.y - headRadius * 1.05f
        )
        lineTo(headCenter.x + headRadius * 0.12f, headCenter.y - headRadius * 0.6f)
        lineTo(headCenter.x - headRadius * 0.18f, headCenter.y - headRadius * 0.7f)
        close()
    }
    drawPath(path = crestPath, color = crestColor)

    drawCircle(
        color = bodyColor,
        radius = headRadius * 1.05f,
        center = headCenter
    )

    val beakPath = Path().apply {
        moveTo(headCenter.x + headRadius * 0.65f, headCenter.y - headRadius * 0.1f)
        lineTo(headCenter.x + headRadius * 1.45f, headCenter.y - headRadius * 0.3f)
        lineTo(headCenter.x + headRadius * 1.5f, headCenter.y + headRadius * 0.15f)
        lineTo(headCenter.x + headRadius * 0.7f, headCenter.y + headRadius * 0.35f)
        close()
    }
    drawPath(path = beakPath, color = beakColor)

    val eyeCenter = Offset(
        x = headCenter.x + headRadius * 0.28f,
        y = headCenter.y - headRadius * 0.05f
    )
    drawCircle(
        color = Color.White,
        radius = headRadius * 0.42f,
        center = eyeCenter
    )
    drawCircle(
        color = eyeColor,
        radius = headRadius * 0.2f,
        center = eyeCenter + Offset(headRadius * 0.05f, 0f)
    )
    drawCircle(
        color = eyeHighlightColor,
        radius = headRadius * 0.1f,
        center = eyeCenter + Offset(headRadius * 0.15f, -headRadius * 0.12f)
    )

    drawCircle(
        color = cheekColor,
        radius = headRadius * 0.22f,
        center = headCenter + Offset(-headRadius * 0.25f, headRadius * 0.3f)
    )
}
