package com.bookverse.contacts.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.bookverse.contacts.core.ui.R
import com.bookverse.contacts.settings.LocaleController
import com.bookverse.contacts.ui.utils.rememberHapticClick
import java.time.Year
import java.time.YearMonth
import java.time.format.TextStyle
import kotlin.math.abs

enum class PeriodNavigatorStyle {
    Standalone,
    Embedded,
}

@Composable
fun MonthNavigator(
    month: YearMonth,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    showYearInTitle: Boolean = subtitle != null,
    isCurrentMonth: Boolean = month == YearMonth.now(),
    onToday: (() -> Unit)? = null,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    style: PeriodNavigatorStyle = PeriodNavigatorStyle.Standalone,
    previousContentDescription: String = stringResource(R.string.cd_previous_month),
    nextContentDescription: String = stringResource(R.string.cd_next_month),
    todayLabel: String = stringResource(R.string.today),
) {
    val locale = LocaleController.effectiveLocale(LocalContext.current)
    PeriodNavigator(
        period = month,
        isCurrentPeriod = isCurrentMonth,
        title = { value ->
            val name = value.month.getDisplayName(TextStyle.FULL, locale)
                .replaceFirstChar { if (it.isLowerCase()) it.titlecase(locale) else it.toString() }
            if (showYearInTitle) "$name ${value.year}" else name
        },
        subtitle = { value -> subtitle ?: value.year.toString() },
        onPrevious = onPrevious,
        onNext = onNext,
        previousContentDescription = previousContentDescription,
        nextContentDescription = nextContentDescription,
        modifier = modifier,
        onToday = onToday,
        todayLabel = todayLabel,
        accentColor = accentColor,
        style = style,
    )
}

@Composable
fun YearNavigator(
    year: Int,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    previousContentDescription: String,
    nextContentDescription: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onToday: (() -> Unit)? = null,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    style: PeriodNavigatorStyle = PeriodNavigatorStyle.Standalone,
    todayLabel: String = stringResource(R.string.today),
) {
    PeriodNavigator(
        period = year,
        isCurrentPeriod = year == Year.now().value,
        title = { it.toString() },
        subtitle = subtitle?.let { text -> { text } },
        onPrevious = onPrevious,
        onNext = onNext,
        previousContentDescription = previousContentDescription,
        nextContentDescription = nextContentDescription,
        modifier = modifier,
        onToday = onToday,
        todayLabel = todayLabel,
        accentColor = accentColor,
        style = style,
    )
}

@Composable
fun <T : Comparable<T>> PeriodNavigator(
    period: T,
    title: (T) -> String,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    previousContentDescription: String,
    nextContentDescription: String,
    modifier: Modifier = Modifier,
    subtitle: ((T) -> String)? = null,
    isCurrentPeriod: Boolean = true,
    onToday: (() -> Unit)? = null,
    todayLabel: String = stringResource(R.string.today),
    canGoPrevious: Boolean = true,
    canGoNext: Boolean = true,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    style: PeriodNavigatorStyle = PeriodNavigatorStyle.Standalone,
) {
    val previous = rememberHapticClick(onPrevious, HapticFeedbackType.SegmentTick)
    val next = rememberHapticClick(onNext, HapticFeedbackType.SegmentTick)
    val content = @Composable {
        PeriodNavigatorRow(
            period = period,
            title = title,
            subtitle = subtitle,
            onPrevious = previous,
            onNext = next,
            previousContentDescription = previousContentDescription,
            nextContentDescription = nextContentDescription,
            showToday = onToday != null && !isCurrentPeriod,
            onToday = onToday,
            todayLabel = todayLabel,
            canGoPrevious = canGoPrevious,
            canGoNext = canGoNext,
            accentColor = accentColor,
        )
    }
    when (style) {
        PeriodNavigatorStyle.Standalone -> Surface(
            modifier = modifier.fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface,
            shadowElevation = 2.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
        ) { content() }

        PeriodNavigatorStyle.Embedded -> Surface(
            modifier = modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = accentColor.copy(alpha = 0.06f),
            contentColor = MaterialTheme.colorScheme.onSurface,
        ) { content() }
    }
}

