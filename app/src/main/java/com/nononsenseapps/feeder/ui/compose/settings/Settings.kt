package com.nononsenseapps.feeder.ui.compose.settings

import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.ContentAlpha
import androidx.compose.material.LocalContentAlpha
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Article
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ShapeDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.PermissionStatus
import com.google.accompanist.permissions.shouldShowRationale
import com.nononsenseapps.feeder.R
import com.nononsenseapps.feeder.archmodel.DarkThemePreferences
import com.nononsenseapps.feeder.archmodel.FeedItemStyle
import com.nononsenseapps.feeder.archmodel.ItemOpener
import com.nononsenseapps.feeder.archmodel.LinkOpener
import com.nononsenseapps.feeder.archmodel.SortingOptions
import com.nononsenseapps.feeder.archmodel.SwipeAsRead
import com.nononsenseapps.feeder.archmodel.SyncFrequency
import com.nononsenseapps.feeder.archmodel.ThemeOptions
import com.nononsenseapps.feeder.localtranslation.LanguagePairInfo
import com.nononsenseapps.feeder.ui.compose.components.SwitchExpressive
import com.nononsenseapps.feeder.ui.compose.components.safeSemantics
import com.nononsenseapps.feeder.ui.compose.dialog.EditableListDialog
import com.nononsenseapps.feeder.ui.compose.dialog.FeedNotificationsDialog
import com.nononsenseapps.feeder.ui.compose.feed.ExplainPermissionDialog
import com.nononsenseapps.feeder.ui.compose.theme.LocalDimens
import com.nononsenseapps.feeder.ui.compose.theme.LocalTypographySettings
import com.nononsenseapps.feeder.ui.compose.theme.SensibleTopAppBar
import com.nononsenseapps.feeder.ui.compose.utils.ImmutableHolder
import com.nononsenseapps.feeder.ui.compose.utils.immutableListHolderOf
import com.nononsenseapps.feeder.ui.compose.utils.onKeyEventLikeEscape
import com.nononsenseapps.feeder.ui.compose.utils.rememberApiPermissionState
import com.nononsenseapps.feeder.util.ActivityLauncher
import com.nononsenseapps.feeder.util.openGithubIssues
import org.kodein.di.compose.LocalDI
import org.kodein.di.instance
import java.util.Locale

// ─── Shared shape helper ─────────────────────────────────────────────────────

@Composable
@ReadOnlyComposable
fun groupedItemShape(
    index: Int,
    count: Int,
): Shape {
    val outer = MaterialTheme.shapes.large
    val inner = ShapeDefaults.ExtraSmall
    return when {
        count == 1 -> {
            outer
        }

        index == 0 -> {
            outer.copy(
                bottomStart = inner.bottomStart,
                bottomEnd = inner.bottomEnd,
            )
        }

        index == count - 1 -> {
            outer.copy(
                topStart = inner.topStart,
                topEnd = inner.topEnd,
            )
        }

        else -> {
            inner
        }
    }
}

// ─── Utilities ───────────────────────────────────────────────────────────────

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
    runCatching {
        Locale
            .forLanguageTag(code)
            .getDisplayLanguage(Locale.getDefault())
            .replaceFirstChar { it.uppercase() }
    }.getOrDefault(code)

