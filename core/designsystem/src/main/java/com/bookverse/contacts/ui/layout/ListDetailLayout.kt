package com.bookverse.contacts.ui.layout

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag

const val LIST_PANE_TAG = "list_pane"
const val DETAIL_PANE_TAG = "detail_pane"

private const val LIST_PANE_WEIGHT = 0.42f
private const val DETAIL_PANE_WEIGHT = 0.58f

@Composable
fun ListDetailLayout(
    showDetail: Boolean,
    detail: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    list: @Composable () -> Unit,
) {
    Row(modifier.fillMaxSize()) {
        Box(
            Modifier
                .weight(if (showDetail) LIST_PANE_WEIGHT else 1f)
                .fillMaxHeight()
                .testTag(LIST_PANE_TAG),
        ) { list() }
        if (showDetail) {
            VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Box(
                Modifier
                    .weight(DETAIL_PANE_WEIGHT)
                    .fillMaxHeight()
                    .testTag(DETAIL_PANE_TAG),
            ) { detail() }
        }
    }
}
