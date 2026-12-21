package com.bookverse.contacts.ui.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.bookverse.contacts.data.model.Contact
import com.bookverse.contacts.data.repository.BlockedNumberInfo
import com.bookverse.contacts.ui.blocking.NumberBlocking
import com.bookverse.contacts.domain.contacts.BlockedNumberInputPolicy
import com.bookverse.contacts.domain.contacts.BlockedNumberInputResult
import com.bookverse.contacts.feature.settings.R
import com.bookverse.contacts.ui.components.AppButton
import com.bookverse.contacts.ui.components.AppCard
import com.bookverse.contacts.ui.components.AppButtonVariant
import com.bookverse.contacts.ui.components.EmptyState
import com.bookverse.contacts.ui.components.ListRow
import com.bookverse.contacts.ui.components.StateViewSize
import com.bookverse.contacts.core.ui.R as CoreUiR
import com.bookverse.contacts.ui.components.TextField

@Composable
internal fun BlockedNumbersSheet(
    blocking: NumberBlocking,
    blockedNumbers: List<BlockedNumberInfo>,
    onDismiss: () -> Unit,
) = BlockedNumbersSheet(
    blockedNumbers = blockedNumbers,
    onDismiss = onDismiss,
    onUnblockContact = blocking::unblockContact,
    onUnblockNumber = blocking::unblockNumber,
    onBlockNumber = blocking::blockNumber,
)

@Composable
internal fun BlockedNumbersSheet(
    blockedNumbers: List<BlockedNumberInfo>,
    onDismiss: () -> Unit,
    onUnblockContact: (Contact) -> Unit,
    onUnblockNumber: (String) -> Unit,
    onBlockNumber: (String) -> Unit,
) {
    var pendingBlockedNumber by remember { mutableStateOf<BlockedNumberInfo?>(null) }
    var isAddingNumber by rememberSaveable { mutableStateOf(false) }
    val pending = pendingBlockedNumber
    val sheetTitle = when {
        isAddingNumber -> stringResource(R.string.blocked_numbers_add_title)
        pending == null -> pluralStringResource(
            R.plurals.blocked_numbers_title_count,
            blockedNumbers.size,
            blockedNumbers.size,
        )
        else -> stringResource(R.string.blocked_numbers_unblock_confirmation_title)
    }

    SettingsSheetScaffold(
        title = sheetTitle,
        onDismiss = {
            when {
                isAddingNumber -> isAddingNumber = false
                pendingBlockedNumber != null -> pendingBlockedNumber = null
                else -> onDismiss()
            }
        },
    ) {
        if (blockedNumbers.isNotEmpty() && !isAddingNumber && pending == null) {
            BlockedNumberAddButton(onClick = { isAddingNumber = true })
            Spacer(modifier = Modifier.height(12.dp))
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(blockedNumbers, key = { it.id }) { info ->
                    BlockedNumberRow(
                        info = info,
                        onUnblock = { pendingBlockedNumber = info },
                    )
                }
            }
        } else {
            BlockedNumberSheetBody(
                blockedNumbers = blockedNumbers,
                isAddingNumber = isAddingNumber,
                pending = pending,
                onStartAdding = { isAddingNumber = true },
                onBlockNumber = { number ->
                    onBlockNumber(number)
                    isAddingNumber = false
                },
                onConfirmUnblock = { info ->
                    info.contact?.let(onUnblockContact)
                        ?: onUnblockNumber(info.normalizedNumber ?: info.displayNumber)
                    pendingBlockedNumber = null
                },
            )
        }
    }
}

@Composable
private fun ColumnScope.BlockedNumberSheetBody(
    blockedNumbers: List<BlockedNumberInfo>,
    isAddingNumber: Boolean,
    pending: BlockedNumberInfo?,
    onStartAdding: () -> Unit,
    onBlockNumber: (String) -> Unit,
    onConfirmUnblock: (BlockedNumberInfo) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .weight(1f, fill = false)
            .verticalScroll(rememberScrollState()),
    ) {
        if (isAddingNumber) {
            BlockedNumberAddForm(
                existingNumbers = blockedNumbers.flatMap { info ->
                    listOf(info.displayNumber, info.normalizedNumber)
                },
                onBlockNumber = onBlockNumber,
            )
        } else if (pending != null) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text(
                    text = stringResource(
                        R.string.blocked_numbers_unblock_confirmation_message,
                        pending.contact?.name ?: pending.displayNumber,
                    ),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                AppButton(
                    text = stringResource(CoreUiR.string.contact_unblock_action),
                    onClick = { onConfirmUnblock(pending) },
                    modifier = Modifier.fillMaxWidth(),
                    icon = Icons.Default.LockOpen,
                )
            }
        } else {
            EmptyState(
                title = stringResource(R.string.blocked_numbers_empty_title),
                icon = Icons.Default.Block,
                description = stringResource(R.string.blocked_numbers_empty_subtitle),
                size = StateViewSize.Compact,
            )
            BlockedNumberAddButton(onClick = onStartAdding)
        }
    }
}

