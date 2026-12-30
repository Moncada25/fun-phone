package com.bookverse.contacts.ui.screens.calls

import com.bookverse.contacts.service.callDependencies
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SimCard
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bookverse.contacts.core.ui.R
import com.bookverse.contacts.domain.call.SimAccount
import com.bookverse.contacts.service.CallController
import com.bookverse.contacts.service.SimSelectionCoordinator
import com.bookverse.contacts.ui.components.ButtonSheetScaffold
import com.bookverse.contacts.ui.components.SwitchListRow
import com.bookverse.contacts.ui.screens.settings.SettingsChoiceRow

@Composable
fun SimSelectionHost(acceptsNewCalls: Boolean = true) {
    val context = LocalContext.current
    val request by SimSelectionCoordinator.pending.collectAsStateWithLifecycle()

    DisposableEffect(acceptsNewCalls) {
        if (acceptsNewCalls) SimSelectionCoordinator.attachHost()
        onDispose { if (acceptsNewCalls) SimSelectionCoordinator.detachHost() }
    }

    val current = request?.takeIf { acceptsNewCalls || it.callId != null } ?: return
    SimSelectionSheet(
        number = current.number,
        accounts = current.accounts,
        onSelected = { account, rememberChoice ->
            SimSelectionCoordinator.consume(current)
            if (rememberChoice) SimSelectionCoordinator.rememberChoice(context, account.id)
            val callId = current.callId
            if (callId != null) {
                if (!CallController.selectPhoneAccount(callId, account.id)) CallController.end(callId)
            } else {
                context.callDependencies.callPhoneNumberWithSim(context, current.number, account.id)
            }
        },
        onDismiss = {
            SimSelectionCoordinator.consume(current)
            current.callId?.let(CallController::end)
        },
    )
}

@Composable
internal fun SimSelectionSheet(
    number: String,
    accounts: List<SimAccount>,
    onSelected: (SimAccount, Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    var rememberChoice by rememberSaveable { mutableStateOf(false) }
    ButtonSheetScaffold(
        title = stringResource(R.string.sim_chooser_title),
        subtitle = number.takeIf { it.isNotBlank() },
        onDismiss = onDismiss,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            accounts.forEach { account ->
                SettingsChoiceRow(
                    label = account.label,
                    supportingText = account.detail,
                    selected = false,
                    onClick = { onSelected(account, rememberChoice) },
                    modifier = Modifier.testTag(simSelectionOptionTag(account.id)),
                    leadingContent = {
                        Icon(imageVector = Icons.Default.SimCard, contentDescription = null)
                    },
                )
            }
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
            ) {
                SwitchListRow(
                    title = stringResource(R.string.sim_chooser_remember),
                    checked = rememberChoice,
                    onCheckedChange = { rememberChoice = it },
                    modifier = Modifier.testTag(SIM_SELECTION_REMEMBER_TAG),
                    supportingText = stringResource(R.string.sim_chooser_remember_description),
                )
            }
        }
    }
}

internal fun simSelectionOptionTag(accountId: String): String = "sim_selection_option_$accountId"

internal const val SIM_SELECTION_REMEMBER_TAG = "sim_selection_remember"
