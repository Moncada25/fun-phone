package com.bookverse.contacts.ui.screens.notes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.bookverse.contacts.data.notes.Note
import com.bookverse.contacts.data.notes.NotesSortOrder
import com.bookverse.contacts.data.notes.NotesViewMode
import com.bookverse.contacts.data.notes.sortDate
import com.bookverse.contacts.ui.components.FastScroller
import com.bookverse.contacts.utils.noteDateSections
import com.bookverse.contacts.utils.rememberNoteSectionDateFormatter
import java.time.ZoneId

private const val NOTE_GRID_COLUMNS = 2
private const val FAST_SCROLLER_MIN_NOTES = 8

@Composable
internal fun NoteListCollection(
    notes: List<Note>,
    viewMode: NotesViewMode,
    sortOrder: NotesSortOrder,
    listState: LazyListState,
    topPadding: Dp,
    fastScrollerEnabled: Boolean,
    itemContent: @Composable (Note) -> Unit,
) {
    val isGrid = viewMode == NotesViewMode.GRID
    val gridState = rememberSaveable(saver = LazyStaggeredGridState.Saver) { LazyStaggeredGridState() }
    val contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = topPadding + 8.dp)
    Box(modifier = Modifier.fillMaxSize()) {
        if (isGrid) {
            LazyVerticalStaggeredGrid(
                columns = StaggeredGridCells.Fixed(NOTE_GRID_COLUMNS),
                state = gridState,
                modifier = Modifier.fillMaxSize(),
                verticalItemSpacing = 8.dp,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = contentPadding,
            ) {
                items(notes, key = { it.id }) { note -> itemContent(note) }
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = contentPadding,
            ) {
                items(notes, key = { it.id }) { note -> itemContent(note) }
            }
        }
        val sectionDateFormatter = rememberNoteSectionDateFormatter()
        val sections = remember(notes, sortOrder, sectionDateFormatter) {
            val dates = notes.mapNotNull { note -> note.sortDate(sortOrder) }
            if (dates.size != notes.size) {
                emptyList()
            } else {
                noteDateSections(
                    timestamps = dates,
                    zone = ZoneId.systemDefault(),
                    label = { date -> sectionDateFormatter.format(date) },
                )
            }
        }
        if (fastScrollerEnabled && notes.size > FAST_SCROLLER_MIN_NOTES && sections.isNotEmpty()) {
            FastScroller(
                listState = listState.takeUnless { isGrid },
                staggeredGridState = gridState.takeIf { isGrid },
                sections = sections,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(top = topPadding, end = 8.dp),
                accentColor = MaterialTheme.colorScheme.primary,
                isDate = true,
            )
        }
    }
}
