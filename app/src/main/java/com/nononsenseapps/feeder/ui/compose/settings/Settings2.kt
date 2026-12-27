package com.nononsenseapps.feeder.ui.compose.settings

import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Article
import androidx.compose.material.icons.automirrored.rounded.ShortText
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.automirrored.rounded.TextSnippet
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.Api
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DevicesOther
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FilterAlt
import androidx.compose.material.icons.rounded.FormatAlignJustify
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Numbers
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.Pages
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PermMedia
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material.icons.rounded.Start
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Swipe
import androidx.compose.material.icons.rounded.SwipeVertical
import androidx.compose.material.icons.rounded.Timelapse
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.ViewColumn
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Devices.NEXUS_5
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.scene.Scene
import androidx.navigation3.scene.SceneStrategy
import androidx.navigation3.scene.SceneStrategyScope
import androidx.navigation3.ui.NavDisplay
import androidx.window.core.layout.WindowSizeClass
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.PermissionStatus
import com.google.accompanist.permissions.shouldShowRationale
import com.nononsenseapps.feeder.R
import com.nononsenseapps.feeder.archmodel.DarkThemePreferences
import com.nononsenseapps.feeder.archmodel.FeedItemStyle
import com.nononsenseapps.feeder.archmodel.ItemOpener
import com.nononsenseapps.feeder.archmodel.LinkOpener
import com.nononsenseapps.feeder.archmodel.OpenAISettings
import com.nononsenseapps.feeder.archmodel.SortingOptions
import com.nononsenseapps.feeder.archmodel.SwipeAsRead
import com.nononsenseapps.feeder.archmodel.SyncFrequency
import com.nononsenseapps.feeder.archmodel.ThemeOptions
import com.nononsenseapps.feeder.localtranslation.LanguagePairInfo
import com.nononsenseapps.feeder.openai.isBlankConfiguration
import com.nononsenseapps.feeder.ui.compose.components.ChoiceOption
import com.nononsenseapps.feeder.ui.compose.components.RoundedSettingsSection
import com.nononsenseapps.feeder.ui.compose.components.SectionItem
import com.nononsenseapps.feeder.ui.compose.components.SettingsSectionId
import com.nononsenseapps.feeder.ui.compose.components.SettingsSectionsPane
import com.nononsenseapps.feeder.ui.compose.feed.ExplainPermissionDialog
import com.nononsenseapps.feeder.ui.compose.theme.LocalTypographySettings
import com.nononsenseapps.feeder.ui.compose.theme.SensibleTopAppBar
import com.nononsenseapps.feeder.ui.compose.utils.WithAllPreviewProviders
import com.nononsenseapps.feeder.ui.compose.utils.rememberApiPermissionState
import com.nononsenseapps.feeder.util.ActivityLauncher
import com.nononsenseapps.feeder.util.openGithubIssues
import kotlinx.serialization.Serializable
import org.kodein.di.compose.LocalDI
import org.kodein.di.instance
import java.util.Locale

@Serializable
data object SettingsPocListRoute : NavKey

@Serializable
data class SettingsPocDetailRoute(
    val sectionId: String,
) : NavKey

private const val SETTINGS2_LIST_PANE_KEY = "settings2_list_pane"
private const val SETTINGS2_DETAIL_PANE_KEY = "settings2_detail_pane"

private const val TWO_PANE_MIN_WIDTH_DP = WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND

/**
 * Proof-of-concept adaptive settings screen.
 *
 * On compact windows a single pane is shown by [NavDisplay]. On wider windows the custom
 * [SettingsPocSceneStrategy] renders the section list and the selected section side by side with an
 * exact 50/50 split.
 */
@Suppress("ktlint:compose:vm-forwarding-check")
@Composable
fun Settings2Screen(
    onNavigateUp: () -> Unit,
    onNavigateToSyncScreen: () -> Unit,
    settingsViewModel: SettingsViewModel,
    textSettingsViewModel: TextSettingsViewModel,
    modifier: Modifier = Modifier,
) {
    val viewState by settingsViewModel.viewState.collectAsStateWithLifecycle()
    val textSettingsViewState by textSettingsViewModel.viewState.collectAsStateWithLifecycle()

    // Settings2 can be re-entered with the same (activity-scoped) ViewModel, so refresh the
    // downloaded translation models each time the screen is shown.
    LaunchedEffect(Unit) {
        settingsViewModel.loadDownloadedLanguagePairs()
    }

    Settings2ScreenContent(
        viewState = viewState,
        textSettingsViewState = textSettingsViewState,
        onNavigateUp = onNavigateUp,
        onNavigateToSyncScreen = onNavigateToSyncScreen,
        modifier = modifier,
        settingsViewModel = settingsViewModel,
        onTextSettingsEvent = textSettingsViewModel::onEvent,
    )
}

