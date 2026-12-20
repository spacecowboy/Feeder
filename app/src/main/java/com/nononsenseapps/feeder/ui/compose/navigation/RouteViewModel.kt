package com.nononsenseapps.feeder.ui.compose.navigation

import android.os.Bundle
import android.os.Parcelable
import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.compose.LocalSavedStateRegistryOwner
import com.nononsenseapps.feeder.base.DIAwareSavedStateViewModelFactory
import com.nononsenseapps.feeder.base.DIAwareViewModel
import org.kodein.di.compose.LocalDI
import java.io.Serializable

@Composable
inline fun <reified T : DIAwareViewModel> routeAwareViewModel(
    vararg args: Pair<String, Any?>,
    key: String? = null,
): T {
    val owner: SavedStateRegistryOwner = LocalSavedStateRegistryOwner.current
    val defaultArgs: Bundle =
        Bundle().apply {
            for ((k, v) in args) {
                when (v) {
                    is Boolean -> putBoolean(k, v)
                    is Byte -> putByte(k, v)
                    is Char -> putChar(k, v)
                    is Short -> putShort(k, v)
                    is Int -> putInt(k, v)
                    is Long -> putLong(k, v)
                    is Float -> putFloat(k, v)
                    is Double -> putDouble(k, v)
                    is String -> putString(k, v)
                    is CharSequence -> putCharSequence(k, v)
                    is Parcelable -> putParcelable(k, v)
                    is Bundle -> putBundle(k, v)
                    is Serializable -> putSerializable(k, v)
                    null -> putString(k, null)
                    else -> throw IllegalArgumentException("Unsupported type: ${v.javaClass}")
                }
            }
        }
    val factory = DIAwareSavedStateViewModelFactory(LocalDI.current, owner, defaultArgs)

    return viewModel(
        modelClass = T::class.java,
        key = key,
        factory = factory,
    )
}
