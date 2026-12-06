package com.bookverse.contacts.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.bookverse.contacts.feature.tools.R
import com.bookverse.contacts.core.ui.R as CoreUiR

@Composable
fun CollageStyleDialog(
    onLayoutSelected: (CollageLayout) -> Unit,
    onDismiss: () -> Unit,
) {
    var selected by remember { mutableStateOf(DEFAULT_COLLAGE_LAYOUT) }

    FormSheet(
        title = stringResource(R.string.paint_collage_title),
        onDismiss = onDismiss,
        onConfirm = { onLayoutSelected(selected) },
        confirmLabel = stringResource(CoreUiR.string.confirm),
        hasUnsavedChanges = selected != DEFAULT_COLLAGE_LAYOUT,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            CollageLayout.entries.chunked(COLLAGE_GRID_COLUMNS).forEach { rowLayouts ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    rowLayouts.forEach { layout ->
                        CollageLayoutItem(
                            layout = layout,
                            isSelected = layout == selected,
                            onClick = { selected = layout },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    repeat(COLLAGE_GRID_COLUMNS - rowLayouts.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun CollageLayoutItem(
    layout: CollageLayout,
    isSelected: Boolean,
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
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .border(borderWidth, borderColor, RoundedCornerShape(12.dp))
            .background(containerColor)
            .selectable(
                selected = isSelected,
                role = Role.RadioButton,
                onClick = onClick,
            )
            .padding(6.dp),
    ) {
        Canvas(modifier = Modifier.size(64.dp)) {
            drawCollagePreview(layout, contentColor)
        }
        Text(
            text = stringResource(layout.labelRes),
            style = MaterialTheme.typography.labelSmall,
            color = contentColor,
            textAlign = TextAlign.Center,
            maxLines = 1,
        )
    }
}

private fun DrawScope.drawCollagePreview(
    layout: CollageLayout,
    contentColor: Color,
) {
    val w = size.width
    val h = size.height
    val fill = contentColor.copy(alpha = 0.25f)
    val stroke = contentColor.copy(alpha = 0.5f)

    collageCellRects(layout, w, h, gap = 3f).forEach { rect ->
        drawRect(
            color = fill,
            topLeft = Offset(rect.left, rect.top),
            size = Size(rect.width(), rect.height()),
        )
        drawRect(
            color = stroke,
            topLeft = Offset(rect.left, rect.top),
            size = Size(rect.width(), rect.height()),
            style = Stroke(width = 1.5f),
        )
    }
}

private val DEFAULT_COLLAGE_LAYOUT = CollageLayout.FOUR_GRID

private const val COLLAGE_GRID_COLUMNS = 3
