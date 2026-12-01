package com.bookverse.contacts.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.bookverse.contacts.core.ui.R
import com.bookverse.contacts.settings.Countries
import com.bookverse.contacts.settings.Country
import com.bookverse.contacts.settings.LocaleController

@Composable
fun CountryOptionList(
    modifier: Modifier = Modifier,
    query: String = "",
    firstItem: (@Composable () -> Unit)? = null,
    headerHorizontalPadding: Dp = 0.dp,
    countryRow: @Composable (Country) -> Unit,
) {
    val listState = rememberLazyListState()
    val context = LocalContext.current
    val locale = LocaleController.effectiveLocale(context)
    val allCountries = remember(context, locale) { Countries.getCountryList(context) }
    val filter = query.trim()
    val countries = remember(allCountries, filter) {
        allCountries.filter { country ->
            country.name.contains(filter, ignoreCase = true) ||
                country.countryCode.equals(filter, ignoreCase = true) || country.code.contains(filter)
        }
    }
    if (countries.isEmpty() && firstItem == null) {
        Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(stringResource(R.string.no_results), color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        return
    }
    val popularCodes = Countries.popularCountryCodes.toSet()
    val countriesByIso = countries.associateBy { it.countryCode }
    val popularCountries = Countries.popularCountryCodes.mapNotNull { countriesByIso[it] }
    val otherCountries = countries
        .filterNot { it.countryCode in popularCodes }
        .sortedBy { it.name }
    val popularHeader = stringResource(R.string.country_section_popular)
    val otherHeader = stringResource(R.string.country_section_other)
    val fastScrollerSections = remember(firstItem != null, popularCountries, otherCountries, popularHeader, otherHeader) {
        val sections = mutableListOf<Pair<String, Int>>()
        var index = if (firstItem == null) 0 else 1
        if (popularCountries.isNotEmpty()) {
            sections += popularHeader to index
            index++
            sections += "★" to index
            index += popularCountries.size
        }
        if (otherCountries.isNotEmpty()) {
            sections += otherHeader to index
            index++
            var lastLetter: Char? = null
            otherCountries.forEach { country ->
                val letter = country.name.firstOrNull()?.uppercaseChar() ?: '#'
                if (letter != lastLetter) {
                    sections += letter.toString() to index
                    lastLetter = letter
                }
                index++
            }
        }
        sections
    }
    val showFastScroller = fastScrollerSections.isNotEmpty() && countries.size > 20

    Box(modifier = modifier.fillMaxWidth()) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (firstItem != null) {
                item { firstItem() }
            }
            if (popularCountries.isNotEmpty()) {
                stickyHeader { CountrySectionHeader(popularHeader, headerHorizontalPadding) }
                items(popularCountries, key = { it.countryCode }) { country -> countryRow(country) }
            }
            if (otherCountries.isNotEmpty()) {
                stickyHeader { CountrySectionHeader(otherHeader, headerHorizontalPadding) }
                items(otherCountries, key = { it.countryCode }) { country -> countryRow(country) }
            }
        }
        if (showFastScroller) {
            FastScroller(
                listState = listState,
                sections = fastScrollerSections,
                modifier = Modifier.align(Alignment.CenterEnd).padding(end = 4.dp),
                accentColor = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun CountrySectionHeader(
    title: String,
    horizontalPadding: Dp,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .padding(horizontal = horizontalPadding, vertical = 6.dp),
    ) {
        Text(
            text = title,
            style = if (horizontalPadding > 0.dp) {
                MaterialTheme.typography.labelLarge
            } else {
                MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            },
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
