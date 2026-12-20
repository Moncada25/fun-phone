package com.bookverse.contacts.ui.navigation

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.sin

@Composable
internal fun DockAnimatedIcon(
    tab: NavigationItem,
    emphasis: Float,
    plays: Int,
    tint: Color,
    contentDescription: String?,
    modifier: Modifier = Modifier,
) {
    val motion = remember { Animatable(1f) }
    LaunchedEffect(plays) {
        if (plays > 0) {
            motion.snapTo(0f)
            motion.animateTo(1f, tween(dockMotionMillis(tab), easing = LinearEasing))
        }
    }
    Box(
        modifier = if (contentDescription == null) {
            modifier
        } else {
            modifier.semantics {
                this.contentDescription = contentDescription
                role = Role.Image
            }
        },
    ) {
        when (tab) {
            NavigationItem.Recents -> HistoryClock(progress = { motion.value }, tint = tint)
            else -> {
                val layer = Modifier.fillMaxSize().graphicsLayer {
                    val progress = motion.value
                    when (tab) {
                        NavigationItem.Favorites -> {
                            val beat = heartBeatScale(progress)
                            scaleX = beat
                            scaleY = beat
                        }
                        NavigationItem.Contacts -> {
                            cameraDistance = 12f * density
                            rotationY = 360f * FastOutSlowInEasing.transform(progress)
                        }
                        else -> {
                            val swell = 1f + 0.18f * sin(progress * PI).toFloat()
                            rotationZ = 360f * FastOutSlowInEasing.transform(progress)
                            scaleX = swell
                            scaleY = swell
                        }
                    }
                }
                Icon(
                    tab.outlinedIcon,
                    contentDescription = null,
                    tint = tint,
                    modifier = layer.graphicsLayer { alpha = 1f - emphasis },
                )
                Icon(
                    tab.icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = layer.graphicsLayer { alpha = emphasis },
                )
            }
        }
    }
}

@Composable
private fun HistoryClock(progress: () -> Float, tint: Color) {
    Icon(
        HistoryRing,
        contentDescription = null,
        tint = tint,
        modifier = Modifier.fillMaxSize().graphicsLayer {
            rotationZ = -HISTORY_RING_SWING * sin(progress() * PI).toFloat()
        },
    )
    Canvas(Modifier.fillMaxSize()) {
        val unit = size.minDimension / 24f
        val turn = FastOutSlowInEasing.transform(progress())
        val stroke = 2f * unit
        rotate(-720f * turn) {
            drawLine(tint, center, Offset(center.x, center.y - 5f * unit), stroke, StrokeCap.Round)
        }
        rotate(-360f * turn) {
            drawLine(tint, center, Offset(center.x + 4f * unit, center.y + 2f * unit), stroke, StrokeCap.Round)
        }
    }
}

internal fun heartBeatScale(progress: Float): Float {
    val clamped = progress.coerceIn(0f, 1f)
    val next = HEART_BEAT.indexOfFirst { it.first >= clamped }.coerceAtLeast(1)
    val (startAt, startScale) = HEART_BEAT[next - 1]
    val (endAt, endScale) = HEART_BEAT[next]
    val local = FastOutSlowInEasing.transform((clamped - startAt) / (endAt - startAt))
    return startScale + (endScale - startScale) * local
}

internal fun dockMotionMillis(tab: NavigationItem): Int = when (tab) {
    NavigationItem.Recents -> 1000
    NavigationItem.Contacts -> 650
    else -> 750
}

private const val HISTORY_RING_SWING = 28f

private val HEART_BEAT = listOf(
    0f to 1f,
    0.18f to 1.3f,
    0.36f to 0.94f,
    0.56f to 1.2f,
    0.78f to 0.98f,
    1f to 1f,
)

private val HistoryRing: ImageVector = ImageVector.Builder(
    name = "HistoryRing",
    defaultWidth = 24.dp,
    defaultHeight = 24.dp,
    viewportWidth = 24f,
    viewportHeight = 24f,
).apply {
    path(
        stroke = SolidColor(Color.Black),
        strokeLineWidth = 2f,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round,
    ) {
        moveTo(3f, 12f)
        arcToRelative(9f, 9f, 0f, true, false, 9f, -9f)
        arcToRelative(9.75f, 9.75f, 0f, false, false, -6.74f, 2.74f)
        lineTo(3f, 8f)
    }
    path(
        stroke = SolidColor(Color.Black),
        strokeLineWidth = 2f,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round,
    ) {
        moveTo(3f, 3f)
        verticalLineToRelative(5f)
        horizontalLineToRelative(5f)
    }
}.build()
