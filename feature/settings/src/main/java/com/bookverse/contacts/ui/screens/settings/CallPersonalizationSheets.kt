package com.bookverse.contacts.ui.screens.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CallReceived
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Image
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bookverse.contacts.domain.call.CallBackgroundChoice
import com.bookverse.contacts.domain.call.CallBackgroundGroup
import com.bookverse.contacts.domain.call.CallBackgroundPreset
import com.bookverse.contacts.domain.call.QuickReplyPolicy
import com.bookverse.contacts.domain.call.RejectMessagePolicy
import com.bookverse.contacts.feature.settings.R
import com.bookverse.contacts.ui.components.AppActionRow
import com.bookverse.contacts.ui.components.AppButton
import com.bookverse.contacts.ui.components.AppButtonVariant
import com.bookverse.contacts.ui.components.TextField
import com.bookverse.contacts.ui.screens.calls.CallBackgroundThumbnail
import com.bookverse.contacts.ui.screens.calls.InCallPreviewDialog
import com.bookverse.contacts.ui.screens.calls.IncomingCallAppearance
import com.bookverse.contacts.ui.screens.calls.IncomingCallPreviewDialog
import com.bookverse.contacts.ui.screens.calls.rememberCallBackground
import com.bookverse.contacts.core.ui.R as CoreUiR

@Composable
internal fun SavedQuickRepliesSheet(
    savedReplies: List<String>?,
    onRepliesChanged: (List<String>?) -> Unit,
    onDismiss: () -> Unit,
) {
    val defaultQuickReplies = listOf(
        stringResource(CoreUiR.string.reject_message_quick_busy),
        stringResource(CoreUiR.string.reject_message_quick_call_back),
        stringResource(CoreUiR.string.reject_message_quick_meeting),
        stringResource(CoreUiR.string.reject_message_quick_driving),
    )
    QuickRepliesSheet(
        replies = savedReplies ?: defaultQuickReplies,
        onSave = { replies -> onRepliesChanged(replies.takeIf { it != defaultQuickReplies }) },
        onReset = { onRepliesChanged(null) },
        onDismiss = onDismiss,
    )
}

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

private enum class CallPreviewKind { INCOMING, ONGOING }

@Composable
internal fun CallAppearanceSheet(
    answerStyles: List<String>,
    selectedAnswerStyle: String,
    background: CallBackgroundChoice,
    onAnswerStyleSelected: (String) -> Unit,
    onBackgroundSelected: (CallBackgroundChoice) -> Unit,
    onPickImage: () -> Unit,
    onDismiss: () -> Unit,
    appearance: IncomingCallAppearance = IncomingCallAppearance(),
    options: List<SettingsItemModel> = emptyList(),
) {
    var preview by rememberSaveable { mutableStateOf<CallPreviewKind?>(null) }
    SettingsSheetScaffold(
        title = stringResource(R.string.call_appearance_title),
        subtitle = stringResource(R.string.call_appearance_description),
        onDismiss = onDismiss,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SettingsSheetSectionTitle(
                text = stringResource(R.string.call_answer_style_title),
                description = stringResource(R.string.call_answer_style_description),
            )
            answerStyles.forEach { style ->
                SettingsChoiceRow(
                    label = stringResource(callAnswerStyleLabelRes(style)),
                    selected = style == selectedAnswerStyle,
                    onClick = { onAnswerStyleSelected(style) },
                    modifier = Modifier.testTag(callAnswerStyleOptionTag(style)),
                )
            }
            options.forEach { option ->
                SettingsToggleItem(
                    item = option,
                    modifier = Modifier.testTag(settingsGroupItemTag(option.key)),
                )
            }
            SettingsSheetSectionTitle(
                text = stringResource(R.string.call_background_title),
                description = stringResource(R.string.call_background_description),
                modifier = Modifier.padding(top = 8.dp),
            )
            CallBackgroundOptions(
                background = background,
                onBackgroundSelected = onBackgroundSelected,
                onPickImage = onPickImage,
            )
        }
        CallPreviewActions(onPreview = { preview = it })
    }

    preview?.let { kind ->
        SettingsCallPreview(
            kind = kind,
            answerStyle = selectedAnswerStyle,
            appearance = appearance,
            onDismiss = { preview = null },
        )
    }
}

