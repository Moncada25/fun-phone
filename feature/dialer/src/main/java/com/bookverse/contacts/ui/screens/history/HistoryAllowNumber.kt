package com.bookverse.contacts.ui.screens.history

import android.content.res.Resources
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Verified
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.bookverse.contacts.data.model.RecentOperation
import com.bookverse.contacts.feature.dialer.R
import com.bookverse.contacts.ui.components.AppButton
import com.bookverse.contacts.ui.components.AppButtonVariant
import com.bookverse.contacts.ui.components.AppSnackbarState
import com.bookverse.contacts.ui.components.ConfirmDialog
import com.bookverse.contacts.ui.components.SnackbarType

@Stable
internal class AllowNumberFlow(
    private val history: CallHistoryStore,
    private val snackbar: AppSnackbarState,
    private val resources: Resources,
    awaitingConfirmation: MutableState<String?>,
) {
    var numberToConfirm by awaitingConfirmation
        private set

    fun request(call: AllowableCall) {
        if (call.needsSpoofingWarning) numberToConfirm = call.number else allow(call.number)
    }

    fun confirm() {
        val number = numberToConfirm ?: return
        numberToConfirm = null
        allow(number)
    }

    fun cancel() {
        numberToConfirm = null
    }

    fun stopAllowing(number: String) {
        history.stopAllowingNumber(number)
        snackbar.show(
            message = resources.getString(R.string.history_number_stopped_allowing, number),
            type = SnackbarType.Success,
        )
    }

    private fun allow(number: String) = history.allowNumber(number) { allowed ->
        snackbar.show(
            message = if (allowed) {
                resources.getString(R.string.history_number_allowed, number)
            } else {
                resources.getString(R.string.history_number_not_allowed)
            },
            type = if (allowed) SnackbarType.Success else SnackbarType.Error,
        )
    }
}

@Composable
internal fun rememberAllowNumberFlow(history: CallHistoryStore, snackbar: AppSnackbarState): AllowNumberFlow {
    val resources = LocalResources.current
    val awaitingConfirmation = rememberSaveable { mutableStateOf<String?>(null) }
    return remember(history, snackbar, resources) {
        AllowNumberFlow(history, snackbar, resources, awaitingConfirmation)
    }
}

@Composable
internal fun AllowSpoofedNumberDialog(flow: AllowNumberFlow) {
    val number = flow.numberToConfirm ?: return
    ConfirmDialog(
        onDismiss = flow::cancel,
        onConfirm = flow::confirm,
        title = stringResource(R.string.history_allow_spoofed_title),
        message = stringResource(R.string.history_allow_spoofed_message),
        confirmButtonLabel = stringResource(R.string.history_allow_number),
        subtitle = number,
    )
}

@Composable
internal fun HistoryAllowNumber(
    flow: AllowNumberFlow,
    operations: List<RecentOperation>,
    primaryNumber: String?,
    allowedNumbers: List<String>,
    onDone: () -> Unit,
) {
    val filteredCall = allowableCall(operations)
    val number = filteredCall?.number ?: primaryNumber ?: return
    val isAllowed = allowedNumbers.any { recentNumbersMatch(it, number) }
    if (!isAllowed && filteredCall == null) return
    HistoryAllowAction(isAllowed = isAllowed) {
        onDone()
        if (isAllowed) flow.stopAllowing(number) else filteredCall?.let(flow::request)
    }
}

@Composable
internal fun HistoryAllowAction(isAllowed: Boolean, onClick: () -> Unit) {
    AppButton(
        text = stringResource(
            if (isAllowed) R.string.history_stop_allowing_number else R.string.history_allow_number,
        ),
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp).testTag(HISTORY_ALLOW_TAG),
        variant = AppButtonVariant.Secondary,
        icon = Icons.Default.Verified,
    )
}

internal const val HISTORY_ALLOW_TAG = "history_allow_number"
