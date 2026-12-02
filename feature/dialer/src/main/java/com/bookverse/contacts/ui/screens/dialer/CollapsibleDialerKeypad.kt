package com.bookverse.contacts.ui.screens.dialer

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.bookverse.contacts.feature.dialer.R
import com.bookverse.contacts.settings.AnimationSpeed.Companion.LocalAnimationSpeed

internal val DialerHandleHeight = 48.dp

@Composable
internal fun CollapsibleDialerKeypad(content: @Composable () -> Unit) {
    var expanded by rememberSaveable { mutableStateOf(true) }
    var distance by remember { mutableFloatStateOf(0f) }
    val threshold = with(LocalDensity.current) { 24.dp.toPx() }
    val duration = LocalAnimationSpeed.current.durationMs.coerceAtMost(240)
    Column {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(DialerHandleHeight)
                .draggable(
                    state = rememberDraggableState { distance += it },
                    orientation = Orientation.Vertical,
                    onDragStarted = { distance = 0f },
                    onDragStopped = {
                        if (distance >= threshold) expanded = false
                        if (distance <= -threshold) expanded = true
                    },
                )
                .clickable(role = Role.Button) { expanded = !expanded },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = if (expanded) Icons.Default.ExpandMore else Icons.Default.ExpandLess,
                contentDescription = stringResource(if (expanded) R.string.collapse_keypad else R.string.expand_keypad),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(tween(duration), expandFrom = Alignment.Top),
            exit = shrinkVertically(tween(duration), shrinkTowards = Alignment.Top),
        ) { content() }
    }
}
