package com.nononsenseapps.feeder.ui.compose.navigation

import android.net.Uri
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.navigation3.runtime.NavKey
import com.nononsenseapps.feeder.db.room.ID_UNSET
import com.nononsenseapps.feeder.ui.MainActivityViewModel
import com.nononsenseapps.feeder.ui.NavigationDeepLinkViewModel
import com.nononsenseapps.feeder.ui.compose.editfeed.CreateFeedScreen
import com.nononsenseapps.feeder.ui.compose.editfeed.CreateFeedScreenViewModel
import com.nononsenseapps.feeder.ui.compose.editfeed.EditFeedScreen
import com.nononsenseapps.feeder.ui.compose.editfeed.EditFeedScreenViewModel
import com.nononsenseapps.feeder.ui.compose.feed.FeedScreen
import com.nononsenseapps.feeder.ui.compose.feedarticle.ArticleScreen
import com.nononsenseapps.feeder.ui.compose.folder.EditFoldersScreen
import com.nononsenseapps.feeder.ui.compose.folder.EditFoldersViewModel
import com.nononsenseapps.feeder.ui.compose.searchfeed.SearchFeedScreen
import com.nononsenseapps.feeder.ui.compose.settings.SettingsScreen
import com.nononsenseapps.feeder.ui.compose.settings.TextSettingsScreen
import com.nononsenseapps.feeder.ui.compose.settings.TextSettingsViewModel
import com.nononsenseapps.feeder.ui.compose.sync.SyncScreen
import com.nononsenseapps.feeder.ui.compose.sync.SyncScreenViewModel
import com.nononsenseapps.feeder.util.DEEP_LINK_BASE_URI
import com.nononsenseapps.feeder.util.logDebug
import kotlinx.serialization.Serializable

private const val LOG_TAG = "FEEDER_NAV"

@Serializable
data class SearchFeedRoute(
    val feedUrl: String? = null,
) : NavKey

@Serializable
data object TextSettingsRoute : NavKey

@Serializable
data class AddFeedRoute(
    val feedUrl: String,
    val feedTitle: String = "",
    val feedImage: String = "",
) : NavKey

@Serializable
data class EditFeedRoute(
    val feedId: Long,
    val navigateFromEditFolders: Boolean = false,
) : NavKey

@Serializable
data object SettingsRoute : NavKey

@Serializable
data class FeedRoute(
    val feedId: Long = ID_UNSET,
    val folderId: Long = ID_UNSET,
) : NavKey

@Serializable
data class ArticleRoute(
    val itemId: Long,
) : NavKey

@Serializable
data class SyncScreenRoute(
    val syncCode: String = "",
    val secretKey: String = "",
) : NavKey

@Serializable
data class EditFoldersRoute(
    val folderId: Long = ID_UNSET,
) : NavKey

object SearchFeedDestination {
    fun navigate(
        navigator: Navigator,
        feedUrl: String? = null,
    ) {
        navigator.navigate(SearchFeedRoute(feedUrl = feedUrl))
    }

    @Composable
    fun Render(
        route: SearchFeedRoute,
        navigator: Navigator,
    ) {
        SearchFeedScreen(
            onNavigateUp = {
                navigator.goBack()
            },
            searchFeedViewModel = routeAwareViewModel(),
            {
                AddFeedDestination.navigate(
                    navigator = navigator,
                    feedUrl = it.url,
                    feedTitle = it.title,
                    feedImage = it.feedImage,
                )
            },
            initialFeedUrl = route.feedUrl,
        )
    }
}

object TextSettingsDestination {
    fun navigate(navigator: Navigator) {
        navigator.navigate(TextSettingsRoute)
    }

    @Composable
    fun Render(navigator: Navigator) {
        val textSettingsViewModel: TextSettingsViewModel = routeAwareViewModel()
        TextSettingsScreen(
            onNavigateUp = {
                navigator.goBack()
            },
            textSettingsViewModel = textSettingsViewModel,
        )
    }
}

object AddFeedDestination {
    fun navigate(
        navigator: Navigator,
        feedUrl: String,
        feedTitle: String = "",
        feedImage: String = "",
    ) {
        navigator.navigate(
            AddFeedRoute(
                feedUrl = feedUrl,
                feedTitle = feedTitle,
                feedImage = feedImage,
            ),
        )
    }

