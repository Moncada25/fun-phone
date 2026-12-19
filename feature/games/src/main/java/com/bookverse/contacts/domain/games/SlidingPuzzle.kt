package com.bookverse.contacts.domain.games

import kotlin.random.Random

object SlidingPuzzle {
    fun shuffledTiles(size: Int, random: Random = Random.Default): List<Int> {
        val solved = (1 until size * size).toList()
        if (solved.size < 2) return solved
        while (true) {
            val tiles = solved.shuffled(random).toMutableList()
            if (inversions(tiles) % 2 != 0) {
                val first = tiles[0]
                tiles[0] = tiles[1]
                tiles[1] = first
            }
            if (tiles != solved) return tiles
        }
    }

    fun inversions(tiles: List<Int>): Int {
        var count = 0
        for (i in tiles.indices) {
            for (j in i + 1 until tiles.size) {
                if (tiles[i] > tiles[j]) count++
            }
        }
        return count
    }
}
