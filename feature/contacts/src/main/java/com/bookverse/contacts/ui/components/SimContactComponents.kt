package com.bookverse.contacts.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.bookverse.contacts.data.model.ContactAccount
import com.bookverse.contacts.domain.contacts.sim.SimCard
import com.bookverse.contacts.domain.contacts.sim.SimWriteResult
import com.bookverse.contacts.feature.contacts.R
import com.bookverse.contacts.ui.screens.contacts.DetailContentInset
import com.bookverse.contacts.ui.screens.contacts.DetailHorizontalPadding
import com.bookverse.contacts.ui.screens.contacts.DetailSectionDivider
import com.bookverse.contacts.ui.screens.contacts.SaveSimContactRow

@Immutable
data class ContactDraft(
    val name: String = "",
    val account: ContactAccount? = null,
)

@Composable
internal fun SimBadge(modifier: Modifier = Modifier) {
    Text(
        text = stringResource(R.string.sim_contact_badge),
        modifier = modifier
            .background(MaterialTheme.colorScheme.surfaceContainerHighest, RoundedCornerShape(6.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
internal fun SimContactFormNote(error: SimWriteResult?, onSaveToPhone: (() -> Unit)?) {
    val errorRes = simSaveErrorRes(error)
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = stringResource(errorRes ?: R.string.sim_contact_form_hint),
            modifier = Modifier
                .padding(start = DetailContentInset, end = DetailHorizontalPadding, top = 8.dp, bottom = 8.dp)
                .semantics { liveRegion = LiveRegionMode.Polite },
            style = MaterialTheme.typography.bodyMedium,
            color = if (errorRes == null) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error,
        )
        if (onSaveToPhone != null) {
            DetailSectionDivider()
            SaveSimContactRow(onClick = onSaveToPhone)
        }
    }
}

@Composable
internal fun simNameSupportingText(card: SimCard?, error: SimWriteResult?): String? {
    if (error == SimWriteResult.NAME_UNSUPPORTED) return stringResource(R.string.sim_contact_name_unsupported)
    val limit = card?.nameMaxLength ?: return null
    return stringResource(
        if (error == SimWriteResult.NAME_TOO_LONG) R.string.sim_contact_name_too_long else R.string.sim_contact_name_limit,
        limit,
    )
}

internal fun simNumberErrorRes(error: SimWriteResult?): Int? = when (error) {
    SimWriteResult.INVALID_NUMBER -> R.string.sim_contact_number_invalid
    SimWriteResult.NUMBER_TOO_LONG -> R.string.sim_contact_number_too_long
    else -> null
}

internal fun simSaveErrorRes(error: SimWriteResult?): Int? = when (error) {
    SimWriteResult.SIM_FULL -> R.string.sim_contact_sim_full
    SimWriteResult.FAILED -> R.string.sim_contact_save_failed
    else -> null
}