// ─── Main Settings Screen ────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onNavigateUp: () -> Unit,
    onNavigateToSyncScreen: () -> Unit,
    onNavigateToTextSettingsScreen: () -> Unit,
    onNavigateToAppearance: () -> Unit,
    onNavigateToSync: () -> Unit,
    onNavigateToArticleList: () -> Unit,
    onNavigateToReader: () -> Unit,
    onNavigateToMoreFeatures: () -> Unit,
    onNavigateToBackup: () -> Unit,
    settingsViewModel: SettingsViewModel,
    modifier: Modifier = Modifier,
) {
    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()
    val activityLauncher: ActivityLauncher by LocalDI.current.instance()

    val sectionCards: List<@Composable () -> Unit> =
        listOf(
            {
                SettingsSectionCard(
                    title = stringResource(R.string.settings_section_appearance),
                    description = stringResource(R.string.settings_section_appearance_desc),
                    icon = { Icon(Icons.Default.Palette, contentDescription = null) },
                    onClick = onNavigateToAppearance,
                )
            },
            {
                SettingsSectionCard(
                    title = stringResource(R.string.settings_section_syncing),
                    description = stringResource(R.string.settings_section_syncing_desc),
                    icon = { Icon(Icons.Default.Sync, contentDescription = null) },
                    onClick = onNavigateToSync,
                )
            },
            {
                SettingsSectionCard(
                    title = stringResource(R.string.settings_section_article_list),
                    description = stringResource(R.string.settings_section_article_list_desc),
                    icon = { Icon(Icons.Default.List, contentDescription = null) },
                    onClick = onNavigateToArticleList,
                )
            },
            {
                SettingsSectionCard(
                    title = stringResource(R.string.settings_section_reader),
                    description = stringResource(R.string.settings_section_reader_desc),
                    icon = { Icon(Icons.Default.Article, contentDescription = null) },
                    onClick = onNavigateToReader,
                )
            },
            {
                SettingsSectionCard(
                    title = stringResource(R.string.settings_section_more_features),
                    description = stringResource(R.string.settings_section_more_features_desc),
                    icon = { Icon(Icons.Default.Extension, contentDescription = null) },
                    onClick = onNavigateToMoreFeatures,
                )
            },
            {
                SettingsSectionCard(
                    title = stringResource(R.string.settings_section_backup),
                    description = stringResource(R.string.settings_section_backup_desc),
                    icon = { Icon(Icons.Default.Save, contentDescription = null) },
                    onClick = onNavigateToBackup,
                )
            },
        )

    Scaffold(
        modifier =
            modifier
                .nestedScroll(scrollBehavior.nestedScrollConnection)
                .windowInsetsPadding(
                    WindowInsets.navigationBars.only(WindowInsetsSides.Horizontal),
                ),
        contentWindowInsets = WindowInsets.statusBars,
        topBar = {
            SensibleTopAppBar(
                scrollBehavior = scrollBehavior,
                title = stringResource(id = R.string.title_activity_settings),
                navigationIcon = {
                    IconButton(onClick = onNavigateUp) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.go_back),
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            activityLauncher.startActivity(
                                openAdjacentIfSuitable = true,
                                intent = openGithubIssues(),
                            )
                        },
                    ) {
                        Icon(
                            Icons.Default.BugReport,
                            contentDescription = stringResource(R.string.send_bug_report),
                        )
                    }
                },
            )
        },
    ) { padding ->
        Column(
            verticalArrangement = Arrangement.spacedBy(2.dp),
            modifier =
                Modifier
                    .padding(padding)
                    .padding(horizontal = 16.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
        ) {
            sectionCards.forEachIndexed { index, card ->
                Column(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .clip(groupedItemShape(index, sectionCards.size))
                            .background(MaterialTheme.colorScheme.surfaceContainerLow),
                ) {
                    card()
                }
            }
            Spacer(modifier = Modifier.navigationBarsPadding())
        }
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    description: String,
    icon: @Composable () -> Unit,
    onClick: () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable { onClick() }
                .padding(horizontal = 20.dp)
                .padding(vertical = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier =
                Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            CompositionLocalProvider(LocalContentAlpha provides ContentAlpha.medium) {
                icon()
            }
        }
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Icon(
            Icons.Default.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

// ─── Card group wrapper ──────────────────────────────────────────────────────

@Composable
private fun SettingsCardGroup(
    title: String,
    vararg items: @Composable () -> Unit,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(2.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier =
                Modifier.padding(
                    start = 20.dp,
                    top = 12.dp,
                    end = 20.dp,
                    bottom = 4.dp,
                ),
        )
        items.forEachIndexed { index, item ->
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .clip(groupedItemShape(index, items.size))
                        .background(MaterialTheme.colorScheme.surfaceContainerLow),
            ) {
                item()
            }
        }
    }
}

// ─── Sub-screen: Appearance and Preferences ──────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsAppearanceScreen(
    onNavigateUp: () -> Unit,
    onNavigateToTextSettingsScreen: () -> Unit,
    settingsViewModel: SettingsViewModel,
    modifier: Modifier = Modifier,
) {
    val viewState by settingsViewModel.viewState.collectAsStateWithLifecycle()
    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()
    val activityLauncher: ActivityLauncher by LocalDI.current.instance()
    val isAndroidSAndAbove = remember { Build.VERSION.SDK_INT >= Build.VERSION_CODES.S }

    Scaffold(
        modifier =
            modifier
                .nestedScroll(scrollBehavior.nestedScrollConnection)
                .windowInsetsPadding(
                    WindowInsets.navigationBars.only(WindowInsetsSides.Horizontal),
                ),
        contentWindowInsets = WindowInsets.statusBars,
        topBar = {
            SensibleTopAppBar(
                scrollBehavior = scrollBehavior,
                title = stringResource(R.string.settings_section_appearance),
                navigationIcon = {
                    IconButton(onClick = onNavigateUp) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.go_back),
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            activityLauncher.startActivity(
                                openAdjacentIfSuitable = true,
                                intent = openGithubIssues(),
                            )
                        },
                    ) {
                        Icon(
                            Icons.Default.BugReport,
                            contentDescription = stringResource(R.string.send_bug_report),
                        )
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier =
                Modifier
                    .padding(padding)
                    .padding(horizontal = 16.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SettingsCardGroup(
                title = stringResource(R.string.settings_subsection_appearance),
                {
                    MenuSetting(
                        title = stringResource(id = R.string.theme),
                        currentValue = viewState.currentTheme.asThemeOption(),
                        values =
                            immutableListHolderOf(
                                ThemeOptions.SYSTEM.asThemeOption(),
                                ThemeOptions.DAY.asThemeOption(),
                                ThemeOptions.NIGHT.asThemeOption(),
                                ThemeOptions.E_INK.asThemeOption(),
                            ),
                        onSelection = { settingsViewModel.setCurrentTheme(it.currentTheme) },
                    )
                },
                {
                    SwitchSetting(
                        title = stringResource(id = R.string.dynamic_theme_use),
                        checked = viewState.useDynamicTheme,
                        onCheckedChange = settingsViewModel::setUseDynamicTheme,
                        description =
                            if (isAndroidSAndAbove) {
                                null
                            } else {
                                stringResource(R.string.only_available_on_android_n, "12")
                            },
                        enabled = isAndroidSAndAbove,
                    )
                },
                {
                    MenuSetting(
                        title = stringResource(id = R.string.dark_theme_preference),
                        currentValue = viewState.darkThemePreference.asDarkThemeOption(),
                        values =
                            immutableListHolderOf(
                                DarkThemePreferences.BLACK.asDarkThemeOption(),
                                DarkThemePreferences.DARK.asDarkThemeOption(),
                            ),
                        onSelection = { settingsViewModel.setPreferredDarkTheme(it.darkThemePreferences) },
                    )
                },
                {
                    ExternalSetting(
                        currentValue =
                            when (viewState.font) {
                                is FontSelection.SystemDefault -> stringResource(R.string.system_default)
                                is FontSelection.RobotoFlex -> "Roboto"
                                is FontSelection.UserFont -> viewState.font.path.substringAfter('/')
                            },
                        title = stringResource(R.string.text_settings),
                        onClick = onNavigateToTextSettingsScreen,
                    )
                },
            )

            SettingsCardGroup(
                title = stringResource(R.string.settings_subsection_preferences),
                {
                    NotificationsSetting(
                        items = ImmutableHolder(viewState.feedsSettings),
                        onToggleItem = settingsViewModel::toggleNotifications,
                    )
                },
            )

            SettingsCardGroup(
                title = stringResource(R.string.block_list),
                {
                    ListDialogSetting(
                        title = stringResource(id = R.string.filters),
                        dialogTitle = {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    stringResource(R.string.filters),
                                    style = MaterialTheme.typography.titleLarge,
                                )
                                Text(
                                    stringResource(R.string.block_list_description),
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                                Text(
                                    "feeder feed?r fe*er",
                                    style =
                                        MaterialTheme.typography.bodySmall.copy(
                                            fontFamily = LocalTypographySettings.current.monoFontFamily,
                                        ),
                                )
                            }
                        },
                        currentValue = ImmutableHolder(viewState.blockList.sorted()),
                        showToggle = false,
                        toggleValue = false,
                        toggleLabel = "",
                        onAddItem = settingsViewModel::addToBlockList,
                        onRemoveItem = settingsViewModel::removeFromBlockList,
                        onToggleChange = {},
                    )
                },
                {
                    SwitchSetting(
                        title = stringResource(R.string.apply_blocklist_to_summaries),
                        checked = viewState.applyBlocklistToSummaries,
                        onCheckedChange = settingsViewModel::setApplyBlocklistToSummaries,
                    )
                },
                {
                    SwitchSetting(
                        title = stringResource(R.string.apply_blocklist_to_links),
                        checked = viewState.applyBlocklistToLinks,
                        onCheckedChange = settingsViewModel::setApplyBlocklistToLinks,
                    )
                },
            )

            Spacer(modifier = Modifier.navigationBarsPadding())
        }
    }
}