@Suppress("ktlint:compose:vm-forwarding-check")
@Composable
private fun Settings2ScreenContent(
    viewState: SettingsViewState,
    textSettingsViewState: FontSettingsState,
    onNavigateUp: () -> Unit,
    onNavigateToSyncScreen: () -> Unit,
    settingsViewModel: SettingsViewModel,
    modifier: Modifier = Modifier,
    onTextSettingsEvent: (FontSettingsEvent) -> Unit = {},
) {
    var showOnlyBergamotLanguages by rememberSaveable { mutableStateOf(true) }
    val activityLauncher: ActivityLauncher by LocalDI.current.instance()
    val isTwoPane = isTwoPaneLayout()
    val initialRoutes =
        if (isTwoPane) {
            arrayOf(
                SettingsPocListRoute,
                SettingsPocDetailRoute(SettingsSectionId.Theme.name),
            )
        } else {
            arrayOf(SettingsPocListRoute)
        }
    val backStack = rememberNavBackStack(*initialRoutes)
    val sceneStrategy = remember(isTwoPane) { SettingsPocSceneStrategy<NavKey>(isTwoPane = isTwoPane) }
    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()

    // Wide mode always shows a detail pane, so seed (or repair) the default selection.
    val currentSection = (backStack.lastOrNull() as? SettingsPocDetailRoute)?.section()
    LaunchedEffect(isTwoPane, currentSection) {
        if (isTwoPane && currentSection == null) {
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

    fun handleSubSectionClick(sectionId: SettingsSectionId) {
        backStack.openSettingsSection(sectionId)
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
                                onSubSectionClick = ::handleSubSectionClick,
                                currentTheme = viewState.currentTheme.asThemeOption().name,
                                onOpenDeviceSync = onNavigateToSyncScreen,
                                onSendFeedback = {
                                    activityLauncher.startActivity(
                                        openAdjacentIfSuitable = true,
                                        intent = openGithubIssues(),
                                    )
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
                                // A detail route should always resolve; stale/removed sections
                                // fall back to the default so the pane never renders as empty.
                                sectionId = route.section() ?: SettingsSectionId.Theme,
                                viewState = viewState,
                                textSettingsViewState = textSettingsViewState,
                                showOnlyBergamotLanguages = showOnlyBergamotLanguages,
                                onToggleShowOnlyBergamotLanguages = { showOnlyBergamotLanguages = it },
                                settingsViewModel = settingsViewModel,
                                onTextSettingsEvent = onTextSettingsEvent,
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

private fun settingsPocListPaneMetadata(): Map<String, Any> = mapOf(SETTINGS2_LIST_PANE_KEY to true)

private fun settingsPocDetailPaneMetadata(): Map<String, Any> = mapOf(SETTINGS2_DETAIL_PANE_KEY to true)

private fun NavBackStack<NavKey>.openSettingsSection(sectionId: SettingsSectionId) {
    val route = SettingsPocDetailRoute(sectionId = sectionId.name)
    if (lastOrNull() is SettingsPocDetailRoute) {
        // Keep the detail depth at one entry so back always returns to the list.
        set(lastIndex, route)
    } else {
        add(route)
    }
}

private fun SettingsPocDetailRoute.section(): SettingsSectionId? = SettingsSectionId.entries.firstOrNull { it.name == sectionId }

private class SettingsPocSceneStrategy<T : Any>(
    private val isTwoPane: Boolean,
) : SceneStrategy<T> {
    override fun SceneStrategyScope<T>.calculateScene(entries: List<NavEntry<T>>): Scene<T>? {
        if (!isTwoPane) {
            return null
        }

        val listEntry = entries.lastOrNull { it.metadata[SETTINGS2_LIST_PANE_KEY] == true } ?: return null
        val lastEntry = entries.lastOrNull() ?: return null

        // Without a detail entry there is nothing to show in the right pane. Rendering the list
        // alone (instead of a placeholder) guarantees the placeholder is never displayed and no
        // transient relocation of the list is required.
        if (lastEntry.metadata[SETTINGS2_DETAIL_PANE_KEY] != true) {
            return null
        }

        return SettingsPocTwoPaneScene(
            listEntry = listEntry,
            detailEntry = lastEntry,
            // Both panes form a single scene. Back handling (and its predictive preview) belongs
            // to the outer NavDisplay, which can preview the feed behind instead of trying to
            // pop the detail pane.
            previousEntries = emptyList(),
        )
    }
}

private data class SettingsPocTwoPaneScene<T : Any>(
    private val listEntry: NavEntry<T>,
    private val detailEntry: NavEntry<T>,
    override val previousEntries: List<NavEntry<T>>,
) : Scene<T> {
    // Stable key for the list pane so changing the selected section updates content in place.
    override val key: Any = listEntry.contentKey

    override val entries: List<NavEntry<T>> = listOf(listEntry, detailEntry)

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
                detailEntry.Content()
            }
        }
    }
}

private data class SettingsDetailGroup(
    val title: String? = null,
    val description: String? = null,
    val items: List<SectionItem>,
)

@Suppress("ktlint:compose:vm-forwarding-check")
@Composable
private fun SettingsSectionDetailPane(
    sectionId: SettingsSectionId?,
    viewState: SettingsViewState,
    textSettingsViewState: FontSettingsState,
    showOnlyBergamotLanguages: Boolean,
    onToggleShowOnlyBergamotLanguages: (Boolean) -> Unit,
    showBack: Boolean,
    settingsViewModel: SettingsViewModel?,
    onTextSettingsEvent: (FontSettingsEvent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val timeoutRangeError = stringResource(R.string.time_out_validation_error)
    Column(modifier = modifier.fillMaxSize()) {
        if (showBack) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.go_back),
                )
            }
        }
        if (sectionId != null) {
            Column(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                when (sectionId) {
                    SettingsSectionId.TextFont -> {
                        // Reuse existing single-pane text/font controls inside Settings2 detail pane.
                        TextSettingsContent(
                            viewState = textSettingsViewState,
                            onEvent = onTextSettingsEvent,
                        )
                        PreviewFontContent(viewState = textSettingsViewState)
                    }

                    SettingsSectionId.Summary -> {
                        val summaryState = viewState.summaryAIState
                        val summaryEnabled = !summaryState.settings.isBlankConfiguration

                        RoundedSettingsSection(
                            title = stringResource(R.string.summary_api_settings),
                            description = stringResource(R.string.summary_api_settings_info),
                            items =
                                listOf(
                                    SectionItem.SwitchItem(
                                        icon = Icons.Rounded.Api,
                                        title = stringResource(R.string.summarize),
                                        value = summaryEnabled,
                                        key = "summary_enabled",
                                        onCheckedChange = { checked ->
                                            val current =
                                                settingsViewModel
                                                    ?.viewState
                                                    ?.value
                                                    ?.summaryAIState
                                                    ?.settings ?: return@SwitchItem
                                            settingsViewModel.onSummaryOpenAISettingsEvent(
                                                OpenAISettingsEvent.UpdateSettings(
                                                    if (checked) {
                                                        // Keep existing values when re-enabling; seed a non-blank config.
                                                        if (current.isBlankConfiguration) current.copy(baseUrl = "https://api.openai.com") else current
                                                    } else {
                                                        OpenAISettings()
                                                    },
                                                ),
                                            )
                                        },
                                    ),
                                ),
                        )

                        RoundedSettingsSection(
                            title = stringResource(R.string.provider_openai_compatible),
                            items =
                                listOf(
                                    SectionItem.TextEntryItem(
                                        icon = Icons.Rounded.Api,
                                        title = stringResource(R.string.api_key),
                                        value = summaryState.settings.key,
                                        key = "summary_api_key",
                                        singleLine = true,
                                        enabled = summaryEnabled,
                                        displayValue = { if (summaryState.settings.key.isBlank()) null else "••••••••" },
                                        onConfirm = { value ->
                                            val current =
                                                settingsViewModel
                                                    ?.viewState
                                                    ?.value
                                                    ?.summaryAIState
                                                    ?.settings ?: viewState.summaryAIState.settings
                                            val updated = current.copy(key = value.trim())
                                            if (updated != current) settingsViewModel?.onSummaryOpenAISettingsEvent(OpenAISettingsEvent.UpdateSettings(updated))
                                        },
                                    ),
                                    SectionItem.TextEntryItem(
                                        icon = Icons.Rounded.Api,
                                        title = stringResource(R.string.model_id),
                                        value = summaryState.settings.modelId,
                                        key = "summary_model_id",
                                        singleLine = true,
                                        enabled = summaryEnabled,
                                        onConfirm = { value ->
                                            val current =
                                                settingsViewModel
                                                    ?.viewState
                                                    ?.value
                                                    ?.summaryAIState
                                                    ?.settings ?: viewState.summaryAIState.settings
                                            val updated = current.copy(modelId = value.trim())
                                            if (updated != current) settingsViewModel?.onSummaryOpenAISettingsEvent(OpenAISettingsEvent.UpdateSettings(updated))
                                        },
                                    ),
                                    SectionItem.TextEntryItem(
                                        icon = Icons.Rounded.Timelapse,
                                        title = stringResource(R.string.time_out),
                                        value = summaryState.settings.timeoutSeconds.toString(),
                                        key = "summary_timeout",
                                        keyboardType = KeyboardType.Number,
                                        singleLine = true,
                                        enabled = summaryEnabled,
                                        validate = { text ->
                                            val v = text.trim().toIntOrNull()
                                            if (v == null || v !in 30..600) timeoutRangeError else null
                                        },
                                        onConfirm = { value ->
                                            val current =
                                                settingsViewModel
                                                    ?.viewState
                                                    ?.value
                                                    ?.summaryAIState
                                                    ?.settings ?: viewState.summaryAIState.settings
                                            val updated = current.copy(timeoutSeconds = value.trim().toIntOrNull() ?: current.timeoutSeconds)
                                            if (updated != current) settingsViewModel?.onSummaryOpenAISettingsEvent(OpenAISettingsEvent.UpdateSettings(updated))
                                        },
                                    ),
                                    SectionItem.TextEntryItem(
                                        icon = Icons.Rounded.Api,
                                        title = stringResource(R.string.base_url_optional),
                                        // Always show the effective endpoint, even when nothing is stored yet.
                                        value = summaryState.settings.baseUrl.ifBlank { "https://api.openai.com" },
                                        key = "summary_base_url",
                                        placeholder = "https://api.openai.com",
                                        keyboardType = KeyboardType.Uri,
                                        singleLine = true,
                                        enabled = summaryEnabled,
                                        validate = { text ->
                                            val v = text.trim()
                                            if (v.isNotEmpty() && !v.startsWith("http://") && !v.startsWith("https://")) "URL must start with http:// or https://" else null
                                        },
                                        onConfirm = { value ->
                                            val current =
                                                settingsViewModel
                                                    ?.viewState
                                                    ?.value
                                                    ?.summaryAIState
                                                    ?.settings ?: viewState.summaryAIState.settings
                                            val updated = current.copy(baseUrl = value.trim())
                                            if (updated != current) settingsViewModel?.onSummaryOpenAISettingsEvent(OpenAISettingsEvent.UpdateSettings(updated))
                                        },
                                    ),
                                ),
                            description = stringResource(R.string.summary_api_settings_info),
                        )

                        RoundedSettingsSection(
                            title = stringResource(R.string.provider_azure_openai),
                            items =
                                listOf(
                                    SectionItem.TextEntryItem(
                                        icon = Icons.Rounded.Api,
                                        title = stringResource(R.string.azure_deployment_id),
                                        value = summaryState.settings.azureDeploymentId,
                                        key = "summary_azure_deployment_id",
                                        singleLine = true,
                                        enabled = summaryEnabled,
                                        onConfirm = { value ->
                                            val current =
                                                settingsViewModel
                                                    ?.viewState
                                                    ?.value
                                                    ?.summaryAIState
                                                    ?.settings ?: viewState.summaryAIState.settings
                                            val updated = current.copy(azureDeploymentId = value.trim())
                                            if (updated != current) settingsViewModel?.onSummaryOpenAISettingsEvent(OpenAISettingsEvent.UpdateSettings(updated))
                                        },
                                    ),
                                    SectionItem.TextEntryItem(
                                        icon = Icons.Rounded.Api,
                                        title = stringResource(R.string.azure_api_version),
                                        value = summaryState.settings.azureApiVersion,
                                        key = "summary_azure_api_version",
                                        placeholder = "2024-02-15-preview",
                                        singleLine = true,
                                        enabled = summaryEnabled,
                                        onConfirm = { value ->
                                            val current =
                                                settingsViewModel
                                                    ?.viewState
                                                    ?.value
                                                    ?.summaryAIState
                                                    ?.settings ?: viewState.summaryAIState.settings
                                            val updated = current.copy(azureApiVersion = value.trim())
                                            if (updated != current) settingsViewModel?.onSummaryOpenAISettingsEvent(OpenAISettingsEvent.UpdateSettings(updated))
                                        },
                                    ),
                                ),
                            description = stringResource(R.string.azure_description),
                        )

                        val builtInSummaryPrompt = summaryState.builtInSummaryPrompt
                        RoundedSettingsSection(
                            title = stringResource(R.string.summary_prompt),
                            items =
                                listOf(
                                    SectionItem.TextEntryItem(
                                        icon = Icons.Rounded.Edit,
                                        title = stringResource(R.string.summary_prompt),
                                        // The built-in prompt is shown as the initial value so that it can be edited.
                                        value = summaryState.settings.summaryPrompt.ifBlank { builtInSummaryPrompt },
                                        key = "summary_prompt",
                                        singleLine = false,
                                        enabled = summaryEnabled,
                                        // The prompt is too long to show in the row.
                                        displayValue = { null },
                                        onConfirm = { value ->
                                            val current =
                                                settingsViewModel
                                                    ?.viewState
                                                    ?.value
                                                    ?.summaryAIState
                                                    ?.settings ?: viewState.summaryAIState.settings
                                            // Blank or unchanged means "use the built-in prompt", which is stored as empty
                                            // so that the built-in prompt keeps following app language and app updates.
                                            val custom = if (value.isBlank() || value == builtInSummaryPrompt) "" else value
                                            val updated = current.copy(summaryPrompt = custom)
                                            if (updated != current) settingsViewModel?.onSummaryOpenAISettingsEvent(OpenAISettingsEvent.UpdateSettings(updated))
                                        },
                                    ),
                                    SectionItem.ActionItem(
                                        icon = Icons.Rounded.Restore,
                                        title = stringResource(R.string.summary_prompt_restore_default),
                                        key = "summary_prompt_restore_default",
                                        enabled = summaryEnabled && summaryState.settings.summaryPrompt.isNotBlank(),
                                        trailingIcon = null,
                                        onClick = {
                                            val current =
                                                settingsViewModel
                                                    ?.viewState
                                                    ?.value
                                                    ?.summaryAIState
                                                    ?.settings ?: viewState.summaryAIState.settings
                                            val updated = current.copy(summaryPrompt = "")
                                            if (updated != current) settingsViewModel?.onSummaryOpenAISettingsEvent(OpenAISettingsEvent.UpdateSettings(updated))
                                        },
                                    ),
                                ),
                            description = stringResource(R.string.summary_prompt_description),
                        )
                    }

                    SettingsSectionId.Translation -> {
                        val translationState = viewState.translationApiState
                        val translationProvider = AIProviderPreset.fromSettings(translationState.settings)
                        val selectedLanguage = translationLanguageOption(translationProvider, viewState.preferredTranslationLanguage)

                        RoundedSettingsSection(
                            title = stringResource(R.string.translation_api_settings),
                            items =
                                listOf(
                                    SectionItem.MultipleChoiceItem(
                                        icon = Icons.Rounded.Translate,
                                        title = stringResource(R.string.ai_provider),
                                        selected = translationProvider,
                                        key = "translation_provider",
                                        options = {
                                            AIProviderPreset.availableFor(OpenAISectionType.Translation).map {
                                                ChoiceOption(it, stringResource(it.titleRes))
                                            }
                                        },
                                        onSelected = { preset ->
                                            val current =
                                                settingsViewModel
                                                    ?.viewState
                                                    ?.value
                                                    ?.translationApiState
                                                    ?.settings ?: return@MultipleChoiceItem
                                            settingsViewModel.onTranslationApiSettingsEvent(OpenAISettingsEvent.UpdateSettings(preset.toSettings(current)))
                                        },
                                    ),
                                ),
                        )

                        sectionId
                            .detailGroups(
                                viewState = viewState,
                                settingsViewModel = settingsViewModel,
                                context = context,
                            ).forEach { group ->
                                RoundedSettingsSection(
                                    title = group.title,
                                    description = group.description,
                                    items = group.items,
                                )
                            }

                        RoundedSettingsSection(
                            title = stringResource(R.string.preferred_translation_language),
                            description = preferredTranslationLanguageDescription(translationProvider, selectedLanguage),
                            items =
                                buildList {
                                    add(
                                        SectionItem.MultipleChoiceItem(
                                            icon = Icons.Rounded.Language,
                                            title = stringResource(R.string.preferred_translation_language),
                                            selected = viewState.preferredTranslationLanguage,
                                            key = "preferred_translation_language",
                                            options = {
                                                val options =
                                                    translationLanguageOptions(
                                                        provider = translationProvider,
                                                        showOnlyBergamotLanguages = translationProvider == AIProviderPreset.LOCAL_TRANSLATION && showOnlyBergamotLanguages,
                                                    )
                                                options.map { ChoiceOption(it.code, it.label) }
                                            },
                                            enabled = viewState.canTranslate,
                                            onSelected = { code -> settingsViewModel?.setPreferredTranslationLanguage(code) },
                                            displayValue = selectedLanguage?.label ?: viewState.preferredTranslationLanguage.ifBlank { null },
                                        ),
                                    )
                                    if (translationProvider == AIProviderPreset.LOCAL_TRANSLATION) {
                                        add(
                                            SectionItem.SwitchItem(
                                                icon = Icons.Rounded.Translate,
                                                title = stringResource(R.string.show_only_bergamot_languages),
                                                value = showOnlyBergamotLanguages,
                                                key = "show_only_bergamot_languages",
                                                enabled = viewState.canTranslate,
                                                onCheckedChange = onToggleShowOnlyBergamotLanguages,
                                            ),
                                        )
                                    }
                                },
                        )

                        if (translationProvider == AIProviderPreset.DEEPL) {
                            RoundedSettingsSection(
                                title = stringResource(R.string.provider_deepl),
                                items =
                                    listOf(
                                        SectionItem.TextEntryItem(
                                            icon = Icons.Rounded.Api,
                                            title = stringResource(R.string.deepl_api_key),
                                            value = translationState.settings.key,
                                            key = "translation_deepl_api_key",
                                            singleLine = true,
                                            displayValue = { if (translationState.settings.key.isBlank()) null else "••••••••" },
                                            onConfirm = { value ->
                                                val current =
                                                    settingsViewModel
                                                        ?.viewState
                                                        ?.value
                                                        ?.translationApiState
                                                        ?.settings ?: viewState.translationApiState.settings
                                                val base = if (AIProviderPreset.fromSettings(current) == AIProviderPreset.DEEPL) current else AIProviderPreset.DEEPL.toSettings(current)
                                                val updated = base.copy(key = value.trim())
                                                if (updated != current) settingsViewModel?.onTranslationApiSettingsEvent(OpenAISettingsEvent.UpdateSettings(updated))
                                            },
                                        ),
                                        SectionItem.TextEntryItem(
                                            icon = Icons.Rounded.Timelapse,
                                            title = stringResource(R.string.time_out),
                                            value = translationState.settings.timeoutSeconds.toString(),
                                            key = "translation_timeout",
                                            keyboardType = KeyboardType.Number,
                                            singleLine = true,
                                            validate = { text ->
                                                val v = text.trim().toIntOrNull()
                                                if (v == null || v !in 30..600) timeoutRangeError else null
                                            },
                                            onConfirm = { value ->
                                                val current =
                                                    settingsViewModel
                                                        ?.viewState
                                                        ?.value
                                                        ?.translationApiState
                                                        ?.settings ?: viewState.translationApiState.settings
                                                val base = if (AIProviderPreset.fromSettings(current) == AIProviderPreset.DEEPL) current else AIProviderPreset.DEEPL.toSettings(current)
                                                val updated = base.copy(timeoutSeconds = value.trim().toIntOrNull() ?: base.timeoutSeconds)
                                                if (updated != current) settingsViewModel?.onTranslationApiSettingsEvent(OpenAISettingsEvent.UpdateSettings(updated))
                                            },
                                        ),
                                    ),
                                description = stringResource(R.string.deepl_automatic_endpoint),
                            )
                        }

                        if (translationProvider == AIProviderPreset.LOCAL_TRANSLATION && viewState.translationModelPairs.isNotEmpty()) {
                            DownloadedTranslationModelsSection(
                                downloadedLanguagePairs = viewState.translationModelPairs,
                                onDeletePair = { source, target -> settingsViewModel?.deleteLanguagePair(source, target) },
                                onDeleteAll = { settingsViewModel?.deleteAllLanguagePairs() },
                            )
                        }
                    }

                    SettingsSectionId.Notifications -> {
                        NotificationsSettingsSection(
                            viewState = viewState,
                            settingsViewModel = settingsViewModel,
                        )
                    }

                    SettingsSectionId.Filters -> {
                        FiltersSettingsSection(
                            viewState = viewState,
                            settingsViewModel = settingsViewModel,
                        )
                    }

                    else -> {
                        sectionId
                            .detailGroups(
                                viewState = viewState,
                                settingsViewModel = settingsViewModel,
                                context = context,
                            ).forEach { group ->
                                RoundedSettingsSection(
                                    title = group.title,
                                    description = group.description,
                                    items = group.items,
                                )
                            }
                    }
                }
            }
        }
    }
}

