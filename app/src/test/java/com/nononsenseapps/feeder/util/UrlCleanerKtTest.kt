package com.nononsenseapps.feeder.util

import org.junit.Test
import kotlin.test.assertEquals

class UrlCleanerKtTest {
    @Test
    fun stripsUtmParameters() {
        val url = "https://example.com/article?utm_source=rss&utm_medium=feed&id=123"
        assertEquals("https://example.com/article?id=123", stripTrackingParameters(url))
    }

    @Test
    fun stripsTrafficSource() {
        val url = "https://example.com/article?traffic_source=rss"
        assertEquals("https://example.com/article", stripTrackingParameters(url))
    }

    @Test
    fun keepsEncodingOfRemainingParams() {
        val url = "https://example.com/search?q=a%20b%26c&utm_source=rss&url=https%3A%2F%2Fexample.org%2F%3Fa%3D1"
        assertEquals(
            "https://example.com/search?q=a%20b%26c&url=https%3A%2F%2Fexample.org%2F%3Fa%3D1",
            stripTrackingParameters(url),
        )
    }

    @Test
    fun keepsEncodingOfPathAndFragment() {
        val url = "https://example.com/a%2Fb%20c?utm_source=rss#section%201"
        assertEquals("https://example.com/a%2Fb%20c#section%201", stripTrackingParameters(url))
    }

    @Test
    fun keepsEmptyValuesAndEncodedNames() {
        val url = "https://example.com/list?a=&filter%5Bid%5D=1&b&utm_medium=feed"
        assertEquals("https://example.com/list?a=&filter%5Bid%5D=1&b", stripTrackingParameters(url))
    }

    @Test
    fun preservesNonTrackingParams() {
        val url = "https://example.com/search?q=feeder&page=2"
        assertEquals(url, stripTrackingParameters(url))
    }

    @Test
    fun returnsOriginalWhenNoQueryString() {
        val url = "https://example.com/article"
        assertEquals(url, stripTrackingParameters(url))
    }

    @Test
    fun returnsMalformedUrlUnchanged() {
        val url = "not a url"
        assertEquals(url, stripTrackingParameters(url))
    }
}
