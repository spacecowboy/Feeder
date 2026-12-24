package com.nononsenseapps.feeder.ui.compose.navdrawer

import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.minimumInteractiveComponentSize
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CollectionInfo
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.collectionInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.itemContentType
import androidx.paging.compose.itemKey
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.size.Precision
import coil3.size.Scale
import com.nononsenseapps.feeder.R
import com.nononsenseapps.feeder.db.room.ID_ALL_FEEDS
import com.nononsenseapps.feeder.db.room.ID_SAVED_ARTICLES
import com.nononsenseapps.feeder.db.room.ID_UNSET
import com.nononsenseapps.feeder.model.FeedUnreadCount
import com.nononsenseapps.feeder.ui.compose.components.safeSemantics
import com.nononsenseapps.feeder.ui.compose.material3.DismissibleDrawerSheet
import com.nononsenseapps.feeder.ui.compose.material3.DismissibleNavigationDrawer
import com.nononsenseapps.feeder.ui.compose.material3.DrawerState
import com.nononsenseapps.feeder.ui.compose.utils.onKeyEventLikeEscape
import com.nononsenseapps.feeder.util.logDebug
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalAnimationApi::class)
@Composable
fun ScreenWithNavDrawer(
    feedsAndTags: LazyPagingItems<FeedUnreadCount>,
    onToggleTagExpansion: (String) -> Unit,
    onDrawerItemSelect: (Long, String) -> Unit,
    onEditFeed: (Long) -> Unit,
    onDeleteFeed: (Long) -> Unit,
    onRenameTag: (String) -> Unit,
    onAddFeed: () -> Unit,
    drawerState: DrawerState,
    focusRequester: FocusRequester,
    navDrawerListState: LazyListState,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(drawerState.isOpen) {
        if (drawerState.isOpen) {
            focusRequester.requestFocus()
        }
    }

    DismissibleNavigationDrawer(
        modifier =
            modifier
                .onKeyEventLikeEscape {
                    coroutineScope.launch {
                        drawerState.close()
                    }
                },
        drawerState = drawerState,
        drawerContent = {
            DismissibleDrawerSheet {
                ListOfFeedsAndTags(
                    feedsAndTags = feedsAndTags,
                    onToggleTagExpansion = onToggleTagExpansion,
                    state = navDrawerListState,
                    { item ->
                        coroutineScope.launch {
                            onDrawerItemSelect(item.id, item.tag)
                            drawerState.close()
                        }
                    },
                    onEditFeed = onEditFeed,
                    onDeleteFeed = onDeleteFeed,
                    onRenameTag = onRenameTag,
                    onAddFeed = onAddFeed,
                    modifier =
                        Modifier
                            .focusRequester(focusRequester),
                )
            }
        },
        content = content,
    )
}