@Composable
private fun DownloadedTranslationModelsSection(
    downloadedLanguagePairs: List<LanguagePairInfo>,
    onDeletePair: (source: String, target: String) -> Unit,
    onDeleteAll: () -> Unit,
) {
    var deleteConfirmPair by remember { mutableStateOf<LanguagePairInfo?>(null) }
    var showDeleteAllConfirm by remember { mutableStateOf(false) }

    if (deleteConfirmPair != null) {
        val pair = deleteConfirmPair!!
        AlertDialog(
            onDismissRequest = { deleteConfirmPair = null },
            title = { Text(stringResource(R.string.delete_model_pair)) },
            text = {
                Text(
                    stringResource(
                        R.string.delete_model_pair_desc,
                        languageDisplayName(pair.sourceLanguage),
                        languageDisplayName(pair.targetLanguage),
                        formatFileSize(pair.sizeBytes),
                    ),
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onDeletePair(pair.sourceLanguage, pair.targetLanguage)
                    deleteConfirmPair = null
                }) {
                    Text(stringResource(R.string.delete_model_pair))
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteConfirmPair = null }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }

    if (showDeleteAllConfirm) {
        val totalSize = downloadedLanguagePairs.sumOf { it.sizeBytes }
        AlertDialog(
            onDismissRequest = { showDeleteAllConfirm = false },
            title = { Text(stringResource(R.string.delete_all_models)) },
            text = {
                Text(
                    stringResource(
                        R.string.delete_all_models_desc,
                        downloadedLanguagePairs.size,
                        formatFileSize(totalSize),
                    ),
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteAll()
                    showDeleteAllConfirm = false
                }) {
                    Text(stringResource(R.string.delete_model_pair))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteAllConfirm = false }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }

    val deleteAllLabel = stringResource(R.string.delete_all_models)
    val items =
        buildList {
            downloadedLanguagePairs.forEach { pair ->
                add(
                    SectionItem.ActionItem(
                        icon = Icons.Rounded.Translate,
                        title = "${languageDisplayName(pair.sourceLanguage)} → ${languageDisplayName(pair.targetLanguage)}",
                        description = formatFileSize(pair.sizeBytes),
                        key = "model:${pair.sourceLanguage}:${pair.targetLanguage}",
                        trailingIcon = Icons.Outlined.Delete,
                        onClick = { deleteConfirmPair = pair },
                    ),
                )
            }
            if (downloadedLanguagePairs.size > 1) {
                add(
                    SectionItem.ActionItem(
                        icon = Icons.Rounded.Storage,
                        title = deleteAllLabel,
                        description = formatFileSize(downloadedLanguagePairs.sumOf { it.sizeBytes }),
                        key = "delete_all_models",
                        trailingIcon = Icons.Outlined.Delete,
                        onClick = { showDeleteAllConfirm = true },
                    ),
                )
            }
        }

    RoundedSettingsSection(
        title = stringResource(R.string.downloaded_translation_models),
        description = stringResource(R.string.downloaded_translation_models_desc),
        items = items,
    )
}

private fun formatFileSize(bytes: Long): String {
    val kb = bytes / 1024.0
    val mb = kb / 1024.0
    return when {
        mb >= 1.0 -> "%.1f MB".format(mb)
        kb >= 1.0 -> "%.0f KB".format(kb)
        else -> "$bytes B"
    }
}

private fun languageDisplayName(code: String): String =
    Locale.forLanguageTag(code).getDisplayLanguage(Locale.getDefault()).replaceFirstChar {
        if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString()
    }

@Composable
private fun FiltersSettingsSection(
    viewState: SettingsViewState,
    settingsViewModel: SettingsViewModel?,
    modifier: Modifier = Modifier,
) {
    var showAddFilterDialog by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        RoundedSettingsSection(
            title = stringResource(R.string.apply_filters_to),
            description = stringResource(R.string.apply_filter_description),
            items =
                listOf(
                    SectionItem.SwitchItem(
                        icon = Icons.AutoMirrored.Rounded.Article,
                        title = stringResource(R.string.apply_blocklist_to_summaries),
                        value = viewState.applyBlocklistToSummaries,
                        key = "apply_blocklist_to_summaries",
                        onCheckedChange = { settingsViewModel?.setApplyBlocklistToSummaries(it) },
                    ),
                    SectionItem.SwitchItem(
                        icon = Icons.Rounded.Link,
                        title = stringResource(R.string.apply_blocklist_to_links),
                        value = viewState.applyBlocklistToLinks,
                        key = "apply_blocklist_to_links",
                        onCheckedChange = { settingsViewModel?.setApplyBlocklistToLinks(it) },
                    ),
                ),
        )

        Button(
            onClick = { showAddFilterDialog = true },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Icon(imageVector = Icons.Rounded.Add, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text(text = stringResource(R.string.add_filter))
        }

        // Keep the (potentially long) list of filters last so it doesn't push the other
        // settings off-screen.
        val descriptionPrefix = stringResource(R.string.block_list_description)
        val descriptionSuffixStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = LocalTypographySettings.current.monoFontFamily)
        val description =
            remember {
                buildAnnotatedString {
                    append(descriptionPrefix)
                    appendLine()
                    withStyle(descriptionSuffixStyle.toSpanStyle()) {
                        append("feeder feed?r fe*er")
                    }
                }
            }

        RoundedSettingsSection(
            title = stringResource(R.string.block_list),
            descriptionAnnotated = description,
            items =
                if (viewState.blockList.isEmpty()) {
                    listOf(
                        SectionItem.ActionItem(
                            title = stringResource(R.string.no_filters),
                            onClick = {},
                            enabled = false,
                            trailingIcon = null,
                        ),
                    )
                } else {
                    viewState.blockList.map { filter ->
                        SectionItem.ActionItem(
                            icon = Icons.Rounded.FilterAlt,
                            title = filter,
                            key = "blocklist:$filter",
                            trailingIcon = Icons.Outlined.Delete,
                            onClick = { settingsViewModel?.removeFromBlockList(filter) },
                        )
                    }
                },
        )
    }

    if (showAddFilterDialog) {
        AddBlockListFilterDialog(
            onDismiss = { showAddFilterDialog = false },
            onAdd = { filter ->
                settingsViewModel?.addToBlockList(filter)
                showAddFilterDialog = false
            },
        )
    }
}

@Composable
private fun AddBlockListFilterDialog(
    onDismiss: () -> Unit,
    onAdd: (String) -> Unit,
) {
    var value by rememberSaveable { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(R.string.add_filter)) },
        text = {
            OutlinedTextField(
                value = value,
                onValueChange = { value = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text(text = stringResource(R.string.block_list)) },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions =
                    KeyboardActions(
                        onDone = {
                            if (value.isNotBlank()) {
                                onAdd(value.trim())
                            }
                        },
                    ),
            )
        },
        confirmButton = {
            TextButton(
                onClick = { onAdd(value.trim()) },
                enabled = value.isNotBlank(),
            ) {
                Text(text = stringResource(android.R.string.ok))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(R.string.cancel))
            }
        },
    )
}

