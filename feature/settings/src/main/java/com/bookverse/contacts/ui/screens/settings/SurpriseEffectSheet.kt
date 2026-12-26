package com.bookverse.contacts.ui.screens.settings

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.bookverse.contacts.feature.settings.R
import com.bookverse.contacts.settings.SurpriseEffect

@Composable
internal fun SurpriseEffectSheet(
    selected: SurpriseEffect,
    onSelected: (SurpriseEffect) -> Unit,
    onDismiss: () -> Unit,
) {
    SettingsSelectionSheet(
        title = stringResource(R.string.surprise_effect_title),
        subtitle = stringResource(R.string.surprise_effect_sheet_subtitle),
        options = SurpriseEffect.entries,
        selectedOption = selected,
        onSelected = onSelected,
        onDismiss = onDismiss,
        optionKey = SurpriseEffect::name,
        optionLabel = { effect -> stringResource(surpriseEffectLabelRes(effect)) },
    )
}

@StringRes
internal fun surpriseEffectLabelRes(effect: SurpriseEffect): Int = when (effect) {
    SurpriseEffect.CONFETTI -> R.string.surprise_effect_confetti
    SurpriseEffect.FIREWORKS -> R.string.surprise_effect_fireworks
    SurpriseEffect.HEARTS -> R.string.surprise_effect_hearts
    SurpriseEffect.STARS -> R.string.surprise_effect_stars
    SurpriseEffect.RANDOM -> R.string.surprise_effect_random
}