@Composable
private fun <T : Comparable<T>> PeriodNavigatorRow(
    period: T,
    title: (T) -> String,
    subtitle: ((T) -> String)?,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    previousContentDescription: String,
    nextContentDescription: String,
    showToday: Boolean,
    onToday: (() -> Unit)?,
    todayLabel: String,
    canGoPrevious: Boolean,
    canGoNext: Boolean,
    accentColor: Color,
) {
    val swipeThreshold = with(LocalDensity.current) { 56.dp.toPx() }
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val currentOnPrevious by rememberUpdatedState(onPrevious)
    val currentOnNext by rememberUpdatedState(onNext)
    val currentCanGoPrevious by rememberUpdatedState(canGoPrevious)
    val currentCanGoNext by rememberUpdatedState(canGoNext)
    var dragTotal by remember { mutableFloatStateOf(0f) }
    val dragState = rememberDraggableState { delta -> dragTotal += delta }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(6.dp)
            .draggable(
                state = dragState,
                orientation = Orientation.Horizontal,
                onDragStarted = { dragTotal = 0f },
                onDragStopped = {
                    val forward = if (isRtl) dragTotal > 0 else dragTotal < 0
                    if (abs(dragTotal) >= swipeThreshold) {
                        if (forward && currentCanGoNext) currentOnNext()
                        if (!forward && currentCanGoPrevious) currentOnPrevious()
                    }
                    dragTotal = 0f
                },
            ),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PeriodStepButton(
            icon = Icons.Rounded.ChevronLeft,
            contentDescription = previousContentDescription,
            onClick = onPrevious,
            enabled = canGoPrevious,
            accentColor = accentColor,
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 8.dp)
                .animateContentSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            AnimatedContent(
                targetState = period,
                transitionSpec = {
                    val forward = targetState > initialState
                    val sign = if (forward) 1 else -1
                    (slideInHorizontally { width -> sign * width / 3 } + fadeIn())
                        .togetherWith(slideOutHorizontally { width -> -sign * width / 3 } + fadeOut())
                        .using(SizeTransform(clip = false))
                },
                contentAlignment = Alignment.Center,
                label = "periodNavigatorTitle",
            ) { value ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .semantics(mergeDescendants = true) {
                            heading()
                            liveRegion = LiveRegionMode.Polite
                        },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = title(value),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    subtitle?.invoke(value)?.let { text ->
                        Text(
                            text = text,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            AnimatedVisibility(
                visible = showToday,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically(),
            ) {
                TodayChip(
                    label = todayLabel,
                    onClick = { onToday?.invoke() },
                )
            }
        }
        PeriodStepButton(
            icon = Icons.Rounded.ChevronRight,
            contentDescription = nextContentDescription,
            onClick = onNext,
            enabled = canGoNext,
            accentColor = accentColor,
        )
    }
}

@Composable
private fun TodayChip(
    label: String,
    onClick: () -> Unit,
) {
    val click = rememberHapticClick(onClick, HapticFeedbackType.Confirm)
    Surface(
        onClick = click,
        modifier = Modifier
            .padding(top = 6.dp)
            .height(32.dp),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier.padding(PaddingValues(horizontal = 12.dp)),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Today,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
private fun PeriodStepButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    enabled: Boolean,
    accentColor: Color,
) {
    val contentAlpha by animateFloatAsState(
        targetValue = if (enabled) 1f else 0.38f,
        label = "periodStepButtonAlpha",
    )
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .size(48.dp)
            .alpha(contentAlpha),
        shape = CircleShape,
        color = accentColor.copy(alpha = 0.12f),
        contentColor = accentColor,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.2f)),
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}
