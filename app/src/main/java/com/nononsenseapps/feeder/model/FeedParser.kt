package com.nononsenseapps.feeder.model

import android.os.Parcelable
import android.util.Log
import androidx.annotation.VisibleForTesting
import com.nononsenseapps.feeder.model.gofeed.FeederGoItem
import com.nononsenseapps.feeder.model.gofeed.GoEnclosure
import com.nononsenseapps.feeder.model.gofeed.GoFeed
import com.nononsenseapps.feeder.model.gofeed.GoFeedAdapter
import com.nononsenseapps.feeder.model.gofeed.GoPerson
import com.nononsenseapps.feeder.util.Either
import com.nononsenseapps.feeder.util.flatMap
import com.nononsenseapps.feeder.util.relativeLinkIntoAbsolute
import com.nononsenseapps.feeder.util.relativeLinkIntoAbsoluteOrThrow
import com.nononsenseapps.feeder.util.sloppyLinkToStrictURLOrNull
import com.nononsenseapps.jsonfeed.trustAllCerts
import kotlinx.coroutines.Dispatchers.IO
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.parcelize.IgnoredOnParcel
import kotlinx.parcelize.Parcelize
import okhttp3.CacheControl
import okhttp3.Call
import okhttp3.Callback
import okhttp3.Credentials
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody
import okhttp3.ResponseBody.Companion.asResponseBody
import okio.Buffer
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.kodein.di.DI
import org.kodein.di.DIAware
import org.kodein.di.instance
import java.io.IOException
import java.net.MalformedURLException
import java.net.URL
import java.net.URLDecoder
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resumeWithException

private const val YOUTUBE_CHANNEL_ID_ATTR = "data-channel-external-id"

