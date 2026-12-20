package com.nononsenseapps.feeder.ui.compose.navigation

import android.net.Uri
import com.nononsenseapps.feeder.db.room.ID_ALL_FEEDS
import com.nononsenseapps.feeder.util.DEEP_LINK_BASE_URI
import io.mockk.MockKAnnotations
import io.mockk.impl.annotations.MockK
import io.mockk.verify
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class FeedDestinationTest {
    @MockK
    private lateinit var navigator: Navigator

    @Before
    fun setup() {
        MockKAnnotations.init(this, relaxed = true, relaxUnitFun = true)
    }

    @Test
    fun feedDeepLinkParsesIdAndTag() {
        val route = deepLinkToRoute(Uri.parse("$DEEP_LINK_BASE_URI/feed?id=6&tag=foo+bar%2Bcop"))
        assertEquals(FeedRoute(id = 6L, tag = "foo bar+cop"), route)
    }

    @Test
    fun feedDeepLinkDefaultsWhenParamsMissing() {
        val route = deepLinkToRoute(Uri.parse("$DEEP_LINK_BASE_URI/feed"))
        assertEquals(FeedRoute(), route)
    }

    @Test
    fun feedDeepLinkRejectsWrongHost() {
        val route = deepLinkToRoute(Uri.parse("https://example.com/feed?id=6"))
        assertNull(route)
    }

    @Test
    fun feedNavigateDefaults() {
        FeedDestination.navigate(navigator)
        verify { navigator.navigate(FeedRoute()) }
    }

    @Test
    fun feedNavigateIdAndTag() {
        FeedDestination.navigate(
            navigator = navigator,
            feedId = ID_ALL_FEEDS,
            tag = "foo bar+cop",
        )
        verify { navigator.navigate(FeedRoute(id = ID_ALL_FEEDS, tag = "foo bar+cop")) }
    }
}
