package com.nononsenseapps.feeder.ui.compose.navigation

import androidx.compose.runtime.remember
import androidx.compose.ui.test.junit4.createComposeRule
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class NavigatorTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var navigator: Navigator

    @Before
    fun setup() {
        composeTestRule.setContent {
            val state = rememberNavigationState(startRoute = FeedRoute())
            navigator = remember(state) { Navigator(state) }
        }
        composeTestRule.waitForIdle()
    }

    @Test
    fun goBackAtRootReturnsFalse() {
        assertFalse(navigator.goBack())
        assertEquals(listOf(FeedRoute()), navigator.state.backStack.toList())
    }

    @Test
    fun navigatePushesAndGoBackPops() {
        composeTestRule.runOnUiThread {
            navigator.navigate(SettingsRoute)
        }
        composeTestRule.waitForIdle()

        assertEquals(listOf(FeedRoute(), SettingsRoute), navigator.state.backStack.toList())

        val wentBack =
            composeTestRule.runOnUiThread {
                navigator.goBack()
            }
        composeTestRule.waitForIdle()

        assertTrue(wentBack)
        assertEquals(listOf(FeedRoute()), navigator.state.backStack.toList())
    }

    @Test
    fun navigateToFeedResetsStack() {
        composeTestRule.runOnUiThread {
            navigator.navigate(SettingsRoute)
            navigator.navigate(SearchFeedRoute())
            navigator.navigate(FeedRoute(feedId = 1L, folderId = 5L))
        }
        composeTestRule.waitForIdle()

        assertEquals(listOf(FeedRoute(feedId = 1L, folderId = 5L)), navigator.state.backStack.toList())
    }

    @Test
    fun duplicateNavigateIsIgnored() {
        composeTestRule.runOnUiThread {
            navigator.navigate(SettingsRoute)
            navigator.navigate(SettingsRoute)
        }
        composeTestRule.waitForIdle()

        assertEquals(listOf(FeedRoute(), SettingsRoute), navigator.state.backStack.toList())
    }

    @Test
    fun navigateToDeepLinkResetsToPredictableStack() {
        composeTestRule.runOnUiThread {
            navigator.navigate(SettingsRoute)
            navigator.navigateToDeepLink(ArticleRoute(itemId = 42L))
        }
        composeTestRule.waitForIdle()

        assertEquals(listOf(FeedRoute(), ArticleRoute(itemId = 42L)), navigator.state.backStack.toList())
    }
}
