package com.bookverse.contacts.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bookverse.contacts.core.ui.R
import com.bookverse.contacts.data.model.ContactAccount
import com.bookverse.contacts.domain.contacts.ContactAccountPromptPolicy
import com.bookverse.contacts.ui.screens.settings.SettingsSelectionSheet
import com.bookverse.contacts.ui.viewmodel.AppSettingsViewModel

@Stable
class ContactAccountPrompt internal constructor(private val knownAccount: () -> ContactAccount?) {
    private class Request(val onCancel: () -> Unit, val onAccount: (ContactAccount) -> Unit)

    private var request by mutableStateOf<Request?>(null)
    internal val isAsking: Boolean get() = request != null

    fun withAccount(onCancel: () -> Unit = {}, onAccount: (ContactAccount) -> Unit) {
        val account = knownAccount()
        if (account != null) onAccount(account) else request = Request(onCancel, onAccount)
    }

    internal fun answer(account: ContactAccount) {
        val answered = request ?: return
        request = null
        answered.onAccount(account)
    }

    internal fun cancel() {
        val cancelled = request ?: return
        request = null
        cancelled.onCancel()
    }
}

@Composable
fun rememberContactAccountPrompt(
    accounts: List<ContactAccount>,
    appSettingsViewModel: AppSettingsViewModel,
): ContactAccountPrompt {
    val chosen by appSettingsViewModel.contactAccountChosen.collectAsStateWithLifecycle()
    val defaultAccount by appSettingsViewModel.defaultContactAccount.collectAsStateWithLifecycle()
    val knownAccount by rememberUpdatedState(
        defaultAccount.takeUnless { ContactAccountPromptPolicy.shouldAsk(chosen, accounts) },
    )
    return remember { ContactAccountPrompt { knownAccount } }
}

@Composable
fun ContactAccountPromptSheet(
    prompt: ContactAccountPrompt,
    accounts: List<ContactAccount>,
    appSettingsViewModel: AppSettingsViewModel,
) {
    if (!prompt.isAsking) return
    val context = LocalContext.current
    SettingsSelectionSheet(
        title = stringResource(R.string.contact_account_prompt_title),
        subtitle = stringResource(R.string.contact_account_prompt_subtitle),
        options = accounts,
        selectedOption = null,
        onSelected = { account ->
            appSettingsViewModel.setDefaultContactAccount(context, account)
            prompt.answer(account)
        },
        onDismiss = prompt::cancel,
        optionKey = { account -> "${account.name}:${account.type}" },
        optionLabel = { account ->
            if (account.isLocal) stringResource(R.string.device) else account.displayName
        },
        optionSupportingText = { account ->
            stringResource(
                if (account.isLocal) {
                    R.string.contact_account_prompt_device_detail
                } else {
                    R.string.contact_account_prompt_account_detail
                },
            )
        },
    )
}