@OptIn(ExperimentalAnimationApi::class, ExperimentalFoundationApi::class)
@Composable
fun ListOfFeedsAndTags(
    feedsAndTags: LazyPagingItems<FeedUnreadCount>,
    onToggleTagExpansion: (String) -> Unit,
    state: LazyListState,
    onItemClick: (FeedIdTag) -> Unit,
    onEditFeed: (Long) -> Unit = {},
    onDeleteFeed: (Long) -> Unit = {},
    onRenameTag: (String) -> Unit = {},
    onAddFeed: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        state = state,
        contentPadding = WindowInsets.systemBars.asPaddingValues(),
        modifier =
            modifier
                .fillMaxSize()
                .semantics {
                    testTag = "feedsAndTags"
                    collectionInfo = CollectionInfo(feedsAndTags.itemCount, 1)
                },
    ) {
        item(key = "header") {
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Feeds",
                    style =
                        MaterialTheme.typography.headlineLarge.copy(
                            fontWeight = FontWeight.Bold,
                        ),
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onAddFeed) {
                    Icon(
                        Icons.Default.Add,
                        contentDescription = stringResource(R.string.add_feed),
                    )
                }
            }
        }
        items(
            count = feedsAndTags.itemCount,
            key =
                feedsAndTags.itemKey {
                    when (it.id) {
                        ID_ALL_FEEDS -> ID_ALL_FEEDS
                        ID_SAVED_ARTICLES -> ID_SAVED_ARTICLES
                        ID_UNSET -> it.tag
                        else -> it.id
                    }
                },
            contentType =
                feedsAndTags.itemContentType {
                    it.contentType
                },
        ) { itemIndex ->
            val item = feedsAndTags[itemIndex]
            val nextItem =
                if (itemIndex + 1 < feedsAndTags.itemCount) feedsAndTags[itemIndex + 1] else null

            val shape =
                when (item?.contentType) {
                    ContentType.AllFeeds -> {
                        RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp)
                    }

                    ContentType.SavedArticles -> {
                        RoundedCornerShape(bottomStart = 12.dp, bottomEnd = 12.dp)
                    }

                    ContentType.Tag -> {
                        val isLastInGroup = nextItem?.contentType != ContentType.ChildFeed
                        if (isLastInGroup) {
                            RoundedCornerShape(12.dp)
                        } else {
                            RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp)
                        }
                    }

                    ContentType.ChildFeed -> {
                        val isLastInGroup =
                            nextItem == null ||
                                nextItem.contentType != ContentType.ChildFeed ||
                                nextItem.tag != item.tag
                        if (isLastInGroup) {
                            RoundedCornerShape(bottomStart = 12.dp, bottomEnd = 12.dp)
                        } else {
                            RoundedCornerShape(0.dp)
                        }
                    }

                    ContentType.TopLevelFeed -> {
                        RoundedCornerShape(12.dp)
                    }

                    null -> {
                        RoundedCornerShape(0.dp)
                    }
                }

            val needsTopGap =
                when (item?.contentType) {
                    ContentType.AllFeeds -> true
                    ContentType.Tag -> true
                    ContentType.TopLevelFeed -> true
                    else -> false
                }
            if (needsTopGap && itemIndex > 0) {
                Spacer(Modifier.height(4.dp))
            }

            Column {
                when (item?.contentType) {
                    null -> {
                        Placeholder()
                    }

                    ContentType.AllFeeds -> {
                        AllFeeds(
                            unreadCount = item.unreadCount,
                            title = stringResource(id = R.string.all_feeds),
                            shape = shape,
                            onItemClick = { onItemClick(item) },
                        )
                    }

                    ContentType.SavedArticles -> {
                        SavedArticles(
                            unreadCount = item.unreadCount,
                            title = stringResource(id = R.string.saved_articles),
                            shape = shape,
                            onItemClick = { onItemClick(item) },
                        )
                    }

                    ContentType.Tag -> {
                        ExpandableTag(
                            expanded = item.expanded,
                            onToggleExpansion = onToggleTagExpansion,
                            unreadCount = item.unreadCount,
                            title = item.tag,
                            shape = shape,
                            onItemClick = { onItemClick(item) },
                            onRename = { onRenameTag(item.tag) },
                        )
                    }

                    ContentType.ChildFeed -> {
                        ChildFeed(
                            unreadCount = item.unreadCount,
                            title = item.displayTitle,
                            imageUrl = item.imageUrl?.toString(),
                            shape = shape,
                            onItemClick = { onItemClick(item) },
                            feedId = item.id,
                            onEdit = onEditFeed,
                            onDelete = onDeleteFeed,
                        )
                    }

                    ContentType.TopLevelFeed -> {
                        TopLevelFeed(
                            unreadCount = item.unreadCount,
                            title = item.displayTitle,
                            imageUrl = item.imageUrl?.toString(),
                            shape = shape,
                            onItemClick = { onItemClick(item) },
                            feedId = item.id,
                            onEdit = onEditFeed,
                            onDelete = onDeleteFeed,
                        )
                    }
                }
            }
        }
    }
}

val FeedUnreadCount.contentType: ContentType
    get() =
        when (this.id) {
            ID_UNSET -> {
                ContentType.Tag
            }

            ID_ALL_FEEDS -> {
                ContentType.AllFeeds
            }

            ID_SAVED_ARTICLES -> {
                ContentType.SavedArticles
            }

            else -> {
                if (this.tag.isNotEmpty()) {
                    ContentType.ChildFeed
                } else {
                    ContentType.TopLevelFeed
                }
            }
        }

enum class ContentType {
    AllFeeds,
    SavedArticles,
    Tag,
    ChildFeed,
    TopLevelFeed,
}

