package com.bookverse.contacts.ui.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Public
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.bookverse.contacts.domain.call.CallPrefixPolicy
import com.bookverse.contacts.domain.call.CallScreeningSchedule
import com.bookverse.contacts.domain.call.CallScreeningSchedulePolicy
import com.bookverse.contacts.domain.call.CallScreeningSettings
import com.bookverse.contacts.domain.call.ScreeningWindow
import com.bookverse.contacts.feature.settings.R
import com.bookverse.contacts.settings.Countries
import com.bookverse.contacts.settings.LocaleController
import com.bookverse.contacts.ui.components.AppActionRow
import com.bookverse.contacts.ui.components.AppButton
import com.bookverse.contacts.ui.components.AppButtonVariant
import com.bookverse.contacts.ui.components.AppCard
import com.bookverse.contacts.ui.components.AppFilterChip
import com.bookverse.contacts.ui.components.CountrySelectDialog
import com.bookverse.contacts.ui.components.GroupedCard
import com.bookverse.contacts.ui.components.ListRow
import com.bookverse.contacts.ui.components.ListRowChevron
import com.bookverse.contacts.ui.components.SwitchListRow
import com.bookverse.contacts.ui.components.TextField
import com.bookverse.contacts.ui.components.TimePickerDialog
import java.time.DayOfWeek
import java.time.format.TextStyle
import java.time.temporal.WeekFields

@Composable
internal fun CallScreeningExtraRows(
    settings: CallScreeningSettings,
    onOpenPrefixes: () -> Unit,
    onOpenSchedule: () -> Unit,
    onOpenAllowed: () -> Unit,
) {
    GroupedCard(
        dividerInset = 16.dp,
        items = listOf<@Composable () -> Unit>(
            {
                ListRow(
                    title = stringResource(R.string.spam_filter_prefixes_manage),
                    supportingText = if (settings.blockedPrefixes.isEmpty()) {
                        stringResource(R.string.spam_filter_prefixes_none)
                    } else {
                        settings.blockedPrefixes.joinToString(", ")
                    },
                    modifier = Modifier.testTag(SPAM_PREFIXES_MANAGE_TAG),
                    trailing = { ListRowChevron() },
                    onClick = onOpenPrefixes,
                )
            },
            {
                ListRow(
                    title = stringResource(R.string.spam_filter_schedule_title),
                    supportingText = callScheduleSummary(settings.schedule),
                    modifier = Modifier.testTag(SPAM_SCHEDULE_TAG),
                    trailing = { ListRowChevron() },
                    onClick = onOpenSchedule,
                )
            },
            {
                ListRow(
                    title = stringResource(R.string.spam_filter_allowed_title),
                    supportingText = if (settings.allowedNumbers.isEmpty()) {
                        stringResource(R.string.spam_filter_allowed_none)
                    } else {
                        pluralStringResource(
                            R.plurals.spam_filter_allowed_count,
                            settings.allowedNumbers.size,
                            settings.allowedNumbers.size,
                        )
                    },
                    modifier = Modifier.testTag(SPAM_ALLOWED_TAG),
                    trailing = { ListRowChevron() },
                    onClick = onOpenAllowed,
                )
            },
        ),
    )
}

@Composable
internal fun CallAllowedNumbersSheet(
    numbers: List<String>,
    onRemove: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    SettingsSheetScaffold(
        title = stringResource(R.string.spam_filter_allowed_title),
        subtitle = stringResource(R.string.spam_filter_allowed_subtitle),
        onDismiss = onDismiss,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (numbers.isNotEmpty()) {
                GroupedCard(
                    dividerInset = 16.dp,
                    items = numbers.map { number ->
                        {
                            ListRow(
                                title = number,
                                trailing = {
                                    IconButton(onClick = { onRemove(number) }) {
                                        Icon(
                                            imageVector = Icons.Default.Delete,
                                            contentDescription = stringResource(
                                                R.string.spam_filter_allowed_remove,
                                                number,
                                            ),
                                        )
                                    }
                                },
                            )
                        }
                    },
                )
            }
            Text(
                text = stringResource(R.string.spam_filter_allowed_empty),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
        }
    }
}

@Composable
private fun callScheduleSummary(schedule: CallScreeningSchedule): String =
    if (!schedule.enabled || schedule.windows.isEmpty()) {
        stringResource(R.string.spam_filter_schedule_always)
    } else {
        pluralStringResource(
            R.plurals.spam_filter_schedule_ranges,
            schedule.windows.size,
            schedule.windows.size,
        )
    }

