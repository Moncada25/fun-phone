package com.bookverse.contacts.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.core.graphics.toColorInt
import com.bookverse.contacts.core.ui.R
import com.bookverse.contacts.data.model.ContactTag
import com.bookverse.contacts.ui.viewmodel.AppSettingsViewModel
import kotlin.math.roundToInt

@Composable
fun TagFormDialog(
    tag: ContactTag?,
    appSettingsViewModel: AppSettingsViewModel,
    onDismiss: () -> Unit,
    onSave: (name: String, colorHex: String) -> Unit,
    existingNames: Collection<String> = emptyList(),
) {
    val accentColor = MaterialTheme.colorScheme.primary

    var name by rememberSaveable(tag?.id) { mutableStateOf(tag?.name.orEmpty()) }
    var colorHex by rememberSaveable(tag?.id) {
        mutableStateOf(tag?.colorHex ?: accentColor.toTagHex())
    }
    var showColorPicker by remember { mutableStateOf(false) }
    val selectedColor = remember(colorHex, accentColor) {
        parseTagColorOrDefault(colorHex, accentColor)
    }

    val initialColorHex = remember(tag?.id) { tag?.colorHex ?: accentColor.toTagHex() }
    val nameTaken = isTagNameTaken(name, tag?.name, existingNames)
    FormSheet(
        title = stringResource(if (tag == null) R.string.create_tag else R.string.edit_tag),
        onDismiss = onDismiss,
        onConfirm = {
            onSave(
                name.trim(),
                colorHex.ifBlank { accentColor.toTagHex() },
            )
        },
        confirmEnabled = name.isNotBlank() && !nameTaken,
        hasUnsavedChanges = name != tag?.name.orEmpty() || colorHex != initialColorHex,
    ) {
        TextField(
            value = name,
            onValueChange = { name = it },
            label = stringResource(R.string.tag_name),
            modifier = Modifier.fillMaxWidth(),
            isError = nameTaken,
            supportingText = if (nameTaken) stringResource(R.string.tag_name_exists) else null,
        )
        ColorChoiceRow(
            label = stringResource(R.string.tag_color),
            color = selectedColor,
            valueText = selectedColor.toTagHex(),
            actionLabel = stringResource(R.string.edit),
            onClick = { showColorPicker = true },
        )
    }

    if (showColorPicker) {
        ColorPickerDialog(
            initialColor = selectedColor,
            onColorSelected = {
                colorHex = it.toTagHex()
                showColorPicker = false
            },
            onDismiss = { showColorPicker = false },
            appSettingsViewModel = appSettingsViewModel,
        )
    }
}

internal fun isTagNameTaken(
    name: String,
    currentName: String?,
    existingNames: Collection<String>,
): Boolean {
    val trimmed = name.trim()
    if (trimmed.isEmpty() || trimmed.equals(currentName?.trim(), ignoreCase = true)) return false
    return existingNames.any { it.trim().equals(trimmed, ignoreCase = true) }
}

private fun parseTagColorOrDefault(colorHex: String?, fallback: Color): Color {
    return runCatching { Color((colorHex ?: "").toColorInt()) }.getOrElse { fallback }
}

private fun Color.toTagHex(): String {
    val r = (red * 255).roundToInt().coerceIn(0, 255)
    val g = (green * 255).roundToInt().coerceIn(0, 255)
    val b = (blue * 255).roundToInt().coerceIn(0, 255)
    return String.format("#%02X%02X%02X", r, g, b)
}
