package com.nononsenseapps.feeder.ui.compose.navigation

import io.mockk.MockKAnnotations
import io.mockk.impl.annotations.MockK
import io.mockk.verify
import org.junit.Before
import org.junit.Test

class EditFoldersDestinationTest {
    @MockK
    private lateinit var navigator: Navigator

    @Before
    fun setup() {
        MockKAnnotations.init(this, relaxed = true, relaxUnitFun = true)
    }

    @Test
    fun editFoldersNavigateDefaults() {
        EditFoldersDestination.navigate(navigator)
        verify { navigator.navigate(EditFoldersRoute()) }
    }

    @Test
    fun editFoldersNavigateFolder() {
        EditFoldersDestination.navigate(navigator, folderId = 2L)
        verify { navigator.navigate(EditFoldersRoute(folderId = 2L)) }
    }
}