class FeedParser(
    override val di: DI,
) : DIAware {
    private val client: OkHttpClient by instance()
    private val goFeedAdapter = GoFeedAdapter()

    /**
     * Parses all relevant information from a main site so duplicate calls aren't needed
     */
    suspend fun getSiteMetaData(
        url: URL,
        trustAllCertificates: Boolean = false,
    ): Either<FeedParserError, SiteMetaData> =
        curl(url, trustAllCertificates = trustAllCertificates)
            .flatMap { html ->
                getSiteMetaDataInHtml(url, html)
            }

    @VisibleForTesting
    internal fun getSiteMetaDataInHtml(
        url: URL,
        html: String,
    ): Either<FeedParserError, SiteMetaData> {
        if (!html.contains("<head>", ignoreCase = true)) {
            // Probably a a feed URL and not a page
            return Either.Left(NotHTML(url = url.toString()))
        }

        return Either.catching(
            onCatch = { t ->
                MetaDataParseError(url = url.toString(), throwable = t).also {
                    Log.w(LOG_TAG, "Error when fetching site metadata", t)
                }
            },
        ) {
            SiteMetaData(
                url = url,
                alternateFeedLinks = getAlternateFeedLinksInHtml(html, baseUrl = url),
                feedImage = getFeedIconInHtml(html, baseUrl = url),
            )
        }
    }

    @VisibleForTesting
    internal fun getFeedIconInHtml(
        html: String,
        baseUrl: URL? = null,
    ): String? {
        val doc =
            html.byteInputStream().use {
                Jsoup.parse(it, "UTF-8", baseUrl?.toString() ?: "")
            }

        return (
            doc.getElementsByAttributeValue("rel", "apple-touch-icon") +
                doc.getElementsByAttributeValue("rel", "icon") +
                doc.getElementsByAttributeValue("rel", "shortcut icon")
        ).filter { it.hasAttr("href") }
            .firstNotNullOfOrNull { e ->
                when {
                    baseUrl != null ->
                        relativeLinkIntoAbsolute(
                            base = baseUrl,
                            link = e.attr("href"),
                        )

                    else -> sloppyLinkToStrictURLOrNull(e.attr("href"))?.toString()
                }
            }
    }

    /**
     * Returns all alternate links in the HTML/XML document pointing to feeds.
     */
    private fun getAlternateFeedLinksInHtml(
        html: String,
        baseUrl: URL? = null,
    ): List<AlternateLink> {
        val doc =
            html.byteInputStream().use {
                Jsoup.parse(it, "UTF-8", "")
            }

        val feeds =
            doc
                .getElementsByAttributeValue("rel", "alternate")
                .filter { it.hasAttr("href") && it.hasAttr("type") }
                .filter {
                    val t = it.attr("type").lowercase(Locale.getDefault())
                    when {
                        t.contains("application/atom") -> true
                        t.contains("application/rss") -> true
                        // Youtube for example has alternate links with application/json+oembed type.
                        t == "application/json" -> true
                        else -> false
                    }
                }.filter {
                    val l = it.attr("href").lowercase(Locale.getDefault())
                    try {
                        if (baseUrl != null) {
                            relativeLinkIntoAbsoluteOrThrow(base = baseUrl, link = l)
                        } else {
                            URL(l)
                        }
                        true
                    } catch (_: MalformedURLException) {
                        false
                    }
                }.mapNotNull { e ->
                    when {
                        baseUrl != null -> {
                            try {
                                AlternateLink(
                                    type = e.attr("type"),
                                    link =
                                        relativeLinkIntoAbsoluteOrThrow(
                                            base = baseUrl,
                                            link = e.attr("href"),
                                        ),
                                )
                            } catch (e: Exception) {
                                null
                            }
                        }

                        else ->
                            sloppyLinkToStrictURLOrNull(e.attr("href"))?.let { l ->
                                AlternateLink(
                                    type = e.attr("type"),
                                    link = l,
                                )
                            }
                    }
                }

        return when {
            feeds.isNotEmpty() -> feeds
            baseUrl?.host == "www.youtube.com" || baseUrl?.host == "youtube.com" ->
                findFeedLinksForYoutube(
                    doc,
                )

            else -> emptyList()
        }
    }

    private fun findFeedLinksForYoutube(doc: Document): List<AlternateLink> {
        val channelId: String? =
            doc
                .body()
                .getElementsByAttribute(YOUTUBE_CHANNEL_ID_ATTR)
                .firstOrNull()
                ?.attr(YOUTUBE_CHANNEL_ID_ATTR)
        return when (channelId) {
            null -> emptyList()
            else ->
                listOf(
                    AlternateLink(
                        type = "atom",
                        link = URL("https://www.youtube.com/feeds/videos.xml?channel_id=$channelId"),
                    ),
                )
        }
    }

    /**
     * @throws IOException if request fails due to network issue for example
     */
    private suspend fun curl(
        url: URL,
        trustAllCertificates: Boolean = false,
    ) = client.curl(url, trustAllCertificates = trustAllCertificates)

    suspend fun parseFeedUrl(
        url: URL,
        trustAllCertificates: Boolean = false,
    ): Either<FeedParserError, ParsedFeed> =
        client
            .curlAndOnResponse(url, trustAllCertificates = trustAllCertificates) {
                parseFeedResponse(it)
            }.map {
                // Preserve original URL to maintain authentication data and/or tokens in query params
                // but this is also done inside parse from the request URL
                it.copy(feed_url = url.toString())
            }

    internal fun parseFeedResponse(response: Response): Either<FeedParserError, ParsedFeed> =
        response.body.use {
            // OkHttp string method handles BOM and Content-Type header in request
            parseFeedResponse(
                response.request.url.toUrl(),
                it,
            )
        }

    private fun parseFeedBytes(
        url: URL,
        body: ByteArray,
    ): ParsedFeed? {
        val atomXmlBase = parseAtomXmlBase(url, body)
        return goFeedAdapter.parseBody(body)?.asFeed(url, atomXmlBase)
    }

    /**
     * Takes body as bytes to handle encoding correctly
     */
    fun parseFeedResponse(
        url: URL,
        responseBody: ResponseBody,
    ): Either<FeedParserError, ParsedFeed> {
        return when {
            responseBody.hasFeedContentType() ->
                Either.catching(
                    onCatch = { t ->
                        RSSParseError(url = url.toString(), throwable = t)
                    },
                ) {
                    responseBody.byteStream().use { bs ->
                        parseFeedBytes(url, bs.readBytes())
                            ?: throw NullPointerException("Parsed feed is null")
                    }
                }

            else -> return Either.Left(
                UnsupportedContentType(
                    url = url.toString(),
                    mimeType = responseBody.contentType().toString(),
                ),
            )
        }
    }

    /**
     * Takes body as bytes to handle encoding correctly
     */
    @VisibleForTesting
    internal fun parseFeedResponse(
        url: URL,
        body: String,
    ): Either<FeedParserError, ParsedFeed> =
        Either.catching(
            onCatch = { t ->
                RSSParseError(url = url.toString(), throwable = t)
            },
        ) {
            parseFeedBytes(url, body.toByteArray())
                ?: throw NullPointerException("Parsed feed is null")
        }

    companion object {
        private const val LOG_TAG = "FEEDER_FEEDPARSER"
    }
}

