package com.nononsenseapps.feeder.ui.compose.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Article
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.rounded.Api
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DevicesOther
import androidx.compose.material.icons.rounded.FilterAlt
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PermMedia
import androidx.compose.material.icons.rounded.Swipe
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.TextFormat
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.NavMetadataKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.get
import androidx.navigation3.runtime.metadata
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.scene.Scene
import androidx.navigation3.scene.SceneStrategy
import androidx.navigation3.scene.SceneStrategyScope
import androidx.navigation3.ui.NavDisplay
import androidx.window.core.layout.WindowSizeClass
import com.nononsenseapps.feeder.R
import com.nononsenseapps.feeder.ui.compose.components.RoundedSettingsSection
import com.nononsenseapps.feeder.ui.compose.components.SectionItem
import com.nononsenseapps.feeder.ui.compose.components.SettingsSectionId
import com.nononsenseapps.feeder.ui.compose.components.SettingsSectionsPane
import com.nononsenseapps.feeder.ui.compose.theme.SensibleTopAppBar
import kotlinx.serialization.Serializable

@Serializable
data object SettingsPocListRoute : NavKey

@Serializable
data class SettingsPocDetailRoute(
    val sectionId: String,
) : NavKey

private object SettingsPocListPaneKey : NavMetadataKey<Boolean>

private object SettingsPocDetailPaneKey : NavMetadataKey<Boolean>

private const val TWO_PANE_MIN_WIDTH_DP = WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND

/**
 * Proof-of-concept adaptive settings screen.
 *
 * On compact windows a single pane is shown by [NavDisplay]. On wider windows the custom
 * [SettingsPocSceneStrategy] renders the section list and the selected section side by side with an
 * exact 50/50 split.
 */
@Composable
fun Settings2Screen(
    onNavigateUp: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val backStack = rememberNavBackStack(SettingsPocListRoute)
    val isTwoPane = isTwoPaneLayout()
    val sceneStrategy = remember(isTwoPane) { SettingsPocSceneStrategy<NavKey>(isTwoPane = isTwoPane) }
    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()

    // Wide mode should open with a useful default detail visible.
    LaunchedEffect(isTwoPane) {
        if (isTwoPane && backStack.lastOrNull() !is SettingsPocDetailRoute) {
            backStack.openSettingsSection(SettingsSectionId.Appearance)
        }
    }

    fun navigateBack() {
        val canPopDetail = backStack.lastOrNull() is SettingsPocDetailRoute && !isTwoPane
        if (canPopDetail) {
            backStack.removeLastOrNull()
        } else {
            onNavigateUp()
        }
    }

    Scaffold(
        modifier =
            modifier
                .nestedScroll(scrollBehavior.nestedScrollConnection)
                .windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Horizontal)),
        contentWindowInsets = WindowInsets.statusBars,
        topBar = {
            SensibleTopAppBar(
                scrollBehavior = scrollBehavior,
                title = stringResource(id = R.string.title_activity_settings),
                navigationIcon = {
                    IconButton(onClick = ::navigateBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.go_back),
                        )
                    }
                },
            )
        },
    ) { padding ->
        Surface(modifier = Modifier.fillMaxSize()) {
            NavDisplay(
                backStack = backStack,
                modifier = Modifier.padding(padding),
                onBack = ::navigateBack,
                sceneStrategies = listOf(sceneStrategy),
                entryProvider =
                    entryProvider {
                        entry<SettingsPocListRoute>(
                            metadata = settingsPocListPaneMetadata(),
                        ) {
                            SettingsSectionsPane(
                                selectedSectionId = (backStack.lastOrNull() as? SettingsPocDetailRoute)?.section(),
                                onSectionSelected = { backStack.openSettingsSection(it) },
                                modifier =
                                    Modifier
                                        .fillMaxSize()
                                        .verticalScroll(rememberScrollState())
                                        .padding(16.dp),
                            )
                        }
                        entry<SettingsPocDetailRoute>(
                            metadata = settingsPocDetailPaneMetadata(),
                        ) { route ->
                            SettingsSectionDetailPane(
                                sectionId = route.section(),
                                showBack = false,
                                onBack = ::navigateBack,
                            )
                        }
                    },
            )
        }
    }
}

@Composable
private fun isTwoPaneLayout(): Boolean =
    currentWindowAdaptiveInfoV2()
        .windowSizeClass
        .isWidthAtLeastBreakpoint(TWO_PANE_MIN_WIDTH_DP)

private fun settingsPocListPaneMetadata(): Map<String, Any> =
    metadata {
        put(SettingsPocListPaneKey, true)
    }

private fun settingsPocDetailPaneMetadata(): Map<String, Any> =
    metadata {
        put(SettingsPocDetailPaneKey, true)
    }

private fun NavBackStack<NavKey>.openSettingsSection(sectionId: SettingsSectionId) {
    val route = SettingsPocDetailRoute(sectionId = sectionId.name)
    if (lastOrNull() is SettingsPocDetailRoute) {
        // Keep the detail depth at one entry so back always returns to the list.
        set(lastIndex, route)
    } else {
        add(route)
    }
}

private fun SettingsPocDetailRoute.section(): SettingsSectionId? =
    SettingsSectionId.entries.firstOrNull { it.name == sectionId }

