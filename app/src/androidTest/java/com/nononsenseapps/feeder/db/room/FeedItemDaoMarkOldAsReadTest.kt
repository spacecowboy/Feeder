package com.nononsenseapps.feeder.db.room

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.SmallTest
import com.nononsenseapps.feeder.ui.TestDatabaseRule
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.net.URL
import java.time.Instant
import java.time.temporal.ChronoUnit
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@RunWith(AndroidJUnit4::class)
@SmallTest
class FeedItemDaoMarkOldAsReadTest {
    @get:Rule
    val testDb = TestDatabaseRule(ApplicationProvider.getApplicationContext(), useAsAppDatabase = false)

    private val dao by lazy { testDb.db.feedItemDao() }

    private val cutoff = Instant.parse("2025-01-10T12:00:00Z")
    private val before = cutoff.minus(1, ChronoUnit.DAYS)
    private val after = cutoff.plus(1, ChronoUnit.DAYS)

    @Test
    fun onlyMarksOldUnreadItemsWhichAreNotBookmarked() =
        runBlocking {
            val feedId = testDb.db.feedDao().insertFeed(Feed(title = "feed", url = URL("https://example.com/feed")))
            val oldReadTime = before.plusSeconds(60)

            suspend fun insert(
                guid: String,
                firstSynced: Instant,
                bookmarked: Boolean = false,
                readTime: Instant? = null,
            ) = dao.insertFeedItem(
                FeedItem(
                    guid = guid,
                    feedId = feedId,
                    firstSyncedTime = firstSynced,
                    bookmarked = bookmarked,
                    readTime = readTime,
                ),
            )

            val oldUnread = insert("oldUnread", before)
            val noSyncTime = insert("noSyncTime", Instant.EPOCH)
            val newUnread = insert("newUnread", after)
            val bookmarked = insert("bookmarked", before, bookmarked = true)
            val alreadyRead = insert("alreadyRead", before, readTime = oldReadTime)

            val readTime = after.plusSeconds(60)
            assertEquals(2, dao.markAsReadIfFirstSyncedBefore(cutoff, readTime))

            for (id in listOf(oldUnread, noSyncTime)) {
                val item = assertNotNull(dao.loadFeedItem(id))
                assertEquals(readTime, item.readTime)
                assertTrue(item.notified)
            }
            for (id in listOf(newUnread, bookmarked)) {
                val item = assertNotNull(dao.loadFeedItem(id))
                assertNull(item.readTime)
                assertEquals(false, item.notified)
            }
            assertEquals(oldReadTime, dao.loadFeedItem(alreadyRead)?.readTime)
        }
}
