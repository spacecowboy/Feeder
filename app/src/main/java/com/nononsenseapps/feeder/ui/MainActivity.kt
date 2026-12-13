package com.nononsenseapps.feeder.ui

import android.Manifest
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.KeyEvent
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import androidx.core.util.Consumer
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.ui.NavDisplay
import com.nononsenseapps.feeder.archmodel.Repository
import com.nononsenseapps.feeder.background.runOnceRssSync
import com.nononsenseapps.feeder.background.runOnceSyncChainGetUpdates
import com.nononsenseapps.feeder.background.schedulePeriodicOrphanedFilesCleanup
import com.nononsenseapps.feeder.base.DIAwareComponentActivity
import com.nononsenseapps.feeder.notifications.NotificationsWorker
import com.nononsenseapps.feeder.ui.compose.navigation.AddFeedDestination
import com.nononsenseapps.feeder.ui.compose.navigation.AddFeedRoute
import com.nononsenseapps.feeder.ui.compose.navigation.ArticleDestination
import com.nononsenseapps.feeder.ui.compose.navigation.ArticleRoute
import com.nononsenseapps.feeder.ui.compose.navigation.EditFeedDestination
import com.nononsenseapps.feeder.ui.compose.navigation.EditFeedRoute
import com.nononsenseapps.feeder.ui.compose.navigation.FeedDestination
import com.nononsenseapps.feeder.ui.compose.navigation.FeedRoute
import com.nononsenseapps.feeder.ui.compose.navigation.Navigator
import com.nononsenseapps.feeder.ui.compose.navigation.SearchFeedDestination
import com.nononsenseapps.feeder.ui.compose.navigation.SearchFeedRoute
import com.nononsenseapps.feeder.ui.compose.navigation.SettingsAppearanceDestination
import com.nononsenseapps.feeder.ui.compose.navigation.SettingsAppearanceRoute
import com.nononsenseapps.feeder.ui.compose.navigation.SettingsArticleListDestination
import com.nononsenseapps.feeder.ui.compose.navigation.SettingsArticleListRoute
import com.nononsenseapps.feeder.ui.compose.navigation.SettingsBackupDestination
import com.nononsenseapps.feeder.ui.compose.navigation.SettingsBackupRoute
import com.nononsenseapps.feeder.ui.compose.navigation.SettingsDestination
import com.nononsenseapps.feeder.ui.compose.navigation.SettingsMoreFeaturesDestination
import com.nononsenseapps.feeder.ui.compose.navigation.SettingsMoreFeaturesRoute
import com.nononsenseapps.feeder.ui.compose.navigation.SettingsReaderDestination
import com.nononsenseapps.feeder.ui.compose.navigation.SettingsReaderRoute
import com.nononsenseapps.feeder.ui.compose.navigation.SettingsRoute
import com.nononsenseapps.feeder.ui.compose.navigation.SettingsSyncDestination
import com.nononsenseapps.feeder.ui.compose.navigation.SettingsSyncRoute
import com.nononsenseapps.feeder.ui.compose.navigation.SyncScreenDestination
import com.nononsenseapps.feeder.ui.compose.navigation.SyncScreenRoute
import com.nononsenseapps.feeder.ui.compose.navigation.TextSettingsDestination
import com.nononsenseapps.feeder.ui.compose.navigation.TextSettingsRoute
import com.nononsenseapps.feeder.ui.compose.navigation.deepLinkToRoute
import com.nononsenseapps.feeder.ui.compose.navigation.navPopTransitionSpec
import com.nononsenseapps.feeder.ui.compose.navigation.navPredictivePopTransitionSpec
import com.nononsenseapps.feeder.ui.compose.navigation.navTransitionSpec
import com.nononsenseapps.feeder.ui.compose.navigation.rememberNavigationState
import com.nononsenseapps.feeder.ui.compose.navigation.toEntries
import com.nononsenseapps.feeder.ui.compose.utils.withAllProviders
import com.nononsenseapps.feeder.util.isLanLocalAddress
import com.nononsenseapps.feeder.util.resolvesToLanLocalAddress
import kotlinx.coroutines.launch
import org.kodein.di.instance

