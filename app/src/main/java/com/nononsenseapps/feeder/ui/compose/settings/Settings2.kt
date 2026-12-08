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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Article
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.automirrored.rounded.TextSnippet
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.rounded.Api
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DevicesOther
import androidx.compose.material.icons.rounded.FilterAlt
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PermMedia
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.Swipe
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.TextFormat
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.Wifi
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
import androidx.compose.ui.tooling.preview.Devices.NEXUS_5
import androidx.compose.ui.tooling.preview.Preview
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
import com.nononsenseapps.feeder.ui.compose.components.SectionItem.*
import com.nononsenseapps.feeder.ui.compose.components.SectionItemClick
import com.nononsenseapps.feeder.ui.compose.components.SettingsSectionId
import com.nononsenseapps.feeder.ui.compose.components.SettingsSectionsPane
import com.nononsenseapps.feeder.ui.compose.theme.SensibleTopAppBar
import com.nononsenseapps.feeder.ui.compose.utils.WithAllPreviewProviders
import com.nononsenseapps.feeder.archmodel.ThemeOptions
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
            backStack.openSettingsSection(SettingsSectionId.Theme)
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
                                onItemClick = { clickedValue ->
                                    when (clickedValue) {
                                        is SectionItemClick.SubSectionClicked -> backStack.openSettingsSection(clickedValue.sectionId)
                                        // POC: real setting mutations will be wired from SettingsViewModel later.
                                        is SectionItemClick.SwitchItemClicked -> Unit
                                    }
                                },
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
                                onItemClick = {},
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
                        onItemClick = {},
                        onBack = {},
                    )
                }
            }
        }
    }
}

private data class SettingsDetailGroup(
    val title: String? = null,
    val description: String? = null,
    val items: List<SectionItem>,
)

