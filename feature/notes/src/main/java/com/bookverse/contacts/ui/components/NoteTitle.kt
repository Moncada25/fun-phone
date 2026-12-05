package com.bookverse.contacts.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.bookverse.contacts.feature.notes.R

@Composable
fun NoteTitle(
    value: String,
    modifier: Modifier = Modifier,
    onValueChange: ((String) -> Unit)? = null,
    editable: Boolean = true,
) {
    val scheme = MaterialTheme.colorScheme
    val style = MaterialTheme.typography.headlineSmall.copy(
        color = scheme.onBackground,
        fontWeight = FontWeight.Bold,
    )
    BasicTextField(
        value = value,
        onValueChange = onValueChange ?: {},
        modifier = modifier.fillMaxWidth(),
        readOnly = !editable,
        textStyle = style,
        cursorBrush = SolidColor(scheme.primary),
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        decorationBox = { innerTextField ->
            Box(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                if (value.isEmpty()) {
                    Text(
                        text = stringResource(R.string.title),
                        style = style,
                        color = scheme.onSurfaceVariant,
                    )
                }
                innerTextField()
            }
        },
    )
}
