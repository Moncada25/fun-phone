package com.bookverse.contacts.domain.games

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import kotlin.random.Random

class SlidingPuzzleTest {
    @Test
    fun everyShuffleCanBeSolvedAndIsNotAlreadySolved() {
        for (size in 3..5) {
            val solved = (1 until size * size).toList()
            val random = Random(size)
            repeat(1_000) {
                val tiles = SlidingPuzzle.shuffledTiles(size, random)

                assertEquals(solved, tiles.sorted())
                assertEquals(0, SlidingPuzzle.inversions(tiles) % 2)
                assertNotEquals(solved, tiles)
            }
        }
    }

    @Test
    fun theClassicImpossiblePositionHasAnOddNumberOfInversions() {
        assertEquals(1, SlidingPuzzle.inversions((1..13).toList() + listOf(15, 14)))
    }
}
