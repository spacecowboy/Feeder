package com.nononsenseapps.feeder.ui.compose.navigation

import androidx.navigation3.runtime.NavKey

class Navigator(
    val state: NavigationState,
) {
    fun navigate(route: NavKey) {
        val current = state.backStack.lastOrNull()
        if (route == current) {
            return
        }

        // Feed is the root destination; navigating to it should reset stack.
        if (route is FeedRoute) {
            state.backStack.clear()
            state.backStack.add(route)
            return
        }

        // Avoid duplicate consecutive destinations.
        if (current != null && current::class == route::class && current == route) {
            return
        }

        state.backStack.add(route)
    }

    /**
     * Deep links should open on a predictable stack. This prevents external launches from landing on
     * top of unrelated existing screens (e.g. Settings -> home -> widget article deep link).
     */
    fun navigateToDeepLink(route: NavKey) {
        val targetStack =
            when (route) {
                is FeedRoute -> listOf(route)
                is ArticleRoute,
                is SearchFeedRoute,
                is AddFeedRoute,
                is EditFeedRoute,
                is SettingsRoute,
                is SettingsAppearanceRoute,
                is SettingsSyncRoute,
                is SettingsArticleListRoute,
                is SettingsReaderRoute,
                is SettingsMoreFeaturesRoute,
                is SettingsBackupRoute,
                is TextSettingsRoute,
                is SyncScreenRoute,
                -> listOf(state.startRoute, route)

                else -> listOf(state.startRoute, route)
            }

        if (state.backStack.toList() == targetStack) {
            return
        }

        state.backStack.clear()
        state.backStack.addAll(targetStack)
    }

    fun goBack(): Boolean {
        if (state.backStack.size <= 1) {
            return false
        }
        state.backStack.removeLastOrNull()
        return true
    }

    fun goHome() {
        state.backStack.clear()
        state.backStack.add(state.startRoute)
    }
}