@OptIn(ExperimentalAnimationApi::class, ExperimentalFoundationApi::class)
@Preview(showBackground = true)
@Composable
private fun ExpandableTag(
    title: String = "Foo",
    unreadCount: Int = 99,
    expanded: Boolean = true,
    onToggleExpansion: (String) -> Unit = {},
    onItemClick: () -> Unit = {},
    onRename: (String) -> Unit = {},
    shape: RoundedCornerShape = RoundedCornerShape(12.dp),
) {
    val angle: Float by animateFloatAsState(
        targetValue = if (expanded) 0f else 180f,
        animationSpec = tween(),
        label = "angle",
    )

    val toggleExpandLabel = stringResource(id = R.string.toggle_tag_expansion)
    val expandedLabel = stringResource(id = R.string.expanded_tag)
    val contractedLabel = stringResource(id = R.string.contracted_tag)

    var showMenu by remember { mutableStateOf(false) }

    Box {
        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier =
                Modifier
                    .padding(horizontal = 8.dp)
                    .clip(shape)
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .combinedClickable(
                        onClick = onItemClick,
                        onLongClick = { showMenu = true },
                    ).padding(top = 2.dp, bottom = 2.dp, start = 12.dp, end = 16.dp)
                    .fillMaxWidth()
                    .height(48.dp)
                    .safeSemantics(mergeDescendants = true) {
                        stateDescription =
                            if (expanded) expandedLabel else contractedLabel
                        customActions =
                            listOf(
                                CustomAccessibilityAction(toggleExpandLabel) {
                                    onToggleExpansion(title)
                                    true
                                },
                            )
                    },
        ) {
            ExpandArrow(
                degrees = angle,
                onClick = { onToggleExpansion(title) },
            )
            Box(
                modifier =
                    Modifier
                        .fillMaxHeight()
                        .weight(1.0f, fill = true),
            ) {
                Text(
                    text = title,
                    maxLines = 1,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .align(Alignment.CenterStart),
                )
            }
            if (unreadCount > 0) {
                val unreadLabel =
                    LocalContext.current.resources.getQuantityString(
                        R.plurals.n_unread_articles,
                        unreadCount,
                        unreadCount,
                    )
                Text(
                    text = "%d".format(LocalConfiguration.current.locales[0], unreadCount),
                    maxLines = 1,
                    modifier =
                        Modifier
                            .semantics {
                                contentDescription = unreadLabel
                            },
                )
            }
        }

        DropdownMenu(
            expanded = showMenu,
            onDismissRequest = { showMenu = false },
            offset = DpOffset(40.dp, 0.dp),
        ) {
            DropdownMenuItem(
                onClick = {
                    showMenu = false
                    onRename(title)
                },
                text = { Text(stringResource(R.string.rename_tag)) },
            )
        }
    }
}

