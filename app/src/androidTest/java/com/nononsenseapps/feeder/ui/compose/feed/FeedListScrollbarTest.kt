package com.nononsenseapps.feeder.ui.compose.feed

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import org.junit.Rule
import org.junit.Test

class FeedListScrollbarTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun scrollbarThumbIsShownAlongsideFeedList() {
        composeTestRule.setContent {
            val listState = rememberLazyListState()

            Box(modifier = Modifier.fillMaxSize()) {
                LazyColumn(state = listState) {
                    items(100) { index ->
                        Text(text = "Item $index")
                    }
                }
                FeedListScrollbar(
                    listState = listState,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }

        // TestTagsScrollbar is internal to the library, so use its stable tag value.
        composeTestRule.onNodeWithTag("scrollbarThumb").assertExists()
    }
}
