package com.bookverse.contacts.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.bookverse.contacts.feature.tools.R
import java.text.NumberFormat
import com.bookverse.contacts.core.ui.R as CoreUiR

@Composable
fun BrushSizeDialog(
    initialSize: Float,
    onSizeSelected: (Float) -> Unit,
    onDismiss: () -> Unit,
) {
    var brushSize by remember { mutableFloatStateOf(initialSize) }
    val numberFormat = remember { NumberFormat.getIntegerInstance() }

    FormSheet(
        title = stringResource(R.string.brush_size),
        onDismiss = onDismiss,
        onConfirm = { onSizeSelected(brushSize) },
        confirmLabel = stringResource(CoreUiR.string.apply),
        hasUnsavedChanges = brushSize != initialSize,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = numberFormat.format(MIN_BRUSH_SIZE.toInt()),
                    style = MaterialTheme.typography.bodySmall,
                )

                Slider(
                    value = brushSize,
                    onValueChange = { brushSize = it },
                    valueRange = MIN_BRUSH_SIZE..MAX_BRUSH_SIZE,
                    steps = BRUSH_SIZE_STEPS,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 8.dp),
                )

                Text(
                    text = numberFormat.format(MAX_BRUSH_SIZE.toInt()),
                    style = MaterialTheme.typography.bodySmall,
                )
            }

            Text(
                text = stringResource(R.string.brush_size_value, brushSize.toInt()),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
    }
}

private const val MIN_BRUSH_SIZE = 5f
private const val MAX_BRUSH_SIZE = 50f
private const val BRUSH_SIZE_STEPS = 9