@Composable
private fun SettingsSectionDetailPane(
    sectionId: SettingsSectionId?,
    showBack: Boolean,
    onItemClick: (SectionItemClick) -> Unit,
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
                sectionId.detailGroups().forEach { group ->
                    RoundedSettingsSection(
                        title = group.title,
                        description = group.description,
                        items = group.items,
                        onItemClick = onItemClick,
                    )
                }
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

private fun SettingsSectionId.detailGroups(): List<SettingsDetailGroup> =
    when (this) {
        // Matches "Theme" + "Dark theme preference" + dynamic theme from Settings.kt
        SettingsSectionId.Theme ->
            listOf(
                SettingsDetailGroup(
                    title = "Theme",
                    items =
                        listOf(
                            MultipleChoiceItem(
                                icon = Icons.Rounded.LightMode,
                                title = "Theme",
                                value = "Follow system",
                            ),
                            MultipleChoiceItem(
                                icon = Icons.Rounded.DarkMode,
                                title = "Dark theme preference",
                                value = "Black",
                            ),
                            SwitchItem(
                                icon = Icons.Rounded.Palette,
                                title = "Dynamic theme",
                                value = true,
                            ),
                        ),
                ),
            )

        // Matches "Article list settings" from Settings.kt
        SettingsSectionId.ArticleList ->
            listOf(
                SettingsDetailGroup(
                    title = "Article list",
                    items =
                        listOf(
                            MultipleChoiceItem(
                                icon = Icons.AutoMirrored.Rounded.Sort,
                                title = "Sort",
                                value = "Newest first",
                            ),
                            SwitchItem(
                                icon = Icons.Default.Style,
                                title = "Show FAB",
                                value = true,
                            ),
                            SwitchItem(
                                icon = Icons.Default.Style,
                                title = "Open menu on FAB",
                                value = false,
                            ),
                            MultipleChoiceItem(
                                icon = Icons.Default.Style,
                                title = "Feed item style",
                                value = "Card",
                            ),
                            MultipleChoiceItem(
                                icon = Icons.AutoMirrored.Rounded.Article,
                                title = "Max lines",
                                value = "2",
                            ),
                            SwitchItem(
                                icon = Icons.AutoMirrored.Rounded.Article,
                                title = "Show only title",
                                value = false,
                            ),
                            MultipleChoiceItem(
                                icon = Icons.Rounded.Swipe,
                                title = "Swipe to mark as read",
                                value = "Only from end",
                            ),
                            SwitchItem(
                                icon = Icons.Rounded.Swipe,
                                title = "Mark as read on scroll",
                                value = false,
                            ),
                            SwitchItem(
                                icon = Icons.Rounded.PermMedia,
                                title = "Show thumbnails",
                                value = true,
                            ),
                            SwitchItem(
                                icon = Icons.AutoMirrored.Rounded.Article,
                                title = "Show reading time",
                                value = false,
                            ),
                            SwitchItem(
                                icon = Icons.Rounded.Notifications,
                                title = "Show unread count in title",
                                value = false,
                            ),
                            SwitchItem(
                                icon = Icons.AutoMirrored.Rounded.Article,
                                title = "Place items in a single column at all times",
                                value = false,
                            ),
                        ),
                ),
            )

        // Matches "Reader settings" from Settings.kt (split into multiple cards)
        SettingsSectionId.Reader ->
            listOf(
                SettingsDetailGroup(
                    title = "Open & links",
                    items =
                        listOf(
                            MultipleChoiceItem(
                                icon = Icons.AutoMirrored.Rounded.Article,
                                title = "Open item by default with",
                                value = "Reader",
                            ),
                            MultipleChoiceItem(
                                icon = Icons.Rounded.OpenInBrowser,
                                title = "Open links with",
                                value = "Custom tab",
                            ),
                            SwitchItem(
                                icon = Icons.Rounded.DevicesOther,
                                title = "Open web links in adjecent window",
                                value = false,
                            ),
                        ),
                ),
                SettingsDetailGroup(
                    title = "Reading",
                    items =
                        listOf(
                            SwitchItem(
                                icon = Icons.Rounded.ViewAgenda,
                                title = "Use paging mode for articles",
                                value = false,
                            ),
                            // TODO: "Animate page transitions" only shown when paging mode is enabled in Settings.kt
                            SwitchItem(
                                icon = Icons.Rounded.ViewAgenda,
                                title = "Animate page transitions",
                                value = false,
                            ),
                            SwitchItem(
                                icon = Icons.Rounded.TextFormat,
                                title = "Justify article text",
                                value = false,
                            ),
                        ),
                ),
                SettingsDetailGroup(
                    title = "Audio",
                    items =
                        listOf(
                            SwitchItem(
                                icon = Icons.Rounded.Speaker,
                                title = "Use in-app audio player",
                                value = true,
                            ),
                        ),
                ),
            )

        // Matches "Summary and translations" / OpenAI summary settings from Settings.kt
        SettingsSectionId.Summary ->
            listOf(
                SettingsDetailGroup(
                    title = "Summary API",
                    items =
                        listOf(
                            SwitchItem(
                                icon = Icons.Rounded.Api,
                                title = "Use AI summaries",
                                value = false,
                            ),
                            // TODO: summary model/API key/Azure settings are editable text fields in Settings.kt
                            MultipleChoiceItem(
                                icon = Icons.Rounded.Api,
                                title = "Summary model",
                                value = "gpt-4o-mini",
                            ),
                            SwitchItem(
                                icon = Icons.Rounded.Api,
                                title = "Use Azure OpenAI deployment",
                                value = false,
                            ),
                        ),
                ),
            )

        // Matches translation settings from Settings.kt
        SettingsSectionId.Translation ->
            listOf(
                SettingsDetailGroup(
                    title = "Translation API",
                    items =
                        listOf(
                            SwitchItem(
                                icon = Icons.Rounded.Translate,
                                title = "Use AI translations",
                                value = false,
                            ),
                            // TODO: translation model/API key/Azure settings are editable text fields in Settings.kt
                            MultipleChoiceItem(
                                icon = Icons.Rounded.Translate,
                                title = "Translation model",
                                value = "gpt-4o-mini",
                            ),
                            MultipleChoiceItem(
                                icon = Icons.Rounded.Translate,
                                title = "Preferred translation language",
                                value = "System default",
                            ),
                        ),
                ),
                SettingsDetailGroup(
                    title = "Translation defaults",
                    items =
                        listOf(
                            SwitchItem(
                                icon = Icons.Rounded.Translate,
                                title = "Translate feed cards by default",
                                value = false,
                            ),
                            SwitchItem(
                                icon = Icons.Rounded.Translate,
                                title = "Translate articles by default",
                                value = false,
                            ),
                        ),
                ),
                SettingsDetailGroup(
                    title = "On-device models",
                    description = "Downloaded language model management is a custom list in the real settings screen.",
                    items =
                        listOf(
                            // TODO: downloaded on-device language model management is a custom list in Settings.kt
                            SwitchItem(
                                icon = Icons.Rounded.Storage,
                                title = "Manage downloaded language models",
                                value = false,
                            ),
                        ),
                ),
            )

        // Matches "Filter settings" / block list from Settings.kt
        SettingsSectionId.Filters ->
            listOf(
                SettingsDetailGroup(
                    title = "Filters",
                    items =
                        listOf(
                            // TODO: block list is an editable list dialog in Settings.kt
                            MultipleChoiceItem(
                                icon = Icons.Rounded.FilterAlt,
                                title = "Filters (block list)",
                                value = "None",
                            ),
                        ),
                ),
                SettingsDetailGroup(
                    title = "Apply filters to",
                    items =
                        listOf(
                            SwitchItem(
                                icon = Icons.AutoMirrored.Rounded.Article,
                                title = "Apply blocklist to summaries",
                                value = false,
                            ),
                            SwitchItem(
                                icon = Icons.Rounded.LinkOff,
                                title = "Apply blocklist to links",
                                value = false,
                            ),
                        ),
                ),
            )

        // Matches "Synchronization settings" from Settings.kt
        SettingsSectionId.BackgroundSync ->
            listOf(
                SettingsDetailGroup(
                    title = "Sync schedule",
                    items =
                        listOf(
                            MultipleChoiceItem(
                                icon = Icons.Rounded.Schedule,
                                title = "Check for updates",
                                value = "Every 12 hours",
                            ),
                            SwitchItem(
                                icon = Icons.Rounded.Sync,
                                title = "On start-up",
                                value = true,
                            ),
                            SwitchItem(
                                icon = Icons.Rounded.Wifi,
                                title = "Only on Wi-Fi",
                                value = true,
                            ),
                            SwitchItem(
                                icon = Icons.Rounded.Sync,
                                title = "Only when charging",
                                value = true,
                            ),
                        ),
                ),
                SettingsDetailGroup(
                    title = "Sync limits & system",
                    items =
                        listOf(
                            MultipleChoiceItem(
                                icon = Icons.Rounded.Storage,
                                title = "Max items per feed",
                                value = "100",
                            ),
                            // TODO: battery optimization is an external system intent in Settings.kt
                            SwitchItem(
                                icon = Icons.Rounded.BugReport,
                                title = "Battery optimization (system setting)",
                                value = false,
                            ),
                        ),
                ),
            )

        // Matches "Image loading" + media/storage-related toggles from Settings.kt
        SettingsSectionId.StorageMedia ->
            listOf(
                SettingsDetailGroup(
                    title = "Images",
                    items =
                        listOf(
                            SwitchItem(
                                icon = Icons.Rounded.Image,
                                title = "Only load images on Wi-Fi",
                                value = true,
                            ),
                            SwitchItem(
                                icon = Icons.Rounded.PermMedia,
                                title = "Show thumbnails",
                                value = true,
                            ),
                        ),
                ),
                SettingsDetailGroup(
                    title = "Storage & media",
                    description = "No dedicated storage/media section exists in the real settings screen beyond image loading.",
                    items =
                        listOf(
                            // TODO: no dedicated storage/media section exists in Settings.kt beyond image loading
                            SwitchItem(
                                icon = Icons.Rounded.Storage,
                                title = "Media/storage controls (TODO)",
                                value = false,
                            ),
                        ),
                ),
            )

        // Matches "Device sync" navigation/action from Settings.kt
        SettingsSectionId.DeviceSync ->
            listOf(
                SettingsDetailGroup(
                    title = "Cross-device sync",
                    items =
                        listOf(
                            // TODO: this is an external/navigation action in Settings.kt, not a switch
                            SwitchItem(
                                icon = Icons.Rounded.CloudSync,
                                title = "Open device sync screen",
                                value = false,
                            ),
                        ),
                ),
            )

        // Matches "Text & Font" / text settings screen from Settings.kt
        SettingsSectionId.TextFont ->
            listOf(
                SettingsDetailGroup(
                    title = "Text & font",
                    items =
                        listOf(
                            // TODO: opens dedicated text settings screen in Settings.kt
                            MultipleChoiceItem(
                                icon = Icons.Rounded.TextFormat,
                                title = "Text settings / font",
                                value = "System default",
                            ),
                            // TODO: other font/text options live in the dedicated text settings screen
                            SwitchItem(
                                icon = Icons.Rounded.TextFormat,
                                title = "More text/font options (TODO)",
                                value = false,
                            ),
                        ),
                ),
            )

        // Matches notifications section in Settings.kt
        SettingsSectionId.Notifications ->
            listOf(
                SettingsDetailGroup(
                    title = "Notifications",
                    description = "Real notifications UI is a feed list dialog gated by POST_NOTIFICATIONS permission.",
                    items =
                        listOf(
                            // TODO: real notifications UI is a feed list dialog gated by POST_NOTIFICATIONS permission
                            SwitchItem(
                                icon = Icons.Rounded.Notifications,
                                title = "Notify for new items",
                                value = false,
                            ),
                            SwitchItem(
                                icon = Icons.Rounded.Notifications,
                                title = "Per-feed notification settings (TODO)",
                                value = false,
                            ),
                        ),
                ),
            )
    }

@Composable
private fun SettingsSectionDetailPreview(sectionId: SettingsSectionId) {
    WithAllPreviewProviders(currentTheme = ThemeOptions.DAY) {
        Surface {
            SettingsSectionDetailPane(
                sectionId = sectionId,
                showBack = false,
                onItemClick = {},
                onBack = {},
                modifier =
                    Modifier
                        .width(420.dp)
                        .padding(bottom = 16.dp),
            )
        }
    }
}

@Preview(showBackground = true, device = NEXUS_5, name = "Theme")
@Composable
private fun SettingsSectionThemePreview() = SettingsSectionDetailPreview(SettingsSectionId.Theme)

@Preview(showBackground = true, device = NEXUS_5, name = "Article List")
@Composable
private fun SettingsSectionArticleListPreview() = SettingsSectionDetailPreview(SettingsSectionId.ArticleList)

@Preview(showBackground = true, device = NEXUS_5, name = "Reader")
@Composable
private fun SettingsSectionReaderPreview() = SettingsSectionDetailPreview(SettingsSectionId.Reader)

@Preview(showBackground = true, device = NEXUS_5, name = "Text Font")
@Composable
private fun SettingsSectionTextFontPreview() = SettingsSectionDetailPreview(SettingsSectionId.TextFont)

@Preview(showBackground = true, device = NEXUS_5, name = "Summary")
@Composable
private fun SettingsSectionSummaryPreview() = SettingsSectionDetailPreview(SettingsSectionId.Summary)

@Preview(showBackground = true, device = NEXUS_5, name = "Translation")
@Composable
private fun SettingsSectionTranslationPreview() = SettingsSectionDetailPreview(SettingsSectionId.Translation)

@Preview(showBackground = true, device = NEXUS_5, name = "Filters")
@Composable
private fun SettingsSectionFiltersPreview() = SettingsSectionDetailPreview(SettingsSectionId.Filters)

@Preview(showBackground = true, device = NEXUS_5, name = "Background Sync")
@Composable
private fun SettingsSectionBackgroundSyncPreview() = SettingsSectionDetailPreview(SettingsSectionId.BackgroundSync)

@Preview(showBackground = true, device = NEXUS_5, name = "Notifications")
@Composable
private fun SettingsSectionNotificationsPreview() = SettingsSectionDetailPreview(SettingsSectionId.Notifications)

@Preview(showBackground = true, device = NEXUS_5, name = "Storage Media")
@Composable
private fun SettingsSectionStorageMediaPreview() = SettingsSectionDetailPreview(SettingsSectionId.StorageMedia)

@Preview(showBackground = true, device = NEXUS_5, name = "Device Sync")
@Composable
private fun SettingsSectionDeviceSyncPreview() = SettingsSectionDetailPreview(SettingsSectionId.DeviceSync)
