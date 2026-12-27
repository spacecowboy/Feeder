package com.nononsenseapps.feeder.util

import java.net.URI
import java.net.URLDecoder

/**
 * Strips common tracking query parameters from URLs before sharing.
 *
 * Removes standard UTM parameters and other well-known tracking tags
 * while preserving the rest of the URL.
 */
fun stripTrackingParameters(url: String): String {
    val uri =
        try {
            URI(url)
        } catch (_: Exception) {
            return url
        }

    val query = uri.rawQuery ?: return url

    val trackingPrefixes = listOf("utm_", "traffic_source")

    val params = query.split("&")
    val filtered =
        params.filterNot { param ->
            val name = URLDecoder.decode(param.substringBefore("="), "UTF-8")
            trackingPrefixes.any { name.startsWith(it) }
        }
    if (filtered.size == params.size) return url

    // Reuse the original encoded parts; encoding them again would change the link
    return buildString {
        append(url.substringBefore("?"))
        if (filtered.isNotEmpty()) {
            append("?")
            append(filtered.joinToString("&"))
        }
        uri.rawFragment?.let { fragment ->
            append("#")
            append(fragment)
        }
    }
}
