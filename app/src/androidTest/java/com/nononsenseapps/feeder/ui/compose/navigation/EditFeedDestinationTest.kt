package com.nononsenseapps.feeder.ui.compose.navigation

import io.mockk.MockKAnnotations
import io.mockk.impl.annotations.MockK
import io.mockk.verify
import org.junit.Before
import org.junit.Test

class EditFeedDestinationTest {
    @MockK
    private lateinit var navigator: Navigator

    @Before
    fun setup() {
        MockKAnnotations.init(this, relaxed = true, relaxUnitFun = true)
    }

    @Test
    fun editFeedNavigate() {
        EditFeedDestination.navigate(navigator, 99L, navigateFromEditFolders = true)
        verify { navigator.navigate(EditFeedRoute(feedId = 99L, navigateFromEditFolders = true)) }
    }
}