@Composable
private fun CallBackgroundOptions(
    background: CallBackgroundChoice,
    onBackgroundSelected: (CallBackgroundChoice) -> Unit,
    onPickImage: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .selectableGroup(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        SettingsChoiceRow(
            label = stringResource(R.string.call_background_none),
            supportingText = stringResource(R.string.call_background_none_description),
            selected = background == CallBackgroundChoice.None,
            onClick = { onBackgroundSelected(CallBackgroundChoice.None) },
            modifier = Modifier.testTag(callBackgroundOptionTag("none")),
        )
        SettingsChoiceRow(
            label = stringResource(R.string.call_background_image),
            supportingText = stringResource(R.string.call_background_image_description),
            selected = background == CallBackgroundChoice.CustomImage,
            onClick = onPickImage,
            modifier = Modifier.testTag(callBackgroundOptionTag("image")),
            leadingContent = {
                Icon(imageVector = Icons.Default.Image, contentDescription = null)
            },
        )
        CallBackgroundGroup.entries.forEach { group ->
            SettingsSheetSectionTitle(
                text = stringResource(callBackgroundGroupLabelRes(group)),
                modifier = Modifier.padding(top = 8.dp),
            )
            CallBackgroundGrid(
                presets = CallBackgroundPreset.entries.filter { it.group == group },
                selected = (background as? CallBackgroundChoice.Preset)?.preset,
                onSelected = { preset -> onBackgroundSelected(CallBackgroundChoice.Preset(preset)) },
            )
        }
    }
}