    @Composable
    fun Render(
        route: AddFeedRoute,
        navigator: Navigator,
        onFeedCreate: ((Long) -> Unit)? = null,
    ) {
        val createFeedScreenViewModel: CreateFeedScreenViewModel =
            routeAwareViewModel(
                "feedUrl" to route.feedUrl,
                "feedTitle" to route.feedTitle,
                "feedImage" to route.feedImage,
                key = "addFeed:${route.feedUrl}",
            )
        CreateFeedScreen(
            onNavigateUp = {
                navigator.goBack()
            },
            onNavigateToEditFoldersScreen = { folderId ->
                EditFoldersDestination.navigate(
                    navController,
                    folderId,
                )
            },
            createFeedScreenViewModel = createFeedScreenViewModel,
        ) { feedId ->
            if (onFeedCreate != null) {
                onFeedCreate(feedId)
            } else {
                FeedDestination.navigate(navigator, feedId = feedId)
            }
        }
    }
}

object EditFeedDestination {
    fun navigate(
        navigator: Navigator,
        feedId: Long,
        navigateFromEditFolders: Boolean = false,
    ) {
        navigator.navigate(EditFeedRoute(feedId = feedId, navigateFromEditFolders = navigateFromEditFolders))
    }

    @Composable
    fun Render(
        route: EditFeedRoute,
        navigator: Navigator,
    ) {
        val navigateFromEditFolders = remember(route) { route.navigateFromEditFolders }

        val editFeedScreenViewModel: EditFeedScreenViewModel =
            routeAwareViewModel(
                "feedId" to route.feedId,
                key = "editFeed:${route.feedId}",
            )
        EditFeedScreen(
            onNavigateUp = {
                navigator.goBack()
            },
            onNavigateToEditFoldersScreen = { folderId ->
                EditFoldersDestination.navigate(
                    navController,
                    folderId,
                )
            },
            navigateFromEditFolders = navigateFromEditFolders,
            editFeedScreenViewModel = editFeedScreenViewModel,
        ) { feedId ->
            if (!navigateFromEditFolders) {
                FeedDestination.navigate(navigator, feedId = feedId)
            } else {
                navController.popBackStack()
            }

        }
    }
}

object SettingsDestination {
    fun navigate(navigator: Navigator) {
        navigator.navigate(SettingsRoute)
    }

    @Composable
    fun Render(navigator: Navigator) {
        SettingsScreen(
            onNavigateUp = {
                if (!navigator.goBack()) {
                    FeedDestination.navigate(navigator)
                }
            },
            onNavigateToSyncScreen = {
                SyncScreenDestination.navigate(
                    navigator = navigator,
                    syncCode = "",
                    secretKey = "",
                )
            },
            onNavigateToTextSettingsScreen = {
                TextSettingsDestination.navigate(navigator)
            },
            settingsViewModel = routeAwareViewModel(),
        )
    }
}

object FeedDestination {
    fun navigate(
        navigator: Navigator,
        feedId: Long = ID_UNSET,
        folderId: Long = ID_UNSET,
    ) {
        logDebug(LOG_TAG, "Navigate to feed feedId=$feedId folderId=$folderId")
        navigator.navigate(FeedRoute(feedId = feedId, folderId = folderId))
    }

    @Composable
    fun Render(
        route: FeedRoute,
        navigator: Navigator,
        navDrawerListState: LazyListState,
    ) {
        val feedId = remember(route) { route.feedId }
        val folderId = remember(route) { route.folderId }

        val navigationDeepLinkViewModel: NavigationDeepLinkViewModel = routeAwareViewModel()

        LaunchedEffect(feedId, folderId) {
            logDebug(LOG_TAG, "FeedDestinationScreen setCurrent: $feedId, $folderId")
            if (feedId != ID_UNSET || folderId != ID_UNSET) {
                navigationDeepLinkViewModel.setCurrentFeedAndFolder(feedId = feedId, folderId = folderId)
            }
        }
        FeedScreen(
            navigator = navigator,
            viewModel = routeAwareViewModel(),
            navDrawerListState = navDrawerListState,
        )
    }
}

object ArticleDestination {
    fun navigate(
        navigator: Navigator,
        itemId: Long,
    ) {
        navigator.navigate(ArticleRoute(itemId = itemId))
    }

