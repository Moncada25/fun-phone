package com.bookverse.contacts.ui.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.bookverse.contacts.domain.call.IncomingCallDisplay
import com.bookverse.contacts.feature.settings.R

@Composable
internal fun IncomingCallDisplayOptions(
    selected: IncomingCallDisplay,
    onSelected: (IncomingCallDisplay) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp)
            .selectableGroup(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        SettingsSheetSectionTitle(
            text = stringResource(R.string.incoming_call_display_title),
            description = stringResource(R.string.incoming_call_display_description),
        )
        IncomingCallDisplay.entries.forEach { display ->
            val fullScreen = display == IncomingCallDisplay.FULL_SCREEN
            SettingsChoiceRow(
                label = stringResource(
                    if (fullScreen) R.string.incoming_call_display_full_screen else R.string.incoming_call_display_pop_up,
                ),
                supportingText = stringResource(
                    if (fullScreen) {
                        R.string.incoming_call_display_full_screen_description
                    } else {
                        R.string.incoming_call_display_pop_up_description
                    },
                ),
                selected = display == selected,
                onClick = { onSelected(display) },
                modifier = Modifier.testTag(incomingCallDisplayOptionTag(display)),
            )
        }
    }
}

internal fun incomingCallDisplayOptionTag(display: IncomingCallDisplay): String = "incoming_call_display_${display.name}"