// ─── Sub-screen: Syncing ─────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSyncScreen(
    onNavigateUp: () -> Unit,
    onNavigateToSyncScreen: () -> Unit,
    settingsViewModel: SettingsViewModel,
    modifier: Modifier = Modifier,
) {
    val viewState by settingsViewModel.viewState.collectAsStateWithLifecycle()
    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()
    val activityLauncher: ActivityLauncher by LocalDI.current.instance()

    Scaffold(
        modifier =
            modifier
                .nestedScroll(scrollBehavior.nestedScrollConnection)
                .windowInsetsPadding(
                    WindowInsets.navigationBars.only(WindowInsetsSides.Horizontal),
                ),
        contentWindowInsets = WindowInsets.statusBars,
        topBar = {
            SensibleTopAppBar(
                scrollBehavior = scrollBehavior,
                title = stringResource(R.string.settings_section_syncing),
                navigationIcon = {
                    IconButton(onClick = onNavigateUp) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.go_back),
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            activityLauncher.startActivity(
                                openAdjacentIfSuitable = true,
                                intent = openGithubIssues(),
                            )
                        },
                    ) {
                        Icon(
                            Icons.Default.BugReport,
                            contentDescription = stringResource(R.string.send_bug_report),
                        )
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier =
                Modifier
                    .padding(padding)
                    .padding(horizontal = 16.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SettingsCardGroup(
                title = stringResource(R.string.synchronization),
                {
                    MenuSetting(
                        title = stringResource(id = R.string.check_for_updates),
                        currentValue = viewState.syncFrequency.asSyncFreqOption(),
                        values =
                            ImmutableHolder(
                                SyncFrequency.entries.map { it.asSyncFreqOption() },
                            ),
                        onSelection = { settingsViewModel.setSyncFrequency(it.syncFrequency) },
                    )
                },
                {
                    SwitchSetting(
                        title = stringResource(id = R.string.on_startup),
                        checked = viewState.syncOnResume,
                        onCheckedChange = settingsViewModel::setSyncOnResume,
                    )
                },
                {
                    SwitchSetting(
                        title = stringResource(id = R.string.only_on_wifi),
                        checked = viewState.syncOnlyOnWifi,
                        onCheckedChange = settingsViewModel::setSyncOnlyOnWifi,
                    )
                },
                {
                    SwitchSetting(
                        title = stringResource(id = R.string.only_when_charging),
                        checked = viewState.syncOnlyWhenCharging,
                        onCheckedChange = settingsViewModel::setSyncOnlyWhenCharging,
                    )
                },
                {
                    MenuSetting(
                        title = stringResource(id = R.string.max_feed_items),
                        currentValue = viewState.maximumCountPerFeed,
                        values = immutableListHolderOf(50, 100, 200, 500, 1000),
                        onSelection = settingsViewModel::setMaxCountPerFeed,
                    )
                },
            )

            SettingsCardGroup(
                title = stringResource(R.string.settings_subsection_device),
                {
                    ExternalSetting(
                        currentValue =
                            when (viewState.batteryOptimizationIgnored) {
                                true -> stringResource(R.string.battery_optimization_disabled)
                                false -> stringResource(R.string.battery_optimization_enabled)
                            },
                        title = stringResource(R.string.battery_optimization),
                        onClick = {
                            activityLauncher.startActivity(
                                false,
                                Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS),
                            )
                        },
                    )
                },
                {
                    ExternalSetting(
                        currentValue = "",
                        title = stringResource(R.string.device_sync),
                        onClick = onNavigateToSyncScreen,
                    )
                },
            )

            Spacer(modifier = Modifier.navigationBarsPadding())
        }
    }
}

