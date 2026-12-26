package com.bookverse.contacts.ui.screens.calls

import android.graphics.Bitmap
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.bookverse.contacts.domain.call.CallArtLayer
import com.bookverse.contacts.domain.call.CallArtStop
import com.bookverse.contacts.domain.call.CallBackgroundArt
import com.bookverse.contacts.domain.call.CallBackgroundPreset
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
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
    val center = size.pointAt(glow.x, glow.y)
    val radiusX = glow.radius * size.width
    val radiusY = glow.verticalRadius * size.height
    val offset = IntOffset((center.x - radiusX).roundToInt(), (center.y - radiusY).roundToInt())
    val area = IntSize((2 * radiusX).roundToInt().coerceAtLeast(1), (2 * radiusY).roundToInt().coerceAtLeast(1))
    val tint = ColorFilter.tint(Color(glow.color))
    return {
        drawImage(image = GlowMask, dstOffset = offset, dstSize = area, alpha = glow.alpha, colorFilter = tint)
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

private fun verticalBrush(stops: List<CallArtStop>, top: Float, bottom: Float): Brush {
    val end = stops.last().position
    return Brush.verticalGradient(
        colorStops = stops.map { it.position / end to Color(it.color) }.toTypedArray(),
        startY = top,
        endY = top + (bottom - top) * end,
    )
}

private val GlowMask: ImageBitmap by lazy {
    val center = GLOW_MASK_SIZE / 2f
    val pixels = IntArray(GLOW_MASK_SIZE * GLOW_MASK_SIZE) { index ->
        val x = (index % GLOW_MASK_SIZE + 0.5f - center) / center
        val y = (index / GLOW_MASK_SIZE + 0.5f - center) / center
        Color.White.copy(alpha = CallArtLayer.Glow.falloff(hypot(x, y))).toArgb()
    }
    Bitmap.createBitmap(pixels, GLOW_MASK_SIZE, GLOW_MASK_SIZE, Bitmap.Config.ARGB_8888).asImageBitmap()
}

private fun Size.pointAt(x: Float, y: Float) = Offset(x * width, y * height)

private const val ROUNDED_RIDGE_STEPS = 24
private const val CONTOUR_POINTS = 120
private const val CONTOUR_STROKE = 0.0028f
private const val GLOW_MASK_SIZE = 256
