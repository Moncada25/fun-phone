package com.bookverse.contacts.ui.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.bookverse.contacts.feature.settings.R
import com.bookverse.contacts.ui.components.AppButton
import com.bookverse.contacts.ui.components.AppButtonVariant
import com.bookverse.contacts.ui.screens.calls.IncomingCallPreviewDialog
import com.bookverse.contacts.ui.screens.calls.rememberCallBackground
import com.bookverse.contacts.core.ui.R as CoreUiR

@Composable
internal fun CallAnswerStyleSheet(
    options: List<String>,
    selectedStyle: String,
    onSelected: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var showPreview by rememberSaveable { mutableStateOf(false) }

    SettingsSheetScaffold(
        title = stringResource(R.string.call_answer_style_title),
        subtitle = stringResource(R.string.call_answer_style_description),
        onDismiss = onDismiss,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            options.forEach { style ->
                SettingsChoiceRow(
                    label = stringResource(callAnswerStyleLabelRes(style)),
                    selected = style == selectedStyle,
                    onClick = { onSelected(style) },
                )
            }
        }
        AppButton(
            text = stringResource(CoreUiR.string.incoming_call_preview_title),
            onClick = { showPreview = true },
            variant = AppButtonVariant.Secondary,
            icon = Icons.Default.Visibility,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 16.dp)
                .testTag(CALL_ANSWER_STYLE_PREVIEW_BUTTON_TAG),
        )
    }

    if (showPreview) {
        val callBackground = rememberCallBackground(contactImage = null)
        IncomingCallPreviewDialog(
            displayName = stringResource(R.string.call_answer_style_preview_caller),
            phoneLabel = stringResource(CoreUiR.string.phone_type_mobile) + " · " + CALL_ANSWER_STYLE_PREVIEW_NUMBER,
            photoUri = null,
            backgroundUri = callBackground.image,
            backgroundPreset = callBackground.preset,
            callAnswerStyle = selectedStyle,
            canReplyWithMessage = true,
            onDismiss = { showPreview = false },
        )
    }
}

internal const val CALL_ANSWER_STYLE_PREVIEW_BUTTON_TAG = "call_answer_style_preview_button"
private const val CALL_ANSWER_STYLE_PREVIEW_NUMBER = "+1 555 0100"
