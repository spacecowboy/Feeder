package com.nononsenseapps.feeder.ui.compose.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.toMutableStateList
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberDecoratedNavEntries
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator

@Composable
fun rememberNavigationState(startRoute: NavKey): NavigationState {
    val backStack = rememberNavBackStack(startRoute)
    return remember(startRoute) {
        NavigationState(
            startRoute = startRoute,
            backStack = backStack,
        )
    }
}

class NavigationState(
    val startRoute: NavKey,
    val backStack: NavBackStack<NavKey>,
)

@Composable
fun NavigationState.toEntries(entryProvider: (NavKey) -> NavEntry<NavKey>): SnapshotStateList<NavEntry<NavKey>> {
    val decorators =
        listOf(
            rememberSaveableStateHolderNavEntryDecorator<NavKey>(),
        )
    val decoratedEntries =
        rememberDecoratedNavEntries(
            backStack = backStack,
            entryDecorators = decorators,
            entryProvider = entryProvider,
        )

    return decoratedEntries.toMutableStateList()
}
