package com.nononsenseapps.feeder.model

import android.app.Application
import android.util.Log
import com.nononsenseapps.feeder.archmodel.Repository
import com.nononsenseapps.feeder.archmodel.SyncOutcome
import com.nononsenseapps.feeder.background.runOnceFullTextSync
import com.nononsenseapps.feeder.blob.blobFile
import com.nononsenseapps.feeder.blob.blobFullFile
import com.nononsenseapps.feeder.blob.blobInputStream
import com.nononsenseapps.feeder.blob.blobOutputStream
import com.nononsenseapps.feeder.db.room.Feed
import com.nononsenseapps.feeder.db.room.FeedItem
import com.nononsenseapps.feeder.db.room.ID_UNSET
import com.nononsenseapps.feeder.sync.SyncRestClient
import com.nononsenseapps.feeder.util.Either
import com.nononsenseapps.feeder.util.FilePathProvider
import com.nononsenseapps.feeder.util.fetchOgImage
import com.nononsenseapps.feeder.util.flatMap
import com.nononsenseapps.feeder.util.left
import com.nononsenseapps.feeder.util.logDebug
import com.nononsenseapps.feeder.util.right
import com.nononsenseapps.feeder.util.sloppyLinkToStrictURLNoThrows
import com.nononsenseapps.feeder.util.urlHasNoAuthParams
import com.nononsenseapps.feeder.util.urlHasNoQueryParams
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.supervisorScope
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Response
import org.kodein.di.DI
import org.kodein.di.DIAware
import org.kodein.di.instance
import java.io.IOException
import java.net.URL
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import java.time.temporal.ChronoUnit
import java.util.Locale
import java.util.concurrent.Executors
import kotlin.math.max
import kotlin.system.measureTimeMillis

val singleThreadedSync = Executors.newSingleThreadExecutor().asCoroutineDispatcher()
val syncMutex = Mutex()

// Serializes "check for duplicate, then insert" across feeds that sync concurrently.
private val newItemDedupMutex = Mutex()

/**
 * Keep parsing and mutable sync state on the sync dispatcher. Only blocking network
 * I/O may leave it; resume on the sync dispatcher before processing the result.
 */