class MainActivity : DIAwareComponentActivity() {
    private val notificationsWorker: NotificationsWorker by instance()
    private val mainActivityViewModel: MainActivityViewModel by instance(arg = this)
    private val repository: Repository by instance()
    private val preferences: SharedPreferences by instance()
    private var localNetworkMigrationStarted = false
    private val localNetworkPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) {
                runOnceRssSync(
                    di = di,
                    forceNetwork = false,
                    triggeredByUser = false,
                )
            }
        }

    override fun onStart() {
        super.onStart()
        notificationsWorker.runForever()
    }

    override fun onStop() {
        notificationsWorker.stopForever()
        super.onStop()
    }

    override fun onResume() {
        super.onResume()
        mainActivityViewModel.setResumeTime()
        maybeRequestSync()
        maybeRequestLocalNetworkPermissionForExistingFeeds()
    }

    override fun onKeyDown(
        keyCode: Int,
        event: KeyEvent?,
    ): Boolean {
        if (mainActivityViewModel.isPagingMode.value && repository.isArticleOpen.value) {
            when (keyCode) {
                KeyEvent.KEYCODE_VOLUME_UP -> {
                    mainActivityViewModel.emitScrollCommand(ScrollDirection.UP)
                    return true
                }
                KeyEvent.KEYCODE_VOLUME_DOWN -> {
                    mainActivityViewModel.emitScrollCommand(ScrollDirection.DOWN)
                    return true
                }
            }
        }
        return super.onKeyDown(keyCode, event)
    }

    private fun maybeRequestSync() =
        lifecycleScope.launch {
            if (mainActivityViewModel.shouldSyncOnResume) {
                if (mainActivityViewModel.isOkToSyncAutomatically()) {
                    runOnceSyncChainGetUpdates(di)
                    runOnceRssSync(
                        di = di,
                        forceNetwork = false,
                        triggeredByUser = false,
                    )
                }
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        mainActivityViewModel.ensurePeriodicSyncConfigured()

        // Configure daily cleanup of orphaned article files
        schedulePeriodicOrphanedFilesCleanup(di)

        enableEdgeToEdge()

        setContent {
            withAllProviders {
                AppContent()
            }
        }
    }

    private fun maybeRequestLocalNetworkPermissionForExistingFeeds() {
        if (localNetworkMigrationStarted ||
            Build.VERSION.SDK_INT < 37 ||
            ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_LOCAL_NETWORK) == PackageManager.PERMISSION_GRANTED ||
            preferences.getBoolean(KEY_LOCAL_NETWORK_PERMISSION_REQUESTED, false)
        ) {
            return
        }
        localNetworkMigrationStarted = true
        lifecycleScope.launch {
            if (preferences.getBoolean(KEY_LOCAL_NETWORK_PERMISSION_REQUESTED, false)) {
                return@launch
            }
            val feedUrls = repository.getFeedsOrderedByUrl().map { it.url }
            // Literal LAN hosts first, so the DNS lookups only run when none of those match
            val hasLocalFeed =
                feedUrls.any { it.isLanLocalAddress() } ||
                    feedUrls.distinctBy { it.host }.any { it.resolvesToLanLocalAddress() }
            if (!hasLocalFeed) {
                preferences.edit { putBoolean(KEY_LOCAL_NETWORK_PERMISSION_REQUESTED, true) }
                return@launch
            }
            if (!lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
                localNetworkMigrationStarted = false
                return@launch
            }
            // Persist before launching so denial and activity recreation do not prompt again.
            preferences.edit { putBoolean(KEY_LOCAL_NETWORK_PERMISSION_REQUESTED, true) }
            localNetworkPermissionLauncher.launch(Manifest.permission.ACCESS_LOCAL_NETWORK)
        }
    }

    @Composable
    fun AppContent() {
        val navDrawerListState = rememberLazyListState()
        val initialRoute = remember { intent?.data?.let(::deepLinkToRoute) ?: FeedRoute() }
        val navigationState = rememberNavigationState(startRoute = FeedRoute())
        val navigator = remember(navigationState) { Navigator(navigationState) }
        androidx.compose.runtime.LaunchedEffect(Unit) {
            if (initialRoute != FeedRoute()) {
                navigator.navigateToDeepLink(initialRoute)
            }
        }
        val provider =
            entryProvider {
                entry<FeedRoute> { route ->
                    FeedDestination.Render(route = route, navigator = navigator, navDrawerListState = navDrawerListState)
                }
                entry<ArticleRoute> { route ->
                    ArticleDestination.Render(route = route, navigator = navigator, mainActivityViewModel = mainActivityViewModel)
                }
                entry<EditFeedRoute> { route ->
                    EditFeedDestination.Render(route = route, navigator = navigator)
                }
                entry<SearchFeedRoute> { route ->
                    SearchFeedDestination.Render(route = route, navigator = navigator)
                }
                entry<AddFeedRoute> { route ->
                    AddFeedDestination.Render(route = route, navigator = navigator)
                }
                entry<SettingsRoute> {
                    SettingsDestination.Render(navigator = navigator)
                }
                entry<SettingsAppearanceRoute> {
                    SettingsAppearanceDestination.Render(navigator = navigator)
                }
                entry<SettingsSyncRoute> {
                    SettingsSyncDestination.Render(navigator = navigator)
                }
                entry<SettingsArticleListRoute> {
                    SettingsArticleListDestination.Render(navigator = navigator)
                }
                entry<SettingsReaderRoute> {
                    SettingsReaderDestination.Render(navigator = navigator)
                }
                entry<SettingsMoreFeaturesRoute> {
                    SettingsMoreFeaturesDestination.Render(navigator = navigator)
                }
                entry<SettingsBackupRoute> {
                    SettingsBackupDestination.Render(navigator = navigator)
                }
                entry<SyncScreenRoute> { route ->
                    SyncScreenDestination.Render(route = route, navigator = navigator)
                }
                entry<TextSettingsRoute> {
                    TextSettingsDestination.Render(navigator = navigator)
                }
            }

        NavDisplay(
            entries = navigationState.toEntries(provider),
            onBack = { navigator.goBack() },
            transitionSpec = navTransitionSpec(),
            popTransitionSpec = navPopTransitionSpec(),
            predictivePopTransitionSpec = navPredictivePopTransitionSpec(),
        )

        DisposableEffect(navigator) {
            val listener =
                Consumer<Intent> { intent ->
                    val route = intent.data?.let(::deepLinkToRoute)
                    if (route != null) {
                        navigator.navigateToDeepLink(route)
                    } else {
                        Log.e(LOG_TAG, "Nav rejected intent: $intent")
                    }
                }
            addOnNewIntentListener(listener)
            onDispose { removeOnNewIntentListener(listener) }
        }
    }

    companion object {
        private const val LOG_TAG = "FEEDER_MAIN"
        private const val KEY_NOTIFICATION_PERMISSION_REQUESTED = "notification_permission_requested"
        private const val KEY_LOCAL_NETWORK_PERMISSION_REQUESTED = "local_network_permission_requested"
    }
}