@Composable
private fun BlockedNumberAddButton(
    onClick: () -> Unit,
) {
    AppButton(
        text = stringResource(R.string.blocked_numbers_add_action),
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(BLOCKED_NUMBER_ADD_BUTTON_TAG),
        icon = Icons.Default.Add,
    )
}

@Composable
private fun BlockedNumberAddForm(
    existingNumbers: List<String?>,
    onBlockNumber: (String) -> Unit,
) {
    var input by rememberSaveable { mutableStateOf("") }
    var showError by rememberSaveable { mutableStateOf(false) }
    val validation = remember(input, existingNumbers) {
        BlockedNumberInputPolicy.validate(input, existingNumbers)
    }
    val errorMessage = when (validation) {
        is BlockedNumberInputResult.Valid -> null
        BlockedNumberInputResult.Empty -> stringResource(R.string.blocked_numbers_add_error_empty)
        BlockedNumberInputResult.InvalidCharacters ->
            stringResource(R.string.blocked_numbers_add_error_invalid)
        BlockedNumberInputResult.TooShort -> stringResource(
            R.string.blocked_numbers_add_error_short,
            BlockedNumberInputPolicy.MIN_DIGITS,
        )
        BlockedNumberInputResult.TooLong -> stringResource(
            R.string.blocked_numbers_add_error_long,
            BlockedNumberInputPolicy.MAX_DIGITS,
        )
        BlockedNumberInputResult.Duplicate ->
            stringResource(R.string.blocked_numbers_add_error_duplicate)
    }
    val visibleError = errorMessage?.takeIf { showError }

    fun submit() {
        when (validation) {
            is BlockedNumberInputResult.Valid -> onBlockNumber(validation.number)
            else -> showError = true
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = stringResource(R.string.blocked_numbers_add_description),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        TextField(
            value = input,
            onValueChange = { value ->
                input = BlockedNumberInputPolicy.limitInput(value)
                if (showError) showError = false
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag(BLOCKED_NUMBER_INPUT_TAG),
            label = stringResource(R.string.blocked_numbers_add_label),
            isError = visibleError != null,
            supportingText = visibleError,
            keyboardType = KeyboardType.Phone,
            keyboardActions = KeyboardActions(onDone = { submit() }),
        )
        AppButton(
            text = stringResource(R.string.blocked_numbers_add_confirm),
            onClick = { submit() },
            modifier = Modifier
                .fillMaxWidth()
                .testTag(BLOCKED_NUMBER_CONFIRM_TAG),
            icon = Icons.Default.Block,
        )
    }
}

internal const val BLOCKED_NUMBER_ADD_BUTTON_TAG = "blocked_number_add_button"
internal const val BLOCKED_NUMBER_INPUT_TAG = "blocked_number_input"
internal const val BLOCKED_NUMBER_CONFIRM_TAG = "blocked_number_confirm"

@Composable
private fun BlockedNumberRow(
    info: BlockedNumberInfo,
    onUnblock: () -> Unit,
) {
    AppCard(contentPadding = PaddingValues(0.dp)) {
        ListRow(
            title = info.contact?.name ?: stringResource(CoreUiR.string.blocked_numbers_unknown),
            supportingText = info.displayNumber,
            titleMaxLines = 1,
            supportingMaxLines = 1,
            trailing = {
                AppButton(
                    text = stringResource(CoreUiR.string.contact_unblock_action),
                    onClick = onUnblock,
                    variant = AppButtonVariant.Secondary,
                    icon = Icons.Default.LockOpen,
                    iconContentDescription = stringResource(R.string.settings_unblock_number_icon),
                )
            },
        )
    }
}
