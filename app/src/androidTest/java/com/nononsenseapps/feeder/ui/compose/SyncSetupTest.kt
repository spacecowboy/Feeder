package com.nononsenseapps.feeder.ui.compose

import androidx.compose.runtime.remember
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.ui.NavDisplay
import com.nononsenseapps.feeder.ui.MainActivity
import com.nononsenseapps.feeder.ui.compose.navigation.Navigator
import com.nononsenseapps.feeder.ui.compose.navigation.SyncScreenDestination
import com.nononsenseapps.feeder.ui.compose.navigation.SyncScreenRoute
import com.nononsenseapps.feeder.ui.compose.navigation.navPopTransitionSpec
import com.nononsenseapps.feeder.ui.compose.navigation.navPredictivePopTransitionSpec
import com.nononsenseapps.feeder.ui.compose.navigation.navTransitionSpec
import com.nononsenseapps.feeder.ui.compose.navigation.rememberNavigationState
import com.nononsenseapps.feeder.ui.compose.navigation.toEntries
import com.nononsenseapps.feeder.ui.compose.theme.FeederTheme
import com.nononsenseapps.feeder.ui.robots.feedScreen
import org.junit.Before
import org.junit.Ignore
import org.junit.Rule
import org.junit.Test
import org.kodein.di.compose.withDI

@Ignore
class SyncSetupTest : BaseComposeTest {
    @get:Rule
    override val composeTestRule = createAndroidComposeRule<MainActivity>()

    @Before
    fun setup() {
        composeTestRule.setContent {
            composeTestRule.activity.apply {
                FeederTheme {
                    withDI {
                        val navigationState = rememberNavigationState(startRoute = SyncScreenRoute())
                        val navigator = remember(navigationState) { Navigator(navigationState) }
                        val provider =
                            entryProvider<androidx.navigation3.runtime.NavKey> {
                                entry<SyncScreenRoute> { route ->
                                    SyncScreenDestination.Render(route = route, navigator = navigator)
                                }
                            }

                        NavDisplay(
                            entries = navigationState.toEntries(provider),
                            onBack = { navigator.goBack() },
                            transitionSpec = navTransitionSpec(),
                            popTransitionSpec = navPopTransitionSpec(),
                            predictivePopTransitionSpec = navPredictivePopTransitionSpec(),
                        )
                    }
                }
            }
        }
    }

    @Test
    fun addFeed() {
        feedScreen {
        } openOverflowMenu {
        } pressAddFeed {
            assertSearchButtonIsNotEnabled()
            enterText("cowboyprogrammer.org")
            assertSearchButtonIsEnabled()
            pressSearchButton()
        } pressFirstResult {
            scrollToBottom()
        } pressOKButton {
            assertAppBarTitleIs("Cowboy Programmer")
        }
    }
}
