package com.bookverse.contacts.ui.screens.games

import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver

private const val NO_CELL = -1

internal fun flattenTextBoard(board: List<List<String>>): List<String> = board.flatten()

internal fun restoreTextBoard(cells: List<String>, columns: Int): List<MutableList<String>> =
    cells.chunked(columns).map { row -> row.toMutableList() }

internal fun flattenCells(cells: List<Pair<Int, Int>>?): List<Int> =
    cells?.flatMap { (row, column) -> listOf(row, column) } ?: listOf(NO_CELL)

internal fun restoreCells(values: List<Int>): List<Pair<Int, Int>>? =
    if (values.size % 2 != 0) null else values.chunked(2).map { (row, column) -> row to column }

internal fun flattenIntGrid(grid: Array<IntArray>): List<Int> = grid.flatMap { row -> row.asList() }

internal fun restoreIntGrid(values: List<Int>, columns: Int): Array<IntArray> =
    values.chunked(columns).map { row -> row.toIntArray() }.toTypedArray()

internal fun flattenLongGrid(grid: Array<LongArray>): List<Long> = grid.flatMap { row -> row.asList() }

internal fun restoreLongGrid(values: List<Long>, columns: Int): Array<LongArray> =
    values.chunked(columns).map { row -> row.toLongArray() }.toTypedArray()

internal fun textBoardSaver(columns: Int): Saver<List<MutableList<String>>, Any> =
    listSaver<List<MutableList<String>>, String>(
    save = { board -> flattenTextBoard(board) },
    restore = { cells -> restoreTextBoard(cells, columns) },
)

internal val CellListSaver: Saver<List<Pair<Int, Int>>?, Any> = listSaver<List<Pair<Int, Int>>?, Int>(
    save = { cells -> flattenCells(cells) },
    restore = { values -> restoreCells(values) },
)

internal val CellSaver: Saver<Pair<Int, Int>?, Any> = listSaver<Pair<Int, Int>?, Int>(
    save = { cell -> flattenCells(cell?.let { listOf(it) }) },
    restore = { values -> restoreCells(values)?.firstOrNull() },
)

internal val CharSetSaver: Saver<Set<Char>, String> = Saver<Set<Char>, String>(
    save = { letters -> letters.joinToString(separator = "") },
    restore = { saved -> saved.toSet() },
)

internal fun pieceCountSaver(first: String, second: String): Saver<Map<String, Int>, Any> =
    listSaver<Map<String, Int>, Int>(
    save = { counts -> listOf(counts[first] ?: 0, counts[second] ?: 0) },
    restore = { values -> mapOf(first to values[0], second to values[1]) },
)

internal fun intGridSaver(columns: Int): Saver<Array<IntArray>, Any> = listSaver<Array<IntArray>, Int>(
    save = { grid -> flattenIntGrid(grid) },
    restore = { values -> restoreIntGrid(values, columns) },
)

internal fun longGridSaver(columns: Int): Saver<Array<LongArray>, Any> = listSaver<Array<LongArray>, Long>(
    save = { grid -> flattenLongGrid(grid) },
    restore = { values -> restoreLongGrid(values, columns) },
)