@Composable
private fun ExpandArrow(
    degrees: Float,
    onClick: () -> Unit,
) {
    IconButton(onClick = onClick, modifier = Modifier.clearAndSetSemantics { }) {
        Icon(
            Icons.Filled.ExpandLess,
            contentDescription = stringResource(R.string.toggle_tag_expansion),
            modifier = Modifier.rotate(degrees = degrees),
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun SavedArticles(
    title: String = "Bar",
    unreadCount: Int = 10,
    onItemClick: () -> Unit = {},
    shape: RoundedCornerShape = RoundedCornerShape(12.dp),
) {
    Feed(
        title = title,
        unreadCount = unreadCount,
        onItemClick = onItemClick,
        shape = shape,
        image = {
            Icon(
                Icons.Default.Star,
                contentDescription = null,
                modifier = Modifier.size(24.dp),
            )
        },
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Preview(showBackground = true)
@Composable
private fun TopLevelFeed(
    title: String = "Foo",
    unreadCount: Int = 99,
    onItemClick: () -> Unit = {},
    imageUrl: String? = null,
    feedId: Long = 1L,
    onEdit: (Long) -> Unit = {},
    onDelete: (Long) -> Unit = {},
    shape: RoundedCornerShape = RoundedCornerShape(12.dp),
) = Feed(
    title = title,
    imageUrl = imageUrl,
    unreadCount = unreadCount,
    onItemClick = onItemClick,
    feedId = feedId,
    onEdit = onEdit,
    onDelete = onDelete,
    shape = shape,
    longPressEnabled = true,
)

@OptIn(ExperimentalFoundationApi::class)
@Preview(showBackground = true)
@Composable
private fun ChildFeed(
    title: String = "Foo",
    imageUrl: String? = null,
    unreadCount: Int = 99,
    onItemClick: () -> Unit = {},
    feedId: Long = 1L,
    onEdit: (Long) -> Unit = {},
    onDelete: (Long) -> Unit = {},
    shape: RoundedCornerShape = RoundedCornerShape(12.dp),
) {
    Feed(
        title = title,
        imageUrl = imageUrl,
        unreadCount = unreadCount,
        onItemClick = onItemClick,
        feedId = feedId,
        onEdit = onEdit,
        onDelete = onDelete,
        shape = shape,
        longPressEnabled = true,
    )
}

@Preview(showBackground = true)
@Composable
private fun Placeholder() {
    Box(
        modifier =
            Modifier
                .fillMaxWidth()
                .height(48.dp),
    ) {
    }
}

@Preview(showBackground = true)
@Composable
private fun AllFeeds(
    title: String = "All Feeds",
    unreadCount: Int = 99,
    onItemClick: () -> Unit = {},
    shape: RoundedCornerShape = RoundedCornerShape(12.dp),
) {
    Feed(
        title = title,
        unreadCount = unreadCount,
        onItemClick = onItemClick,
        shape = shape,
        image = {
            Box(modifier = Modifier.size(24.dp)) {}
        },
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Feed(
    title: String,
    image: (@Composable () -> Unit),
    unreadCount: Int,
    onItemClick: () -> Unit,
    feedId: Long = ID_UNSET,
    onEdit: (Long) -> Unit = {},
    onDelete: (Long) -> Unit = {},
    shape: RoundedCornerShape = RoundedCornerShape(12.dp),
    longPressEnabled: Boolean = false,
) {
    var showMenu by remember { mutableStateOf(false) }

    Box {
        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier =
                Modifier
                    .padding(horizontal = 8.dp)
                    .clip(shape)
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .combinedClickable(
                        onClick = onItemClick,
                        onLongClick = { if (longPressEnabled) showMenu = true },
                    ).padding(
                        start = 12.dp,
                        end = 16.dp,
                        top = 2.dp,
                        bottom = 2.dp,
                    ).fillMaxWidth()
                    .height(48.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier =
                    Modifier
                        .minimumInteractiveComponentSize(),
            ) {
                image()
            }
            Box(
                modifier =
                    Modifier
                        .fillMaxHeight()
                        .weight(1.0f, fill = true),
            ) {
                Text(
                    text = title,
                    maxLines = 1,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .align(Alignment.CenterStart),
                )
            }
            if (unreadCount > 0) {
                val unreadLabel =
                    LocalContext.current.resources.getQuantityString(
                        R.plurals.n_unread_articles,
                        unreadCount,
                        unreadCount,
                    )
                Text(
                    text = "%d".format(LocalConfiguration.current.locales[0], unreadCount),
                    maxLines = 1,
                    modifier =
                        Modifier
                            .semantics {
                                contentDescription = unreadLabel
                            },
                )
            }
        }

        if (longPressEnabled) {
            DropdownMenu(
                expanded = showMenu,
                onDismissRequest = { showMenu = false },
                offset = DpOffset(40.dp, 0.dp),
            ) {
                DropdownMenuItem(
                    onClick = {
                        showMenu = false
                        onEdit(feedId)
                    },
                    text = { Text(stringResource(R.string.edit_feed)) },
                )
                DropdownMenuItem(
                    onClick = {
                        showMenu = false
                        onDelete(feedId)
                    },
                    text = { Text(stringResource(R.string.delete_feed)) },
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Feed(
    title: String,
    imageUrl: String?,
    unreadCount: Int,
    onItemClick: () -> Unit,
    feedId: Long = ID_UNSET,
    onEdit: (Long) -> Unit = {},
    onDelete: (Long) -> Unit = {},
    shape: RoundedCornerShape = RoundedCornerShape(12.dp),
    longPressEnabled: Boolean = false,
) {
    Feed(
        title = title,
        unreadCount = unreadCount,
        onItemClick = onItemClick,
        feedId = feedId,
        onEdit = onEdit,
        onDelete = onDelete,
        shape = shape,
        longPressEnabled = longPressEnabled,
        image =
            if (imageUrl != null) {
                {
                    val pixels =
                        with(LocalDensity.current) {
                            24.dp.roundToPx()
                        }
                    AsyncImage(
                        model =
                            ImageRequest
                                .Builder(LocalContext.current)
                                .data(imageUrl)
                                .listener(
                                    onError = { a, b ->
                                        logDebug("FEEDER_DRAWER", "error ${a.data}", b.throwable)
                                    },
                                ).scale(Scale.FIT)
                                .size(pixels)
                                .precision(Precision.INEXACT)
                                .build(),
                        contentDescription = stringResource(id = R.string.feed_icon),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(24.dp),
                    )
                }
            } else {
                {
                    Box(modifier = Modifier.size(24.dp)) {}
                }
            },
    )
}