// ─── Sub-screen: Article List ────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsArticleListScreen(
    onNavigateUp: () -> Unit,
    settingsViewModel: SettingsViewModel,
    modifier: Modifier = Modifier,
) {
    val viewState by settingsViewModel.viewState.collectAsStateWithLifecycle()
    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()
    val activityLauncher: ActivityLauncher by LocalDI.current.instance()

    Scaffold(
        modifier =
            modifier
                .nestedScroll(scrollBehavior.nestedScrollConnection)
                .windowInsetsPadding(
                    WindowInsets.navigationBars.only(WindowInsetsSides.Horizontal),
                ),
        contentWindowInsets = WindowInsets.statusBars,
        topBar = {
            SensibleTopAppBar(
                scrollBehavior = scrollBehavior,
                title = stringResource(R.string.settings_section_article_list),
                navigationIcon = {
                    IconButton(onClick = onNavigateUp) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.go_back),
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            activityLauncher.startActivity(
                                openAdjacentIfSuitable = true,
                                intent = openGithubIssues(),
                            )
                        },
                    ) {
                        Icon(
                            Icons.Default.BugReport,
                            contentDescription = stringResource(R.string.send_bug_report),
                        )
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier =
                Modifier
                    .padding(padding)
                    .padding(horizontal = 16.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SettingsCardGroup(
                title = stringResource(R.string.article_list_settings),
                {
                    MenuSetting(
                        title = stringResource(id = R.string.sort),
                        currentValue = viewState.currentSorting.asSortOption(),
                        values =
                            immutableListHolderOf(
                                SortingOptions.NEWEST_FIRST.asSortOption(),
                                SortingOptions.OLDEST_FIRST.asSortOption(),
                            ),
                        onSelection = { settingsViewModel.setCurrentSorting(it.currentSorting) },
                    )
                },
                {
                    SwitchSetting(
                        title = stringResource(id = R.string.show_fab),
                        checked = viewState.showFab,
                        onCheckedChange = settingsViewModel::setShowFab,
                    )
                },
                {
                    SwitchSetting(
                        title = stringResource(id = R.string.open_drawer_on_fab),
                        checked = viewState.isOpenDrawerOnFab,
                        onCheckedChange = settingsViewModel::setOpenDrawerOnFab,
                    )
                },
                {
                    MenuSetting(
                        title = stringResource(id = R.string.feed_item_style),
                        currentValue = viewState.feedItemStyle.asFeedItemStyleOption(),
                        values =
                            ImmutableHolder(FeedItemStyle.entries.map { it.asFeedItemStyleOption() }),
                        onSelection = { settingsViewModel.setFeedItemStyle(it.feedItemStyle) },
                    )
                },
                {
                    MenuSetting(
                        title = stringResource(id = R.string.max_lines),
                        currentValue = viewState.maxLines,
                        values = ImmutableHolder(listOf(1, 2, 3, 4, 5, 6, 7, 8, 9, 10)),
                        onSelection = settingsViewModel::setMaxLines,
                    )
                },
                {
                    SwitchSetting(
                        title = stringResource(id = R.string.show_only_title),
                        checked = viewState.showOnlyTitle,
                        onCheckedChange = settingsViewModel::setShowOnlyTitles,
                    )
                },
                {
                    MenuSetting(
                        title = stringResource(id = R.string.swipe_to_mark_as_read),
                        currentValue = viewState.swipeAsRead.asSwipeAsReadOption(),
                        values =
                            ImmutableHolder(SwipeAsRead.entries.map { it.asSwipeAsReadOption() }),
                        onSelection = { settingsViewModel.setSwipeAsRead(it.swipeAsRead) },
                    )
                },
                {
                    SwitchSetting(
                        title = stringResource(id = R.string.mark_as_read_on_scroll),
                        checked = viewState.isMarkAsReadOnScroll,
                        onCheckedChange = settingsViewModel::setIsMarkAsReadOnScroll,
                    )
                },
                {
                    SwitchSetting(
                        title = stringResource(id = R.string.show_thumbnails),
                        checked = viewState.showThumbnails,
                        onCheckedChange = settingsViewModel::setShowThumbnails,
                    )
                },
                {
                    SwitchSetting(
                        title = stringResource(id = R.string.show_reading_time),
                        checked = viewState.showReadingTime,
                        onCheckedChange = settingsViewModel::setShowReadingTime,
                    )
                },
                {
                    SwitchSetting(
                        title = stringResource(id = R.string.show_title_unread_count),
                        checked = viewState.showTitleUnreadCount,
                        onCheckedChange = settingsViewModel::setShowTitleUnreadCount,
                    )
                },
                {
                    SwitchSetting(
                        title = stringResource(id = R.string.force_single_column),
                        checked = viewState.forceSingleColumn,
                        onCheckedChange = settingsViewModel::setForceSingleColumn,
                    )
                },
            )

            Spacer(modifier = Modifier.navigationBarsPadding())
        }
    }
}

// ─── Sub-screen: Reader ──────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsReaderScreen(
    onNavigateUp: () -> Unit,
    settingsViewModel: SettingsViewModel,
    modifier: Modifier = Modifier,
) {
    val viewState by settingsViewModel.viewState.collectAsStateWithLifecycle()
    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()
    val activityLauncher: ActivityLauncher by LocalDI.current.instance()
    val notCompactScreen = LocalConfiguration.current.smallestScreenWidthDp >= 600

    val readerItems: List<@Composable () -> Unit> =
        buildList {
            add {
                MenuSetting(
                    title = stringResource(id = R.string.open_item_by_default_with),
                    currentValue = viewState.itemOpener.asItemOpenerOption(),
                    values =
                        immutableListHolderOf(
                            ItemOpener.READER.asItemOpenerOption(),
                            ItemOpener.CUSTOM_TAB.asItemOpenerOption(),
                            ItemOpener.DEFAULT_BROWSER.asItemOpenerOption(),
                        ),
                    onSelection = { settingsViewModel.setItemOpener(it.itemOpener) },
                )
            }
            add {
                MenuSetting(
                    title = stringResource(id = R.string.open_links_with),
                    currentValue = viewState.linkOpener.asLinkOpenerOption(),
                    values =
                        immutableListHolderOf(
                            LinkOpener.CUSTOM_TAB.asLinkOpenerOption(),
                            LinkOpener.DEFAULT_BROWSER.asLinkOpenerOption(),
                        ),
                    onSelection = { settingsViewModel.setLinkOpener(it.linkOpener) },
                )
            }
            add {
                SwitchSetting(
                    title = stringResource(id = R.string.use_in_app_audio_player),
                    checked = viewState.useInAppAudioPlayer,
                    onCheckedChange = settingsViewModel::setUseInAppAudioPlayer,
                    description = stringResource(R.string.use_in_app_audio_player_description),
                )
            }
            if (notCompactScreen) {
                add {
                    SwitchSetting(
                        title = stringResource(R.string.open_browser_in_split_screen),
                        checked = viewState.isOpenAdjacent,
                        onCheckedChange = settingsViewModel::setIsOpenAdjacent,
                    )
                }
            }
            add {
                SwitchSetting(
                    title = stringResource(R.string.pref_paging_mode_title),
                    checked = viewState.isPagingMode,
                    onCheckedChange = settingsViewModel::setIsPagingMode,
                    description = stringResource(R.string.pref_paging_mode_description),
                )
            }
            if (viewState.isPagingMode) {
                add {
                    SwitchSetting(
                        title = stringResource(R.string.pref_animated_paging_title),
                        checked = viewState.isAnimatedPaging,
                        onCheckedChange = settingsViewModel::setIsAnimatedPaging,
                        description = stringResource(R.string.pref_animated_paging_description),
                    )
                }
            }
            add {
                SwitchSetting(
                    title = stringResource(R.string.justify_article_text),
                    checked = viewState.justifyText,
                    onCheckedChange = settingsViewModel::setJustifyText,
                    description = stringResource(R.string.justify_article_text_description),
                )
            }
        }

    Scaffold(
        modifier =
            modifier
                .nestedScroll(scrollBehavior.nestedScrollConnection)
                .windowInsetsPadding(
                    WindowInsets.navigationBars.only(WindowInsetsSides.Horizontal),
                ),
        contentWindowInsets = WindowInsets.statusBars,
        topBar = {
            SensibleTopAppBar(
                scrollBehavior = scrollBehavior,
                title = stringResource(R.string.settings_section_reader),
                navigationIcon = {
                    IconButton(onClick = onNavigateUp) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.go_back),
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            activityLauncher.startActivity(
                                openAdjacentIfSuitable = true,
                                intent = openGithubIssues(),
                            )
                        },
                    ) {
                        Icon(
                            Icons.Default.BugReport,
                            contentDescription = stringResource(R.string.send_bug_report),
                        )
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier =
                Modifier
                    .padding(padding)
                    .padding(horizontal = 16.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SettingsCardGroup(
                title = stringResource(R.string.reader_settings),
                *readerItems.toTypedArray(),
            )

            Spacer(modifier = Modifier.navigationBarsPadding())
        }
    }
}

// ─── Sub-screen: More Features ───────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsMoreFeaturesScreen(
    onNavigateUp: () -> Unit,
    settingsViewModel: SettingsViewModel,
    modifier: Modifier = Modifier,
) {
    val viewState by settingsViewModel.viewState.collectAsStateWithLifecycle()
    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()
    val activityLauncher: ActivityLauncher by LocalDI.current.instance()

    var pendingDeletedLanguagePairs by remember {
        mutableStateOf(emptySet<Pair<String, String>>())
    }
    val visibleDownloadedLanguagePairs =
        remember(viewState.translationModelPairs, pendingDeletedLanguagePairs) {
            viewState.translationModelPairs.filterNot { pair ->
                pair.sourceLanguage to pair.targetLanguage in pendingDeletedLanguagePairs
            }
        }

    val openaiItems: List<@Composable () -> Unit> =
        buildList {
            add {
                OpenAISection(
                    title = stringResource(R.string.summary_api_settings),
                    info = stringResource(R.string.summary_api_settings_info),
                    state = viewState.summaryAIState,
                    onEvent = settingsViewModel::onSummaryOpenAISettingsEvent,
                    section = OpenAISectionType.Summary,
                )
            }
            add {
                TranslationApiSection(
                    title = stringResource(R.string.translation_api_settings),
                    info = stringResource(R.string.translation_api_settings_info),
                    state = viewState.translationApiState,
                    onEvent = settingsViewModel::onTranslationApiSettingsEvent,
                    preferredTranslationLanguage = viewState.preferredTranslationLanguage,
                    onPreferredTranslationLanguageChange =
                        settingsViewModel::setPreferredTranslationLanguage,
                    onLocalTranslationContentSave = {
                        pendingDeletedLanguagePairs.forEach { (source, target) ->
                            settingsViewModel.deleteLanguagePair(source, target)
                        }
                        pendingDeletedLanguagePairs = emptySet()
                    },
                    onLocalTranslationContentDismiss = {
                        pendingDeletedLanguagePairs = emptySet()
                    },
                    localTranslationContent = {
                        if (viewState.canTranslate && visibleDownloadedLanguagePairs.isNotEmpty()) {
                            DownloadedModelsSection(
                                downloadedLanguagePairs = visibleDownloadedLanguagePairs,
                                onDeletePair = { source, target ->
                                    pendingDeletedLanguagePairs += source to target
                                },
                                onDeleteAll = {
                                    pendingDeletedLanguagePairs +=
                                        visibleDownloadedLanguagePairs.map { pair ->
                                            pair.sourceLanguage to pair.targetLanguage
                                        }
                                },
                            )
                        }
                    },
                )
            }
            if (viewState.canTranslate) {
                add {
                    SwitchSetting(
                        title = stringResource(R.string.translate_feed_cards_by_default),
                        checked = viewState.translateArticlePreviewsByDefault,
                        onCheckedChange = settingsViewModel::setTranslateArticlePreviewsByDefault,
                    )
                }
                add {
                    SwitchSetting(
                        title = stringResource(R.string.translate_articles_by_default),
                        checked = viewState.translateArticlesByDefault,
                        onCheckedChange = settingsViewModel::setTranslateArticlesByDefault,
                    )
                }
            }
        }

    Scaffold(
        modifier =
            modifier
                .nestedScroll(scrollBehavior.nestedScrollConnection)
                .windowInsetsPadding(
                    WindowInsets.navigationBars.only(WindowInsetsSides.Horizontal),
                ),
        contentWindowInsets = WindowInsets.statusBars,
        topBar = {
            SensibleTopAppBar(
                scrollBehavior = scrollBehavior,
                title = stringResource(R.string.settings_section_more_features),
                navigationIcon = {
                    IconButton(onClick = onNavigateUp) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.go_back),
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            activityLauncher.startActivity(
                                openAdjacentIfSuitable = true,
                                intent = openGithubIssues(),
                            )
                        },
                    ) {
                        Icon(
                            Icons.Default.BugReport,
                            contentDescription = stringResource(R.string.send_bug_report),
                        )
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier =
                Modifier
                    .padding(padding)
                    .padding(horizontal = 16.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SettingsCardGroup(
                title = stringResource(R.string.image_loading),
                {
                    SwitchSetting(
                        title = stringResource(id = R.string.only_on_wifi),
                        checked = viewState.loadImageOnlyOnWifi,
                        onCheckedChange = settingsViewModel::setLoadImageOnlyOnWifi,
                    )
                },
            )

            SettingsCardGroup(
                title = stringResource(R.string.text_to_speech),
                {
                    SwitchSetting(
                        title = stringResource(id = R.string.use_detect_language),
                        checked = viewState.useDetectLanguage,
                        onCheckedChange = settingsViewModel::setUseDetectLanguage,
                        description = stringResource(R.string.description_for_read_aloud),
                    )
                },
            )

            SettingsCardGroup(
                title = stringResource(R.string.openai_settings),
                *openaiItems.toTypedArray(),
            )

            Spacer(modifier = Modifier.navigationBarsPadding())
        }
    }
}

// ─── Sub-screen: Backup and Restore ──────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsBackupScreen(
    onNavigateUp: () -> Unit,
    onStartActivity: (Intent) -> Unit,
    onExportFeeds: () -> Unit,
    onExportSavedArticles: () -> Unit,
    onImportFeeds: () -> Unit,
    onImportSavedArticles: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()
    val activityLauncher: ActivityLauncher by LocalDI.current.instance()

    Scaffold(
        modifier =
            modifier
                .nestedScroll(scrollBehavior.nestedScrollConnection)
                .windowInsetsPadding(
                    WindowInsets.navigationBars.only(WindowInsetsSides.Horizontal),
                ),
        contentWindowInsets = WindowInsets.statusBars,
        topBar = {
            SensibleTopAppBar(
                scrollBehavior = scrollBehavior,
                title = stringResource(R.string.settings_section_backup),
                navigationIcon = {
                    IconButton(onClick = onNavigateUp) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.go_back),
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            activityLauncher.startActivity(
                                openAdjacentIfSuitable = true,
                                intent = openGithubIssues(),
                            )
                        },
                    ) {
                        Icon(
                            Icons.Default.BugReport,
                            contentDescription = stringResource(R.string.send_bug_report),
                        )
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier =
                Modifier
                    .padding(padding)
                    .padding(horizontal = 16.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SettingsCardGroup(
                title = stringResource(R.string.settings_subsection_backup),
                {
                    ActionSetting(
                        title = stringResource(R.string.export_feeds_to_opml),
                        onClick = onExportFeeds,
                    )
                },
                {
                    ActionSetting(
                        title = stringResource(R.string.export_saved_articles),
                        onClick = onExportSavedArticles,
                    )
                },
            )

            SettingsCardGroup(
                title = stringResource(R.string.settings_subsection_restore),
                {
                    ActionSetting(
                        title = stringResource(R.string.import_feeds_from_opml),
                        onClick = onImportFeeds,
                    )
                },
                {
                    ActionSetting(
                        title = stringResource(R.string.import_saved_articles),
                        onClick = onImportSavedArticles,
                    )
                },
            )

            Spacer(modifier = Modifier.navigationBarsPadding())
        }
    }
}

// ─── Shared helper composables ───────────────────────────────────────────────

@Composable
fun SettingsGroup(
    @StringRes title: Int,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    GroupTitle(modifier = modifier) { innerModifier ->
        Text(stringResource(id = title), modifier = innerModifier)
    }
    content()
}

@Composable
fun GroupTitle(
    modifier: Modifier = Modifier,
    startingSpace: Boolean = true,
    height: Dp = 24.dp,
    title: @Composable (Modifier) -> Unit,
) {
    val dimens = LocalDimens.current
    Row(
        modifier = modifier.width(dimens.maxContentWidth),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (startingSpace) {
            Box(modifier = Modifier.width(64.dp).height(height))
        }
        Box(
            modifier = Modifier.height(height),
            contentAlignment = Alignment.CenterStart,
        ) {
            ProvideTextStyle(
                value =
                    MaterialTheme.typography.labelMedium.merge(
                        TextStyle(color = MaterialTheme.colorScheme.primary),
                    ),
            ) {
                title(Modifier.semantics { heading() })
            }
        }
    }
}

@Composable
fun ActionSetting(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: @Composable () -> Unit = {},
) {
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .clickable { onClick() }
                .padding(horizontal = 20.dp)
                .semantics { role = Role.Button },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.size(64.dp),
            contentAlignment = Alignment.Center,
        ) {
            CompositionLocalProvider(LocalContentAlpha provides ContentAlpha.medium) {
                icon()
            }
        }
        TitleAndSubtitle(
            title = {
                Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis)
            },
        )
    }
}

