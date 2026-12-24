package com.nononsenseapps.feeder.ui.compose.navigation

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.test.espresso.Espresso.pressBack
import com.nononsenseapps.feeder.R
import com.nononsenseapps.feeder.archmodel.Repository
import com.nononsenseapps.feeder.db.room.Feed
import com.nononsenseapps.feeder.db.room.FeedItem
import com.nononsenseapps.feeder.db.room.ID_ALL_FEEDS
import com.nononsenseapps.feeder.db.room.ID_UNSET
import com.nononsenseapps.feeder.ui.MainActivity
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.kodein.di.direct
import org.kodein.di.instance
import java.net.URL
import java.time.Instant
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class DeletedFeedNavigationTest {
    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    private lateinit var repository: Repository
    private lateinit var previousSelection: Pair<Long, String>
    private var firstFeedId = ID_UNSET
    private var secondFeedId = ID_UNSET
    private val firstTitle = "First navigation test feed"
    private val secondTitle = "Second navigation test feed"
    private val articleTitle = "Navigation test article"

    @Before
    fun setUp() {
        repository =
            rule.activity.di.direct
                .instance()
        previousSelection = repository.currentFeedAndTag.value
        runBlocking {
            firstFeedId = repository.saveFeed(Feed(title = firstTitle, url = URL("https://example.test/first")))
            secondFeedId = repository.saveFeed(Feed(title = secondTitle, url = URL("https://example.test/second")))
            val item = FeedItem(feedId = secondFeedId, guid = "article", plainTitle = articleTitle, primarySortTime = Instant.now())
            repository.upsertFeedItems(listOf(item to "")) { _, _ -> }
        }
    }

    @After
    fun tearDown() {
        runBlocking { repository.deleteFeeds(listOf(firstFeedId, secondFeedId)) }
        repository.setCurrentFeedAndTag(previousSelection.first, previousSelection.second)
    }

    @Test
    fun deletedSelectionStaysOnAllFeedsAfterRecreation() {
        selectFeed(firstTitle, firstFeedId)
        deleteFirstFeed()

        rule.activityRule.scenario.recreate()

        assertSelection(ID_ALL_FEEDS)
    }

    @Test
    fun deletedSelectionStaysOnAllFeedsAfterReturningFromArticle() {
        selectFeed(firstTitle, firstFeedId)
        deleteFirstFeed()

        openArticleAndReturn()

        assertSelection(ID_ALL_FEEDS)
    }

    @Test
    fun deletingAnotherFeedKeepsSelectionAfterReturningFromArticle() {
        selectFeed(secondTitle, secondFeedId)
        runBlocking { repository.deleteFeeds(listOf(firstFeedId)) }
        assertSelection(secondFeedId)
        openArticleAndReturn()
        assertSelection(secondFeedId)
    }

    private fun selectFeed(
        title: String,
        id: Long,
    ) {
        rule.onNodeWithContentDescription(rule.activity.getString(R.string.navigation_drawer_open)).performClick()
        val drawerItem = hasText(title) and hasAnyAncestor(hasTestTag("feedsAndTags"))
        rule.waitUntilExactlyOneExists(drawerItem, 5_000)
        rule.onNode(drawerItem).performClick()
        rule.waitUntil(5_000) { repository.currentFeedAndTag.value.first == id }
    }

    private fun deleteFirstFeed() {
        rule
            .onNodeWithContentDescription(
                rule.activity.getString(R.string.navigation_drawer_open),
            ).performClick()
        val feedItem = hasText(firstTitle) and hasAnyAncestor(hasTestTag("feedsAndTags"))
        rule.waitUntilExactlyOneExists(feedItem, 5_000)
        rule.onNode(feedItem).performTouchInput { longClick() }
        val deleteLabel = rule.activity.getString(R.string.delete_feed)
        rule.waitUntilExactlyOneExists(hasText(deleteLabel), 5_000)
        rule.onNodeWithText(deleteLabel).performClick()
        rule.waitUntil(5_000) { repository.currentFeedAndTag.value.first == ID_ALL_FEEDS }
    }

    private fun openArticleAndReturn() {
        rule.waitUntilAtLeastOneExists(hasText(articleTitle), 5_000)
        rule.onNodeWithText(articleTitle).performClick()
        rule.waitUntilExactlyOneExists(hasTestTag("readerColumn"), 5_000)
        pressBack()
    }

    private fun assertSelection(id: Long) {
        rule.waitUntilAtLeastOneExists(hasContentDescription(rule.activity.getString(R.string.navigation_drawer_open)), 5_000)
        rule.runOnIdle { assertEquals(id, repository.currentFeedAndTag.value.first) }
    }
}