private fun GoFeed.asFeed(
    url: URL,
    atomXmlBase: AtomXmlBaseContext? = null,
): ParsedFeed =
    ParsedFeed(
        title = title,
        home_page_url =
            link?.let {
                if (atomXmlBase != null) {
                    resolveAtomGofeedUrl(
                        documentUrl = atomXmlBase.documentUrl,
                        effectiveBase = atomXmlBase.feedLinkBase ?: atomXmlBase.feedBase,
                        baseIsRelativeToDocument = atomXmlBase.feedLinkBaseIsRelative,
                        rawUrl = it,
                    )
                } else {
                    relativeLinkIntoAbsolute(url, it)
                }
            },
        // NEVER set the feed url to the feedLink in the feed. While the specs all say this is what should be done,
        // a huge amount of feeds are just misconfigured and the selfLink is not valid.
        feed_url = url.toString(),
        description = description,
        user_comment = "",
        next_url = "",
        icon =
            image?.url?.let {
                if (atomXmlBase != null) {
                    resolveAtomGofeedUrl(
                        documentUrl = atomXmlBase.documentUrl,
                        effectiveBase = atomXmlBase.feedImageBase ?: atomXmlBase.feedBase,
                        baseIsRelativeToDocument = atomXmlBase.feedImageBaseIsRelative,
                        rawUrl = it,
                    )
                } else {
                    relativeLinkIntoAbsolute(url, it)
                }
            },
        favicon = null,
        author = author?.asParsedAuthor(),
        expired = null,
        items =
            items?.mapIndexedNotNull { index, item ->
                item?.let {
                    val entryXmlBase = atomXmlBase?.entries?.getOrNull(index)
                    FeederGoItem(
                        goItem = it,
                        feedAuthor = author,
                        feedBaseUrl = entryXmlBase?.entryBase ?: atomXmlBase?.feedBase ?: url,
                        documentBaseUrl = atomXmlBase?.documentUrl ?: url,
                        linkBaseUrl = entryXmlBase?.linkBase ?: entryXmlBase?.entryBase ?: atomXmlBase?.feedBase ?: url,
                        idBaseUrl = entryXmlBase?.idBase ?: entryXmlBase?.entryBase ?: atomXmlBase?.feedBase ?: url,
                        contentBaseUrl = entryXmlBase?.contentBase,
                        contentBaseIsRelativeToDocument = entryXmlBase?.contentBaseIsRelative ?: entryXmlBase?.entryBaseIsRelative ?: atomXmlBase?.feedBaseIsRelative ?: false,
                        baseIsRelativeToDocument = entryXmlBase?.entryBaseIsRelative ?: atomXmlBase?.feedBaseIsRelative ?: false,
                        linkBaseIsRelativeToDocument = entryXmlBase?.linkBaseIsRelative ?: entryXmlBase?.entryBaseIsRelative ?: atomXmlBase?.feedBaseIsRelative ?: false,
                        idBaseIsRelativeToDocument = entryXmlBase?.idBaseIsRelative ?: entryXmlBase?.entryBaseIsRelative ?: atomXmlBase?.feedBaseIsRelative ?: false,
                        enclosureBases = entryXmlBase?.enclosureBases.orEmpty(),
                    ).asParsedArticle()
                }
            },
    )

private fun FeederGoItem.asParsedArticle() =
    ParsedArticle(
        id = guid,
        url = link,
        external_url = null,
        title = title,
        content_html = content,
        content_text = plainContent,
        summary = snippet,
        image = thumbnail,
        date_published = published,
        date_modified = updated,
        author = author?.asParsedAuthor(),
        tags = categories,
        attachments = resolvedEnclosures?.map { it.asParsedEnclosure() },
        hasFeedImage = thumbnail?.fromBody == false,
    )