@OptIn(ExperimentalPermissionsApi::class)
@Composable
private fun NotificationsSettingsSection(
    viewState: SettingsViewState,
    settingsViewModel: SettingsViewModel?,
    modifier: Modifier = Modifier,
) {
    var permissionDismissed by rememberSaveable { mutableStateOf(true) }
    val notificationsPermissionState =
        rememberApiPermissionState(
            permission = "android.permission.POST_NOTIFICATIONS",
            minimumApiLevel = 33,
        ) { granted ->
            if (!granted) {
                permissionDismissed = false
            }
        }

    val shouldShowExplanationForPermission by remember {
        derivedStateOf {
            notificationsPermissionState.status.shouldShowRationale
        }
    }

    val permissionDenied by remember {
        derivedStateOf {
            notificationsPermissionState.status is PermissionStatus.Denied
        }
    }

    val feedItems =
        viewState.feedsSettings
            .sortedBy { it.title.lowercase() }
            .map { feed ->
                SectionItem.SwitchItem(
                    title = feed.title,
                    value = feed.notify,
                    key = "notify_feed_${feed.feedId}",
                    onCheckedChange = { checked ->
                        when (val status = notificationsPermissionState.status) {
                            PermissionStatus.Granted -> {
                                settingsViewModel?.toggleNotifications(feed.feedId, checked)
                            }

                            is PermissionStatus.Denied -> {
                                if (checked) {
                                    if (status.shouldShowRationale) {
                                        permissionDismissed = false
                                    } else {
                                        notificationsPermissionState.launchPermissionRequest()
                                    }
                                } else {
                                    settingsViewModel?.toggleNotifications(feed.feedId, false)
                                }
                            }
                        }
                    },
                )
            }

    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (shouldShowExplanationForPermission && !permissionDismissed) {
            ExplainPermissionDialog(
                explanation = R.string.explanation_permission_notifications,
                onDismiss = {
                    permissionDismissed = true
                },
            ) {
                permissionDismissed = true
                notificationsPermissionState.launchPermissionRequest()
            }
        }

        RoundedSettingsSection(
            title = stringResource(R.string.notify_for_new_items),
            description =
                if (permissionDenied) {
                    stringResource(R.string.explanation_permission_notifications)
                } else {
                    null
                },
            items =
                feedItems.ifEmpty {
                    listOf(
                        SectionItem.ActionItem(
                            title = stringResource(R.string.no_feeds),
                            onClick = {},
                            enabled = false,
                        ),
                    )
                },
        )
    }
}

