package com.nononsenseapps.feeder.ui

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.remember
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.ui.NavDisplay
import com.nononsenseapps.feeder.base.DIAwareComponentActivity
import com.nononsenseapps.feeder.base.diAwareViewModel
import com.nononsenseapps.feeder.ui.compose.editfeed.CreateFeedScreen
import com.nononsenseapps.feeder.ui.compose.folder.EditFoldersScreen
import com.nononsenseapps.feeder.ui.compose.navigation.AddFeedDestination
import com.nononsenseapps.feeder.ui.compose.navigation.AddFeedRoute
import com.nononsenseapps.feeder.ui.compose.navigation.Navigator
import com.nononsenseapps.feeder.ui.compose.navigation.SearchFeedDestination
import com.nononsenseapps.feeder.ui.compose.navigation.SearchFeedRoute
import com.nononsenseapps.feeder.ui.compose.navigation.navPopTransitionSpec
import com.nononsenseapps.feeder.ui.compose.navigation.navPredictivePopTransitionSpec
import com.nononsenseapps.feeder.ui.compose.navigation.navTransitionSpec
import com.nononsenseapps.feeder.ui.compose.navigation.rememberNavigationState
import com.nononsenseapps.feeder.ui.compose.navigation.toEntries
import com.nononsenseapps.feeder.ui.compose.utils.withAllProviders

/**
 * This activity should only be started via a Send (share) or Open URL/Text intent.
 */
class AddFeedFromShareActivity : DIAwareComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge()

        val initialFeedUrl =
            (intent?.dataString ?: intent?.getStringExtra(Intent.EXTRA_TEXT))?.trim()

        setContent {
            withAllProviders {
                val navigationState = rememberNavigationState(startRoute = SearchFeedRoute(feedUrl = initialFeedUrl))
                val navigator = remember(navigationState) { Navigator(navigationState) }
                val provider =
                    entryProvider {
                        entry<SearchFeedRoute> { route ->
                            SearchFeedDestination.Render(route = route, navigator = navigator)
                        }
                        entry<AddFeedRoute> { route ->
                            AddFeedDestination.Render(
                                route = route,
                                navigator = navigator,
                                onFeedCreate = { finish() },
                            )
                        }
                        entry<EditFoldersRoute> { route ->
                            EditFoldersDestination.Render(
                                route = route,
                                navigator = navigator,
                            )
                        }
                    }
                NavDisplay(
                    entries = navigationState.toEntries(provider),
                    onBack = {
                        if (!navigator.goBack()) {
                            onNavigateUpFromIntentActivities()
                        }
                    },
                    transitionSpec = navTransitionSpec(),
                    popTransitionSpec = navPopTransitionSpec(),
                    predictivePopTransitionSpec = navPredictivePopTransitionSpec(),
                )
            }
        }
    }
}

fun Activity.onNavigateUpFromIntentActivities() {
    startActivity(
        Intent(
            this,
            MainActivity::class.java,
        ),
    )
    finish()
}
