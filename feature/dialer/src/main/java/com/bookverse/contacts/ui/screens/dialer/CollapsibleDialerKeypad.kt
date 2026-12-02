package com.bookverse.contacts.ui.screens.dialer

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.collapse
import androidx.compose.ui.semantics.expand
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import com.bookverse.contacts.feature.dialer.R
import com.bookverse.contacts.settings.AnimationSpeed.Companion.LocalAnimationSpeed

@Composable
internal fun Modifier.dialerPanelScroll(expanded: Boolean, onExpandedChange: (Boolean) -> Unit): Modifier {
    val threshold = with(LocalDensity.current) { 24.dp.toPx() }
    val changeExpanded by rememberUpdatedState(onExpandedChange)
    val connection = remember(expanded, threshold) {
        object : NestedScrollConnection {
            private var distance = 0f

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (source != NestedScrollSource.UserInput) return Offset.Zero
                if (consumed.y != 0f) distance = 0f
                distance += available.y
                return Offset(0f, available.y)
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (expanded && distance >= threshold) changeExpanded(false)
                if (!expanded && distance <= -threshold) changeExpanded(true)
                distance = 0f
                return Velocity.Zero
            }
        }
    }
    val label = stringResource(if (expanded) R.string.collapse_keypad else R.string.expand_keypad)
    return nestedScroll(connection)
        .verticalScroll(rememberScrollState())
        .semantics {
            if (expanded) {
                collapse(label) {
                    changeExpanded(false)
                    true
                }
            } else {
                expand(label) {
                    changeExpanded(true)
                    true
                }
            }
        }
}

@Composable
internal fun CollapsibleDialerKeypad(expanded: Boolean, content: @Composable () -> Unit) {
    val duration = LocalAnimationSpeed.current.durationMs.coerceAtMost(240)
    AnimatedVisibility(
        visible = expanded,
        enter = expandVertically(tween(duration), expandFrom = Alignment.Top),
        exit = shrinkVertically(tween(duration), shrinkTowards = Alignment.Top),
    ) { content() }
}