@Composable
fun ExternalSetting(
    currentValue: String,
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: @Composable () -> Unit = {},
) {
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .clickable { onClick() }
                .padding(horizontal = 20.dp)
                .semantics { role = Role.Button },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.size(64.dp),
            contentAlignment = Alignment.Center,
        ) {
            CompositionLocalProvider(LocalContentAlpha provides ContentAlpha.medium) {
                icon()
            }
        }
        TitleAndSubtitle(
            title = {
                Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis)
            },
            subtitle =
                if (currentValue.isBlank()) {
                    null
                } else {
                    {
                        Text(
                            currentValue,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                },
        )
    }
}

@Composable
fun <T> MenuSetting(
    title: String,
    currentValue: T,
    values: ImmutableHolder<List<T>>,
    onSelection: (T) -> Unit,
    modifier: Modifier = Modifier,
    icon: (@Composable () -> Unit)? = {},
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val closeMenuText = stringResource(id = R.string.close_menu)
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .clickable { expanded = !expanded }
                .padding(horizontal = 20.dp)
                .semantics { role = Role.Button },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Box(
                modifier = Modifier.size(64.dp),
                contentAlignment = Alignment.Center,
            ) {
                CompositionLocalProvider(LocalContentAlpha provides ContentAlpha.medium) {
                    icon()
                }
            }
        }
        TitleAndSubtitle(
            title = {
                Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis)
            },
            subtitle = {
                Text(
                    currentValue.toString(),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            },
        )
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            shape = MaterialTheme.shapes.large,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.onKeyEventLikeEscape { expanded = false },
        ) {
            DropdownMenuItem(
                onClick = { expanded = false },
                text = {},
                modifier =
                    Modifier
                        .height(0.dp)
                        .safeSemantics {
                            contentDescription = closeMenuText
                            role = Role.Button
                        },
            )
            for (value in values.item) {
                DropdownMenuItem(
                    onClick = {
                        expanded = false
                        onSelection(value)
                    },
                    text = {
                        val style =
                            if (value == currentValue) {
                                MaterialTheme.typography.bodyLarge.merge(
                                    TextStyle(
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.secondary,
                                    ),
                                )
                            } else {
                                MaterialTheme.typography.bodyLarge
                            }
                        Text(
                            value.toString(),
                            style = style,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                )
            }
        }
    }
}

