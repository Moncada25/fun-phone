package com.bookverse.contacts.ui.screens.settings

import android.graphics.Bitmap
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

internal fun createShortcutBitmap(
    painter: Painter,
    density: Density,
    layoutDirection: LayoutDirection,
    backgroundColor: Color,
    iconColor: Color
): Bitmap {
    val sizePx = with(density) { 108.dp.toPx().roundToInt() }
    val imageBitmap = ImageBitmap(sizePx, sizePx)
    val canvas = Canvas(imageBitmap)
    val drawScope = CanvasDrawScope()
    val totalSize = Size(sizePx.toFloat(), sizePx.toFloat())
    val iconSize = sizePx * 0.9f
    val offset = (sizePx - iconSize) / 2f
    drawScope.draw(
        density = density,
        layoutDirection = layoutDirection,
        canvas = canvas,
        size = totalSize
    ) {
        drawRoundRect(
            color = backgroundColor,
            size = totalSize,
            cornerRadius = CornerRadius(sizePx * 0.22f, sizePx * 0.22f)
        )
        withTransform({
            translate(left = offset, top = offset)
        }) {
            with(painter) {
                draw(
                    size = Size(iconSize, iconSize),
                    alpha = 1f,
                    colorFilter = ColorFilter.tint(iconColor)
                )
            }
        }
    }
    return imageBitmap.asAndroidBitmap()
}
