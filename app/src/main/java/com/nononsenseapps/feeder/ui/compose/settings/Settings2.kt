package com.nononsenseapps.feeder.ui.compose.settings

import androidx.compose.material3.adaptive.currentWindowAdaptiveInfo
import androidx.compose.runtime.Composable

@Composable
fun Settings2Screen() {
    val windowSizeClass = currentWindowAdaptiveInfo().windowSizeClass
}
