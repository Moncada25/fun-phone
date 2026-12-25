package com.bookverse.contacts.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ActionFanPolicyTest {
    private val metrics = ActionFanMetrics(
        radius = 96f,
        buttonRadius = 28f,
        hitRadius = 32f,
        deadZone = 24f,
        margin = 8f,
        headerHeight = 36f,
    )
    private val phone = Rect(0f, 40f, 360f, 620f)

    @Test
    fun opensUpwardFromLeftToRightWhenThereIsRoom() {
        val placement = placeActionFan(Offset(180f, 400f), 4, phone, metrics)

        assertTrue(placement.centers.all { it.y < 400f })
        assertEquals(placement.centers.sortedBy { it.x }, placement.centers)
        assertEquals(180f, placement.headerCenter.x, 0.5f)
        assertTrue(placement.headerCenter.y < placement.centers.minOf { it.y } - metrics.buttonRadius)
    }

    @Test
    fun turnsAwayFromTheSideEdges() {
        val left = placeActionFan(Offset(20f, 400f), 4, phone, metrics)
        val right = placeActionFan(Offset(340f, 400f), 4, phone, metrics)

        assertTrue(left.centers.map { it.x }.average() > 20f)
        assertTrue(right.centers.map { it.x }.average() < 340f)
    }

    @Test
    fun staysUpwardOnTheFirstRowWhenItAlmostFits() {
        val placement = placeActionFan(Offset(180f, 190f), 4, phone, metrics)

        assertEquals(180f, placement.headerCenter.x, 0.5f)
        assertTrue(placement.centers.all { it.y < 190f })
    }

    @Test
    fun opensDownwardUnderTheTopEdgeKeepingTheOrder() {
        val placement = placeActionFan(Offset(180f, 60f), 4, phone, metrics)

        assertTrue(placement.centers.all { it.y > 60f })
        assertEquals(placement.centers.sortedBy { it.x }, placement.centers)
        assertTrue(placement.headerCenter.y > placement.centers.maxOf { it.y } + metrics.buttonRadius)
    }

    @Test
    fun keepsEveryButtonReachableFromAnyFingerPosition() {
        val clearanceByViewport = mapOf(
            phone to metrics.clearance,
            Rect(0f, 40f, 320f, 420f) to metrics.clearance,
            Rect(0f, 24f, 800f, 1000f) to metrics.clearance,
            Rect(0f, 24f, 740f, 180f) to metrics.hitRadius,
        )
        clearanceByViewport.forEach { (bounds, clearance) ->
            for (count in 1..4) {
                fingers(bounds).forEach { finger ->
                    val centers = placeActionFan(finger, count, bounds, metrics).centers
                    val label = "$count actions from $finger in $bounds"
                    centers.forEach { center ->
                        assertTrue(label, center.x in bounds.left + 27.9f..bounds.right - 27.9f)
                        assertTrue(label, center.y in bounds.top + 27.9f..bounds.bottom - 27.9f)
                        assertTrue(label, (center - finger).getDistance() > clearance)
                    }
                    centers.zipWithNext { a, b ->
                        assertTrue(label, (a - b).getDistance() > 2 * metrics.buttonRadius)
                    }
                }
            }
        }
    }

    @Test
    fun laysTheButtonsInARowWhenAFanDoesNotFit() {
        val bounds = Rect(0f, 24f, 740f, 180f)
        val finger = Offset(80f, 104f)
        val placement = placeActionFan(finger, 4, bounds, metrics)

        assertEquals(1, placement.centers.map { it.y }.distinct().size)
        assertEquals(placement.centers.sortedBy { it.x }, placement.centers)
        assertTrue(placement.centers.none { hoveredFanAction(finger, listOf(it), metrics.hitRadius) != null })
    }

    @Test
    fun hoversOnlyTheButtonUnderTheFinger() {
        val centers = listOf(Offset(0f, 0f), Offset(66f, 0f))

        assertEquals(0, hoveredFanAction(Offset(20f, 0f), centers, metrics.hitRadius))
        assertEquals(1, hoveredFanAction(Offset(40f, 0f), centers, metrics.hitRadius))
        assertNull(hoveredFanAction(Offset(0f, 40f), centers, metrics.hitRadius))
        assertNull(hoveredFanAction(Offset.Zero, emptyList(), metrics.hitRadius))
    }

    private fun fingers(bounds: Rect): List<Offset> {
        val columns = (0..bounds.right.toInt() step 10).map { it.toFloat() }
        val rows = (bounds.top.toInt() + 20..bounds.bottom.toInt() + 80 step 10).map { it.toFloat() }
        return columns.flatMap { x -> rows.map { y -> Offset(x, y) } }
    }
}
