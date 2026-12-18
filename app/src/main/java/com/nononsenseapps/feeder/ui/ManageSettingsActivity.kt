package com.nononsenseapps.feeder.ui

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.net.toUri
import com.nononsenseapps.feeder.base.DIAwareComponentActivity
import com.nononsenseapps.feeder.base.diAwareViewModel
import com.nononsenseapps.feeder.ui.compose.settings.SettingsScreen
import com.nononsenseapps.feeder.ui.compose.utils.withAllProviders
import com.nononsenseapps.feeder.util.DEEP_LINK_BASE_URI

/**
 * Should only be opened from the MANAGE SETTINGS INTENT
 */
class ManageSettingsActivity : DIAwareComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge()

        setContent {
            withAllProviders {
                SettingsScreen(
                    onNavigateUp = {
                        onNavigateUpFromIntentActivities()
                    },
                    onNavigateToSyncScreen = {
                        startActivity(
                            Intent(
                                Intent.ACTION_VIEW,
                                "$DEEP_LINK_BASE_URI/sync/join".toUri(),
                                this,
                                MainActivity::class.java,
                            ),
                        )
                        finish()
                    },
                    onNavigateToTextSettingsScreen = {
                        startActivity(
                            Intent(
                                Intent.ACTION_VIEW,
                                "$DEEP_LINK_BASE_URI/font/add".toUri(),
                                this,
                                MainActivity::class.java,
                            ),
                        )
                        finish()
                    },
                    onNavigateToAppearance = {},
                    onNavigateToSync = {},
                    onNavigateToArticleList = {},
                    onNavigateToReader = {},
                    onNavigateToMoreFeatures = {},
                    onNavigateToBackup = {},
                    settingsViewModel = diAwareViewModel(),
                )
            }
        }
    }
}