private fun GoEnclosure.asParsedEnclosure() =
    ParsedEnclosure(
        url = url,
        title = null,
        mime_type = type,
        size_in_bytes = length?.toLongOrNull(),
        duration_in_seconds = null,
    )

private fun GoPerson.asParsedAuthor() =
    ParsedAuthor(
        name = name,
        url = null,
        avatar = null,
    )

internal fun ResponseBody.hasFeedContentType(): Boolean {
    val type = contentType()
    return type == null || type.type == "text" || type.subtype.contains("json") || type.subtype.contains("xml")
}

suspend fun OkHttpClient.getResponse(
    url: URL,
    forceNetwork: Boolean = false,
    trustAllCertificates: Boolean = false,
): Response = withContext(IO) { newFeedCall(url, forceNetwork, trustAllCertificates).execute() }

/** Buffer on OkHttp's threads, keeping cancellation attached until the network body is closed. */
internal suspend fun OkHttpClient.getBufferedFeedResponse(
    url: URL,
    forceNetwork: Boolean = false,
    trustAllCertificates: Boolean = false,
): Response =
    suspendCancellableCoroutine { continuation ->
        val call = newFeedCall(url, forceNetwork, trustAllCertificates)
        // A peer sending occasional bytes must not occupy a refresh slot indefinitely.
        if (call.timeout().timeoutNanos() == 0L) call.timeout().timeout(60, TimeUnit.SECONDS)
        continuation.invokeOnCancellation { call.cancel() }
        call.enqueue(
            object : Callback {
                override fun onFailure(
                    call: Call,
                    e: IOException,
                ) {
                    continuation.resumeWithException(e)
                }

                override fun onResponse(
                    call: Call,
                    response: Response,
                ) {
                    try {
                        val buffered =
                            response.use {
                                val body = it.body
                                val buffer = Buffer()
                                if (it.isSuccessful && body.hasFeedContentType()) body.source().readAll(buffer)
                                it.newBuilder().body(buffer.asResponseBody(body.contentType(), buffer.size)).build()
                            }
                        continuation.resume(buffered) { _, value, _ -> value.close() }
                    } catch (e: Exception) {
                        continuation.resumeWithException(e)
                    }
                }
            },
        )
    }

private fun OkHttpClient.newFeedCall(
    url: URL,
    forceNetwork: Boolean,
    trustAllCertificates: Boolean = false,
): Call {
    val request =
        Request
            .Builder()
            .url(url)
            .run {
                if (forceNetwork) {
                    cacheControl(
                        // Set a low max age to perform a conditional request, but preventing spamming the server
                        CacheControl.Builder().maxAge(1, TimeUnit.MINUTES).build(),
                    )
                } else {
                    this
                }
            }.build()

    @Suppress("BlockingMethodInNonBlockingContext")
    val builder =
        if (url.userInfo?.isNotBlank() == true) {
            val parts = url.userInfo.split(':')
            val user = parts.first()
            val pass =
                if (parts.size > 1) {
                    parts[1]
                } else {
                    ""
                }
            val decodedUser = URLDecoder.decode(user, "UTF-8")
            val decodedPass = URLDecoder.decode(pass, "UTF-8")
            val credentials = Credentials.basic(decodedUser, decodedPass)
            newBuilder()
                .authenticator { _, response ->
                    when {
                        response.request.header("Authorization") != null -> {
                            null
                        }

                        else -> {
                            response.request
                                .newBuilder()
                                .header("Authorization", credentials)
                                .build()
                        }
                    }
                }.proxyAuthenticator { _, response ->
                    when {
                        response.request.header("Proxy-Authorization") != null -> {
                            null
                        }

                        else -> {
                            response.request
                                .newBuilder()
                                .header("Proxy-Authorization", credentials)
                                .build()
                        }
                    }
                }
        } else {
            newBuilder()
        }

    if (trustAllCertificates) {
        builder.trustAllCerts()
    }

    return builder.build().newCall(request)
}