@Composable
private fun CallBackgroundGrid(
    presets: List<CallBackgroundPreset>,
    selected: CallBackgroundPreset?,
    onSelected: (CallBackgroundPreset) -> Unit,
) {
    val tileMinWidth = CALL_BACKGROUND_TILE_MIN_WIDTH * LocalDensity.current.fontScale.coerceIn(1f, 1.5f)
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val columns = ((maxWidth + CALL_BACKGROUND_TILE_SPACING) / (tileMinWidth + CALL_BACKGROUND_TILE_SPACING))
            .toInt()
            .coerceAtLeast(2)
        Column(verticalArrangement = Arrangement.spacedBy(CALL_BACKGROUND_TILE_SPACING)) {
            presets.chunked(columns).forEach { rowPresets ->
                Row(horizontalArrangement = Arrangement.spacedBy(CALL_BACKGROUND_TILE_SPACING)) {
                    rowPresets.forEach { preset ->
                        CallBackgroundTile(
                            preset = preset,
                            selected = preset == selected,
                            onClick = { onSelected(preset) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag(callBackgroundOptionTag(preset.name)),
                        )
                    }
                    repeat(columns - rowPresets.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun CallBackgroundTile(
    preset: CallBackgroundPreset,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(if (selected) colors.primaryContainer else colors.surface)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(CALL_BACKGROUND_TILE_RATIO)
                .clip(RoundedCornerShape(12.dp))
                .border(1.dp, colors.outlineVariant, RoundedCornerShape(12.dp)),
        ) {
            CallBackgroundThumbnail(preset = preset, modifier = Modifier.fillMaxSize())
            if (selected) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = colors.onPrimaryContainer,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(24.dp)
                        .background(colors.primaryContainer, CircleShape)
                        .padding(4.dp),
                )
            }
        }
        Text(
            text = stringResource(callBackgroundPresetLabelRes(preset)),
            style = MaterialTheme.typography.labelMedium.copy(hyphens = Hyphens.Auto),
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = if (selected) colors.onPrimaryContainer else colors.onSurface,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun CallPreviewActions(onPreview: (CallPreviewKind) -> Unit) {
    SettingsSheetSectionTitle(
        text = stringResource(R.string.call_preview_title),
        modifier = Modifier.padding(top = 16.dp, bottom = 8.dp),
    )
    AppActionRow {
        AppButton(
            text = stringResource(R.string.call_preview_incoming),
            onClick = { onPreview(CallPreviewKind.INCOMING) },
            variant = AppButtonVariant.Secondary,
            icon = Icons.AutoMirrored.Filled.CallReceived,
            modifier = Modifier
                .weight(1f)
                .testTag(CALL_PREVIEW_INCOMING_TAG),
        )
        AppButton(
            text = stringResource(R.string.call_preview_ongoing),
            onClick = { onPreview(CallPreviewKind.ONGOING) },
            variant = AppButtonVariant.Secondary,
            icon = Icons.Default.Call,
            modifier = Modifier
                .weight(1f)
                .testTag(CALL_PREVIEW_ONGOING_TAG),
        )
    }
}

@Composable
private fun SettingsCallPreview(
    kind: CallPreviewKind,
    answerStyle: String,
    appearance: IncomingCallAppearance,
    onDismiss: () -> Unit,
) {
    val callBackground = rememberCallBackground(contactImage = null)
    val displayName = stringResource(CoreUiR.string.app_name)
    val phoneLabel = stringResource(CoreUiR.string.phone_type_mobile) + " · " + CALL_PREVIEW_NUMBER
    when (kind) {
        CallPreviewKind.INCOMING -> IncomingCallPreviewDialog(
            displayName = displayName,
            phoneLabel = phoneLabel,
            photoUri = null,
            backgroundUri = callBackground.image,
            backgroundPreset = callBackground.preset,
            callAnswerStyle = answerStyle,
            canReplyWithMessage = true,
            appearance = appearance,
            onDismiss = onDismiss,
        )

        CallPreviewKind.ONGOING -> InCallPreviewDialog(
            displayName = displayName,
            phoneLabel = phoneLabel,
            photoUri = null,
            backgroundUri = callBackground.image,
            backgroundPreset = callBackground.preset,
            nameAtTop = appearance.nameAtTop,
            onDismiss = onDismiss,
        )
    }
}

@StringRes
internal fun callBackgroundPresetLabelRes(preset: CallBackgroundPreset): Int = when (preset) {
    CallBackgroundPreset.BLACK -> R.string.call_background_black
    CallBackgroundPreset.AURORA -> R.string.call_background_aurora
    CallBackgroundPreset.SUNSET -> R.string.call_background_sunset
    CallBackgroundPreset.OCEAN -> R.string.call_background_ocean
    CallBackgroundPreset.FOREST -> R.string.call_background_forest
    CallBackgroundPreset.MIDNIGHT -> R.string.call_background_midnight
    CallBackgroundPreset.EMBER -> R.string.call_background_ember
    CallBackgroundPreset.GRAPHITE -> R.string.call_background_graphite
    CallBackgroundPreset.STEEL -> R.string.call_background_steel
    CallBackgroundPreset.PLUM -> R.string.call_background_plum
    CallBackgroundPreset.BRONZE -> R.string.call_background_bronze
    CallBackgroundPreset.ROSE -> R.string.call_background_rose
    CallBackgroundPreset.LAGOON -> R.string.call_background_lagoon
    CallBackgroundPreset.DUNES -> R.string.call_background_dunes
    CallBackgroundPreset.PEAKS -> R.string.call_background_peaks
    CallBackgroundPreset.STARRY -> R.string.call_background_starry
    CallBackgroundPreset.WAVES -> R.string.call_background_waves
    CallBackgroundPreset.CONTOUR -> R.string.call_background_contour
}

@StringRes
private fun callBackgroundGroupLabelRes(group: CallBackgroundGroup): Int = when (group) {
    CallBackgroundGroup.COLOR -> R.string.call_background_group_colors
    CallBackgroundGroup.SCENE -> R.string.call_background_group_scenes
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

internal fun callAnswerStyleOptionTag(style: String): String = "call_answer_style_$style"

internal const val CALL_PREVIEW_INCOMING_TAG = "call_preview_incoming"
internal const val CALL_PREVIEW_ONGOING_TAG = "call_preview_ongoing"
private val CALL_BACKGROUND_TILE_MIN_WIDTH = 98.dp
private val CALL_BACKGROUND_TILE_SPACING = 8.dp
private const val CALL_BACKGROUND_TILE_RATIO = 0.72f
private const val CALL_PREVIEW_NUMBER = "+1 555 0100"

internal const val QUICK_REPLIES_ADD_TAG = "quick_replies_add"
internal const val QUICK_REPLIES_RESET_TAG = "quick_replies_reset"
internal const val QUICK_REPLIES_SAVE_TAG = "quick_replies_save"
