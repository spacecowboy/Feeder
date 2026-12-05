package com.nononsenseapps.feeder.ui.compose.navigation

import android.os.Bundle
import androidx.compose.runtime.Composable
import androidx.core.os.bundleOf
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.compose.LocalSavedStateRegistryOwner
import com.nononsenseapps.feeder.base.DIAwareSavedStateViewModelFactory
import com.nononsenseapps.feeder.base.DIAwareViewModel
import org.kodein.di.compose.LocalDI

@Composable
inline fun <reified T : DIAwareViewModel> routeAwareViewModel(
    vararg args: Pair<String, Any?>,
    key: String? = null,
): T {
    val owner: SavedStateRegistryOwner = LocalSavedStateRegistryOwner.current
    val defaultArgs: Bundle = bundleOf(*args)
    val factory = DIAwareSavedStateViewModelFactory(LocalDI.current, owner, defaultArgs)

    return viewModel(
        modelClass = T::class.java,
        key = key,
        factory = factory,
    )
}