suspend fun OkHttpClient.curl(
    url: URL,
    trustAllCertificates: Boolean = false,
): Either<FeedParserError, String> =
    curlAndOnResponse(url, trustAllCertificates = trustAllCertificates) {
        val contentType = it.body.contentType()
        when (contentType?.type) {
            "text" -> {
                when (contentType.subtype) {
                    "plain", "html" -> {
                        it.body.let { body ->
                            Either.catching(
                                onCatch = { throwable ->
                                    FetchError(
                                        throwable = throwable,
                                        url = url.toString(),
                                    )
                                },
                            ) {
                                body.string()
                            }
                        }
                    }

                    else ->
                        Either.Left(
                            UnsupportedContentType(
                                url = url.toString(),
                                mimeType = contentType.toString(),
                            ),
                        )
                }
            }

            else ->
                Either.Left(
                    UnsupportedContentType(
                        url = url.toString(),
                        mimeType = contentType.toString(),
                    ),
                )
        }
    }

suspend fun <T> OkHttpClient.curlAndOnResponse(
    url: URL,
    trustAllCertificates: Boolean = false,
    block: (suspend (Response) -> Either<FeedParserError, T>),
): Either<FeedParserError, T> =
    Either
        .catching(
            onCatch = { t ->
                FetchError(url = url.toString(), throwable = t)
            },
        ) {
            getResponse(url, trustAllCertificates = trustAllCertificates)
        }.flatMap { response ->
            if (response.isSuccessful) {
                response.use {
                    block(it)
                }
            } else {
                Either.Left(
                    HttpError(
                        url = url.toString(),
                        code = response.code,
                        retryAfterSeconds = response.retryAfterSeconds,
                        message = response.message,
                    ),
                )
            }
        }

@Parcelize
sealed class FeedParserError : Parcelable {
    abstract val url: String
    abstract val description: String
    abstract val throwable: Throwable?
}

@Parcelize
data object NotInitializedYet : FeedParserError() {
    @IgnoredOnParcel
    override val url: String = ""

    @IgnoredOnParcel
    override val description: String = ""

    @IgnoredOnParcel
    override val throwable: Throwable? = null
}

@Parcelize
data class FetchError(
    override val url: String,
    override val throwable: Throwable?,
    override val description: String = throwable?.message ?: "",
) : FeedParserError()

@Parcelize
data class NotHTML(
    override val url: String,
    override val description: String = "",
    override val throwable: Throwable? = null,
) : FeedParserError()

@Parcelize
data class MetaDataParseError(
    override val url: String,
    override val throwable: Throwable?,
    override val description: String = throwable?.message ?: "",
) : FeedParserError()

@Parcelize
data class RSSParseError(
    override val throwable: Throwable?,
    override val url: String,
    override val description: String = throwable?.message ?: "",
) : FeedParserError()

@Parcelize
data class JsonFeedParseError(
    override val throwable: Throwable?,
    override val url: String,
    override val description: String = throwable?.message ?: "",
) : FeedParserError()

@Parcelize
data class NoAlternateFeeds(
    override val url: String,
    override val description: String = "",
    override val throwable: Throwable? = null,
) : FeedParserError()

@Parcelize
data class HttpError(
    override val url: String,
    val code: Int,
    val message: String,
    val retryAfterSeconds: Long?,
    override val description: String = "$code: $message",
    override val throwable: Throwable? = null,
) : FeedParserError()

@Parcelize
data class UnsupportedContentType(
    override val url: String,
    val mimeType: String,
    override val description: String = mimeType,
    override val throwable: Throwable? = null,
) : FeedParserError()

@Parcelize
data class NoBody(
    override val url: String,
    override val description: String = "",
    override val throwable: Throwable? = null,
) : FeedParserError()

@Parcelize
data class NoUrl(
    override val description: String = "",
    override val url: String = "",
    override val throwable: Throwable? = null,
) : FeedParserError()

@Parcelize
data class FullTextDecodingFailure(
    override val url: String,
    override val throwable: Throwable?,
    override val description: String = throwable?.message ?: "",
) : FeedParserError()

@Parcelize
data class FullTextTooLarge(
    override val url: String,
    val maxBytes: Int,
    override val description: String = "Response body exceeded $maxBytes bytes",
    override val throwable: Throwable? = null,
) : FeedParserError()
