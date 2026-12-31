package com.bookverse.contacts.ui.screens.passwords

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.bookverse.contacts.core.ui.R as CoreUiR
import com.bookverse.contacts.domain.passwords.PasswordImportResult
import com.bookverse.contacts.domain.passwords.imports.OmittedReason
import com.bookverse.contacts.domain.passwords.imports.PasswordFileProblem
import com.bookverse.contacts.domain.passwords.imports.PasswordFileSource
import com.bookverse.contacts.domain.passwords.imports.PasswordImportPreview
import com.bookverse.contacts.feature.vault.R
import com.bookverse.contacts.ui.components.AppActionRow
import com.bookverse.contacts.ui.components.AppButton
import com.bookverse.contacts.ui.components.AppButtonVariant
import com.bookverse.contacts.ui.components.AppCard
import com.bookverse.contacts.ui.components.AppCardVariant
import com.bookverse.contacts.ui.components.ButtonSheetScaffold
import com.bookverse.contacts.ui.components.ListRow
import com.bookverse.contacts.ui.components.MessageDialog

private enum class ImportSection { TO_ADD, EXISTING, OMITTED }

@Composable
internal fun PasswordImportPreviewSheet(
    preview: PasswordImportPreview,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    var expanded by rememberSaveable { mutableStateOf<ImportSection?>(null) }
    val toggle = { section: ImportSection -> expanded = section.takeIf { it != expanded } }
    val unnamed = stringResource(R.string.passwords_import_unnamed)
    val toAddTitle = pluralStringResource(R.plurals.passwords_import_to_add, preview.toAdd.size, preview.toAdd.size)
    val existingTitle = pluralStringResource(
        R.plurals.passwords_import_existing,
        preview.existing.size,
        preview.existing.size,
    )
    val omittedTitle = pluralStringResource(
        R.plurals.passwords_import_omitted,
        preview.omitted.size,
        preview.omitted.size,
    )
    val reasons = OmittedReason.entries.associateWith { stringResource(omittedReasonRes(it)) }
    ButtonSheetScaffold(
        title = stringResource(R.string.passwords_import_preview_title),
        subtitle = stringResource(sourceRes(preview.source)),
        onDismiss = onDismiss,
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxWidth().weight(1f, fill = false),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            section(
                section = ImportSection.TO_ADD,
                title = toAddTitle,
                rows = preview.toAdd.map { it.name to it.username },
                expanded = expanded,
                onToggle = toggle,
            )
            section(
                section = ImportSection.EXISTING,
                title = existingTitle,
                rows = preview.existing.map { it.name to it.username },
                expanded = expanded,
                onToggle = toggle,
            )
            section(
                section = ImportSection.OMITTED,
                title = omittedTitle,
                rows = preview.omitted.map { it.name.ifBlank { unnamed } to reasons.getValue(it.reason) },
                expanded = expanded,
                onToggle = toggle,
            )
            if (preview.remindsToDeleteFile) {
                item(key = "delete_file") {
                    AppCard(variant = AppCardVariant.Tonal, modifier = Modifier.padding(top = 8.dp)) {
                        Text(
                            text = stringResource(R.string.passwords_import_delete_file),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }
        }
        if (preview.toAdd.isEmpty()) {
            AppButton(
                text = stringResource(CoreUiR.string.understood),
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
            )
        } else {
            AppActionRow(modifier = Modifier.padding(top = 16.dp)) {
                AppButton(
                    text = stringResource(CoreUiR.string.cancel),
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                    variant = AppButtonVariant.Text,
                )
                AppButton(
                    text = stringResource(R.string.passwords_import_confirm),
                    onClick = onConfirm,
                    modifier = Modifier.weight(1f).testTag(IMPORT_CONFIRM_TAG),
                )
            }
        }
    }
}

private fun LazyListScope.section(
    section: ImportSection,
    title: String,
    rows: List<Pair<String, String>>,
    expanded: ImportSection?,
    onToggle: (ImportSection) -> Unit,
) {
    if (rows.isEmpty()) return
    val isExpanded = section == expanded
    item(key = section.name) {
        val state = stringResource(
            if (isExpanded) R.string.passwords_import_section_open else R.string.passwords_import_section_closed,
        )
        ListRow(
            title = title,
            modifier = Modifier.semantics { stateDescription = state },
            trailing = {
                Icon(
                    imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = null,
                )
            },
            onClick = { onToggle(section) },
        )
    }
    if (isExpanded) {
        itemsIndexed(rows, key = { index, _ -> "${section.name}-$index" }) { _, (name, detail) ->
            ListRow(
                title = name,
                supportingText = detail.takeIf(String::isNotBlank),
                modifier = Modifier.padding(start = 16.dp),
            )
        }
    }
}

@Composable
internal fun PasswordFileProblemDialog(problem: PasswordFileProblem, onDismiss: () -> Unit) {
    MessageDialog(
        title = stringResource(R.string.passwords_import_problem_title),
        message = stringResource(
            when (problem) {
                PasswordFileProblem.UNKNOWN_FORMAT -> R.string.passwords_import_unknown_format
                PasswordFileProblem.KEEPASS_DATABASE -> R.string.passwords_import_keepass_database
                PasswordFileProblem.BITWARDEN_ENCRYPTED -> R.string.passwords_import_bitwarden_encrypted
            },
        ),
        onButtonClick = onDismiss,
        onDismiss = onDismiss,
    )
}

@Composable
internal fun PasswordImportDoneDialog(result: PasswordImportResult, onDismiss: () -> Unit) {
    MessageDialog(
        title = pluralStringResource(R.plurals.passwords_json_import_success, result.imported, result.imported),
        message = stringResource(R.string.passwords_import_delete_file),
        onButtonClick = onDismiss,
        onDismiss = onDismiss,
    )
}

private fun sourceRes(source: PasswordFileSource): Int = when (source) {
    PasswordFileSource.FUN_PHONE -> R.string.passwords_import_source_fun_phone
    PasswordFileSource.BROWSER -> R.string.passwords_import_source_browser
    PasswordFileSource.BITWARDEN -> R.string.passwords_import_source_bitwarden
    PasswordFileSource.KEEPASS -> R.string.passwords_import_source_keepass
}

private fun omittedReasonRes(reason: OmittedReason): Int = when (reason) {
    OmittedReason.INCOMPLETE -> R.string.passwords_import_reason_incomplete
    OmittedReason.NOT_A_LOGIN -> R.string.passwords_import_reason_not_a_login
    OmittedReason.IN_RECYCLE_BIN -> R.string.passwords_import_reason_recycle_bin
}

internal const val IMPORT_CONFIRM_TAG = "password_import_confirm"
