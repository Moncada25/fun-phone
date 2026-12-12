package com.bookverse.contacts.ui.screens.qr

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Circle
import androidx.compose.material.icons.filled.RoundedCorner
import androidx.compose.material.icons.filled.Square
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.bookverse.contacts.feature.qr.R
import com.bookverse.contacts.ui.components.IconSegment
import com.bookverse.contacts.ui.components.IconSegmentedRow
import com.bookverse.contacts.utils.QrModuleShape
import com.bookverse.contacts.utils.QrPresetColor
import com.bookverse.contacts.utils.QrStyle

@Composable
internal fun QrStylePicker(
    style: QrStyle,
    onStyleChange: (QrStyle) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = stringResource(R.string.qr_style_color),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .selectableGroup(),
        ) {
            QrPresetColor.entries.forEach { preset ->
                QrColorSwatch(
                    preset = preset,
                    selected = preset.argb == style.colorArgb,
                    onClick = { onStyleChange(style.copy(colorArgb = preset.argb)) },
                )
            }
        }
        Text(
            text = stringResource(R.string.qr_style_shape),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        val shapes = QrModuleShape.entries
        IconSegmentedRow(
            segments = shapes.map { IconSegment(stringResource(it.labelRes()), it.icon()) },
            selectedIndex = shapes.indexOf(style.moduleShape),
            onSelected = { onStyleChange(style.copy(moduleShape = shapes[it])) },
        )
    }
}

@Composable
private fun QrColorSwatch(
    preset: QrPresetColor,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val label = stringResource(preset.labelRes())
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(if (selected) 40.dp else 32.dp)
                .border(
                    width = if (selected) 2.dp else 1.dp,
                    color = if (selected) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.outlineVariant
                    },
                    shape = CircleShape,
                )
                .padding(if (selected) 4.dp else 0.dp)
                .background(Color(preset.argb), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            if (selected) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@StringRes
private fun QrPresetColor.labelRes(): Int = when (this) {
    QrPresetColor.BLACK -> R.string.qr_color_black
    QrPresetColor.NAVY -> R.string.qr_color_navy
    QrPresetColor.GREEN -> R.string.qr_color_green
    QrPresetColor.RED -> R.string.qr_color_red
    QrPresetColor.PURPLE -> R.string.qr_color_purple
    QrPresetColor.TEAL -> R.string.qr_color_teal
    QrPresetColor.BROWN -> R.string.qr_color_brown
    QrPresetColor.SLATE -> R.string.qr_color_slate
}

@StringRes
private fun QrModuleShape.labelRes(): Int = when (this) {
    QrModuleShape.SQUARE -> R.string.qr_shape_square
    QrModuleShape.ROUNDED -> R.string.qr_shape_rounded
    QrModuleShape.DOTS -> R.string.qr_shape_dots
}

private fun QrModuleShape.icon(): ImageVector = when (this) {
    QrModuleShape.SQUARE -> Icons.Default.Square
    QrModuleShape.ROUNDED -> Icons.Default.RoundedCorner
    QrModuleShape.DOTS -> Icons.Default.Circle
}
