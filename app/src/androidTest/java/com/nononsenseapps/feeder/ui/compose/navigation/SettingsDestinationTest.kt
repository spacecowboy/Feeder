package com.nononsenseapps.feeder.ui.compose.navigation

import io.mockk.MockKAnnotations
import io.mockk.impl.annotations.MockK
import io.mockk.verify
import org.junit.Before
import org.junit.Test

class SettingsDestinationTest {
    @MockK
    private lateinit var navigator: Navigator

    @Before
    fun setup() {
        MockKAnnotations.init(this, relaxed = true, relaxUnitFun = true)
    }

    @Test
    fun settingsNavigate() {
        Settings2Destination.navigate(navigator)
        verify { navigator.navigate(Settings2Route) }
    }
}
