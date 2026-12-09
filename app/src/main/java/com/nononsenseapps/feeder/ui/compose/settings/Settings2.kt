package com.nononsenseapps.feeder.ui.compose.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.material.icons.automirrored.rounded.ShortText
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.automirrored.rounded.TextSnippet
import androidx.compose.material.icons.automirrored.rounded.WrapText
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.Api
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DevicesOther
import androidx.compose.material.icons.rounded.FilterAlt
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.FormatAlignJustify
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Numbers
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.Pages
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PermMedia
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material.icons.rounded.Start
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.Swipe
import androidx.compose.material.icons.rounded.SwipeVertical
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.TextFormat
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.ViewColumn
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Devices.NEXUS_5
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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
import com.nononsenseapps.feeder.archmodel.ThemeOptions
import com.nononsenseapps.feeder.ui.compose.components.RoundedSettingsSection
import com.nononsenseapps.feeder.ui.compose.components.SectionItem
import com.nononsenseapps.feeder.ui.compose.components.SectionItem.*
import com.nononsenseapps.feeder.ui.compose.components.SectionItemClick
import com.nononsenseapps.feeder.ui.compose.components.SettingKey
import com.nononsenseapps.feeder.ui.compose.components.SettingsSectionId
import com.nononsenseapps.feeder.ui.compose.components.SettingsSectionsPane
import com.nononsenseapps.feeder.ui.compose.theme.SensibleTopAppBar
import com.nononsenseapps.feeder.ui.compose.utils.WithAllPreviewProviders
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
    onNavigateToSyncScreen: () -> Unit,
    onNavigateToTextSettingsScreen: () -> Unit,
    settingsViewModel: SettingsViewModel,
    modifier: Modifier = Modifier,
) {
    val viewState by settingsViewModel.viewState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var activeChoice by rememberSaveable { mutableStateOf<SettingKey?>(null) }

    activeChoice?.let { key ->
        SettingsChoiceDialog(
            key = key,
            viewState = viewState,
            onDismiss = { activeChoice = null },
            onSelect = { selected: Any ->
                handleChoiceSelection(key = key, selected = selected, settingsViewModel = settingsViewModel)
                activeChoice = null
            },
        )
    }

    Settings2ScreenContent(
        viewState = viewState,
        onNavigateUp = onNavigateUp,
        onNavigateToSyncScreen = onNavigateToSyncScreen,
        onNavigateToTextSettingsScreen = onNavigateToTextSettingsScreen,
        modifier = modifier,
        onSettingEvent = { event ->
            when (event) {
                is SectionItemClick.SubSectionClicked -> Unit
                is SectionItemClick.SwitchItemClicked -> handleSwitchSetting(event.key, event.newValue, settingsViewModel)
                is SectionItemClick.ChoiceItemClicked -> activeChoice = event.key
                is SectionItemClick.ActionItemClicked -> handleActionSetting(
                    key = event.key,
                    onNavigateToSyncScreen = onNavigateToSyncScreen,
                    onNavigateToTextSettingsScreen = onNavigateToTextSettingsScreen,
                    context = context,
                )
            }
        },
    )
}