@Composable
private fun SettingsSectionId.detailGroups(
    viewState: SettingsViewState,
    settingsViewModel: SettingsViewModel?,
    context: android.content.Context,
): List<SettingsDetailGroup> =
    when (this) {
        // Matches "Theme" + "Dark theme preference" + dynamic theme from Settings.kt
        SettingsSectionId.Theme ->
            listOf(
                SettingsDetailGroup(
                    title = stringResource(R.string.appearance),
                    items =
                        listOf(
                            SectionItem.MultipleChoiceItem(
                                icon = Icons.Rounded.LightMode,
                                title = stringResource(R.string.theme),
                                selected = viewState.currentTheme,
                                key = "theme",
                                options = { ThemeOptions.entries.map { ChoiceOption(it, it.asThemeOption().name) } },
                                onSelected = { settingsViewModel?.setCurrentTheme(it) },
                            ),
                            SectionItem.MultipleChoiceItem(
                                icon = Icons.Rounded.DarkMode,
                                title = stringResource(R.string.dark_theme_preference),
                                selected = viewState.darkThemePreference,
                                key = "dark_theme_preference",
                                options = { DarkThemePreferences.entries.map { ChoiceOption(it, it.asDarkThemeOption().name) } },
                                onSelected = { settingsViewModel?.setPreferredDarkTheme(it) },
                            ),
                            SectionItem.SwitchItem(
                                icon = Icons.Rounded.Palette,
                                title = stringResource(R.string.dynamic_theme_use),
                                value = viewState.useDynamicTheme,
                                key = "dynamic_theme",
                                onCheckedChange = { settingsViewModel?.setUseDynamicTheme(it) },
                                enabled = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S,
                                description = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) null else stringResource(R.string.dynamic_theme_use),
                            ),
                        ),
                ),
            )

        // Matches "Article list settings" from Settings.kt
        SettingsSectionId.ArticleList ->
            listOf(
                SettingsDetailGroup(
                    title = stringResource(R.string.articles),
                    items =
                        listOf(
                            SectionItem.MultipleChoiceItem(
                                icon = Icons.Default.Style,
                                title = stringResource(R.string.feed_item_style),
                                selected = viewState.feedItemStyle,
                                key = "feed_item_style",
                                options = { FeedItemStyle.entries.map { ChoiceOption(it, it.asFeedItemStyleOption().name) } },
                                onSelected = { settingsViewModel?.setFeedItemStyle(it) },
                            ),
                            SectionItem.MultipleChoiceItem(
                                icon = Icons.AutoMirrored.Rounded.TextSnippet,
                                title = stringResource(R.string.max_lines),
                                selected = viewState.maxLines,
                                key = "max_lines",
                                options = { listOf(1, 2, 3, 4, 5, 6, 7, 8, 9, 10).map { ChoiceOption(it, it.toString()) } },
                                onSelected = { settingsViewModel?.setMaxLines(it) },
                            ),
                            SectionItem.SwitchItem(
                                icon = Icons.AutoMirrored.Rounded.ShortText,
                                title = stringResource(R.string.show_only_title),
                                value = viewState.showOnlyTitle,
                                key = "show_only_title",
                                onCheckedChange = { settingsViewModel?.setShowOnlyTitles(it) },
                            ),
                            SectionItem.SwitchItem(
                                icon = Icons.Rounded.PermMedia,
                                title = stringResource(R.string.show_thumbnails),
                                value = viewState.showThumbnails,
                                key = "show_thumbnails",
                                onCheckedChange = { settingsViewModel?.setShowThumbnails(it) },
                            ),
                            SectionItem.SwitchItem(
                                icon = Icons.Rounded.Timer,
                                title = stringResource(R.string.show_reading_time),
                                value = viewState.showReadingTime,
                                key = "show_reading_time",
                                onCheckedChange = { settingsViewModel?.setShowReadingTime(it) },
                            ),
                        ),
                ),
                SettingsDetailGroup(
                    title = stringResource(R.string.article_list_settings),
                    items =
                        listOf(
                            SectionItem.MultipleChoiceItem(
                                icon = Icons.AutoMirrored.Rounded.Sort,
                                title = stringResource(R.string.sort),
                                selected = viewState.currentSorting,
                                key = "sort",
                                options = { SortingOptions.entries.map { ChoiceOption(it, it.asSortOption().name) } },
                                onSelected = { settingsViewModel?.setCurrentSorting(it) },
                            ),
                            SectionItem.SwitchItem(
                                icon = Icons.Rounded.Numbers,
                                title = stringResource(R.string.show_title_unread_count),
                                value = viewState.showTitleUnreadCount,
                                key = "show_title_unread_count",
                                onCheckedChange = { settingsViewModel?.setShowTitleUnreadCount(it) },
                            ),
                            SectionItem.SwitchItem(
                                icon = Icons.Rounded.ViewColumn,
                                title = stringResource(R.string.force_single_column),
                                value = viewState.forceSingleColumn,
                                key = "force_single_column",
                                onCheckedChange = { settingsViewModel?.setForceSingleColumn(it) },
                            ),
                            SectionItem.SwitchItem(
                                icon = Icons.Rounded.CheckCircle,
                                title = stringResource(R.string.show_fab),
                                value = viewState.showFab,
                                key = "show_fab",
                                onCheckedChange = { settingsViewModel?.setShowFab(it) },
                            ),
                            SectionItem.SwitchItem(
                                icon = Icons.Rounded.Menu,
                                title = stringResource(R.string.open_drawer_on_fab),
                                value = viewState.isOpenDrawerOnFab,
                                key = "open_drawer_on_fab",
                                onCheckedChange = { settingsViewModel?.setOpenDrawerOnFab(it) },
                            ),
                        ),
                ),
                SettingsDetailGroup(
                    title = stringResource(R.string.marking_as_read),
                    description =
                        if (viewState.swipeAsRead == SwipeAsRead.FROM_ANYWHERE) {
                            stringResource(R.string.marking_as_read_anywhere_description)
                        } else {
                            null
                        },
                    items =
                        listOf(
                            SectionItem.MultipleChoiceItem(
                                icon = Icons.Rounded.Swipe,
                                title = stringResource(R.string.swipe_to_mark_as_read),
                                selected = viewState.swipeAsRead,
                                key = "swipe_as_read",
                                options = { SwipeAsRead.entries.map { ChoiceOption(it, it.asSwipeAsReadOption().name) } },
                                onSelected = { settingsViewModel?.setSwipeAsRead(it) },
                            ),
                            SectionItem.SwitchItem(
                                icon = Icons.Rounded.SwipeVertical,
                                title = stringResource(R.string.mark_as_read_on_scroll),
                                value = viewState.isMarkAsReadOnScroll,
                                key = "mark_as_read_on_scroll",
                                onCheckedChange = { settingsViewModel?.setIsMarkAsReadOnScroll(it) },
                            ),
                        ),
                ),
            )

        // Matches "Reader settings" from Settings.kt (split into multiple cards)
        SettingsSectionId.Reader ->
            listOf(
                SettingsDetailGroup(
                    title = stringResource(R.string.open),
                    items =
                        buildList {
                            add(
                                SectionItem.MultipleChoiceItem(
                                    icon = Icons.AutoMirrored.Rounded.Article,
                                    title = stringResource(R.string.open_item_by_default_with),
                                    selected = viewState.itemOpener,
                                    key = "item_opener",
                                    options = {
                                        listOf(ItemOpener.READER, ItemOpener.CUSTOM_TAB, ItemOpener.DEFAULT_BROWSER)
                                            .map { ChoiceOption(it, it.asItemOpenerOption().name) }
                                    },
                                    onSelected = { settingsViewModel?.setItemOpener(it) },
                                ),
                            )
                            add(
                                SectionItem.MultipleChoiceItem(
                                    icon = Icons.Rounded.OpenInBrowser,
                                    title = stringResource(R.string.open_links_with),
                                    selected = viewState.linkOpener,
                                    key = "link_opener",
                                    options = {
                                        listOf(LinkOpener.CUSTOM_TAB, LinkOpener.DEFAULT_BROWSER)
                                            .map { ChoiceOption(it, it.asLinkOpenerOption().name) }
                                    },
                                    onSelected = { settingsViewModel?.setLinkOpener(it) },
                                ),
                            )
                            if (context.resources.configuration.smallestScreenWidthDp >= 600) {
                                add(
                                    SectionItem.SwitchItem(
                                        icon = Icons.Rounded.DevicesOther,
                                        title = stringResource(R.string.open_browser_in_split_screen),
                                        value = viewState.isOpenAdjacent,
                                        key = "open_adjacent",
                                        onCheckedChange = { settingsViewModel?.setIsOpenAdjacent(it) },
                                    ),
                                )
                            }
                        },
                ),
                SettingsDetailGroup(
                    title = stringResource(R.string.pref_paging_mode_title),
                    description = stringResource(R.string.pref_paging_mode_description),
                    items =
                        listOf(
                            SectionItem.SwitchItem(
                                icon = Icons.Rounded.Pages,
                                title = stringResource(R.string.pref_paging_mode_title),
                                value = viewState.isPagingMode,
                                key = "is_paging_mode",
                                onCheckedChange = { settingsViewModel?.setIsPagingMode(it) },
                            ),
                            SectionItem.SwitchItem(
                                icon = Icons.Rounded.Animation,
                                title = stringResource(R.string.pref_animated_paging_title),
                                value = viewState.isAnimatedPaging,
                                key = "is_animated_paging",
                                enabled = viewState.isPagingMode,
                                description = stringResource(R.string.pref_animated_paging_description),
                                onCheckedChange = { settingsViewModel?.setIsAnimatedPaging(it) },
                            ),
                        ),
                ),
                SettingsDetailGroup(
                    title = stringResource(R.string.justify_article_text),
                    description = stringResource(R.string.justify_article_text_description),
                    items =
                        listOf(
                            SectionItem.SwitchItem(
                                icon = Icons.Rounded.FormatAlignJustify,
                                title = stringResource(R.string.justify_article_text),
                                value = viewState.justifyText,
                                key = "justify_text",
                                onCheckedChange = { settingsViewModel?.setJustifyText(it) },
                            ),
                        ),
                ),
                SettingsDetailGroup(
                    title = stringResource(R.string.audio_files),
                    description =
                        if (!viewState.useInAppAudioPlayer) {
                            stringResource(R.string.use_in_app_audio_player_description)
                        } else {
                            null
                        },
                    items =
                        listOf(
                            SectionItem.SwitchItem(
                                icon = Icons.Rounded.Speaker,
                                title = stringResource(R.string.use_in_app_audio_player),
                                value = viewState.useInAppAudioPlayer,
                                key = "use_in_app_audio_player",
                                onCheckedChange = { settingsViewModel?.setUseInAppAudioPlayer(it) },
                            ),
                        ),
                ),
                SettingsDetailGroup(
                    title = stringResource(R.string.text_to_speech),
                    description =
                        if (!viewState.useDetectLanguage) {
                            stringResource(R.string.use_detect_language_disabled_description)
                        } else {
                            null
                        },
                    items =
                        listOf(
                            SectionItem.SwitchItem(
                                icon = Icons.Rounded.Language,
                                title = stringResource(R.string.use_detect_language),
                                value = viewState.useDetectLanguage,
                                key = "use_detect_language",
                                onCheckedChange = { settingsViewModel?.setUseDetectLanguage(it) },
                            ),
                        ),
                ),
            )

        // Matches translation settings from Settings.kt
        SettingsSectionId.Translation ->
            listOf(
                SettingsDetailGroup(
                    title = stringResource(R.string.translation),
                    items =
                        listOf(
                            SectionItem.SwitchItem(
                                icon = Icons.Rounded.Translate,
                                title = stringResource(R.string.translate_feed_cards_by_default),
                                value = viewState.translateArticlePreviewsByDefault,
                                key = "translate_article_previews_by_default",
                                enabled = viewState.canTranslate,
                                onCheckedChange = { settingsViewModel?.setTranslateArticlePreviewsByDefault(it) },
                            ),
                            SectionItem.SwitchItem(
                                icon = Icons.Rounded.Translate,
                                title = stringResource(R.string.translate_articles_by_default),
                                value = viewState.translateArticlesByDefault,
                                key = "translate_articles_by_default",
                                enabled = viewState.canTranslate,
                                onCheckedChange = { settingsViewModel?.setTranslateArticlesByDefault(it) },
                            ),
                        ),
                ),
            )

        // Matches "Synchronization settings" from Settings.kt
        SettingsSectionId.BackgroundSync ->
            listOf(
                SettingsDetailGroup(
                    title = stringResource(R.string.synchronize_feeds),
                    items =
                        listOf(
                            SectionItem.MultipleChoiceItem(
                                icon = Icons.Rounded.Schedule,
                                title = stringResource(R.string.check_for_updates),
                                selected = viewState.syncFrequency,
                                key = "sync_frequency",
                                options = { SyncFrequency.entries.map { ChoiceOption(it, it.asSyncFreqOption().name) } },
                                onSelected = { settingsViewModel?.setSyncFrequency(it) },
                            ),
                            SectionItem.SwitchItem(
                                icon = Icons.Rounded.Start,
                                title = stringResource(R.string.on_startup),
                                value = viewState.syncOnResume,
                                key = "sync_on_resume",
                                onCheckedChange = { settingsViewModel?.setSyncOnResume(it) },
                            ),
                            SectionItem.SwitchItem(
                                icon = Icons.Rounded.Wifi,
                                title = stringResource(R.string.only_on_wifi),
                                value = viewState.syncOnlyOnWifi,
                                key = "sync_only_on_wifi",
                                onCheckedChange = { settingsViewModel?.setSyncOnlyOnWifi(it) },
                            ),
                            SectionItem.SwitchItem(
                                icon = Icons.Rounded.BatteryChargingFull,
                                title = stringResource(R.string.only_when_charging),
                                value = viewState.syncOnlyWhenCharging,
                                key = "sync_only_when_charging",
                                onCheckedChange = { settingsViewModel?.setSyncOnlyWhenCharging(it) },
                            ),
                        ),
                ),
                SettingsDetailGroup(
                    title = stringResource(R.string.max_feed_items),
                    description = stringResource(R.string.max_feed_items_description),
                    items =
                        listOf(
                            SectionItem.MultipleChoiceItem(
                                icon = Icons.Rounded.Storage,
                                title = stringResource(R.string.max_feed_items),
                                selected = viewState.maximumCountPerFeed,
                                key = "max_items_per_feed",
                                options = { listOf(25, 50, 100, 200, 500, 1000).map { ChoiceOption(it, it.toString()) } },
                                onSelected = { settingsViewModel?.setMaxCountPerFeed(it) },
                            ),
                        ),
                ),
                SettingsDetailGroup(
                    title = stringResource(R.string.battery_optimization),
                    description =
                        if (viewState.batteryOptimizationIgnored) {
                            null
                        } else {
                            stringResource(R.string.battery_optimization_on_description)
                        },
                    items =
                        listOf(
                            SectionItem.ActionItem(
                                icon = Icons.Rounded.BatterySaver,
                                title = stringResource(R.string.battery_optimization),
                                value =
                                    stringResource(
                                        if (viewState.batteryOptimizationIgnored) {
                                            R.string.battery_optimization_disabled
                                        } else {
                                            R.string.battery_optimization_enabled
                                        },
                                    ),
                                key = "battery_optimization",
                                onClick = {
                                    context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
                                },
                            ),
                        ),
                ),
            )

        // Matches "Image loading" from Settings.kt
        SettingsSectionId.ImageLoading ->
            listOf(
                SettingsDetailGroup(
                    title = stringResource(R.string.image_loading),
                    items =
                        listOf(
                            SectionItem.SwitchItem(
                                icon = Icons.Rounded.Image,
                                title = stringResource(R.string.only_on_wifi),
                                value = viewState.loadImageOnlyOnWifi,
                                key = "load_image_only_on_wifi",
                                onCheckedChange = { settingsViewModel?.setLoadImageOnlyOnWifi(it) },
                            ),
                        ),
                ),
            )

        // Rendered by dedicated composables / embedded content.
        SettingsSectionId.TextFont,
        SettingsSectionId.Summary,
        SettingsSectionId.Notifications,
        SettingsSectionId.Filters,
        -> emptyList()
    }

@Composable
private fun SettingsSectionDetailPreview(sectionId: SettingsSectionId) {
    WithAllPreviewProviders(currentTheme = ThemeOptions.DAY) {
        Surface {
            // Preview is static; interactive wiring is done in Settings2Screen.
            SettingsSectionDetailPane(
                sectionId = sectionId,
                viewState = SettingsViewState(),
                textSettingsViewState = FontSettingsState(),
                showOnlyBergamotLanguages = true,
                onToggleShowOnlyBergamotLanguages = {},
                settingsViewModel = null,
                onTextSettingsEvent = {},
                showBack = false,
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
private fun SettingsSectionStorageMediaPreview() = SettingsSectionDetailPreview(SettingsSectionId.ImageLoading)
