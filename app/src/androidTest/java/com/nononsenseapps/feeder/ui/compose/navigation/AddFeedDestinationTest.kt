package com.nononsenseapps.feeder.ui.compose.navigation

import io.mockk.MockKAnnotations
import io.mockk.impl.annotations.MockK
import io.mockk.verify
import org.junit.Before
import org.junit.Test

class AddFeedDestinationTest {
    @MockK
    private lateinit var navigator: Navigator

    @Before
    fun setup() {
        MockKAnnotations.init(this, relaxed = true, relaxUnitFun = true)
    }

    @Test
    fun addFeedNavigate() {
        AddFeedDestination.navigate(
            navigator = navigator,
            feedUrl = "https://cowboyprogrammer.org",
            feedTitle = "A feed",
        )

        verify {
            navigator.navigate(
                AddFeedRoute(
                    feedUrl = "https://cowboyprogrammer.org",
                    feedTitle = "A feed",
                ),
            )
        }
    }
}
