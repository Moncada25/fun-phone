package com.bookverse.contacts.data.model

import org.junit.Assert.assertEquals
import org.junit.Test

class MainTabsConfigTest {
    @Test
    fun defaultsShowEveryTabInTheOriginalOrder() {
        assertEquals(MainTabsConfig.DEFAULT_ORDER, MainTabsConfig().visibleRoutes(extrasHidden = false))
        assertEquals(
            listOf("favorites", "contacts", "history"),
            MainTabsConfig().visibleRoutes(extrasHidden = true),
        )
    }

    @Test
    fun normalizedDropsUnknownAndDuplicateRoutesAndAppendsMissingOnes() {
        val config = MainTabsConfig(order = listOf("history", "nope", "history", "contacts")).normalized()

        assertEquals(listOf("history", "contacts", "favorites", "extras"), config.order)
    }

    @Test
    fun contactsAndRecentsCanNeverBeHidden() {
        val config = MainTabsConfig()
            .withHidden("contacts", true)
            .withHidden("history", true)
            .withHidden("favorites", true)

        assertEquals(setOf("favorites"), config.hidden)
        assertEquals(listOf("contacts", "history"), config.visibleRoutes(extrasHidden = true))
        assertEquals(
            setOf("favorites"),
            MainTabsConfig(hidden = setOf("contacts", "history", "favorites", "extras")).normalized().hidden,
        )
    }

    @Test
    fun movingATabSwapsItWithItsNeighbourAndStopsAtTheEdges() {
        val moved = MainTabsConfig().moved("history", -1)

        assertEquals(listOf("favorites", "history", "contacts", "extras"), moved.order)
        assertEquals(MainTabsConfig().order, MainTabsConfig().moved("favorites", -1).order)
        assertEquals(MainTabsConfig().order, MainTabsConfig().moved("extras", 1).order)
        assertEquals(MainTabsConfig().order, MainTabsConfig().moved("unknown", 1).order)
    }

    @Test
    fun storedValueSurvivesARoundTripAndBadValuesFallBackToDefaults() {
        val config = MainTabsConfig().moved("extras", -3).withHidden("favorites", true)

        assertEquals(config, MainTabsConfig.fromStoredValue(config.toStoredValue()))
        assertEquals(MainTabsConfig(), MainTabsConfig.fromStoredValue(null))
        assertEquals(MainTabsConfig(), MainTabsConfig.fromStoredValue("garbage"))
        assertEquals(MainTabsConfig(), MainTabsConfig.fromStoredValue("|contacts"))
    }

    @Test
    fun startupFallsBackToTheFirstVisibleTab() {
        val visible = MainTabsConfig().withHidden("favorites", true).visibleRoutes(extrasHidden = true)

        assertEquals("contacts", MainTabsConfig.startupRoute("favorites", visible))
        assertEquals("contacts", MainTabsConfig.startupRoute("extras", visible))
        assertEquals("history", MainTabsConfig.startupRoute("history", visible))
        assertEquals("contacts", MainTabsConfig.startupRoute(null, visible))
        assertEquals("contacts", MainTabsConfig.homeRoute(emptyList()))
    }
}
