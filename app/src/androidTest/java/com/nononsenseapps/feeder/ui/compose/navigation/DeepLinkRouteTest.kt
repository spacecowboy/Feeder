package com.nononsenseapps.feeder.ui.compose.navigation

import android.net.Uri
import com.nononsenseapps.feeder.util.DEEP_LINK_BASE_URI
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class DeepLinkRouteTest {
    @Test
    fun syncDeepLinkParsesParams() {
        val route = deepLinkToRoute(Uri.parse("$DEEP_LINK_BASE_URI/sync/join?sync_code=abc&key=def"))
        assertEquals(SyncScreenRoute(syncCode = "abc", secretKey = "def"), route)
    }

    @Test
    fun fontSettingsDeepLinkMapsToRoute() {
        val route = deepLinkToRoute(Uri.parse("$DEEP_LINK_BASE_URI/font/add"))
        assertEquals(TextSettingsRoute, route)
    }

    @Test
    fun settingsDeepLinkMapsToRoute() {
        val route = deepLinkToRoute(Uri.parse("$DEEP_LINK_BASE_URI/settings"))
        assertEquals(SettingsRoute, route)
    }

    @Test
    fun unknownDeepLinkPathReturnsNull() {
        val route = deepLinkToRoute(Uri.parse("$DEEP_LINK_BASE_URI/something-else"))
        assertNull(route)
    }
}
