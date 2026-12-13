package com.nononsenseapps.feeder.ui.compose.navigation

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.navigation3.runtime.NavKey
import com.nononsenseapps.feeder.ApplicationCoroutineScope
import com.nononsenseapps.feeder.db.room.ID_UNSET
import com.nononsenseapps.feeder.model.export.exportSavedArticles
import com.nononsenseapps.feeder.model.export.importSavedArticles
import com.nononsenseapps.feeder.model.opml.exportOpml
import com.nononsenseapps.feeder.model.opml.importOpml
import com.nononsenseapps.feeder.ui.MainActivityViewModel
import com.nononsenseapps.feeder.ui.NavigationDeepLinkViewModel
import com.nononsenseapps.feeder.ui.compose.editfeed.CreateFeedScreen
import com.nononsenseapps.feeder.ui.compose.editfeed.CreateFeedScreenViewModel
import com.nononsenseapps.feeder.ui.compose.editfeed.EditFeedScreen
import com.nononsenseapps.feeder.ui.compose.editfeed.EditFeedScreenViewModel
import com.nononsenseapps.feeder.ui.compose.feed.FeedScreen
import com.nononsenseapps.feeder.ui.compose.feedarticle.ArticleScreen
import com.nononsenseapps.feeder.ui.compose.searchfeed.SearchFeedScreen
import com.nononsenseapps.feeder.ui.compose.settings.SettingsAppearanceScreen
import com.nononsenseapps.feeder.ui.compose.settings.SettingsArticleListScreen
import com.nononsenseapps.feeder.ui.compose.settings.SettingsBackupScreen
import com.nononsenseapps.feeder.ui.compose.settings.SettingsMoreFeaturesScreen
import com.nononsenseapps.feeder.ui.compose.settings.SettingsReaderScreen
import com.nononsenseapps.feeder.ui.compose.settings.SettingsScreen
import com.nononsenseapps.feeder.ui.compose.settings.SettingsSyncScreen
import com.nononsenseapps.feeder.ui.compose.settings.TextSettingsScreen
import com.nononsenseapps.feeder.ui.compose.settings.TextSettingsViewModel
import com.nononsenseapps.feeder.ui.compose.sync.SyncScreen
import com.nononsenseapps.feeder.ui.compose.sync.SyncScreenViewModel
import com.nononsenseapps.feeder.util.ActivityLauncher
import com.nononsenseapps.feeder.util.DEEP_LINK_BASE_URI
import com.nononsenseapps.feeder.util.logDebug
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import org.kodein.di.compose.LocalDI
import org.kodein.di.instance
import java.time.LocalDate
import java.time.LocalTime

private const val LOG_TAG = "FEEDER_NAV"

// ─── Routes ──────────────────────────────────────────────────────────────────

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
) : NavKey

@Serializable
data object SettingsRoute : NavKey

@Serializable
data object SettingsAppearanceRoute : NavKey

@Serializable
data object SettingsSyncRoute : NavKey

@Serializable
data object SettingsArticleListRoute : NavKey

@Serializable
data object SettingsReaderRoute : NavKey

@Serializable
data object SettingsMoreFeaturesRoute : NavKey

@Serializable
data object SettingsBackupRoute : NavKey

@Serializable
data class FeedRoute(
    val id: Long = ID_UNSET,
    val tag: String = "",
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

// ─── Destinations ────────────────────────────────────────────────────────────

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
    ) {
        navigator.navigate(EditFeedRoute(feedId = feedId))
    }

    @Composable
    fun Render(
        route: EditFeedRoute,
        navigator: Navigator,
    ) {
        val editFeedScreenViewModel: EditFeedScreenViewModel =
            routeAwareViewModel(
                "feedId" to route.feedId,
                key = "editFeed:${route.feedId}",
            )
        EditFeedScreen(
            onNavigateUp = {
                navigator.goBack()
            },
            editFeedScreenViewModel = editFeedScreenViewModel,
        ) { feedId ->
            FeedDestination.navigate(navigator, feedId = feedId)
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
            onNavigateToAppearance = {
                SettingsAppearanceDestination.navigate(navigator)
            },
            onNavigateToSync = {
                SettingsSyncDestination.navigate(navigator)
            },
            onNavigateToArticleList = {
                SettingsArticleListDestination.navigate(navigator)
            },
            onNavigateToReader = {
                SettingsReaderDestination.navigate(navigator)
            },
            onNavigateToMoreFeatures = {
                SettingsMoreFeaturesDestination.navigate(navigator)
            },
            onNavigateToBackup = {
                SettingsBackupDestination.navigate(navigator)
            },
            settingsViewModel = routeAwareViewModel(),
        )
    }
}

object SettingsAppearanceDestination {
    fun navigate(navigator: Navigator) {
        navigator.navigate(SettingsAppearanceRoute)
    }

    @Composable
    fun Render(navigator: Navigator) {
        SettingsAppearanceScreen(
            onNavigateUp = { navigator.goBack() },
            onNavigateToTextSettingsScreen = {
                TextSettingsDestination.navigate(navigator)
            },
            settingsViewModel = routeAwareViewModel(),
        )
    }
}

object SettingsSyncDestination {
    fun navigate(navigator: Navigator) {
        navigator.navigate(SettingsSyncRoute)
    }

    @Composable
    fun Render(navigator: Navigator) {
        SettingsSyncScreen(
            onNavigateUp = { navigator.goBack() },
            onNavigateToSyncScreen = {
                SyncScreenDestination.navigate(
                    navigator = navigator,
                    syncCode = "",
                    secretKey = "",
                )
            },
            settingsViewModel = routeAwareViewModel(),
        )
    }
}