@Composable
internal fun CallPrefixesSheet(
    prefixes: List<String>,
    homeCallingCode: String?,
    onAdd: (String) -> Unit,
    onRemove: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val countries = remember(context) { Countries.getCountryList(context) }
    var input by rememberSaveable { mutableStateOf("") }
    var choosingCountry by rememberSaveable { mutableStateOf(false) }
    val normalized = CallPrefixPolicy.normalize(input)
    val isFull = prefixes.size >= CallPrefixPolicy.MAX_PREFIXES
    val alreadyAdded = normalized != null && normalized in prefixes
    val canAdd = normalized != null && !alreadyAdded && !isFull
    val submit = {
        if (normalized != null && canAdd) {
            onAdd(normalized)
            input = ""
        }
    }

    SettingsSheetScaffold(
        title = stringResource(R.string.spam_filter_prefixes_title),
        subtitle = stringResource(R.string.spam_filter_prefixes_subtitle),
        onDismiss = onDismiss,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            TextField(
                value = input,
                onValueChange = { input = it.take(CallPrefixPolicy.MAX_INPUT_LENGTH) },
                label = stringResource(R.string.spam_filter_prefix_label),
                modifier = Modifier.fillMaxWidth().testTag(SPAM_PREFIX_INPUT_TAG),
                keyboardType = KeyboardType.Phone,
                onDone = submit,
                isError = alreadyAdded,
                supportingText = stringResource(
                    when {
                        isFull -> R.string.spam_filter_prefixes_full
                        alreadyAdded -> R.string.spam_filter_prefix_repeated
                        normalized != null && CallPrefixPolicy.coversHomeCountry(normalized, homeCallingCode) ->
                            R.string.spam_filter_prefix_own_country
                        else -> R.string.spam_filter_prefix_help
                    },
                ),
            )
            AppActionRow {
                AppButton(
                    text = stringResource(R.string.spam_filter_prefix_choose_country),
                    onClick = { choosingCountry = true },
                    modifier = Modifier.weight(1f),
                    variant = AppButtonVariant.Secondary,
                    icon = Icons.Default.Public,
                    enabled = !isFull,
                )
                AppButton(
                    text = stringResource(R.string.spam_filter_prefix_add),
                    onClick = submit,
                    modifier = Modifier.weight(1f).testTag(SPAM_PREFIX_ADD_TAG),
                    icon = Icons.Default.Add,
                    enabled = canAdd,
                )
            }
            GroupedCard(
                dividerInset = 16.dp,
                items = prefixes.map { prefix ->
                    {
                        ListRow(
                            title = prefix,
                            supportingText = countries.filter { it.code == prefix }
                                .take(MAX_COUNTRY_NAMES)
                                .joinToString { "${it.flag} ${it.name}" }
                                .takeIf(String::isNotEmpty),
                            trailing = {
                                IconButton(onClick = { onRemove(prefix) }) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = stringResource(
                                            R.string.spam_filter_prefix_remove,
                                            prefix,
                                        ),
                                    )
                                }
                            },
                        )
                    }
                },
            )
        }
    }

    if (choosingCountry) {
        CountrySelectDialog(
            onDismiss = { choosingCountry = false },
            onCountrySelected = { country -> input = country?.code.orEmpty() },
            selectedCountry = countries.firstOrNull { it.code == normalized },
        )
    }
}

