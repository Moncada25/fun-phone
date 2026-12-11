package com.bookverse.contacts.ui.screens.games

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class GameStateSaversTest {
    @Test
    fun textBoardSurvivesFlattening() {
        val board = listOf(
            mutableListOf("X", "", "O"),
            mutableListOf("", "X", ""),
            mutableListOf("O", "", ""),
        )

        assertEquals(board, restoreTextBoard(flattenTextBoard(board), columns = 3))
    }

    @Test
    fun cellsKeepNullEmptyAndFilledApart() {
        val line = listOf(0 to 0, 1 to 1, 2 to 2)

        assertNull(restoreCells(flattenCells(null)))
        assertEquals(emptyList<Pair<Int, Int>>(), restoreCells(flattenCells(emptyList())))
        assertEquals(line, restoreCells(flattenCells(line)))
    }

    @Test
    fun numericGridsSurviveFlattening() {
        val values = arrayOf(intArrayOf(2, 0), intArrayOf(4, 8))
        val ids = arrayOf(longArrayOf(1L, 0L), longArrayOf(2L, 3L))

        val restoredValues = restoreIntGrid(flattenIntGrid(values), columns = 2)
        val restoredIds = restoreLongGrid(flattenLongGrid(ids), columns = 2)

        assertEquals(values.size, restoredValues.size)
        values.indices.forEach { row -> assertArrayEquals(values[row], restoredValues[row]) }
        ids.indices.forEach { row -> assertArrayEquals(ids[row], restoredIds[row]) }
    }
}
