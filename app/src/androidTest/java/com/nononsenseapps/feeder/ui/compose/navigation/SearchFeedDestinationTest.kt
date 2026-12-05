package com.nononsenseapps.feeder.ui.compose.navigation

import io.mockk.MockKAnnotations
import io.mockk.impl.annotations.MockK
import io.mockk.verify
import org.junit.Before
import org.junit.Test

class SearchFeedDestinationTest {
    @MockK
    private lateinit var navigator: Navigator

    @Before
    fun setup() {
        MockKAnnotations.init(this, relaxed = true, relaxUnitFun = true)
    }

    @Test
    fun searchFeedNavigateDefaults() {
        SearchFeedDestination.navigate(navigator)
        verify { navigator.navigate(SearchFeedRoute()) }
    }

    @Test
    fun searchFeedNavigateFeed() {
        SearchFeedDestination.navigate(navigator, "https://cowboyprogrammer.org")
        verify { navigator.navigate(SearchFeedRoute(feedUrl = "https://cowboyprogrammer.org")) }
    }
}
