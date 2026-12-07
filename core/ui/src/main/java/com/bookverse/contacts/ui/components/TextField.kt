package com.bookverse.contacts.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.bookverse.contacts.settings.Country

object AppTextFieldDefaults {
    val Shape = RoundedCornerShape(12.dp)

    fun capitalizationFor(keyboardType: KeyboardType): KeyboardCapitalization = when (keyboardType) {
        KeyboardType.Text -> KeyboardCapitalization.Sentences
        else -> KeyboardCapitalization.None
    }

    @Composable
    fun colors(): TextFieldColors {
        val colorScheme = MaterialTheme.colorScheme
        return OutlinedTextFieldDefaults.colors(
            focusedBorderColor = colorScheme.primary,
            unfocusedBorderColor = colorScheme.outline,
            focusedLabelColor = colorScheme.primary,
            unfocusedLabelColor = colorScheme.onSurfaceVariant,
            cursorColor = colorScheme.primary,
            focusedContainerColor = Color.Transparent,
            unfocusedContainerColor = Color.Transparent,
            disabledContainerColor = Color.Transparent,
            errorContainerColor = Color.Transparent,
            selectionColors = selectionColors(),
        )
    }

    @Composable
    fun selectionColors(): TextSelectionColors = TextSelectionColors(
        handleColor = MaterialTheme.colorScheme.primary,
        backgroundColor = MaterialTheme.colorScheme.primaryContainer,
    )
}

@Composable
fun TextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String?,
    modifier: Modifier = Modifier,
    imeAction: ImeAction = ImeAction.Done,
    keyboardType: KeyboardType = KeyboardType.Text,
    capitalization: KeyboardCapitalization = AppTextFieldDefaults.capitalizationFor(keyboardType),
    autoCorrectEnabled: Boolean? = null,
    onDone: (() -> Unit)? = null,
    keyboardActions: KeyboardActions? = null,
    singleLine: Boolean = true,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    isError: Boolean = false,
    supportingText: String? = null,
    placeholder: String? = null,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    textStyle: TextStyle = LocalTextStyle.current,
    showCountryFlag: Boolean = false,
    selectedCountry: Country? = null,
    onCountrySelected: ((Country?) -> Unit)? = null,
    leadingIcon: @Composable (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
    visualTransformation: VisualTransformation = VisualTransformation.None,
) {
    val textColor = MaterialTheme.colorScheme.onSurface
    var showCountryDialog by remember { mutableStateOf(false) }

    OutlinedTextField(
        value = value,
        isError = isError,
        onValueChange = onValueChange,
        label = label?.let { text -> { Text(text) } },
        placeholder = placeholder?.let { text -> { Text(text) } },
        supportingText = supportingText?.let { text ->
            {
                Text(
                    text = text,
                    modifier = if (isError) {
                        Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                    } else {
                        Modifier
                    },
                )
            }
        },
        leadingIcon = if (showCountryFlag) {
            {
                Row(
                    modifier = Modifier
                        .clickable {
                            if (onCountrySelected != null) showCountryDialog = true
                        }
                        .padding(start = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = selectedCountry?.flag ?: "🌍",
                        style = MaterialTheme.typography.titleLarge,
                    )
                    if (selectedCountry != null) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = selectedCountry.code,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Bold,
                            color = textColor,
                        )
                    }
                }
            }
        } else {
            leadingIcon
        },
        trailingIcon = trailingIcon,
        visualTransformation = visualTransformation,
        shape = AppTextFieldDefaults.Shape,
        keyboardOptions = KeyboardOptions(
            keyboardType = keyboardType,
            imeAction = imeAction,
            capitalization = capitalization,
            autoCorrectEnabled = autoCorrectEnabled,
        ),
        keyboardActions = keyboardActions ?: if (onDone != null) {
            KeyboardActions(
                onDone = { if (value.isNotEmpty()) onDone.invoke() },
            )
        } else {
            KeyboardActions.Default
        },
        singleLine = singleLine,
        minLines = minLines,
        maxLines = maxLines,
        enabled = enabled,
        readOnly = readOnly,
        textStyle = textStyle,
        modifier = modifier,
        colors = AppTextFieldDefaults.colors(),
    )

    if (showCountryDialog && onCountrySelected != null) {
        CountrySelectDialog(
            onDismiss = { showCountryDialog = false },
            onCountrySelected = { country ->
                onCountrySelected(country)
                showCountryDialog = false
            },
            selectedCountry = selectedCountry
        )
    }
}
