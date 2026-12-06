package com.nononsenseapps.feeder.ui.compose

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import com.nononsenseapps.feeder.archmodel.Repository
import com.nononsenseapps.feeder.archmodel.SortingOptions
import com.nononsenseapps.feeder.archmodel.SyncFrequency
import com.nononsenseapps.feeder.db.room.Feed
import com.nononsenseapps.feeder.db.room.FeedItem
import com.nononsenseapps.feeder.ui.MainActivity
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.kodein.di.instance
import java.net.URL
import java.time.Instant
import java.time.ZoneOffset
import java.time.ZonedDateTime

class FeedScreenScrollToTopTest : BaseComposeTest {
    @get:Rule
    override val composeTestRule = createAndroidComposeRule<MainActivity>()

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun scrollToTopButtonAppearsWhenScrolledAndScrollsBackToTop() {
        val repository by composeTestRule.activity.di.instance<Repository>()

        repository.setIsMarkAsReadOnScroll(false)
        repository.setSyncFrequency(SyncFrequency.MANUAL)
        repository.setCurrentSorting(SortingOptions.NEWEST_FIRST)

        runBlocking {
            val feedId =
                repository.saveFeed(
                    Feed(
                        title = "Scroll to top",
                        url = URL("https://example.com/scrolltotop"),
                    ),
                )

            repository.setCurrentFeedAndTag(feedId, "")

            repository.upsertFeedItems(
                (1..50).map { i ->
                    FeedItem(
                        guid = "guid$i",
                        plainTitle = "Item $i",
                        plainSnippet = "Snippet $i",
                        feedId = feedId,
                        pubDate = ZonedDateTime.now(ZoneOffset.UTC).plusDays(i.toLong()),
                        primarySortTime = Instant.now().plusSeconds(i.toLong()),
                    ) to ""
                },
            ) { _, _ -> }
        }

        composeTestRule.waitUntilExactlyOneExists(
            hasTestTag("feed_list"),
            10_000L,
        )

        composeTestRule.waitUntilExactlyOneExists(
            hasText("Item 50"),
            10_000L,
        )

        composeTestRule.waitForIdle()

        composeTestRule
            .onNodeWithTag("scroll_to_top")
            .assertDoesNotExist()

        composeTestRule
            .onNodeWithTag("feed_list")
            .performScrollToIndex(30)

        composeTestRule.waitUntilExactlyOneExists(
            hasTestTag("scroll_to_top"),
            5_000L,
        )

        composeTestRule
            .onNodeWithTag("scroll_to_top")
            .performClick()

        composeTestRule.waitUntilDoesNotExist(
            hasTestTag("scroll_to_top"),
            5_000L,
        )

        composeTestRule.waitUntilExactlyOneExists(
            hasText("Item 50"),
            5_000L,
        )
    }
}