    @Composable
    fun Render(
        route: ArticleRoute,
        navigator: Navigator,
        mainActivityViewModel: MainActivityViewModel,
    ) {
        val itemId = remember(route) { route.itemId }

        val navigationDeepLinkViewModel: NavigationDeepLinkViewModel = routeAwareViewModel()

        LaunchedEffect(itemId) {
            navigationDeepLinkViewModel.setCurrentArticle(itemId = itemId)
        }

        ArticleScreen(
            onNavigateUp = {
                if (!navigator.goBack()) {
                    FeedDestination.navigate(navigator)
                }
            },
            onNavigateToFeed = { feedId ->
                FeedDestination.navigate(navigator, feedId = feedId)
            },
            viewModel = routeAwareViewModel("itemId" to itemId, key = "article:$itemId"),
            mainActivityViewModel = mainActivityViewModel,
            onNavigateToArticle = { ArticleDestination.navigate(navigator, it) },
        )
    }
}

object SyncScreenDestination {
    fun navigate(
        navigator: Navigator,
        syncCode: String = "",
        secretKey: String = "",
    ) {
        navigator.navigate(SyncScreenRoute(syncCode = syncCode, secretKey = secretKey))
    }

    @Composable
    fun Render(
        route: SyncScreenRoute,
        navigator: Navigator,
    ) {
        val syncRemoteViewModel: SyncScreenViewModel =
            routeAwareViewModel(
                "syncCode" to route.syncCode,
                "secretKey" to route.secretKey,
                key = "sync:${route.syncCode}:${route.secretKey}",
            )

        SyncScreen(
            onNavigateUp = {
                if (!navigator.goBack()) {
                    SettingsDestination.navigate(navigator)
                }
            },
            viewModel = syncRemoteViewModel,
        )
    }
}

object EditFoldersDestination {
    fun navigate(
        navigator: Navigator,
        folderId: Long = ID_UNSET,
    ) {
        navigator.navigate(EditFoldersRoute(folderId = folderId))
    }

    @Composable
    fun Render(
        route: EditFoldersRoute,
        navigator: Navigator,
    ) {
        val editFoldersScreenViewModel: EditFoldersViewModel = routeAwareViewModel()

        EditFoldersScreen(
            onNavigateUp = {
                if (!navigator.goBack()) {
                    SettingsDestination.navigate(navigator)
                }
            },
            onNavigateToFeed = { feedId ->
                EditFeedDestination.navigate(
                    navController,
                    feedId,
                    navigateFromEditFolders = true,
                )
            },
            viewModel = editFoldersScreenViewModel,
        )
    }
}

fun navTransitionSpec(): androidx.compose.animation.AnimatedContentTransitionScope<*>.() -> androidx.compose.animation.ContentTransform =
    {
        fadeIn() togetherWith fadeOut()
    }

fun navPopTransitionSpec(): androidx.compose.animation.AnimatedContentTransitionScope<*>.() -> androidx.compose.animation.ContentTransform =
    {
        fadeIn() togetherWith fadeOut()
    }

fun navPredictivePopTransitionSpec(): androidx.compose.animation.AnimatedContentTransitionScope<*>.(Int) -> androidx.compose.animation.ContentTransform =
    {
        fadeIn() togetherWith fadeOut()
    }

fun deepLinkToRoute(uri: Uri): NavKey? {
    val base = Uri.parse(DEEP_LINK_BASE_URI)
    if (uri.scheme != base.scheme || uri.host != base.host) return null
    return when {
        uri.path == "/feed" -> {
            val id = uri.getQueryParameter("id")?.toLongOrNull() ?: ID_UNSET
            val tag = uri.getQueryParameter("tag") ?: ""
            FeedRoute(id = id, tag = tag)
        }
        uri.path?.startsWith("/article/") == true -> {
            val id = uri.lastPathSegment?.toLongOrNull() ?: return null
            ArticleRoute(itemId = id)
        }
        uri.path == "/article" -> {
            val id = uri.getQueryParameter("id")?.toLongOrNull() ?: return null
            ArticleRoute(itemId = id)
        }
        uri.path == "/sync/join" -> {
            SyncScreenRoute(
                syncCode = uri.getQueryParameter("sync_code") ?: "",
                secretKey = uri.getQueryParameter("key") ?: "",
            )
        }
        uri.path == "/font/add" -> TextSettingsRoute
        uri.path == "/settings" -> SettingsRoute
        else -> null
    }
}
