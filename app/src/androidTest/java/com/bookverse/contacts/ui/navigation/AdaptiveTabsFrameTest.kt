package com.bookverse.contacts.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.bookverse.contacts.core.ui.R
import com.bookverse.contacts.settings.NavigationLabelMode
import com.bookverse.contacts.testing.ComposeTestContent
import com.bookverse.contacts.testing.ComposeTestHostActivity
import com.bookverse.contacts.ui.components.DetailPanePlaceholder
import com.bookverse.contacts.ui.layout.DETAIL_PANE_TAG
import com.bookverse.contacts.ui.layout.LIST_PANE_TAG
import com.bookverse.contacts.ui.layout.ListDetailLayout
import com.bookverse.contacts.ui.layout.WindowWidthClass
import java.util.concurrent.atomic.AtomicReference
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class AdaptiveTabsFrameTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComposeTestHostActivity>()

    @Test
    fun compactWidthKeepsTheBottomBarAndOneFullWidthList() {
        showFrame(WindowWidthClass.COMPACT)

        composeRule.onNodeWithTag(BOTTOM_BAR_TAG).assertExists()
        composeRule.onNodeWithTag(FAB_TAG).assertExists()
        assertEquals(0, count(MAIN_NAVIGATION_RAIL_TAG))
        assertEquals(0, count(DETAIL_PANE_TAG))
    }

    @Test
    fun mediumWidthMovesTabsAndTheDialerButtonToTheRailWithOneList() {
        showFrame(WindowWidthClass.MEDIUM)

        composeRule.onNodeWithTag(MAIN_NAVIGATION_RAIL_TAG).assertExists()
        composeRule.onNodeWithTag(FAB_TAG).assertExists()
        assertEquals(0, count(BOTTOM_BAR_TAG))
        assertEquals(0, count(DETAIL_PANE_TAG))
        composeRule.onNodeWithTag(LIST_PANE_TAG).assertExists()
    }

    @Test
    fun expandedWidthShowsTheRailTheListAndTheDetailSideBySide() {
        showFrame(WindowWidthClass.EXPANDED)

        composeRule.onNodeWithTag(MAIN_NAVIGATION_RAIL_TAG).assertExists()
        composeRule.onNodeWithTag(LIST_PANE_TAG).assertExists()
        composeRule.onNodeWithTag(DETAIL_PANE_TAG).assertExists()
        composeRule.onNodeWithText(composeRule.activity.getString(R.string.detail_pane_placeholder)).assertExists()
        assertEquals(0, count(BOTTOM_BAR_TAG))
    }

    @Test
    fun railAnnouncesTheSelectedTabAndEmitsTheTappedRoute() {
        val selectedRoute = AtomicReference<String>()
        showFrame(WindowWidthClass.EXPANDED, onTabSelected = { selectedRoute.set(it.route) })

        composeRule.onNodeWithText(composeRule.activity.getString(R.string.tab_contacts)).assertIsSelected()
        composeRule.onNodeWithText(composeRule.activity.getString(R.string.tab_history)).performClick()

        assertEquals(NavigationItem.Recents.route, selectedRoute.get())
    }

    @Test
    fun secondaryScreensHideBothNavigationSurfaces() {
        showFrame(WindowWidthClass.EXPANDED, showNavigation = false)

        assertEquals(0, count(MAIN_NAVIGATION_RAIL_TAG))
        assertEquals(0, count(BOTTOM_BAR_TAG))
    }

    private fun count(tag: String): Int = composeRule.onAllNodesWithTag(tag).fetchSemanticsNodes().size

    private fun showFrame(
        widthClass: WindowWidthClass,
        showNavigation: Boolean = true,
        onTabSelected: (NavigationItem) -> Unit = {},
    ) {
        composeRule.runOnUiThread {
            ComposeTestContent.show {
                MaterialTheme {
                    AdaptiveTabsFrame(
                        widthClass = widthClass,
                        showNavigation = showNavigation,
                        backgroundColor = MaterialTheme.colorScheme.background,
                        rail = { header ->
                            MainTabNavigationRail(
                                tabs = allTabs,
                                indicatorProgress = 1f,
                                backgroundColor = MaterialTheme.colorScheme.background,
                                onTabSelected = onTabSelected,
                                labelMode = NavigationLabelMode.ALWAYS,
                                header = header,
                            )
                        },
                        bottomBar = { Box(Modifier.testTag(BOTTOM_BAR_TAG)) { Text("tabs") } },
                        floatingActionButton = { Box(Modifier.testTag(FAB_TAG)) { Text("dial") } },
                    ) {
                        ListDetailLayout(
                            showDetail = widthClass.showsTwoPanes,
                            detail = { DetailPanePlaceholder() },
                        ) { Box(Modifier.fillMaxSize()) { Text("list") } }
                    }
                }
            }
        }
    }

    private companion object {
        const val BOTTOM_BAR_TAG = "test_bottom_bar"
        const val FAB_TAG = "test_fab"
        val allTabs = listOf(
            NavigationItem.Favorites,
            NavigationItem.Contacts,
            NavigationItem.Recents,
            NavigationItem.Extras,
        )
    }
}
