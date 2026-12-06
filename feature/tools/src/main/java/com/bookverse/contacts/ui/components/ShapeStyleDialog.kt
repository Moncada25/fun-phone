package com.bookverse.contacts.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.bookverse.contacts.feature.tools.R
import com.bookverse.contacts.ui.viewmodel.PathType
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import com.bookverse.contacts.core.ui.R as CoreUiR

@Composable
fun ShapeStyleDialog(
    initialShape: PathType,
    initialFillMode: Boolean,
    onShapeSelected: (PathType, Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    var selectedShape by remember { mutableStateOf(initialShape) }
    var fillMode by remember { mutableStateOf(initialFillMode) }

    val availableShapes = listOf(
        PathType.CIRCLE,
        PathType.SQUARE,
        PathType.RECTANGLE,
        PathType.TRIANGLE,
        PathType.HEART,
        PathType.STAR,
    )

    FormSheet(
        title = stringResource(R.string.select_shape),
        onDismiss = onDismiss,
        onConfirm = { onShapeSelected(selectedShape, fillMode) },
        confirmLabel = stringResource(CoreUiR.string.apply),
        hasUnsavedChanges = selectedShape != initialShape || fillMode != initialFillMode,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            availableShapes.chunked(SHAPE_GRID_COLUMNS).forEach { rowShapes ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    rowShapes.forEach { shape ->
                        ShapeStyleItem(
                            shape = shape,
                            isSelected = selectedShape == shape,
                            isFilled = fillMode,
                            onClick = { selectedShape = shape },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    repeat(SHAPE_GRID_COLUMNS - rowShapes.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .toggleable(
                    value = fillMode,
                    role = Role.Switch,
                    onValueChange = { fillMode = it },
                )
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.fill_shape),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Switch(
                checked = fillMode,
                onCheckedChange = null,
            )
        }
    }
}

@Composable
private fun ShapeStyleItem(
    shape: PathType,
    isSelected: Boolean,
    isFilled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val containerColor = if (isSelected) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val contentColor = if (isSelected) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val borderColor = if (isSelected) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.outlineVariant
    }
    val borderWidth = if (isSelected) 2.dp else 1.dp

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .border(borderWidth, borderColor, RoundedCornerShape(12.dp))
            .background(containerColor)
            .selectable(
                selected = isSelected,
                role = Role.RadioButton,
                onClick = onClick,
            )
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            contentAlignment = Alignment.Center,
        ) {
            ShapePreview(
                shape = shape,
                isFilled = isFilled,
                color = contentColor,
            )
        }

        Text(
            text = getShapeLabel(shape),
            style = MaterialTheme.typography.labelSmall,
            color = contentColor,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun ShapePreview(
    shape: PathType,
    isFilled: Boolean,
    color: Color
) {
    Canvas(
        modifier = Modifier.size(40.dp)
    ) {
        val strokeWidth = 3f
        val drawStyle = if (isFilled) Fill else Stroke(width = strokeWidth)

        when (shape) {
            PathType.CIRCLE -> {
                drawCircle(
                    color = color,
                    radius = size.minDimension / 2.5f,
                    style = drawStyle
                )
            }
            PathType.SQUARE -> {
                val squareSize = size.minDimension / 1.5f
                val topLeft = Offset(
                    (size.width - squareSize) / 2,
                    (size.height - squareSize) / 2
                )
                drawRect(
                    color = color,
                    topLeft = topLeft,
                    size = Size(squareSize, squareSize),
                    style = drawStyle
                )
            }
            PathType.RECTANGLE -> {
                val rectWidth = size.width * 0.7f
                val rectHeight = size.height * 0.5f
                val topLeft = Offset(
                    (size.width - rectWidth) / 2,
                    (size.height - rectHeight) / 2
                )
                drawRect(
                    color = color,
                    topLeft = topLeft,
                    size = Size(rectWidth, rectHeight),
                    style = drawStyle
                )
            }
            PathType.TRIANGLE -> {
                drawTriangle(color, drawStyle)
            }
            PathType.HEART -> {
                drawHeart(color, drawStyle)
            }
            PathType.STAR -> {
                drawStar(color, drawStyle)
            }
            else -> {}
        }
    }
}

private fun DrawScope.drawTriangle(color: Color, drawStyle: androidx.compose.ui.graphics.drawscope.DrawStyle) {
    val path = Path().apply {
        val width = size.width * 0.7f
        val height = size.height * 0.6f
        val centerX = size.width / 2
        val top = (size.height - height) / 2
        val bottom = top + height

        moveTo(centerX, top)
        lineTo(centerX + width / 2, bottom)
        lineTo(centerX - width / 2, bottom)
        close()
    }
    drawPath(path, color, style = drawStyle)
}

private fun DrawScope.drawHeart(color: Color, drawStyle: androidx.compose.ui.graphics.drawscope.DrawStyle) {
    val path = Path().apply {
        val width = size.width * 0.7f
        val height = size.height * 0.65f
        val centerX = size.width / 2
        val top = (size.height - height) / 2

        moveTo(centerX, top + height * 0.3f)
        cubicTo(
            centerX - width / 2, top - height * 0.1f,
            centerX - width / 2, top + height * 0.5f,
            centerX, top + height
        )
        cubicTo(
            centerX + width / 2, top + height * 0.5f,
            centerX + width / 2, top - height * 0.1f,
            centerX, top + height * 0.3f
        )
        close()
    }
    drawPath(path, color, style = drawStyle)
}

private fun DrawScope.drawStar(color: Color, drawStyle: androidx.compose.ui.graphics.drawscope.DrawStyle) {
    val path = Path().apply {
        val outerRadius = min(size.width, size.height) * 0.4f
        val innerRadius = outerRadius * 0.4f
        val centerX = size.width / 2
        val centerY = size.height / 2
        val angleStep = Math.PI / 5

        for (i in 0 until 10) {
            val radius = if (i % 2 == 0) outerRadius else innerRadius
            val angle = i * angleStep - Math.PI / 2
            val x = centerX + (radius * cos(angle)).toFloat()
            val y = centerY + (radius * sin(angle)).toFloat()

            if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
    }
    drawPath(path, color, style = drawStyle)
}

@Composable
private fun getShapeLabel(shape: PathType): String {
    return when (shape) {
        PathType.CIRCLE -> stringResource(R.string.shape_circle)
        PathType.SQUARE -> stringResource(R.string.shape_square)
        PathType.RECTANGLE -> stringResource(R.string.shape_rectangle)
        PathType.TRIANGLE -> stringResource(R.string.shape_triangle)
        PathType.HEART -> stringResource(R.string.shape_heart)
        PathType.STAR -> stringResource(R.string.shape_star)
        else -> ""
    }
}

private const val SHAPE_GRID_COLUMNS = 3