@Composable
fun ListDialogSetting(
    title: String,
    dialogTitle: @Composable () -> Unit,
    currentValue: ImmutableHolder<List<String>>,
    onAddItem: (String) -> Unit,
    onRemoveItem: (String) -> Unit,
    modifier: Modifier = Modifier,
    showToggle: Boolean = false,
    toggleValue: Boolean = false,
    toggleLabel: String = "",
    icon: @Composable () -> Unit = {},
    onToggleChange: (Boolean) -> Unit = {},
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .clickable { expanded = !expanded }
                .padding(horizontal = 20.dp)
                .semantics { role = Role.Button },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.size(64.dp),
            contentAlignment = Alignment.Center,
        ) {
            CompositionLocalProvider(LocalContentAlpha provides ContentAlpha.medium) {
                icon()
            }
        }
        TitleAndSubtitle(
            title = { Text(title) },
            subtitle =
                if (currentValue.item.isEmpty()) {
                    null
                } else {
                    {
                        Text(
                            text = currentValue.item.joinToString(" ", limit = 5),
                            overflow = TextOverflow.Ellipsis,
                            maxLines = 1,
                        )
                    }
                },
        )
        if (expanded) {
            EditableListDialog(
                title = dialogTitle,
                items = currentValue,
                showToggle = showToggle,
                toggleValue = toggleValue,
                toggleLabel = toggleLabel,
                onDismiss = { expanded = false },
                onRemoveItem = onRemoveItem,
                onAddItem = onAddItem,
                onToggleChange = onToggleChange,
            )
        }
    }
}

