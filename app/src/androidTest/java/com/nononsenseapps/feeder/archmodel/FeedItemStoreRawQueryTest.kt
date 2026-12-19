package com.nononsenseapps.feeder.archmodel

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.MediumTest
import com.nononsenseapps.feeder.db.room.AppDatabase
import com.nononsenseapps.feeder.db.room.Feed
import com.nononsenseapps.feeder.db.room.FeedItem
import com.nononsenseapps.feeder.db.room.FeedItemDao
import com.nononsenseapps.feeder.db.room.ID_ALL_FEEDS
import com.nononsenseapps.feeder.ui.TestDatabaseRule
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.kodein.di.DI
import org.kodein.di.DIAware
import org.kodein.di.bind
import org.kodein.di.instance
import org.kodein.di.singleton
import java.net.URL
import java.time.Instant
import java.time.ZonedDateTime
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

@RunWith(AndroidJUnit4::class)
@MediumTest
class FeedItemStoreRawQueryTest : DIAware {
    @get:Rule
    val testDb = TestDatabaseRule(ApplicationProvider.getApplicationContext(), useAsAppDatabase = false)

    override val di by DI.lazy {
        bind<AppDatabase>() with instance(testDb.db)
        bind<FeedItemDao>() with singleton { testDb.db.feedItemDao() }
        bind<FeedItemStore>() with singleton { FeedItemStore(di) }
    }

    private val store: FeedItemStore by instance()
    private val feedItemDao: FeedItemDao by instance()

    private val unreadOnly = PrefsFeedListFilter(saved = false, recentlyRead = false, read = false)

    @Test
    fun markAllAsReadWithSearchOnlyMarksTheSearchResults() =
        runBlocking {
            val garden = insertFeed("Garden")
            val kitchen = insertFeed("Kitchen")
            val titleMatch = insertItem(garden, "Tomato harvest tips", "Pick them when they are red.")
            val snippetMatch = insertItem(garden, "Late summer sauce", "A simple tomato sauce.")
            val otherFeedMatch = insertItem(kitchen, "Tomato soup", "Warm and quick.")
            val gardenOther = insertItem(garden, "Pruning roses", "Cut above a bud.")
            val kitchenOther = insertItem(kitchen, "Sourdough starter", "Flour and water.")
            val blockedMatch = insertItem(garden, "Tomato blight", "Hidden by the blocklist.", blockTime = Instant.now())

            assertEquals(3, visibleCount(search = "tomato"))

            store.markAllAsReadWithSearch(
                feedId = ID_ALL_FEEDS,
                tag = "",
                filter = unreadOnly,
                search = "tomato",
                minReadTime = Instant.EPOCH,
            )

            assertEquals(0, visibleCount(search = "tomato"))
            assertEquals(2, visibleCount(search = ""))
            for (id in listOf(titleMatch, snippetMatch, otherFeedMatch)) {
                assertNotNull(feedItemDao.loadFeedItem(id)?.readTime, "search result $id should be read")
            }
            for (id in listOf(gardenOther, kitchenOther, blockedMatch)) {
                assertNull(feedItemDao.loadFeedItem(id)?.readTime, "item $id is not in the list and should stay unread")
            }
        }

    private suspend fun visibleCount(search: String): Int =
        store
            .getFeedItemCountRaw(
                feedId = ID_ALL_FEEDS,
                tag = "",
                minReadTime = Instant.EPOCH,
                filter = unreadOnly,
                search = search,
            ).first()

    private suspend fun insertFeed(title: String): Long =
        testDb.db.feedDao().insertFeed(
            Feed(
                title = title,
                url = URL("https://example.com/${title.lowercase()}"),
            ),
        )

    private suspend fun insertItem(
        feedId: Long,
        title: String,
        snippet: String,
        blockTime: Instant? = null,
    ): Long =
        feedItemDao.insertFeedItem(
            FeedItem(
                guid = title,
                feedId = feedId,
                plainTitle = title,
                plainSnippet = snippet,
                pubDate = ZonedDateTime.now(),
                blockTime = blockTime,
            ),
        )
}
