package com.bookverse.contacts.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Deselect
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.bookverse.contacts.core.ui.R
import com.bookverse.contacts.ui.theme.AccentBarStyle
import com.bookverse.contacts.ui.theme.LocalAppChromeStyle

const val SELECTION_TOP_BAR_TAG = "selection_top_bar"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SelectionTopBar(
    selectedCount: Int,
    allSelected: Boolean,
    onClearSelection: () -> Unit,
    onToggleSelectAll: () -> Unit,
    modifier: Modifier = Modifier,
    onDelete: (() -> Unit)? = null,
    scrollBehavior: TopAppBarScrollBehavior? = null,
    solidWhenCollapsed: Boolean = false,
    showTitle: Boolean = true,
    actions: @Composable (ActionPillScope.() -> Unit)? = null,
) {
    val accentBarStyle = LocalAppChromeStyle.current
    val isMinimal = accentBarStyle == AccentBarStyle.MINIMAL
    val colors = topBarColors(accentBarStyle)
    val contentColor = colors.titleContentColor
    val pillColor = MaterialTheme.colorScheme.surface
    val clearLabel = stringResource(R.string.cancel)

    TopAppBar(
        modifier = modifier
            .testTag(SELECTION_TOP_BAR_TAG)
            .topBarBackground(accentBarStyle, scrollBehavior, solidWhenCollapsed),
        title = {
            AnimatedVisibility(
                visible = showTitle,
                enter = fadeIn(),
                exit = fadeOut(),
            ) {
                val title: @Composable () -> Unit = {
                    Text(
                        text = pluralStringResource(R.plurals.selection_count, selectedCount, selectedCount),
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                        style = if (isMinimal) {
                            MaterialTheme.typography.titleLarge
                        } else {
                            MaterialTheme.typography.headlineSmall
                        },
                        fontWeight = FontWeight.Medium,
                        color = contentColor,
                    )
                }
                if (isMinimal) {
                    FloatingPill(backgroundColor = pillColor, contentColor = contentColor) { title() }
                } else {
                    title()
                }
            }
        },
        navigationIcon = {
            if (isMinimal) {
                FloatingIconPill(
                    modifier = Modifier.padding(start = 8.dp),
                    onClick = onClearSelection,
                    backgroundColor = pillColor,
                    contentColor = contentColor,
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = clearLabel,
                        modifier = Modifier.size(20.dp),
                    )
                }
            } else {
                IconButton(onClick = onClearSelection) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = clearLabel,
                        tint = contentColor,
                    )
                }
            }
        },
        actions = {
            Row(
                modifier = if (isMinimal) Modifier.padding(end = 8.dp) else Modifier,
                horizontalArrangement = Arrangement.spacedBy(if (isMinimal) 12.dp else 0.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val scope = ActionPillScope(
                    delegate = this,
                    isMinimal = isMinimal,
                    pillContainerColor = pillColor,
                    pillContentColor = contentColor,
                )
                scope.IconAction(
                    imageVector = if (allSelected) Icons.Default.Deselect else Icons.Default.SelectAll,
                    contentDescription = stringResource(
                        if (allSelected) R.string.deselect_all else R.string.select_all,
                    ),
                    onClick = onToggleSelectAll,
                )
                actions?.invoke(scope)
                onDelete?.let { delete ->
                    scope.IconAction(
                        imageVector = Icons.Default.DeleteSweep,
                        contentDescription = stringResource(R.string.delete),
                        onClick = delete,
                    )
                }
            }
        },
        colors = colors,
        scrollBehavior = if (accentBarStyle == AccentBarStyle.MODERN) null else scrollBehavior,
    )
}