@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun NotificationsSetting(
    items: ImmutableHolder<List<UIFeedSettings>>,
    onToggleItem: (Long, Boolean) -> Unit,
    modifier: Modifier = Modifier,
    icon: @Composable () -> Unit = {},
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val notificationsPermissionState =
        rememberApiPermissionState(
            permission = "android.permission.POST_NOTIFICATIONS",
            minimumApiLevel = 33,
        ) { value -> expanded = value }

    val shouldShowExplanationForPermission by remember {
        derivedStateOf { notificationsPermissionState.status.shouldShowRationale }
    }
    val permissionDenied by remember {
        derivedStateOf { notificationsPermissionState.status is PermissionStatus.Denied }
    }
    var permissionDismissed by rememberSaveable { mutableStateOf(true) }

    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .clickable {
                    when (notificationsPermissionState.status) {
                        is PermissionStatus.Denied -> {
                            if (notificationsPermissionState.status.shouldShowRationale) {
                                permissionDismissed = false
                            } else {
                                notificationsPermissionState.launchPermissionRequest()
                            }
                        }

                        PermissionStatus.Granted -> {
                            expanded = true
                        }
                    }
                }.padding(horizontal = 20.dp)
                .semantics { role = Role.Button },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.size(64.dp),
            contentAlignment = Alignment.Center,
        ) {
            CompositionLocalProvider(LocalContentAlpha provides ContentAlpha.medium) {
                icon()
            }
        }
        TitleAndSubtitle(
            title = { Text(stringResource(id = R.string.notify_for_new_items)) },
            subtitle =
                if (permissionDenied) {
                    { Text(stringResource(R.string.explanation_permission_notifications)) }
                } else if (items.item.count { it.notify } == 0) {
                    null
                } else {
                    {
                        Text(
                            text =
                                items.item
                                    .asSequence()
                                    .filter { it.notify }
                                    .joinToString(", ", limit = 3, truncated = "…") { it.title },
                            overflow = TextOverflow.Ellipsis,
                            maxLines = 1,
                        )
                    }
                },
        )
        if (shouldShowExplanationForPermission && !permissionDismissed) {
            ExplainPermissionDialog(
                explanation = R.string.explanation_permission_notifications,
                onDismiss = { permissionDismissed = true },
            ) {
                notificationsPermissionState.launchPermissionRequest()
            }
        } else if (expanded && permissionDismissed) {
            FeedNotificationsDialog(
                title = {
                    Text(
                        stringResource(R.string.notify_for_new_items),
                        style = MaterialTheme.typography.titleLarge,
                    )
                },
                onToggleItem = onToggleItem,
                items = items,
                onDismiss = { expanded = false },
            )
        }
    }
}

@Composable
fun SwitchSetting(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    description: String? = null,
    icon: @Composable (() -> Unit)? = {},
    enabled: Boolean = true,
) {
    val onString = stringResource(R.string.on)
    val offString = stringResource(R.string.off)
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .clickable(enabled = enabled, onClick = { onCheckedChange(!checked) })
                .padding(horizontal = 20.dp)
                .heightIn(min = 64.dp)
                .safeSemantics(mergeDescendants = true) {
                    stateDescription =
                        when (checked) {
                            true -> onString
                            else -> offString
                        }
                    role = Role.Switch
                },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Box(
                modifier = Modifier.size(64.dp),
                contentAlignment = Alignment.Center,
            ) {
                CompositionLocalProvider(LocalContentAlpha provides ContentAlpha.medium) {
                    icon()
                }
            }
        }
        TitleAndSubtitle(
            title = { Text(title) },
            subtitle = description?.let { { Text(it) } },
        )
        Spacer(modifier = Modifier.width(8.dp))
        SwitchExpressive(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.clearAndSetSemantics { },
            enabled = enabled,
        )
    }
}