object SettingsArticleListDestination {
    fun navigate(navigator: Navigator) {
        navigator.navigate(SettingsArticleListRoute)
    }

    @Composable
    fun Render(navigator: Navigator) {
        SettingsArticleListScreen(
            onNavigateUp = { navigator.goBack() },
            settingsViewModel = routeAwareViewModel(),
        )
    }
}

object SettingsReaderDestination {
    fun navigate(navigator: Navigator) {
        navigator.navigate(SettingsReaderRoute)
    }

    @Composable
    fun Render(navigator: Navigator) {
        SettingsReaderScreen(
            onNavigateUp = { navigator.goBack() },
            settingsViewModel = routeAwareViewModel(),
        )
    }
}

object SettingsMoreFeaturesDestination {
    fun navigate(navigator: Navigator) {
        navigator.navigate(SettingsMoreFeaturesRoute)
    }

    @Composable
    fun Render(navigator: Navigator) {
        SettingsMoreFeaturesScreen(
            onNavigateUp = { navigator.goBack() },
            settingsViewModel = routeAwareViewModel(),
        )
    }
}

object SettingsBackupDestination {
    fun navigate(navigator: Navigator) {
        navigator.navigate(SettingsBackupRoute)
    }

    @Composable
    fun Render(navigator: Navigator) {
        val di = LocalDI.current
        val activityLauncher: ActivityLauncher by LocalDI.current.instance()

        val opmlExporter =
            rememberLauncherForActivityResult(
                ActivityResultContracts.CreateDocument("text/x-opml"),
            ) { uri ->
                if (uri != null) {
                    val applicationCoroutineScope: ApplicationCoroutineScope by di.instance()
                    applicationCoroutineScope.launch {
                        exportOpml(di, uri)
                    }
                }
            }

        val savedArticleExporter =
            rememberLauncherForActivityResult(
                ActivityResultContracts.CreateDocument("application/json"),
            ) { uri ->
                if (uri != null) {
                    val applicationCoroutineScope: ApplicationCoroutineScope by di.instance()
                    applicationCoroutineScope.launch {
                        exportSavedArticles(di, uri)
                    }
                }
            }

        val opmlImporter =
            rememberLauncherForActivityResult(
                ActivityResultContracts.OpenDocument(),
            ) { uri ->
                if (uri != null) {
                    val applicationCoroutineScope: ApplicationCoroutineScope by di.instance()
                    applicationCoroutineScope.launch {
                        importOpml(di, uri)
                    }
                }
            }

        val savedArticleImporter =
            rememberLauncherForActivityResult(
                ActivityResultContracts.OpenDocument(),
            ) { uri ->
                if (uri != null) {
                    val applicationCoroutineScope: ApplicationCoroutineScope by di.instance()
                    applicationCoroutineScope.launch {
                        importSavedArticles(di, uri)
                    }
                }
            }

        SettingsBackupScreen(
            onNavigateUp = { navigator.goBack() },
            onStartActivity = { activityLauncher.startActivity(false, it) },
            onExportFeeds = {
                opmlExporter.launch("feeder-export-${LocalDate.now()}-${LocalTime.now().toSecondOfDay()}.opml")
            },
            onExportSavedArticles = {
                savedArticleExporter.launch("feeder-saved-articles-${LocalDate.now()}-${LocalTime.now().toSecondOfDay()}.json")
            },
            onImportFeeds = {
                opmlImporter.launch(arrayOf("text/xml", "text/x-opml", "application/xml", "application/json", "application/octet-stream", "*/*"))
            },
            onImportSavedArticles = {
                savedArticleImporter.launch(arrayOf("text/plain", "application/octet-stream", "*/*"))
            },
        )
    }
}

object FeedDestination {
    fun navigate(
        navigator: Navigator,
        feedId: Long = ID_UNSET,
        tag: String = "",
    ) {
        logDebug(LOG_TAG, "Navigate to feed id=$feedId tag=$tag")
        navigator.navigate(FeedRoute(id = feedId, tag = tag))
    }

    @Composable
    fun Render(
        route: FeedRoute,
        navigator: Navigator,
        navDrawerListState: LazyListState,
    ) {
        val navigationDeepLinkViewModel: NavigationDeepLinkViewModel = routeAwareViewModel()

        var selectionApplied by rememberSaveable(route) { mutableStateOf(false) }

        LaunchedEffect(route) {
            if (!selectionApplied && (route.id != ID_UNSET || route.tag.isNotBlank())) {
                logDebug(LOG_TAG, "FeedDestinationScreen setCurrent: ${route.id}, ${route.tag}")
                navigationDeepLinkViewModel.setCurrentFeedAndTag(feedId = route.id, tag = route.tag)
                selectionApplied = true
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

// ─── Transitions ─────────────────────────────────────────────────────────────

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

// ─── Deep links ──────────────────────────────────────────────────────────────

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

        uri.path == "/font/add" -> {
            TextSettingsRoute
        }

        uri.path == "/settings" -> {
            SettingsRoute
        }

        uri.path == "/settings/appearance" -> {
            SettingsAppearanceRoute
        }

        uri.path == "/settings/sync" -> {
            SettingsSyncRoute
        }

        uri.path == "/settings/article-list" -> {
            SettingsArticleListRoute
        }

        uri.path == "/settings/reader" -> {
            SettingsReaderRoute
        }

        uri.path == "/settings/features" -> {
            SettingsMoreFeaturesRoute
        }

        uri.path == "/settings/backup" -> {
            SettingsBackupRoute
        }

        else -> {
            null
        }
    }
}