@Composable
private fun Settings2ScreenContent(
    viewState: SettingsViewState,
    onNavigateUp: () -> Unit,
    onNavigateToSyncScreen: () -> Unit,
    onNavigateToTextSettingsScreen: () -> Unit,
    modifier: Modifier = Modifier,
    onSettingEvent: (SectionItemClick) -> Unit = {},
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

    fun handleItemClick(clickedValue: SectionItemClick) {
        when (clickedValue) {
            is SectionItemClick.SubSectionClicked -> backStack.openSettingsSection(clickedValue.sectionId)
            is SectionItemClick.SwitchItemClicked,
            is SectionItemClick.ChoiceItemClicked,
            is SectionItemClick.ActionItemClicked,
            -> onSettingEvent(clickedValue)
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
                                onItemClick = ::handleItemClick,
                                currentTheme = viewState.currentTheme.asThemeOption().name,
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
                                viewState = viewState,
                                onItemClick = ::handleItemClick,
                                onNavigateToSyncScreen = onNavigateToSyncScreen,
                                onNavigateToTextSettingsScreen = onNavigateToTextSettingsScreen,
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

private fun handleSwitchSetting(key: SettingKey?, checked: Boolean, settingsViewModel: SettingsViewModel) {
    when (key) {
        SettingKey.DynamicTheme -> settingsViewModel.setUseDynamicTheme(checked)
        SettingKey.ShowFab -> settingsViewModel.setShowFab(checked)
        SettingKey.OpenDrawerOnFab -> settingsViewModel.setOpenDrawerOnFab(checked)
        SettingKey.ShowOnlyTitle -> settingsViewModel.setShowOnlyTitles(checked)
        SettingKey.MarkAsReadOnScroll -> settingsViewModel.setIsMarkAsReadOnScroll(checked)
        SettingKey.ShowThumbnails -> settingsViewModel.setShowThumbnails(checked)
        SettingKey.ShowReadingTime -> settingsViewModel.setShowReadingTime(checked)
        SettingKey.ShowTitleUnreadCount -> settingsViewModel.setShowTitleUnreadCount(checked)
        SettingKey.ForceSingleColumn -> settingsViewModel.setForceSingleColumn(checked)
        SettingKey.OpenAdjacent -> settingsViewModel.setIsOpenAdjacent(checked)
        SettingKey.UseInAppAudioPlayer -> settingsViewModel.setUseInAppAudioPlayer(checked)
        SettingKey.IsPagingMode -> settingsViewModel.setIsPagingMode(checked)
        SettingKey.IsAnimatedPaging -> settingsViewModel.setIsAnimatedPaging(checked)
        SettingKey.JustifyText -> settingsViewModel.setJustifyText(checked)
        SettingKey.SyncOnResume -> settingsViewModel.setSyncOnResume(checked)
        SettingKey.SyncOnlyOnWifi -> settingsViewModel.setSyncOnlyOnWifi(checked)
        SettingKey.SyncOnlyWhenCharging -> settingsViewModel.setSyncOnlyWhenCharging(checked)
        SettingKey.LoadImageOnlyOnWifi -> settingsViewModel.setLoadImageOnlyOnWifi(checked)
        SettingKey.ApplyBlocklistToSummaries -> settingsViewModel.setApplyBlocklistToSummaries(checked)
        SettingKey.ApplyBlocklistToLinks -> settingsViewModel.setApplyBlocklistToLinks(checked)
        SettingKey.TranslateArticlePreviewsByDefault -> settingsViewModel.setTranslateArticlePreviewsByDefault(checked)
        SettingKey.TranslateArticlesByDefault -> settingsViewModel.setTranslateArticlesByDefault(checked)
        SettingKey.UseDetectLanguage -> settingsViewModel.setUseDetectLanguage(checked)
        else -> Unit
    }
}

private fun handleActionSetting(
    key: SettingKey?,
    onNavigateToSyncScreen: () -> Unit,
    onNavigateToTextSettingsScreen: () -> Unit,
    context: android.content.Context,
) {
    when (key) {
        SettingKey.OpenTextSettings -> onNavigateToTextSettingsScreen()
        SettingKey.OpenDeviceSync -> onNavigateToSyncScreen()
        SettingKey.BatteryOptimization -> {
            context.startActivity(android.content.Intent(android.provider.Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
        }
        SettingKey.BlockList -> Unit // TODO: embed blocklist editor dialog
        else -> Unit
    }
}

private fun handleChoiceSelection(
    key: SettingKey,
    selected: Any,
    settingsViewModel: SettingsViewModel,
) {
    when (key) {
        SettingKey.Theme -> settingsViewModel.setCurrentTheme((selected as com.nononsenseapps.feeder.archmodel.ThemeOptions))
        SettingKey.DarkThemePreference -> settingsViewModel.setPreferredDarkTheme((selected as com.nononsenseapps.feeder.archmodel.DarkThemePreferences))
        SettingKey.Sort -> settingsViewModel.setCurrentSorting((selected as com.nononsenseapps.feeder.archmodel.SortingOptions))
        SettingKey.FeedItemStyle -> settingsViewModel.setFeedItemStyle((selected as com.nononsenseapps.feeder.archmodel.FeedItemStyle))
        SettingKey.MaxLines -> settingsViewModel.setMaxLines(selected as Int)
        SettingKey.SwipeAsRead -> settingsViewModel.setSwipeAsRead((selected as com.nononsenseapps.feeder.archmodel.SwipeAsRead))
        SettingKey.ItemOpener -> settingsViewModel.setItemOpener((selected as com.nononsenseapps.feeder.archmodel.ItemOpener))
        SettingKey.LinkOpener -> settingsViewModel.setLinkOpener((selected as com.nononsenseapps.feeder.archmodel.LinkOpener))
        SettingKey.SyncFrequency -> settingsViewModel.setSyncFrequency((selected as com.nononsenseapps.feeder.archmodel.SyncFrequency))
        SettingKey.MaxItemsPerFeed -> settingsViewModel.setMaxCountPerFeed(selected as Int)
        else -> Unit
    }
}

private data class ChoiceOption<T>(
    val value: T,
    val label: String,
)

@Composable
private fun SettingsChoiceDialog(
    key: SettingKey,
    viewState: SettingsViewState,
    onDismiss: () -> Unit,
    onSelect: (Any) -> Unit,
) {
    val options: List<ChoiceOption<out Any>> =
        when (key) {
            SettingKey.Theme ->
                com.nononsenseapps.feeder.archmodel.ThemeOptions.entries.map { ChoiceOption(it, it.asThemeOption().name) }
            SettingKey.DarkThemePreference ->
                com.nononsenseapps.feeder.archmodel.DarkThemePreferences.entries.map { ChoiceOption(it, it.asDarkThemeOption().name) }
            SettingKey.Sort ->
                com.nononsenseapps.feeder.archmodel.SortingOptions.entries.map { ChoiceOption(it, it.asSortOption().name) }
            SettingKey.FeedItemStyle ->
                com.nononsenseapps.feeder.archmodel.FeedItemStyle.entries.map { ChoiceOption(it, it.asFeedItemStyleOption().name) }
            SettingKey.MaxLines ->
                listOf(1, 2, 3, 4, 5, 6, 7, 8, 9, 10).map { ChoiceOption(it, it.toString()) }
            SettingKey.SwipeAsRead ->
                com.nononsenseapps.feeder.archmodel.SwipeAsRead.entries.map { ChoiceOption(it, it.asSwipeAsReadOption().name) }
            SettingKey.ItemOpener ->
                listOf(
                    com.nononsenseapps.feeder.archmodel.ItemOpener.READER,
                    com.nononsenseapps.feeder.archmodel.ItemOpener.CUSTOM_TAB,
                    com.nononsenseapps.feeder.archmodel.ItemOpener.DEFAULT_BROWSER,
                ).map { ChoiceOption(it, it.asItemOpenerOption().name) }
            SettingKey.LinkOpener ->
                listOf(
                    com.nononsenseapps.feeder.archmodel.LinkOpener.CUSTOM_TAB,
                    com.nononsenseapps.feeder.archmodel.LinkOpener.DEFAULT_BROWSER,
                ).map { ChoiceOption(it, it.asLinkOpenerOption().name) }
            SettingKey.SyncFrequency ->
                com.nononsenseapps.feeder.archmodel.SyncFrequency.entries.map { ChoiceOption(it, it.asSyncFreqOption().name) }
            SettingKey.MaxItemsPerFeed ->
                listOf(25, 50, 100, 200, 500, 1000).map { ChoiceOption(it, it.toString()) }
            else -> emptyList()
        }

    val selectedValue: Any? =
        when (key) {
            SettingKey.Theme -> viewState.currentTheme
            SettingKey.DarkThemePreference -> viewState.darkThemePreference
            SettingKey.Sort -> viewState.currentSorting
            SettingKey.FeedItemStyle -> viewState.feedItemStyle
            SettingKey.MaxLines -> viewState.maxLines
            SettingKey.SwipeAsRead -> viewState.swipeAsRead
            SettingKey.ItemOpener -> viewState.itemOpener
            SettingKey.LinkOpener -> viewState.linkOpener
            SettingKey.SyncFrequency -> viewState.syncFrequency
            SettingKey.MaxItemsPerFeed -> viewState.maximumCountPerFeed
            else -> null
        }

    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {},
        dismissButton = {
            androidx.compose.material3.TextButton(onClick = onDismiss) {
                Text(text = stringResource(android.R.string.cancel))
            }
        },
        title = { Text(text = stringResource(R.string.title_activity_settings)) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                options.forEach { option ->
                    Row(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .clickable { onSelect(option.value) }
                                .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        androidx.compose.material3.RadioButton(
                            selected = option.value == selectedValue,
                            onClick = { onSelect(option.value) },
                        )
                        Text(text = option.label, modifier = Modifier.padding(start = 8.dp))
                    }
                }
            }
        },
    )
}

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
                        viewState = SettingsViewState(),
                        showBack = false,
                        onItemClick = {},
                        onNavigateToSyncScreen = {},
                        onNavigateToTextSettingsScreen = {},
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
    viewState: SettingsViewState,
    showBack: Boolean,
    onItemClick: (SectionItemClick) -> Unit,
    onNavigateToSyncScreen: () -> Unit,
    onNavigateToTextSettingsScreen: () -> Unit,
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
                sectionId.detailGroups(viewState = viewState).forEach { group ->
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

@Composable
private fun SettingsSectionId.detailGroups(viewState: SettingsViewState): List<SettingsDetailGroup> =
    when (this) {
        // Matches "Theme" + "Dark theme preference" + dynamic theme from Settings.kt
        SettingsSectionId.Theme ->
            listOf(
                SettingsDetailGroup(
                    title = stringResource(R.string.theme),
                    items =
                        listOf(
                            MultipleChoiceItem(
                                icon = Icons.Rounded.LightMode,
                                title = stringResource(R.string.theme),
                                value = viewState.currentTheme.asThemeOption().name,
                                key = SettingKey.Theme,
                            ),
                            MultipleChoiceItem(
                                icon = Icons.Rounded.DarkMode,
                                title = stringResource(R.string.dark_theme_preference),
                                value = viewState.darkThemePreference.asDarkThemeOption().name,
                                key = SettingKey.DarkThemePreference,
                            ),
                            SwitchItem(
                                icon = Icons.Rounded.Palette,
                                title = stringResource(R.string.dynamic_theme_use),
                                value = viewState.useDynamicTheme,
                                key = SettingKey.DynamicTheme,
                            ),
                        ),
                ),
            )

        // Matches "Article list settings" from Settings.kt
        SettingsSectionId.ArticleList ->
            listOf(
                SettingsDetailGroup(
                    title = "Items",
                    items =
                        listOf(
                            MultipleChoiceItem(
                                icon = Icons.Default.Style,
                                title = stringResource(R.string.feed_item_style),
                                value = viewState.feedItemStyle.asFeedItemStyleOption().name,
                                key = SettingKey.FeedItemStyle,
                            ),
                            MultipleChoiceItem(
                                icon = Icons.AutoMirrored.Rounded.TextSnippet,
                                title = stringResource(R.string.max_lines),
                                value = viewState.maxLines.toString(),
                                key = SettingKey.MaxLines,
                            ),
                            SwitchItem(
                                icon = Icons.AutoMirrored.Rounded.ShortText,
                                title = stringResource(R.string.show_only_title),
                                value = viewState.showOnlyTitle,
                                key = SettingKey.ShowOnlyTitle,
                            ),
                            SwitchItem(
                                icon = Icons.Rounded.PermMedia,
                                title = stringResource(R.string.show_thumbnails),
                                value = viewState.showThumbnails,
                                key = SettingKey.ShowThumbnails,
                            ),
                            SwitchItem(
                                icon = Icons.Rounded.Timer,
                                title = stringResource(R.string.show_reading_time),
                                value = viewState.showReadingTime,
                                key = SettingKey.ShowReadingTime,
                            ),
                        ),
                ),
                SettingsDetailGroup(
                    title = "Feed",
                    items =
                        listOf(
                            MultipleChoiceItem(
                                icon = Icons.AutoMirrored.Rounded.Sort,
                                title = stringResource(R.string.sort),
                                value = viewState.currentSorting.asSortOption().name,
                                key = SettingKey.Sort,
                            ),
                            SwitchItem(
                                icon = Icons.Rounded.Numbers,
                                title = stringResource(R.string.show_title_unread_count),
                                value = viewState.showTitleUnreadCount,
                                key = SettingKey.ShowTitleUnreadCount,
                            ),
                            SwitchItem(
                                icon = Icons.Rounded.ViewColumn,
                                title = stringResource(R.string.force_single_column),
                                value = viewState.forceSingleColumn,
                                key = SettingKey.ForceSingleColumn,
                            ),
                        ),
                ),
                SettingsDetailGroup(
                    title = "Marking as read",
                    description = "Swiping from anywhere can interfere with other UI elements.",
                    items =
                        listOf(
                            MultipleChoiceItem(
                                icon = Icons.Rounded.Swipe,
                                title = stringResource(R.string.swipe_to_mark_as_read),
                                value = viewState.swipeAsRead.asSwipeAsReadOption().name,
                                key = SettingKey.SwipeAsRead,
                            ),
                            SwitchItem(
                                icon = Icons.Rounded.SwipeVertical,
                                title = stringResource(R.string.mark_as_read_on_scroll),
                                value = viewState.isMarkAsReadOnScroll,
                                key = SettingKey.MarkAsReadOnScroll,
                            ),
                            SwitchItem(
                                icon = Icons.Rounded.CheckCircle,
                                title = stringResource(R.string.show_fab),
                                value = viewState.showFab,
                                key = SettingKey.ShowFab,
                            ),
                            SwitchItem(
                                icon = Icons.Rounded.Menu,
                                title = stringResource(R.string.open_drawer_on_fab),
                                value = viewState.isOpenDrawerOnFab,
                                key = SettingKey.OpenDrawerOnFab,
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
                                title = stringResource(R.string.open_item_by_default_with),
                                value = viewState.itemOpener.asItemOpenerOption().name,
                                key = SettingKey.ItemOpener,
                            ),
                            MultipleChoiceItem(
                                icon = Icons.Rounded.OpenInBrowser,
                                title = stringResource(R.string.open_links_with),
                                value = viewState.linkOpener.asLinkOpenerOption().name,
                                key = SettingKey.LinkOpener,
                            ),
                            SwitchItem(
                                icon = Icons.Rounded.DevicesOther,
                                title = stringResource(R.string.open_browser_in_split_screen),
                                value = viewState.isOpenAdjacent,
                                key = SettingKey.OpenAdjacent,
                            ),
                        ),
                ),
                SettingsDetailGroup(
                    title = "Reading",
                    items =
                        listOf(
                            SwitchItem(
                                icon = Icons.Rounded.Pages,
                                title = stringResource(R.string.pref_paging_mode_title),
                                value = viewState.isPagingMode,
                                key = SettingKey.IsPagingMode,
                                description = stringResource(R.string.pref_paging_mode_description),
                            ),
                            // TODO: "Animate page transitions" only shown when paging mode is enabled in Settings.kt
                            SwitchItem(
                                icon = Icons.Rounded.Animation,
                                title = stringResource(R.string.pref_animated_paging_title),
                                value = viewState.isAnimatedPaging,
                                key = SettingKey.IsAnimatedPaging,
                                description = stringResource(R.string.pref_animated_paging_description),
                                enabled = viewState.isPagingMode,
                            ),
                            SwitchItem(
                                icon = Icons.Rounded.FormatAlignJustify,
                                title = stringResource(R.string.justify_article_text),
                                value = viewState.justifyText,
                                key = SettingKey.JustifyText,
                                description = stringResource(R.string.justify_article_text_description),
                            ),
                        ),
                ),
                SettingsDetailGroup(
                    title = "Audio files",
                    // TODO stringResource(R.string.use_in_app_audio_player_description)
                    description = "When disabled, audio links open with your default app instead",
                    items =
                        listOf(
                            SwitchItem(
                                icon = Icons.Rounded.Speaker,
                                title = "Play audio links with built-in player",
                                value = viewState.useInAppAudioPlayer,
                                key = SettingKey.UseInAppAudioPlayer,
                            ),
                        ),
                ),
                SettingsDetailGroup(
                    title = "Text to speech",
                    items =
                        listOf(
                            SwitchItem(
                                icon = Icons.Rounded.Language,
                                title = stringResource(R.string.use_detect_language),
                                value = viewState.useDetectLanguage,
                                key = SettingKey.UseDetectLanguage,
                            ),
                        ),
                ),
            )

        // Matches "Summary and translations" / OpenAI summary settings from Settings.kt
        SettingsSectionId.Summary ->
            listOf(
                SettingsDetailGroup(
                    title = "Summarization",
                    description = "Summary settings use custom UI in Settings.kt; TODO: embed OpenAISection here.",
                    items = emptyList(),
                ),
            )

        // Matches translation settings from Settings.kt
        SettingsSectionId.Translation ->
            listOf(
                SettingsDetailGroup(
                    title = "Translation",
                    description = "Translation settings use custom UI in Settings.kt; TODO: embed TranslationApiSection here.",
                    items =
                        listOf(
                            SwitchItem(
                                icon = Icons.Rounded.Translate,
                                title = stringResource(R.string.translate_feed_cards_by_default),
                                value = viewState.translateArticlePreviewsByDefault,
                                key = SettingKey.TranslateArticlePreviewsByDefault,
                                enabled = viewState.canTranslate,
                            ),
                            SwitchItem(
                                icon = Icons.Rounded.Translate,
                                title = stringResource(R.string.translate_articles_by_default),
                                value = viewState.translateArticlesByDefault,
                                key = SettingKey.TranslateArticlesByDefault,
                                enabled = viewState.canTranslate,
                            ),
                        ),
                ),
            )

        // Matches "Filter settings" / block list from Settings.kt
        SettingsSectionId.Filters ->
            listOf(
                SettingsDetailGroup(
                    title = "Block list",
                    items =
                        listOf(
                            // TODO: block list is an editable list dialog in Settings.kt
                            ActionItem(
                                icon = Icons.Rounded.FilterAlt,
                                title = stringResource(R.string.filters),
                                value = if (viewState.blockList.isEmpty()) "None" else "${viewState.blockList.size}",
                                key = SettingKey.BlockList,
                            ),
                        ),
                ),
                SettingsDetailGroup(
                    title = "Apply filters to",
                    items =
                        listOf(
                            SwitchItem(
                                icon = Icons.AutoMirrored.Rounded.Article,
                                title = "Apply to summaries",
                                value = viewState.applyBlocklistToSummaries,
                                key = SettingKey.ApplyBlocklistToSummaries,
                            ),
                            SwitchItem(
                                icon = Icons.Rounded.Link,
                                title = "Apply to links",
                                value = viewState.applyBlocklistToLinks,
                                key = SettingKey.ApplyBlocklistToLinks,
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
                                title = stringResource(R.string.check_for_updates),
                                value = viewState.syncFrequency.asSyncFreqOption().name,
                                key = SettingKey.SyncFrequency,
                            ),
                            SwitchItem(
                                icon = Icons.Rounded.Start,
                                title = stringResource(R.string.on_startup),
                                value = viewState.syncOnResume,
                                key = SettingKey.SyncOnResume,
                            ),
                            SwitchItem(
                                icon = Icons.Rounded.Wifi,
                                title = stringResource(R.string.only_on_wifi),
                                value = viewState.syncOnlyOnWifi,
                                key = SettingKey.SyncOnlyOnWifi,
                            ),
                            SwitchItem(
                                icon = Icons.Rounded.BatteryChargingFull,
                                title = stringResource(R.string.only_when_charging),
                                value = viewState.syncOnlyWhenCharging,
                                key = SettingKey.SyncOnlyWhenCharging,
                            ),
                        ),
                ),
                SettingsDetailGroup(
                    title = "Sync limits & system",
                    items =
                        listOf(
                            MultipleChoiceItem(
                                icon = Icons.Rounded.Storage,
                                title = stringResource(R.string.max_feed_items),
                                value = viewState.maximumCountPerFeed.toString(),
                                key = SettingKey.MaxItemsPerFeed,
                            ),
                            // TODO: battery optimization is an external system intent in Settings.kt
                            ActionItem(
                                icon = Icons.Rounded.BatterySaver,
                                title = stringResource(R.string.battery_optimization),
                                value =
                                    stringResource(
                                        if (viewState.batteryOptimizationIgnored) R.string.battery_optimization_disabled
                                        else R.string.battery_optimization_enabled,
                                    ),
                                key = SettingKey.BatteryOptimization,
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
                                title = stringResource(R.string.only_on_wifi),
                                value = viewState.loadImageOnlyOnWifi,
                                key = SettingKey.LoadImageOnlyOnWifi,
                            ),
                            SwitchItem(
                                icon = Icons.Rounded.PermMedia,
                                title = stringResource(R.string.show_thumbnails),
                                value = viewState.showThumbnails,
                                key = SettingKey.ShowThumbnails,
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
                            // TODO: Use existing navigation or adapt to new structure. Hold-off on implementing
                            ActionItem(
                                icon = Icons.Rounded.CloudSync,
                                title = stringResource(R.string.device_sync),
                                key = SettingKey.OpenDeviceSync,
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
                            // TODO: Adapt existing text screen and place it here
                            ActionItem(
                                icon = Icons.Rounded.TextFormat,
                                title = stringResource(R.string.text_settings),
                                key = SettingKey.OpenTextSettings,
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
                viewState = SettingsViewState(),
                showBack = false,
                onItemClick = {},
                onNavigateToSyncScreen = {},
                onNavigateToTextSettingsScreen = {},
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