@Composable
fun RadioButtonSetting(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: (@Composable () -> Unit)? = {},
    minHeight: Dp = 64.dp,
) {
    val stateLabel =
        if (selected) {
            stringResource(androidx.compose.ui.R.string.selected)
        } else {
            stringResource(androidx.compose.ui.R.string.not_selected)
        }
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .clickable { onClick() }
                .padding(horizontal = 20.dp)
                .heightIn(min = minHeight)
                .safeSemantics(mergeDescendants = true) {
                    role = Role.RadioButton
                    stateDescription = stateLabel
                },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Box(
                modifier = Modifier.size(64.dp),
                contentAlignment = Alignment.Center,
            ) {
                CompositionLocalProvider(LocalContentAlpha provides ContentAlpha.medium) {
                    icon()
                }
            }
        }

        TitleAndSubtitle(
            title = {
                Text(title)
            },
        )

        Spacer(modifier = Modifier.width(8.dp))

        RadioButton(
            selected = selected,
            onClick = onClick,
            modifier = Modifier.clearAndSetSemantics { },
        )
    }
}

@Composable
fun RowScope.TitleAndSubtitle(
    title: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: (@Composable () -> Unit)? = null,
) {
    Column(
        modifier = modifier.weight(1f),
        verticalArrangement = Arrangement.Center,
    ) {
        ProvideTextStyle(value = MaterialTheme.typography.titleMedium) { title() }
        if (subtitle != null) {
            Spacer(modifier = Modifier.size(2.dp))
            ProvideTextStyle(value = MaterialTheme.typography.bodyMedium) { subtitle() }
        }
    }
}

// ─── Option data classes ─────────────────────────────────────────────────────

@Composable
fun ThemeOptions.asThemeOption() = ThemeOption(currentTheme = this, name = stringResource(id = stringId))

@Immutable
data class ThemeOption(
    val currentTheme: ThemeOptions,
    val name: String,
) {
    override fun toString() = name
}

@Composable
fun DarkThemePreferences.asDarkThemeOption() = DarkThemeOption(darkThemePreferences = this, name = stringResource(id = stringId))

@Immutable
data class DarkThemeOption(
    val darkThemePreferences: DarkThemePreferences,
    val name: String,
) {
    override fun toString() = name
}

@Composable
fun SortingOptions.asSortOption() = SortOption(currentSorting = this, name = stringResource(id = stringId))

@Immutable
data class SortOption(
    val currentSorting: SortingOptions,
    val name: String,
) {
    override fun toString() = name
}

@Immutable
data class FeedItemStyleOption(
    val feedItemStyle: FeedItemStyle,
    val name: String,
) {
    override fun toString() = name
}

@Immutable
data class SwipeAsReadOption(
    val swipeAsRead: SwipeAsRead,
    val name: String,
) {
    override fun toString() = name
}

@Immutable
data class SyncFreqOption(
    val syncFrequency: SyncFrequency,
    val name: String,
) {
    override fun toString() = name
}

@Composable
fun SyncFrequency.asSyncFreqOption() = SyncFreqOption(syncFrequency = this, name = stringResource(id = stringId))

@Immutable
data class ItemOpenerOption(
    val itemOpener: ItemOpener,
    val name: String,
) {
    override fun toString() = name
}

@Composable
fun ItemOpener.asItemOpenerOption() = ItemOpenerOption(itemOpener = this, name = stringResource(id = stringId))

@Immutable
data class LinkOpenerOption(
    val linkOpener: LinkOpener,
    val name: String,
) {
    override fun toString() = name
}

@Composable
fun LinkOpener.asLinkOpenerOption() = LinkOpenerOption(linkOpener = this, name = stringResource(id = stringId))

@Composable
fun FeedItemStyle.asFeedItemStyleOption() = FeedItemStyleOption(feedItemStyle = this, name = stringResource(id = stringId))

@Composable
fun SwipeAsRead.asSwipeAsReadOption() = SwipeAsReadOption(swipeAsRead = this, name = stringResource(id = stringId))

// ─── DownloadedModelsSection ─────────────────────────────────────────────────

@Composable
private fun DownloadedModelsSection(
    downloadedLanguagePairs: List<LanguagePairInfo>,
    onDeletePair: (source: String, target: String) -> Unit,
    onDeleteAll: () -> Unit,
) {
    var deleteConfirmPair by remember { mutableStateOf<LanguagePairInfo?>(null) }
    var showDeleteAllConfirm by remember { mutableStateOf(false) }

    if (deleteConfirmPair != null) {
        AlertDialog(
            onDismissRequest = { deleteConfirmPair = null },
            title = { Text(stringResource(R.string.delete_model_pair)) },
            text = {
                val pair = deleteConfirmPair!!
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
                    onDeletePair(
                        deleteConfirmPair!!.sourceLanguage,
                        deleteConfirmPair!!.targetLanguage,
                    )
                    deleteConfirmPair = null
                }) { Text(stringResource(R.string.delete_model_pair)) }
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
                }) { Text(stringResource(R.string.delete_model_pair)) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteAllConfirm = false }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            stringResource(R.string.downloaded_translation_models),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(top = 8.dp, bottom = 4.dp),
        )
        Text(
            stringResource(R.string.downloaded_translation_models_desc),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(8.dp))
        for (pair in downloadedLanguagePairs) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "${languageDisplayName(pair.sourceLanguage)} → ${languageDisplayName(pair.targetLanguage)}",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Text(
                        formatFileSize(pair.sizeBytes),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = { deleteConfirmPair = pair }) {
                    Icon(
                        Icons.Outlined.Delete,
                        contentDescription = stringResource(R.string.delete_model_pair),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        if (downloadedLanguagePairs.size > 1) {
            val totalSize = downloadedLanguagePairs.sumOf { it.sizeBytes }
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        stringResource(R.string.delete_all_models),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Text(
                        formatFileSize(totalSize),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = { showDeleteAllConfirm = true }) {
                    Icon(
                        Icons.Outlined.Delete,
                        contentDescription = stringResource(R.string.delete_all_models),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