class RssLocalSync(
    override val di: DI,
) : DIAware {
    private val repository: Repository by instance()
    private val syncClient: SyncRestClient by instance()
    private val feedParser: FeedParser by instance()
    private val okHttpClient: OkHttpClient by instance()
    private val filePathProvider: FilePathProvider by instance()
    private val application: Application by instance()

    suspend fun syncFeeds(
        feedId: Long = ID_UNSET,
        feedTag: String = "",
        forceNetwork: Boolean = false,
        minFeedAgeMinutes: Int = 5,
        // Used in tests to force network without having to wait
        debugReallyForceNetwork: Boolean = false,
    ): Boolean {
        logDebug(LOG_TAG, "${Thread.currentThread().name}: Taking sync mutex")
        return syncMutex.withLock {
            withContext(singleThreadedSync) {
                var succeeded = false
                try {
                    repository.setSyncWorkerRunning(true)

                    succeeded =
                        syncFeeds(
                            feedId = feedId,
                            feedTag = feedTag,
                            maxFeedItemCount = repository.maximumCountPerFeed.value,
                            forceNetwork = forceNetwork,
                            minFeedAgeMinutes = minFeedAgeMinutes,
                            debugReallyForceNetwork = debugReallyForceNetwork,
                        )
                } finally {
                    // Publish the outcome before clearing the running flag. Observers combine
                    // both, and must never see a finished refresh without its result.
                    repository.setLastSyncOutcome(
                        if (succeeded) SyncOutcome.Success else SyncOutcome.Failure,
                    )
                    repository.setSyncWorkerRunning(false)
                }
                succeeded
            }
        }
    }

    internal suspend fun syncFeeds(
        feedId: Long = ID_UNSET,
        feedTag: String = "",
        maxFeedItemCount: Int = 100,
        forceNetwork: Boolean = false,
        minFeedAgeMinutes: Int = 5,
        // Used in tests to force network without having to wait
        debugReallyForceNetwork: Boolean = false,
    ): Boolean {
        var result = false
        var needFullTextSync = false
        // Let all new items share download time
        val downloadTime = Instant.now()
        val time =
            measureTimeMillis {
                try {
                    supervisorScope {
                        val staleTime: Long =
                            if (debugReallyForceNetwork) {
                                Instant.now().plus(1, ChronoUnit.DAYS).toEpochMilli()
                            } else if (forceNetwork) {
                                // Under no circumstances should we spam servers more than once per minute intentionally
                                Instant.now().minus(1, ChronoUnit.MINUTES).toEpochMilli()
                            } else {
                                Instant
                                    .now()
                                    .minus(minFeedAgeMinutes.toLong().coerceAtLeast(1), ChronoUnit.MINUTES)
                                    .toEpochMilli()
                            }
                        // Fetch sync stuff first - this is fast
                        try {
                            syncClient.getFeeds()
                            syncClient.getRead()
                            syncClient.getDevices()
                            syncClient.sendUpdatedFeeds()
                            syncClient.markAsRead()
                        } catch (e: Exception) {
                            if (e is CancellationException) throw e
                            Log.e(LOG_TAG, "error with syncClient: ${e.message}", e)
                        }

                        val feedsToFetch =
                            feedsToSync(feedId, feedTag, staleTime = staleTime)

                        logDebug(LOG_TAG, "Syncing ${feedsToFetch.size} feeds")

                        needFullTextSync = feedsToFetch.any { it.fullTextByDefault }

                        // These coroutines are concurrent but on a single thread,
                        // so they are not truly parallel by design to ensure
                        // IO waits are minimized
                        refreshConcurrently(feedsToFetch, host = { it.url.host.lowercase(Locale.ROOT) }) { feed ->
                            handleFeed(
                                feed = feed,
                                maxFeedItemCount = maxFeedItemCount,
                                forceNetwork = forceNetwork,
                                downloadTime = downloadTime,
                            )
                        }

                        try {
                            repository.applyRemoteReadMarks()
                        } catch (e: Exception) {
                            if (e is CancellationException) throw e
                            Log.e(LOG_TAG, "Error on final apply", e)
                        }

                        result = true
                    }
                } catch (e: Throwable) {
                    if (e is CancellationException) throw e
                    Log.e(LOG_TAG, "Outer error", e)
                } finally {
                    if (needFullTextSync) {
                        runOnceFullTextSync(
                            di = di,
                            triggeredByUser = false,
                        )
                    }
                }
            }
        logDebug(LOG_TAG, "Completed in $time ms")
        return result
    }

    private suspend fun handleFeed(
        feed: Feed,
        maxFeedItemCount: Int,
        forceNetwork: Boolean,
        downloadTime: Instant,
    ) {
        try {
            // Want unique sync times.
            val syncTime = Instant.now()
            repository.setCurrentlySyncingOn(
                feedId = feed.id,
                syncing = true,
                lastSync = syncTime,
            )
            syncFeed(
                feedId = feed.id,
                maxFeedItemCount = maxFeedItemCount,
                forceNetwork = forceNetwork,
                downloadTime = downloadTime,
            ).onLeft { feedParserError ->
                Log.e(
                    LOG_TAG,
                    "Failed to sync ${feed.displayTitle}: ${feed.url} because:\n${feedParserError.description}",
                )

                // Handle retry-after
                if (feedParserError is HttpError) {
                    feedParserError.retryAfterSeconds?.let { retryAfterSeconds ->
                        // Feeds can share retry after if they are on the same server
                        repository.setRetryAfterForFeedsWithBaseUrl(
                            host = feed.url.host,
                            retryAfter = Instant.now().plusSeconds(retryAfterSeconds),
                        )
                    }
                }
            }.onRight {
                repository.setBlockStatusForNewInFeed(feedId = feed.id, blockTime = syncTime)
            }
        } catch (e: Throwable) {
            if (e is CancellationException) throw e
            Log.e(
                LOG_TAG,
                "Failed to sync ${feed.displayTitle}: ${feed.url}",
                e,
            )
        } finally {
            withContext(NonCancellable) {
                repository.setCurrentlySyncingOn(
                    feedId = feed.id,
                    syncing = false,
                )
            }
        }
    }

    private suspend fun syncFeed(
        feedId: Long,
        maxFeedItemCount: Int,
        forceNetwork: Boolean = false,
        downloadTime: Instant,
    ): Either<FeedParserError, Unit> {
        // Load it again to ensure we get the latest value for retry-after since this can be shared across feeds
        // if they share the same server
        val feedSql =
            repository.syncLoadFeed(feedId, retryAfter = Instant.now())
                ?: run {
                    // not loaded due to retry-after
                    Log.i(LOG_TAG, "Skipping feed $feedId due to retry-after changing mid sync")
                    return Unit.right()
                }

        val url = feedSql.url

        // Belts and suspenders
        if (feedSql.retryAfter > Instant.now()) {
            Log.i(LOG_TAG, "Skipping ${feedSql.displayTitle} due to retry-after. Earliest retry: ${feedSql.retryAfter}")
            return Unit.right()
        }

        logDebug(LOG_TAG, "Fetching ${feedSql.displayTitle}")

        return Either
            .catching(
                onCatch = { t ->
                    if (t is CancellationException) throw t
                    FetchError(url = url.toString(), throwable = t)
                },
            ) {
                okHttpClient.getBufferedFeedResponse(feedSql.url, forceNetwork = forceNetwork)
            }.flatMap { response ->
                response.use {
                    if (response.isSuccessful) {
                        response.body.let { responseBody ->
                            feedParser.parseFeedResponse(
                                response.request.url.toUrl(),
                                responseBody,
                            )
                        }
                    } else {
                        response.retryAfterSeconds?.let { retryAfterSeconds ->
                            logDebug(LOG_TAG, "$url, Retry after: $retryAfterSeconds")
                        }
                        HttpError(
                            url = url.toString(),
                            code = response.code,
                            retryAfterSeconds = response.retryAfterSeconds,
                            message = response.message,
                        ).left()
                    }
                }
            }.onLeft {
                // Nothing was parsed, nothing to do. lastSync time has already been updated
            }.flatMap { feed ->
                Either.catching(
                    onCatch = { t ->
                        if (t is CancellationException) throw t
                        FetchError(url = url.toString(), throwable = t)
                    },
                ) {
                    val items = feed.items
                    val uniqueIdCount = items?.map { it.id }?.toSet()?.size
                    // This can only detect between items present in one feed. See NIXOS
                    val isNotUniqueIds = uniqueIdCount != items?.size

                    val alreadyReadGuids = repository.getGuidsWhichAreSyncedAsReadInFeed(feedSql)

                    // The global setting turns on duplicate skipping for every feed
                    val skipDuplicates = feedSql.skipDuplicates || repository.skipDuplicatesInAllFeeds.value

                    // Compiled once per feed per sync. Never inside the item loop.
                    val articleFilterRules =
                        ArticleFilterRules.compile(
                            blockRulesText = feedSql.blockRules,
                            allowRulesText = feedSql.allowRules,
                        )

                    val itemsWithGuids =
                        items
                            ?.map {
                                val guid =
                                    when (isNotUniqueIds || feedSql.alternateId) {
                                        true -> it.alternateId
                                        else -> it.id ?: it.alternateId
                                    }

                                it to guid
                                // Feed convention: items are listed newest-first.
                                // Reverse so we process oldest-first, giving items at higher
                                // indices (earlier in the feed) a more recent fallback timestamp.
                            }?.reversed()
                            ?: emptyList()

                    val totalItems = itemsWithGuids.size
                    val keepItems = itemsWithGuids.map { (item, _) -> ArticleFilterPolicy.shouldKeep(item, articleFilterRules) }

                    val existingItems =
                        repository
                            .loadFeedItems(
                                feedId = feedSql.id,
                                guids =
                                    itemsWithGuids
                                        .filterIndexed { index, _ -> keepItems[index] }
                                        .flatMap { (item, _) -> listOf(item.alternateId, item.id ?: item.alternateId) }
                                        .distinct(),
                            ).associateBy { it.guid }

                    val feedItemSqls =
                        itemsWithGuids
                            .mapIndexedNotNull { index, (item, guid) ->
                                // Per-feed block/allow rules. Applied before any DB read, og:image fetch,
                                // or blob write, so a filtered item never becomes a row, file, or notification.
                                //
                                // Deliberately inside this lambda rather than before it: filtering the list
                                // earlier would change the input of the isNotUniqueIds computation (flipping
                                // the guid scheme for the whole feed) and would renumber index/totalItems,
                                // making the fallback clock of a kept item depend on how many other items
                                // were filtered ahead of it.
                                if (!keepItems[index]) {
                                    logDebug(LOG_TAG, "Filtered by feed rules: [${item.title}] [${feed.title}]")
                                    return@mapIndexedNotNull null
                                }

                                // Each undated item in the feed gets a distinct fallback clock.
                                // Items are in reversed feed order here (oldest position = index 0),
                                // so higher indices correspond to items that appeared earlier in the feed
                                // and should therefore be considered more recent.
                                val fallbackClock =
                                    Clock.fixed(
                                        downloadTime.minusSeconds((totalItems - 1 - index).toLong()),
                                        ZoneOffset.UTC,
                                    )
                                // Always attempt to load existing items using both id schemes
                                // Id is rewritten to preferred on update
                                val feedItemSql =
                                    (existingItems[item.alternateId] ?: existingItems[item.id ?: item.alternateId])
                                        ?.copy() ?: FeedItem(firstSyncedTime = downloadTime)

                                // If new item, see if duplicates exist
                                if (feedItemSql.id != ID_UNSET ||
                                    !skipDuplicates ||
                                    !repository.duplicateStoryExists(
                                        id = feedItemSql.id,
                                        title = item.title ?: "",
                                        link = item.url,
                                    )
                                ) {
                                    feedItemSql.updateFromParsedEntry(item, guid, feed, fallbackClock)
                                    feedItemSql.feedId = feedSql.id

                                    if (feedSql.fetchOgImages) {
                                        feedItemSql.thumbnailImage =
                                            resolveThumbnailImage(
                                                current = feedItemSql.thumbnailImage,
                                                articleUrl = item.url,
                                                hasFeedImage = item.hasFeedImage,
                                            )
                                    }

                                    if (feedItemSql.guid in alreadyReadGuids) {
                                        // TODO get read time from sync service
                                        feedItemSql.readTime = feedItemSql.readTime ?: Instant.now()
                                        feedItemSql.notified = true
                                    }

                                    feedItemSql to (item.content_html ?: item.content_text ?: "")
                                } else {
                                    Log.i(LOG_TAG, "Duplicate story ignored: [${item.title}] [${feed.title}]")
                                    null
                                }
                            }

                    val existingItemsById = existingItems.values.associateBy { it.id }
                    // Repeated entries can target the same row; retain their original last-write order.
                    val repeatedIds =
                        feedItemSqls
                            .groupingBy { it.first.id }
                            .eachCount()
                            .filterValues { it > 1 }
                            .keys
                    val changedItems =
                        feedItemSqls.filter { (item, text) ->
                            // Preserve the read-mark callback even when the article itself is unchanged.
                            item.id in repeatedIds ||
                                item.guid in alreadyReadGuids ||
                                item != existingItemsById[item.id] ||
                                !articleContentMatches(item.id, text)
                        }
                    // Feeds on different hosts sync concurrently. The duplicate check above and the
                    // insert below are separate steps, so two feeds carrying the same new story could
                    // both pass the check before either inserts. Re-check new items under a lock that
                    // also covers the insert, so the second feed sees the first feed's copy.
                    newItemDedupMutex.withLock {
                        val itemsToUpsert =
                            if (skipDuplicates) {
                                changedItems.filter { (item, _) ->
                                    val isDuplicate =
                                        item.id == ID_UNSET &&
                                            repository.duplicateStoryExists(
                                                id = item.id,
                                                title = item.plainTitle,
                                                link = item.link,
                                            )
                                    if (isDuplicate) {
                                        Log.i(LOG_TAG, "Duplicate story ignored: [${item.plainTitle}] [${feed.title}]")
                                    }
                                    !isDuplicate
                                }
                            } else {
                                changedItems
                            }
                        repository.upsertFeedItems(itemsToUpsert) { feedItem, text ->
                            filePathProvider.articleDir.mkdirs()
                            blobOutputStream(feedItem.id, filePathProvider.articleDir)
                                .bufferedWriter()
                                .use {
                                    it.write(text)
                                }
                            // If this item was pre-marked as read from a remote read-mark (alreadyReadGuids),
                            // immediately set it as synced so it won't be echoed back to the server.
                            if (feedItem.guid in alreadyReadGuids) {
                                repository.setSynced(feedItem.id)
                            }
                        }
                    }
                    // Try to look for image if not done before
                    if (feedSql.imageUrl == null && feedSql.siteFetched == Instant.EPOCH) {
                        val siteUrl =
                            try {
                                val url = URL(feed.home_page_url)
                                URL(url.protocol, url.host, url.port, "")
                            } catch (e: Throwable) {
                                logDebug(LOG_TAG, "Bad site url: ${feed.home_page_url}", e)
                                null
                            }
                        if (siteUrl != null) {
                            feedSql.siteFetched = Instant.now()
                            feedParser
                                .getSiteMetaData(siteUrl)
                                .onRight { metadata ->
                                    try {
                                        feedSql.imageUrl = URL(metadata.feedImage)
                                    } catch (e: Throwable) {
                                        logDebug(LOG_TAG, "Bad feedImage url: ${feed.home_page_url}", e)
                                    }
                                }
                        }
                    }

                    // Update feed last so lastsync is only set after all items have been handled
                    // for the rare case that the job is cancelled prematurely
                    feedSql.title = feed.title ?: feedSql.title

                    // Do not update feed url if auth or token params
                    if (urlHasNoAuthParams(feedSql.url) && urlHasNoQueryParams(feedSql.url)) {
                        feedSql.url = feed.feed_url?.let { sloppyLinkToStrictURLNoThrows(it) } ?: feedSql.url
                    }

                    // Important to keep image if there is one in case of null
                    // the image is fetched when adding a feed by fetching the main site and looking
                    // for favicons - but only when first added and icon missing from feed.
                    feedSql.imageUrl = feed.icon?.let { sloppyLinkToStrictURLNoThrows(it) }
                        ?: feedSql.imageUrl

                    repository.upsertFeed(feedSql)

                    // Finally, prune database of old items
                    // Ensure we don't delete items that are still present in the feed
                    val presentIds =
                        feedItemSqls
                            .mapTo(mutableSetOf()) { (fi, _) -> fi.id }

                    val articlesToDelete =
                        repository
                            .getItemsToBeCleanedFromFeed(
                                feedId = feedSql.id,
                                // Deliberately the raw parsed count, not the filtered one - this is
                                // what keeps keepCount >= the served count, so a feed at steady state
                                // never prunes anything the filter dropped. Known limitation: if a feed
                                // shrinks (or the user lowers the max item count) so that stored rows
                                // exceed keepCount, a still-served article that the rules now filter can
                                // be pruned, since it is absent from presentIds.
                                keepCount = max(maxFeedItemCount, items?.size ?: 0),
                            ).filterNot { id ->
                                // Don't delete articles that are present in feed or currently selected
                                id in presentIds || id == repository.currentArticleId.value
                            }

                    for (id in articlesToDelete) {
                        blobFile(itemId = id, filesDir = filePathProvider.articleDir).let { file ->
                            try {
                                if (file.isFile) {
                                    file.delete()
                                }
                            } catch (e: IOException) {
                                Log.e(LOG_TAG, "Failed to delete $file", e)
                            }
                            Unit
                        }
                        blobFullFile(
                            itemId = id,
                            filesDir = filePathProvider.fullArticleDir,
                        ).let { file ->
                            try {
                                if (file.isFile) {
                                    file.delete()
                                }
                            } catch (e: IOException) {
                                Log.e(LOG_TAG, "Failed to delete $file", e)
                            }
                            Unit
                        }
                    }

                    repository.deleteFeedItems(articlesToDelete)
                    repository.deleteStaleRemoteReadMarks()

                    logDebug(LOG_TAG, "Fetched ${feedSql.displayTitle}")
                }
            }
    }

    internal suspend fun feedsToSync(
        feedId: Long,
        tag: String,
        staleTime: Long = -1L,
    ): List<Feed> =
        when {
            feedId > 0 -> {
                val feed =
                    if (staleTime > 0) {
                        repository.syncLoadFeedIfStale(
                            feedId,
                            staleTime = staleTime,
                            retryAfter = Instant.now(),
                        )
                    } else {
                        // Used internally too
                        repository.syncLoadFeed(feedId, retryAfter = Instant.now())
                    }
                if (feed != null) {
                    listOf(feed)
                } else {
                    emptyList()
                }
            }

            tag.isNotEmpty() ->
                if (staleTime > 0) {
                    repository.syncLoadFeedsIfStale(
                        tag = tag,
                        staleTime = staleTime,
                        retryAfter = Instant.now(),
                    )
                } else {
                    repository.syncLoadFeeds(tag, retryAfter = Instant.now())
                }

            else ->
                if (staleTime > 0) {
                    repository.syncLoadFeedsIfStale(
                        staleTime,
                        retryAfter = Instant.now(),
                    )
                } else {
                    repository.syncLoadFeeds(retryAfter = Instant.now())
                }
        }

    private fun articleContentMatches(
        itemId: Long,
        text: String,
    ): Boolean {
        try {
            blobInputStream(itemId, filePathProvider.articleDir).bufferedReader().use { reader ->
                val buffer = CharArray(DEFAULT_BUFFER_SIZE)
                var offset = 0
                while (true) {
                    val count = reader.read(buffer)
                    if (count == -1) return offset == text.length
                    if (count > text.length - offset) return false
                    for (index in 0 until count) {
                        if (buffer[index] != text[offset + index]) return false
                    }
                    offset += count
                }
            }
        } catch (_: IOException) {
            // Missing or corrupt content must be repaired, even when metadata has not changed.
            return false
        }
    }

    /**
     * Final thumbnail priority policy:
     * 1) Keep feed-provided thumbnail (media/enclosure/etc) when it's not body-derived.
     * 2) Otherwise try og:image from article <head>.
     * 3) If no og:image found, keep current value (body fallback or null).
     */
    private suspend fun resolveThumbnailImage(
        current: ThumbnailImage?,
        articleUrl: String?,
        hasFeedImage: Boolean,
    ): ThumbnailImage? {
        val url = articleUrl?.trim()?.takeIf { it.isNotEmpty() } ?: return current
        if (!ThumbnailImagePolicy.shouldFetchOgImage(current, url, hasFeedImage)) return current

        val ogImage =
            try {
                okHttpClient.fetchOgImage(url)
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                logDebug(LOG_TAG, "Failed to fetch og:image for $url", e)
                null
            }

        return ThumbnailImagePolicy.applyOgImage(current, ogImage)
    }

    companion object {
        private const val LOG_TAG = "FEEDER_RSS_LOCAL_SYNC"
    }
}

/**
 * Remember that text or title literally can mean injection problems if the contain % or similar,
 * so do NOT use them literally
 */
private val ParsedArticle.alternateId: String
    get() = "$id|${content_text.hashCode()}|${title.hashCode()}"

internal val Response.retryAfterSeconds: Long?
    get() =
        headers("retry-after").maxOfOrNull { retryAfter ->
            // Fallback to 1 hour if response is incorrect
            retryAfter.toLongOrNull() ?: 3600L
        }