@Composable
internal fun CallScheduleSheet(
    schedule: CallScreeningSchedule,
    onScheduleChange: (CallScreeningSchedule) -> Unit,
    onDismiss: () -> Unit,
) {
    var editing by remember { mutableStateOf<Pair<Int, Boolean>?>(null) }
    fun replace(index: Int, window: ScreeningWindow) {
        onScheduleChange(
            schedule.copy(windows = schedule.windows.mapIndexed { at, current -> if (at == index) window else current }),
        )
    }

    SettingsSheetScaffold(
        title = stringResource(R.string.spam_filter_schedule_title),
        subtitle = stringResource(R.string.spam_filter_schedule_subtitle),
        onDismiss = onDismiss,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            GroupedCard(
                items = listOf<@Composable () -> Unit>(
                    {
                        SwitchListRow(
                            title = stringResource(R.string.spam_filter_schedule_enable),
                            supportingText = stringResource(R.string.spam_filter_schedule_enable_description),
                            checked = schedule.enabled,
                            onCheckedChange = { enabled ->
                                onScheduleChange(
                                    CallScreeningSchedule(
                                        enabled = enabled,
                                        windows = schedule.windows.ifEmpty { listOf(ScreeningWindow()) },
                                    ),
                                )
                            },
                            modifier = Modifier.testTag(SPAM_SCHEDULE_SWITCH_TAG),
                        )
                    },
                ),
            )
            if (schedule.enabled) {
                schedule.windows.forEachIndexed { index, window ->
                    ScreeningWindowCard(
                        window = window,
                        onDaysChange = { days -> replace(index, window.copy(days = days)) },
                        onEditStart = { editing = index to true },
                        onEditEnd = { editing = index to false },
                        onRemove = {
                            onScheduleChange(schedule.copy(windows = schedule.windows.filterIndexed { at, _ -> at != index }))
                        }.takeIf { schedule.windows.size > 1 },
                    )
                }
                if (schedule.windows.size < CallScreeningSchedulePolicy.MAX_WINDOWS) {
                    AppButton(
                        text = stringResource(R.string.spam_filter_schedule_add),
                        onClick = { onScheduleChange(schedule.copy(windows = schedule.windows + ScreeningWindow())) },
                        modifier = Modifier.fillMaxWidth(),
                        variant = AppButtonVariant.Secondary,
                        icon = Icons.Default.Add,
                    )
                }
            }
            Text(
                text = stringResource(R.string.spam_filter_schedule_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
        }
    }

    editing?.let { (index, isStart) ->
        val window = schedule.windows.getOrNull(index)
        if (window != null) {
            TimePickerDialog(
                selectedDate = minutesToTodayMillis(if (isStart) window.startMinute else window.endMinute),
                onTimeSelected = { millis ->
                    val minute = millisToMinuteOfDay(millis)
                    replace(index, if (isStart) window.copy(startMinute = minute) else window.copy(endMinute = minute))
                    editing = null
                },
                onDismiss = { editing = null },
                title = stringResource(
                    if (isStart) R.string.spam_filter_schedule_from else R.string.spam_filter_schedule_to,
                ),
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ScreeningWindowCard(
    window: ScreeningWindow,
    onDaysChange: (Set<DayOfWeek>) -> Unit,
    onEditStart: () -> Unit,
    onEditEnd: () -> Unit,
    onRemove: (() -> Unit)?,
) {
    val locale = LocaleController.effectiveLocale(LocalContext.current)
    val days = remember(locale) {
        val first = WeekFields.of(locale).firstDayOfWeek
        (0L until DayOfWeek.entries.size).map(first::plus)
    }
    AppCard {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            days.forEach { day ->
                val fullName = day.getDisplayName(TextStyle.FULL_STANDALONE, locale)
                AppFilterChip(
                    selected = day in window.days,
                    onClick = {
                        val changed = if (day in window.days) window.days - day else window.days + day
                        if (changed.isNotEmpty()) onDaysChange(changed)
                    },
                    label = day.getDisplayName(TextStyle.SHORT_STANDALONE, locale),
                    modifier = Modifier.semantics { contentDescription = fullName },
                    showCheckmark = false,
                )
            }
        }
        ListRow(
            title = stringResource(R.string.spam_filter_schedule_from),
            trailing = { Text(formatMinuteOfDay(window.startMinute), style = MaterialTheme.typography.titleMedium) },
            onClick = onEditStart,
        )
        ListRow(
            title = stringResource(R.string.spam_filter_schedule_to),
            supportingText = if (window.endsNextDay) stringResource(R.string.spam_filter_schedule_next_day) else null,
            trailing = { Text(formatMinuteOfDay(window.endMinute), style = MaterialTheme.typography.titleMedium) },
            onClick = onEditEnd,
        )
        if (onRemove != null) {
            AppButton(
                text = stringResource(R.string.spam_filter_schedule_remove),
                onClick = onRemove,
                modifier = Modifier.fillMaxWidth(),
                variant = AppButtonVariant.Destructive,
            )
        }
    }
}

private const val MAX_COUNTRY_NAMES = 3
internal const val SPAM_RULE_PREFIXES_TAG = "spam_rule_prefixes"
internal const val SPAM_PREFIXES_MANAGE_TAG = "spam_prefixes_manage"
internal const val SPAM_PREFIX_INPUT_TAG = "spam_prefix_input"
internal const val SPAM_PREFIX_ADD_TAG = "spam_prefix_add"
internal const val SPAM_SCHEDULE_TAG = "spam_schedule"
internal const val SPAM_ALLOWED_TAG = "spam_allowed"
internal const val SPAM_SCHEDULE_SWITCH_TAG = "spam_schedule_switch"
