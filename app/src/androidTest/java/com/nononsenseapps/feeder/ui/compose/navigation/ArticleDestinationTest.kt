package com.nononsenseapps.feeder.ui.compose.navigation

import android.net.Uri
import com.nononsenseapps.feeder.util.DEEP_LINK_BASE_URI
import io.mockk.MockKAnnotations
import io.mockk.impl.annotations.MockK
import io.mockk.verify
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ArticleDestinationTest {
    @MockK
    private lateinit var navigator: Navigator

    @Before
    fun setup() {
        MockKAnnotations.init(this, relaxed = true, relaxUnitFun = true)
    }

    @Test
    fun articleDeepLinkParsesItemId() {
        val route = deepLinkToRoute(Uri.parse("$DEEP_LINK_BASE_URI/article/55"))
        assertEquals(ArticleRoute(itemId = 55L), route)
    }

    @Test
    fun unknownDeepLinkReturnsNull() {
        val route = deepLinkToRoute(Uri.parse("$DEEP_LINK_BASE_URI/unknown"))
        assertNull(route)
    }

    @Test
    fun articleNavigate() {
        ArticleDestination.navigate(navigator, 55L)
        verify { navigator.navigate(ArticleRoute(itemId = 55L)) }
    }
}
