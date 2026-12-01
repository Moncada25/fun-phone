package com.bookverse.contacts.ui.screens.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.bookverse.contacts.domain.launcher.LauncherIcon
import com.bookverse.contacts.feature.settings.R
import com.bookverse.contacts.ui.viewmodel.launcher.LauncherIconUiState

private val LauncherIconPreviewSize = 40.dp

@Composable
internal fun LauncherIconSheet(
    state: LauncherIconUiState,
    onLoadPreviews: (Int) -> Unit,
    onSelected: (LauncherIcon) -> Unit,
    onDismiss: () -> Unit,
) {
    val previewSizePx = with(LocalDensity.current) { LauncherIconPreviewSize.roundToPx() }
    LaunchedEffect(previewSizePx) {
        onLoadPreviews(previewSizePx)
    }
    SettingsSelectionSheet(
        title = stringResource(R.string.launcher_icon_title),
        subtitle = stringResource(R.string.launcher_icon_sheet_subtitle),
        options = state.options,
        selectedOption = state.selected,
        onSelected = onSelected,
        onDismiss = onDismiss,
        optionKey = LauncherIcon::name,
        optionLabel = { icon -> stringResource(launcherIconLabelRes(icon)) },
        optionSupportingText = { icon -> stringResource(launcherIconDescriptionRes(icon)) },
        optionLeadingContent = { icon -> LauncherIconPreview(state.previews[icon]) },
    )
}

@Composable
private fun LauncherIconPreview(bitmap: ImageBitmap?) {
    if (bitmap != null) {
        Image(
            bitmap = bitmap,
            contentDescription = null,
            modifier = Modifier.size(LauncherIconPreviewSize),
        )
    } else {
        Box(
            modifier = Modifier
                .size(LauncherIconPreviewSize)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceVariant),
        )
    }
}

@StringRes
internal fun launcherIconLabelRes(icon: LauncherIcon): Int = when (icon) {
    LauncherIcon.CLASSIC -> R.string.launcher_icon_classic
    LauncherIcon.HANDSET -> R.string.launcher_icon_handset
    LauncherIcon.NIGHT -> R.string.launcher_icon_night
    LauncherIcon.BUBBLE -> R.string.launcher_icon_bubble
    LauncherIcon.KEYPAD -> R.string.launcher_icon_keypad
    LauncherIcon.SKETCH -> R.string.launcher_icon_sketch
    LauncherIcon.ROTARY -> R.string.launcher_icon_rotary
    LauncherIcon.SUNSET -> R.string.launcher_icon_sunset
    LauncherIcon.RIPPLE -> R.string.launcher_icon_ripple
    LauncherIcon.DOTS -> R.string.launcher_icon_dots
    LauncherIcon.NEON -> R.string.launcher_icon_neon
    LauncherIcon.AURORA -> R.string.launcher_icon_aurora
    LauncherIcon.GOLD -> R.string.launcher_icon_gold
}

@StringRes
private fun launcherIconDescriptionRes(icon: LauncherIcon): Int = when (icon) {
    LauncherIcon.CLASSIC -> R.string.launcher_icon_classic_description
    LauncherIcon.HANDSET -> R.string.launcher_icon_handset_description
    LauncherIcon.NIGHT -> R.string.launcher_icon_night_description
    LauncherIcon.BUBBLE -> R.string.launcher_icon_bubble_description
    LauncherIcon.KEYPAD -> R.string.launcher_icon_keypad_description
    LauncherIcon.SKETCH -> R.string.launcher_icon_sketch_description
    LauncherIcon.ROTARY -> R.string.launcher_icon_rotary_description
    LauncherIcon.SUNSET -> R.string.launcher_icon_sunset_description
    LauncherIcon.RIPPLE -> R.string.launcher_icon_ripple_description
    LauncherIcon.DOTS -> R.string.launcher_icon_dots_description
    LauncherIcon.NEON -> R.string.launcher_icon_neon_description
    LauncherIcon.AURORA -> R.string.launcher_icon_aurora_description
    LauncherIcon.GOLD -> R.string.launcher_icon_gold_description
}
