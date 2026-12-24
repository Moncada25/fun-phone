package com.bookverse.contacts.ui.screens.calls

import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import com.bookverse.contacts.domain.call.CallArtLayer
import com.bookverse.contacts.domain.call.CallArtStop
import com.bookverse.contacts.domain.call.CallBackgroundArt
import com.bookverse.contacts.domain.call.CallBackgroundPreset
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun CallBackgroundArtwork(
    preset: CallBackgroundPreset,
    modifier: Modifier = Modifier,
) {
    Spacer(
        modifier = modifier
            .graphicsLayer {
                compositingStrategy = CompositingStrategy.Offscreen
                clip = true
            }
            .drawWithCache {
                val drawArt = prepareArt(preset.art, size)
                onDrawBehind { drawArt() }
            },
    )
}

@Composable
fun CallBackgroundThumbnail(
    preset: CallBackgroundPreset,
    modifier: Modifier = Modifier,
) {
    Spacer(
        modifier = modifier.drawWithCache {
            val image = ImageBitmap(
                width = ceil(size.width).toInt().coerceAtLeast(1),
                height = ceil(size.height).toInt().coerceAtLeast(1),
            )
            CanvasDrawScope().draw(this, layoutDirection, Canvas(image), size, prepareArt(preset.art, size))
            onDrawBehind { drawImage(image) }
        },
    )
}

private fun prepareArt(art: CallBackgroundArt, size: Size): DrawScope.() -> Unit {
    val base = verticalBrush(art.base, top = 0f, bottom = size.height)
    val layers = art.layers.map { layer -> prepareLayer(layer, size) }
    return {
        drawRect(base)
        layers.forEach { draw -> draw() }
    }
}

private fun prepareLayer(layer: CallArtLayer, size: Size): DrawScope.() -> Unit = when (layer) {
    is CallArtLayer.Glow -> prepareGlow(layer, size)
    is CallArtLayer.Disc -> prepareDisc(layer, size)
    is CallArtLayer.Ridge -> prepareRidge(layer, size)
    is CallArtLayer.Stars -> prepareStars(layer, size)
    is CallArtLayer.Contours -> prepareContours(layer, size)
}

private fun prepareGlow(glow: CallArtLayer.Glow, size: Size): DrawScope.() -> Unit {
    val color = Color(glow.color)
    val stops = Array(CallBackgroundArt.MAX_GRADIENT_COLORS) { index ->
        val distance = index / (CallBackgroundArt.MAX_GRADIENT_COLORS - 1f)
        distance to color.copy(alpha = glow.alphaAt(distance))
    }
    val center = size.pointAt(glow.x, glow.y)
    val radius = (glow.radius * size.width).coerceAtLeast(1f)
    val brush = Brush.radialGradient(colorStops = stops, center = center, radius = radius)
    val stretch = (glow.verticalRadius * size.height / radius).coerceAtLeast(MIN_GLOW_STRETCH)
    val topLeft = Offset(0f, center.y - center.y / stretch)
    val area = Size(size.width, size.height / stretch)
    return {
        scale(scaleX = 1f, scaleY = stretch, pivot = center) {
            drawRect(brush = brush, topLeft = topLeft, size = area)
        }
    }
}

private fun prepareDisc(disc: CallArtLayer.Disc, size: Size): DrawScope.() -> Unit {
    val center = size.pointAt(disc.x, disc.y)
    val radius = disc.radius * size.minDimension
    return { drawCircle(color = Color(disc.color), radius = radius, center = center) }
}

private fun prepareRidge(ridge: CallArtLayer.Ridge, size: Size): DrawScope.() -> Unit {
    val segments = (ridge.heights.size - 1) * if (ridge.rounded) ROUNDED_RIDGE_STEPS else 1
    val path = Path().apply {
        moveTo(0f, size.height)
        repeat(segments + 1) { index ->
            val x = index / segments.toFloat()
            lineTo(x * size.width, ridge.heightAt(x) * size.height)
        }
        lineTo(size.width, size.height)
        close()
    }
    val brush = verticalBrush(
        stops = listOf(CallArtStop(0f, ridge.topColor), CallArtStop(1f, ridge.bottomColor)),
        top = ridge.top * size.height,
        bottom = ridge.bottom * size.height,
    )
    return { drawPath(path, brush) }
}

private fun prepareStars(layer: CallArtLayer.Stars, size: Size): DrawScope.() -> Unit {
    return {
        layer.stars.forEach { star ->
            drawCircle(
                color = Color.White.copy(alpha = star.alpha),
                radius = star.radius * size.minDimension,
                center = size.pointAt(star.x, star.y),
            )
        }
    }
}

private fun prepareContours(contours: CallArtLayer.Contours, size: Size): DrawScope.() -> Unit {
    val center = size.pointAt(contours.x, contours.y)
    val color = Color(contours.color)
    val stroke = Stroke(width = size.minDimension * CONTOUR_STROKE)
    val rings = List(contours.rings) { index ->
        val ring = index + 1
        val path = Path().apply {
            repeat(CONTOUR_POINTS) { point ->
                val angle = 2f * PI.toFloat() * point / CONTOUR_POINTS
                val radius = contours.radiusAt(ring, angle) * size.width
                val x = center.x + radius * cos(angle)
                val y = center.y + radius * CallArtLayer.Contours.STRETCH * sin(angle)
                if (point == 0) moveTo(x, y) else lineTo(x, y)
            }
            close()
        }
        path to color.copy(alpha = contours.alphaOf(ring))
    }
    return { rings.forEach { (path, ringColor) -> drawPath(path, ringColor, style = stroke) } }
}

private fun verticalBrush(stops: List<CallArtStop>, top: Float, bottom: Float): Brush = Brush.verticalGradient(
    colorStops = stops.map { it.position to Color(it.color) }.toTypedArray(),
    startY = top,
    endY = bottom,
)

private fun Size.pointAt(x: Float, y: Float) = Offset(x * width, y * height)

private const val ROUNDED_RIDGE_STEPS = 24
private const val CONTOUR_POINTS = 120
private const val CONTOUR_STROKE = 0.0028f
private const val MIN_GLOW_STRETCH = 0.01f
