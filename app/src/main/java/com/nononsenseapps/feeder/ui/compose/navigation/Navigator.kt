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