private class SettingsPocSceneStrategy<T : Any>(
    private val isTwoPane: Boolean,
) : SceneStrategy<T> {
    override fun SceneStrategyScope<T>.calculateScene(entries: List<NavEntry<T>>): Scene<T>? {
        if (!isTwoPane) {
            return null
        }

        val listEntry = entries.lastOrNull { it.metadata[SettingsPocListPaneKey] == true } ?: return null
        val lastEntry = entries.lastOrNull() ?: return null

        return when {
            lastEntry.metadata[SettingsPocDetailPaneKey] == true ->
                SettingsPocTwoPaneScene(
                    listEntry = listEntry,
                    detailEntry = lastEntry,
                    previousEntries = entries.dropLast(1),
                )
            lastEntry.metadata[SettingsPocListPaneKey] == true ->
                SettingsPocTwoPaneScene(
                    listEntry = listEntry,
                    detailEntry = null,
                    previousEntries = entries.dropLast(1),
                )
            else -> null
        }
    }
}

private data class SettingsPocTwoPaneScene<T : Any>(
    private val listEntry: NavEntry<T>,
    private val detailEntry: NavEntry<T>?,
    override val previousEntries: List<NavEntry<T>>,
) : Scene<T> {
    // Stable key for the list pane so changing the selected section updates content in place.
    override val key: Any = listEntry.contentKey

    override val entries: List<NavEntry<T>> = listOfNotNull(listEntry, detailEntry)

    override val content: @Composable () -> Unit = {
        Row(modifier = Modifier.fillMaxSize()) {
            // Equal weights guarantee an exact 50/50 split at every width.
            Box(
                modifier =
                    Modifier
                        .weight(1f)
                        .fillMaxHeight(),
            ) {
                listEntry.Content()
            }
            Box(
                modifier =
                    Modifier
                        .weight(1f)
                        .fillMaxHeight(),
            ) {
                if (detailEntry != null) {
                    detailEntry.Content()
                } else {
                    SettingsSectionDetailPane(
                        sectionId = null,
                        showBack = false,
                        onBack = {},
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsSectionDetailPane(
    sectionId: SettingsSectionId?,
    showBack: Boolean,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize()) {
        if (showBack) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.go_back),
                )
            }
        }
        if (sectionId == null) {
            SettingsSectionDetailPlaceholder()
        } else {
            Column(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text(
                    text = sectionId.title,
                    style = MaterialTheme.typography.headlineSmall,
                )
                RoundedSettingsSection(
                    items = sectionId.detailItems(),
                )
            }
        }
    }
}

@Composable
private fun SettingsSectionDetailPlaceholder(modifier: Modifier = Modifier) {
    Box(
        modifier =
            modifier
                .fillMaxSize()
                .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = "Select a setting category",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

private val SettingsSectionId.title: String
    get() =
        when (this) {
            SettingsSectionId.Appearance -> "Appearance"
            SettingsSectionId.SummariesTranslation -> "Summaries & Translation"
            SettingsSectionId.ContentFilters -> "Content Filters"
            SettingsSectionId.Notifications -> "Notifications"
            SettingsSectionId.SyncData -> "Sync & Data"
            SettingsSectionId.ReaderLinks -> "Reader & Links"
            SettingsSectionId.ArticleList -> "Article List"
        }

private fun SettingsSectionId.detailItems(): List<SectionItem> =
    when (this) {
        SettingsSectionId.Appearance ->
            listOf(
                SectionItem.MultipleChoiceItem(
                    icon = Icons.Rounded.DarkMode,
                    title = "Dark theme",
                    value = "Black",
                ),
                SectionItem.SwitchItem(
                    icon = Icons.Rounded.Palette,
                    title = "Dynamic theme",
                    value = true,
                ),
                SectionItem.SubSection(
                    icon = Icons.Rounded.TextFormat,
                    title = "Text & Font",
                ),
            )
        SettingsSectionId.SummariesTranslation ->
            listOf(
                SectionItem.SubSection(
                    icon = Icons.Rounded.Api,
                    title = "Summary API",
                ),
                SectionItem.SubSection(
                    icon = Icons.Rounded.Translate,
                    title = "Translation API",
                ),
            )
        SettingsSectionId.ContentFilters ->
            listOf(
                SectionItem.SubSection(
                    icon = Icons.Rounded.FilterAlt,
                    title = "Filters",
                ),
                SectionItem.SwitchItem(
                    icon = Icons.Rounded.LinkOff,
                    title = "Apply to links",
                    value = true,
                ),
            )
        SettingsSectionId.Notifications ->
            listOf(
                SectionItem.SubSection(
                    icon = Icons.Rounded.Notifications,
                    title = "Notify for new items",
                ),
            )
        SettingsSectionId.SyncData ->
            listOf(
                SectionItem.SubSection(
                    icon = Icons.Rounded.Sync,
                    title = "Background Sync",
                ),
                SectionItem.SubSection(
                    icon = Icons.Rounded.PermMedia,
                    title = "Storage & Media",
                ),
                SectionItem.SubSection(
                    icon = Icons.Rounded.DevicesOther,
                    title = "Cross-Device",
                ),
            )
        SettingsSectionId.ReaderLinks ->
            listOf(
                SectionItem.SubSection(
                    icon = Icons.Rounded.Link,
                    title = "Open links with",
                    value = "Custom Tab",
                ),
                SectionItem.SubSection(
                    icon = Icons.AutoMirrored.Rounded.Article,
                    title = "Reader",
                ),
            )
        SettingsSectionId.ArticleList ->
            listOf(
                SectionItem.SubSection(
                    icon = Icons.Default.Style,
                    title = "Layout",
                ),
                SectionItem.SubSection(
                    icon = Icons.AutoMirrored.Rounded.Sort,
                    title = "Sort",
                    value = "Newest first",
                ),
                SectionItem.SwitchItem(
                    icon = Icons.Rounded.Swipe,
                    title = "Swipe to mark as read",
                    value = true,
                ),
            )
    }
