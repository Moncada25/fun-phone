package com.bookverse.contacts.ui.components

import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Public
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import com.bookverse.contacts.core.ui.R
import com.bookverse.contacts.settings.Country

@Composable
fun CountrySelectDialog(
    onDismiss: () -> Unit,
    onCountrySelected: (Country?) -> Unit,
    selectedCountry: Country?,
    title: String = stringResource(R.string.country_code_selector),
    searchLabel: String = stringResource(R.string.search_country_or_code),
    callingCodes: Boolean = true,
) {
    var query by rememberSaveable { mutableStateOf("") }
    val noCode = stringResource(R.string.no_country_code)
    fun select(country: Country?) {
        onCountrySelected(country)
        onDismiss()
    }
    SearchableSelectionDialog(
        title = title,
        query = query,
        onQueryChange = { query = it },
        searchLabel = searchLabel,
        closeLabel = stringResource(R.string.close),
        clearSearchLabel = stringResource(R.string.clear),
        onDismiss = onDismiss,
    ) {
        CountryOptionList(
            modifier = Modifier.selectableGroup(),
            query = query,
            firstItem = if (callingCodes && noCode.contains(query.trim(), ignoreCase = true)) {
                {
                    SelectionDialogRow(
                        label = noCode,
                        selected = selectedCountry == null,
                        onClick = { select(null) },
                        leadingContent = {
                            Icon(
                                imageVector = Icons.Default.Public,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        },
                    )
                }
            } else {
                null
            },
        ) { country ->
            SelectionDialogRow(
                label = country.name,
                supportingText = country.code.takeIf { callingCodes },
                selected = selectedCountry?.countryCode == country.countryCode,
                onClick = { select(country) },
                leadingContent = {
                    Text(
                        text = country.flag,
                        modifier = Modifier.clearAndSetSemantics {},
                        style = MaterialTheme.typography.headlineSmall,
                    )
                },
            )
        }
    }
}
