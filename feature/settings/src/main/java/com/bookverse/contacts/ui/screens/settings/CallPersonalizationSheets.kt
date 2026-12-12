package com.bookverse.contacts.ui.screens.settings

import android.net.Uri
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Image
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bookverse.contacts.domain.call.CallBackgroundChoice
import com.bookverse.contacts.domain.call.CallBackgroundPreset
import com.bookverse.contacts.domain.call.QuickReplyPolicy
import com.bookverse.contacts.domain.call.RejectMessagePolicy
import com.bookverse.contacts.feature.settings.R
import com.bookverse.contacts.ui.components.AppButton
import com.bookverse.contacts.ui.components.AppButtonVariant
import com.bookverse.contacts.ui.components.TextField
import com.bookverse.contacts.ui.screens.calls.CallBackdrop
import com.bookverse.contacts.ui.screens.calls.callBackgroundBrush
import com.bookverse.contacts.ui.screens.calls.callPalette
import com.bookverse.contacts.core.ui.R as CoreUiR

@Composable
internal fun QuickRepliesSheet(
    replies: List<String>,
    onSave: (List<String>) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit,
) {
    val drafts = remember(replies) { mutableStateListOf<String>().apply { addAll(replies) } }
    SettingsSheetScaffold(
        title = stringResource(R.string.quick_replies_title),
        subtitle = stringResource(R.string.quick_replies_sheet_subtitle, QuickReplyPolicy.MAX_REPLIES),
        onDismiss = onDismiss,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            drafts.forEachIndexed { index, draft ->
                TextField(
                    value = draft,
                    onValueChange = { drafts[index] = RejectMessagePolicy.limitInput(it) },
                    label = stringResource(R.string.quick_replies_field_label, index + 1),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag(quickReplyFieldTag(index)),
                    singleLine = false,
                    maxLines = 3,
                    trailingIcon = {
                        IconButton(
                            onClick = { drafts.removeAt(index) },
                            modifier = Modifier.testTag(quickReplyRemoveTag(index)),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = stringResource(R.string.quick_replies_remove),
                            )
                        }
                    },
                )
            }
            AppButton(
                text = stringResource(R.string.quick_replies_add),
                onClick = { drafts.add("") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(QUICK_REPLIES_ADD_TAG),
                variant = AppButtonVariant.Secondary,
                icon = Icons.Default.Add,
                enabled = QuickReplyPolicy.canAdd(drafts),
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            AppButton(
                text = stringResource(R.string.quick_replies_reset),
                onClick = {
                    onReset()
                    onDismiss()
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag(QUICK_REPLIES_RESET_TAG),
                variant = AppButtonVariant.Secondary,
            )
            AppButton(
                text = stringResource(CoreUiR.string.save),
                onClick = {
                    onSave(QuickReplyPolicy.normalize(drafts))
                    onDismiss()
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag(QUICK_REPLIES_SAVE_TAG),
            )
        }
    }
}

@Composable
internal fun CallBackgroundSheet(
    choice: CallBackgroundChoice,
    customImage: Uri?,
    onChoiceSelected: (CallBackgroundChoice) -> Unit,
    onPickImage: () -> Unit,
    onDismiss: () -> Unit,
) {
    SettingsSheetScaffold(
        title = stringResource(R.string.call_background_title),
        subtitle = stringResource(R.string.call_background_sheet_subtitle),
        onDismiss = onDismiss,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            CallBackgroundPreview(choice = choice, customImage = customImage)
            SettingsChoiceRow(
                label = stringResource(R.string.call_background_none),
                supportingText = stringResource(R.string.call_background_none_description),
                selected = choice == CallBackgroundChoice.None,
                onClick = { onChoiceSelected(CallBackgroundChoice.None) },
                modifier = Modifier.testTag(callBackgroundOptionTag("none")),
            )
            CallBackgroundPreset.entries.forEach { preset ->
                SettingsChoiceRow(
                    label = stringResource(callBackgroundPresetLabelRes(preset)),
                    selected = choice == CallBackgroundChoice.Preset(preset),
                    onClick = { onChoiceSelected(CallBackgroundChoice.Preset(preset)) },
                    modifier = Modifier.testTag(callBackgroundOptionTag(preset.name)),
                    leadingContent = {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(callBackgroundBrush(preset))
                                .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape),
                        )
                    },
                )
            }
            SettingsChoiceRow(
                label = stringResource(R.string.call_background_image),
                supportingText = stringResource(R.string.call_background_image_description),
                selected = choice == CallBackgroundChoice.CustomImage,
                onClick = onPickImage,
                modifier = Modifier.testTag(callBackgroundOptionTag("image")),
                leadingContent = {
                    Icon(imageVector = Icons.Default.Image, contentDescription = null)
                },
            )
        }
    }
}

@Composable
private fun CallBackgroundPreview(
    choice: CallBackgroundChoice,
    customImage: Uri?,
) {
    val image = customImage.takeIf { choice == CallBackgroundChoice.CustomImage }
    val preset = (choice as? CallBackgroundChoice.Preset)?.preset
    val palette = callPalette(overImage = image != null || preset != null)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(132.dp)
            .clip(RoundedCornerShape(16.dp))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp)),
        contentAlignment = Alignment.Center,
    ) {
        CallBackdrop(imageUri = image, onImageFailed = {}, preset = preset)
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = stringResource(R.string.call_background_preview_name),
                style = MaterialTheme.typography.titleLarge,
                color = palette.content,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = stringResource(R.string.call_background_preview_status),
                style = MaterialTheme.typography.bodyMedium,
                color = palette.contentVariant,
            )
        }
    }
}

@StringRes
internal fun callBackgroundPresetLabelRes(preset: CallBackgroundPreset): Int = when (preset) {
    CallBackgroundPreset.AURORA -> R.string.call_background_aurora
    CallBackgroundPreset.SUNSET -> R.string.call_background_sunset
    CallBackgroundPreset.OCEAN -> R.string.call_background_ocean
    CallBackgroundPreset.FOREST -> R.string.call_background_forest
    CallBackgroundPreset.MIDNIGHT -> R.string.call_background_midnight
    CallBackgroundPreset.EMBER -> R.string.call_background_ember
}

@Composable
internal fun callBackgroundLabel(choice: CallBackgroundChoice): String = when (choice) {
    CallBackgroundChoice.None -> stringResource(R.string.call_background_none)
    is CallBackgroundChoice.Preset -> stringResource(callBackgroundPresetLabelRes(choice.preset))
    CallBackgroundChoice.CustomImage -> stringResource(R.string.call_background_image)
}

internal fun quickReplyFieldTag(index: Int): String = "quick_reply_field_$index"

internal fun quickReplyRemoveTag(index: Int): String = "quick_reply_remove_$index"

internal fun callBackgroundOptionTag(key: String): String = "call_background_$key"

internal const val QUICK_REPLIES_ADD_TAG = "quick_replies_add"
internal const val QUICK_REPLIES_RESET_TAG = "quick_replies_reset"
internal const val QUICK_REPLIES_SAVE_TAG = "quick_replies_save"
