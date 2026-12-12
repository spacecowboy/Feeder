package com.nononsenseapps.feeder.ui.compose.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.ContentAlpha
import androidx.compose.material.LocalContentAlpha
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Article
import androidx.compose.material.icons.automirrored.rounded.List
import androidx.compose.material.icons.automirrored.rounded.ListAlt
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.automirrored.rounded.TextSnippet
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.UnfoldMore
import androidx.compose.material.icons.rounded.Api
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DevicesOther
import androidx.compose.material.icons.rounded.FilterAlt
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PermMedia
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material.icons.rounded.Swipe
import androidx.compose.material.icons.rounded.SwipeVertical
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.TextFormat
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Devices.NEXUS_5
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.nononsenseapps.feeder.R
import com.nononsenseapps.feeder.archmodel.DarkThemePreferences
import com.nononsenseapps.feeder.archmodel.FeedItemStyle
import com.nononsenseapps.feeder.archmodel.ItemOpener
import com.nononsenseapps.feeder.archmodel.LinkOpener
import com.nononsenseapps.feeder.archmodel.SortingOptions
import com.nononsenseapps.feeder.archmodel.SwipeAsRead
import com.nononsenseapps.feeder.archmodel.SyncFrequency
import com.nononsenseapps.feeder.archmodel.ThemeOptions
import com.nononsenseapps.feeder.ui.compose.settings.SettingsViewState
import com.nononsenseapps.feeder.ui.compose.settings.asDarkThemeOption
import com.nononsenseapps.feeder.ui.compose.settings.asFeedItemStyleOption
import com.nononsenseapps.feeder.ui.compose.settings.asItemOpenerOption
import com.nononsenseapps.feeder.ui.compose.settings.asLinkOpenerOption
import com.nononsenseapps.feeder.ui.compose.settings.asSortOption
import com.nononsenseapps.feeder.ui.compose.settings.asSwipeAsReadOption
import com.nononsenseapps.feeder.ui.compose.settings.asSyncFreqOption
import com.nononsenseapps.feeder.ui.compose.settings.asThemeOption
import com.nononsenseapps.feeder.ui.compose.utils.WithAllPreviewProviders
import androidx.compose.ui.res.stringResource

enum class SettingsSectionId {
    Theme, ArticleList, Reader, TextFont, Summary, Translation, Filters, BackgroundSync, Notifications, StorageMedia, DeviceSync
}

@Composable
fun RoundedSettingsSection(
    title: String? = null,
    description: String? = null,
    content: @Composable () -> Unit,
) {
    Column(
        modifier = Modifier,
    ) {
        if (title != null) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(start = 16.dp, bottom = 8.dp),
            )
        }
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.secondaryContainer,
            modifier = Modifier.fillMaxWidth(),
        ) {
            CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSecondaryContainer) {
                Column(modifier = Modifier.padding(16.dp)) {
                    content()
                }
            }
        }
        if (description?.isNotBlank() == true) {
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp),
            )
        }
    }
}

@Composable
fun RoundedSettingsSection(
    title: String? = null,
    items: List<SectionItem>,
    onItemClick: (SectionItemClick) -> Unit,
    description: String? = null,
    selectedSectionId: SettingsSectionId? = null,
    viewState: SettingsViewState? = null,
    onChoiceSelected: (SettingKey, Any) -> Unit = { _, _ -> },
    onTextValueSelected: (SettingKey, String) -> Unit = { _, _ -> },
    showOnlyBergamotLanguages: Boolean = true,
) {
    Column(
        modifier = Modifier,
    ) {
        if (title != null) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(start = 16.dp, bottom = 8.dp),
            )
        }
        Surface(
            shape = RoundedCornerShape(12.dp),
//            color = MaterialTheme.colorScheme.surfaceContainerHighest,
            color = MaterialTheme.colorScheme.secondaryContainer,
            modifier = Modifier.fillMaxWidth(),
        ) {
            CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSecondaryContainer) {
                Column {
                    items.forEachIndexed { index, item ->
                        SectionRow(
                            item = item,
                            onItemClick = onItemClick,
                            selectedSectionId = selectedSectionId,
                            viewState = viewState,
                            onChoiceSelected = onChoiceSelected,
                            onTextValueSelected = onTextValueSelected,
                            showOnlyBergamotLanguages = showOnlyBergamotLanguages,
                        )
                        if (index != items.lastIndex) {
                            HorizontalDivider(
                                thickness = 1.dp,
                                color = MaterialTheme.colorScheme.surface,
                            )
                        }
                    }
                }
            }
        }
        if (description?.isNotBlank() == true) {
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp),
            )
        }
    }
}

@Composable
fun SectionRow(
    item: SectionItem,
    selectedSectionId: SettingsSectionId?,
    onItemClick: (SectionItemClick) -> Unit,
    viewState: SettingsViewState? = null,
    onChoiceSelected: (SettingKey, Any) -> Unit = { _, _ -> },
    onTextValueSelected: (SettingKey, String) -> Unit = { _, _ -> },
    showOnlyBergamotLanguages: Boolean = true,
) {
    val isSelected = when (item) {
        is SectionItem.SubSection -> item.sectionId == selectedSectionId
        else -> false
    }
    val enabled =
        when (item) {
            is SectionItem.MultipleChoiceItem -> item.enabled
            is SectionItem.SubSection -> true
            is SectionItem.SwitchItem -> item.enabled
            is SectionItem.ActionItem -> item.enabled
            is SectionItem.TextEntryItem -> item.enabled
        }

    val menuKey = when (item) {
        is SectionItem.MultipleChoiceItem -> item.key?.name
        is SectionItem.TextEntryItem -> item.key?.name
        else -> null
    }
    var menuExpanded by rememberSaveable(menuKey, item::class.simpleName) { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable(
                        enabled = enabled,
                        onClick = {
                            when (item) {
                                is SectionItem.MultipleChoiceItem -> if (item.key != null) menuExpanded = true else onItemClick(item.onClick())
                                is SectionItem.SubSection -> onItemClick(item.onClick())
                                is SectionItem.SwitchItem -> onItemClick(item.onClick(!item.value))
                                is SectionItem.ActionItem -> onItemClick(item.onClick())
                                is SectionItem.TextEntryItem -> if (item.key != null) menuExpanded = true else onItemClick(item.onClick())
                            }
                        },
                    )
                    .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (item.icon != null) {
                item.icon?.let {
                    Icon(
                        it,
                        contentDescription = null,
                        modifier = Modifier.size(24.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                }
            } else {
                Spacer(Modifier.width(32.dp))
            }

            when (item) {
                is SectionItem.MultipleChoiceItem -> MultipleChoice(item)
                is SectionItem.SubSection -> SubSection(item, isSelected)
                is SectionItem.SwitchItem -> SwitchItem(item) { value ->
                    onItemClick(item.onClick(value))
                }
                is SectionItem.ActionItem -> ActionItemRow(item)
                is SectionItem.TextEntryItem -> TextEntryRow(item)
            }
        }

        if (viewState != null && item is SectionItem.MultipleChoiceItem && item.key != null) {
            ChoiceDropdownMenu(
                expanded = menuExpanded,
                key = item.key,
                viewState = viewState,
                showOnlyBergamotLanguages = showOnlyBergamotLanguages,
                onDismissRequest = { menuExpanded = false },
                onSelect = { value ->
                    onChoiceSelected(item.key, value)
                    menuExpanded = false
                },
            )
        }

        if (viewState != null && item is SectionItem.TextEntryItem && item.key != null) {
            TextEntryDialog(
                expanded = menuExpanded,
                item = item,
                viewState = viewState,
                onDismissRequest = { menuExpanded = false },
                onConfirm = { value ->
                    onTextValueSelected(item.key, value)
                    menuExpanded = false
                },
            )
        }
    }
}

@Composable
fun RowScope.SubSection(item: SectionItem.SubSection, isSelected: Boolean) {
    // TODO keep selected color? Or change whole row?
    val color = if (isSelected) MaterialTheme.colorScheme.primary else LocalContentColor.current
    Text(item.title, modifier = Modifier.weight(1f), color = color)
    item.value?.let {
        Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 8.dp))
        Spacer(Modifier.width(8.dp))
    }
    Icon(Icons.Default.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
fun RowScope.MultipleChoice(item: SectionItem.MultipleChoiceItem) {
    Column(modifier = Modifier.weight(1f).padding(vertical = 4.dp)) {
        Text(item.title)
        if (item.description != null) {
            Text(item.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
    item.value?.let {
        Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 8.dp))
        Spacer(Modifier.width(8.dp))
    }
    Icon(Icons.Default.UnfoldMore, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
fun RowScope.SwitchItem(item: SectionItem.SwitchItem, onCheckedChange: (Boolean) -> Unit) {
    Column(modifier = Modifier.weight(1f).padding(vertical = 4.dp)) {
        Text(item.title)
        if (item.description != null) {
            Text(item.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
    SwitchExpressive(item.value, onCheckedChange, enabled = item.enabled)
}

@Composable
fun RowScope.ActionItemRow(item: SectionItem.ActionItem) {
    Column(modifier = Modifier.weight(1f).padding(vertical = 4.dp)) {
        Text(item.title)
        if (item.description != null) {
            Text(item.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
    item.value?.let {
        Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 8.dp))
        Spacer(Modifier.width(8.dp))
    }
    Icon(Icons.Default.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
fun RowScope.TextEntryRow(item: SectionItem.TextEntryItem) {
    Column(modifier = Modifier.weight(1f).padding(vertical = 4.dp)) {
        Text(item.title)
        if (item.description != null) {
            Text(item.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
    item.value?.let {
        Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 8.dp))
        Spacer(Modifier.width(8.dp))
    }
//    Icon(Icons.Default.TextFields, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun TextEntryDialog(
    expanded: Boolean,
    item: SectionItem.TextEntryItem,
    viewState: SettingsViewState,
    onDismissRequest: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    if (!expanded) return

    val initialValue =
        when (item.key) {
            SettingKey.SummaryApiKey -> viewState.summaryAIState.settings.key
            SettingKey.SummaryModelId -> viewState.summaryAIState.settings.modelId
            SettingKey.SummaryTimeoutSeconds -> viewState.summaryAIState.settings.timeoutSeconds.toString()
            SettingKey.SummaryBaseUrl -> viewState.summaryAIState.settings.baseUrl
            SettingKey.SummaryAzureDeploymentId -> viewState.summaryAIState.settings.azureDeploymentId
            SettingKey.SummaryAzureApiVersion -> viewState.summaryAIState.settings.azureApiVersion
            SettingKey.TranslationApiKey -> viewState.translationApiState.settings.key
            SettingKey.TranslationTimeoutSeconds -> viewState.translationApiState.settings.timeoutSeconds.toString()
            else -> item.value.orEmpty()
        }

    var text by remember(item.key, initialValue) { mutableStateOf(initialValue) }
    val validationError =
        when (item.key) {
            SettingKey.SummaryTimeoutSeconds, SettingKey.TranslationTimeoutSeconds -> {
                val v = text.trim().toIntOrNull()
                if (v == null || v !in 30..600) "Enter a value between 30 and 600" else null
            }
            SettingKey.SummaryBaseUrl -> {
                val v = text.trim()
                if (v.isNotEmpty() && !v.startsWith("http://") && !v.startsWith("https://")) "URL must start with http:// or https://" else null
            }
            else -> null
        }

    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = { Text(item.title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                item.description?.let {
                    Text(it, style = MaterialTheme.typography.bodyMedium)
                }
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = item.singleLine,
                    placeholder = item.placeholder?.let { ph -> { Text(ph) } },
                    keyboardOptions = KeyboardOptions(keyboardType = item.keyboardType),
                    isError = validationError != null,
                    supportingText = validationError?.let { err -> { Text(err) } },
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(text) },
                enabled = validationError == null,
            ) {
                Text(stringResource(android.R.string.ok))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismissRequest) {
                Text(stringResource(android.R.string.cancel))
            }
        },
    )
}


private data class ChoiceOption<T : Any>(
    val value: T,
    val label: String,
)

@Composable
private fun ChoiceDropdownMenu(
    expanded: Boolean,
    key: SettingKey,
    viewState: SettingsViewState,
    showOnlyBergamotLanguages: Boolean,
    onDismissRequest: () -> Unit,
    onSelect: (Any) -> Unit,
) {
    val options: List<ChoiceOption<out Any>> =
        when (key) {
            SettingKey.Theme -> ThemeOptions.entries.map { ChoiceOption(it, it.asThemeOption().name) }
            SettingKey.DarkThemePreference -> DarkThemePreferences.entries.map { ChoiceOption(it, it.asDarkThemeOption().name) }
            SettingKey.Sort -> SortingOptions.entries.map { ChoiceOption(it, it.asSortOption().name) }
            SettingKey.FeedItemStyle -> FeedItemStyle.entries.map { ChoiceOption(it, it.asFeedItemStyleOption().name) }
            SettingKey.MaxLines -> listOf(1, 2, 3, 4, 5, 6, 7, 8, 9, 10).map { ChoiceOption(it, it.toString()) }
            SettingKey.SwipeAsRead -> SwipeAsRead.entries.map { ChoiceOption(it, it.asSwipeAsReadOption().name) }
            SettingKey.ItemOpener ->
                listOf(ItemOpener.READER, ItemOpener.CUSTOM_TAB, ItemOpener.DEFAULT_BROWSER)
                    .map { ChoiceOption(it, it.asItemOpenerOption().name) }
            SettingKey.LinkOpener ->
                listOf(LinkOpener.CUSTOM_TAB, LinkOpener.DEFAULT_BROWSER)
                    .map { ChoiceOption(it, it.asLinkOpenerOption().name) }
            SettingKey.SyncFrequency -> SyncFrequency.entries.map { ChoiceOption(it, it.asSyncFreqOption().name) }
            SettingKey.MaxItemsPerFeed -> listOf(25, 50, 100, 200, 500, 1000).map { ChoiceOption(it, it.toString()) }
            SettingKey.TranslationProvider ->
                com.nononsenseapps.feeder.ui.compose.settings.AIProviderPreset.availableFor(com.nononsenseapps.feeder.ui.compose.settings.OpenAISectionType.Translation)
                    .map { ChoiceOption(it, stringResource(it.titleRes)) }
            SettingKey.PreferredTranslationLanguage -> {
                val provider = com.nononsenseapps.feeder.ui.compose.settings.AIProviderPreset.fromSettings(viewState.translationApiState.settings)
                val options =
                    com.nononsenseapps.feeder.ui.compose.settings.translationLanguageOptions(
                        provider = provider,
                        showOnlyBergamotLanguages = provider == com.nononsenseapps.feeder.ui.compose.settings.AIProviderPreset.LOCAL_TRANSLATION && showOnlyBergamotLanguages,
                    )
                options.map { ChoiceOption(it.code, it.label) }
            }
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
            SettingKey.TranslationProvider -> com.nononsenseapps.feeder.ui.compose.settings.AIProviderPreset.fromSettings(viewState.translationApiState.settings)
            SettingKey.PreferredTranslationLanguage -> viewState.preferredTranslationLanguage
            else -> null
        }

    DropdownMenu(expanded = expanded, onDismissRequest = onDismissRequest) {
        options.forEach { option ->
            val selected = option.value == selectedValue
            DropdownMenuItem(
                text = {
                    Text(
                        text = option.label,
                        fontWeight = if (selected) FontWeight.SemiBold else null,
                    )
                },
                onClick = { onSelect(option.value) },
            )
        }
    }
}


enum class SettingKey {
    Theme,
    DarkThemePreference,
    DynamicTheme,
    Sort,
    ShowFab,
    OpenDrawerOnFab,
    FeedItemStyle,
    MaxLines,
    ShowOnlyTitle,
    SwipeAsRead,
    MarkAsReadOnScroll,
    ShowThumbnails,
    ShowReadingTime,
    ShowTitleUnreadCount,
    ForceSingleColumn,
    ItemOpener,
    LinkOpener,
    OpenAdjacent,
    UseInAppAudioPlayer,
    IsPagingMode,
    IsAnimatedPaging,
    JustifyText,
    UseDetectLanguage,
    SyncFrequency,
    SyncOnResume,
    SyncOnlyOnWifi,
    SyncOnlyWhenCharging,
    MaxItemsPerFeed,
    BatteryOptimization,
    OpenDeviceSync,
    LoadImageOnlyOnWifi,
    BlockList,
    ApplyBlocklistToSummaries,
    ApplyBlocklistToLinks,
    OpenTextSettings,
    Font,
    TranslateArticlePreviewsByDefault,
    TranslateArticlesByDefault,
    PreferredTranslationLanguage,
    SummaryEnabled,
    SummaryApiKey,
    SummaryModelId,
    SummaryTimeoutSeconds,
    SummaryBaseUrl,
    SummaryAzureDeploymentId,
    SummaryAzureApiVersion,
    TranslationProvider,
    PreferredTranslationLanguageShowOnlyBergamot,
    TranslationApiKey,
    TranslationTimeoutSeconds,
}

sealed class SectionItem {
    abstract val icon: ImageVector?

    data class SubSection(
        override val icon: ImageVector?,
        val title: String,
        val sectionId: SettingsSectionId,
        val value: String? = null,
    ) : SectionItem() {
        fun onClick() = SectionItemClick.SubSectionClicked(sectionId)
    }

    data class SwitchItem(
        override val icon: ImageVector?,
        val title: String,
        val value: Boolean,
        val key: SettingKey? = null,
        val enabled: Boolean = true,
        val description: String? = null,
    ) : SectionItem() {
        fun onClick(newValue: Boolean) = SectionItemClick.SwitchItemClicked(key = key, newValue = newValue)
    }

    data class MultipleChoiceItem(
        override val icon: ImageVector?,
        val title: String,
        val value: String? = null,
        val key: SettingKey? = null,
        val enabled: Boolean = true,
        val description: String? = null,
    ) : SectionItem() {
        fun onClick() = SectionItemClick.ChoiceItemClicked(key = key)
    }

    data class ActionItem(
        override val icon: ImageVector?,
        val title: String,
        val value: String? = null,
        val key: SettingKey? = null,
        val enabled: Boolean = true,
        val description: String? = null,
    ) : SectionItem() {
        fun onClick() = SectionItemClick.ActionItemClicked(key = key)
    }

    data class TextEntryItem(
        override val icon: ImageVector?,
        val title: String,
        val value: String? = null,
        val key: SettingKey? = null,
        val enabled: Boolean = true,
        val description: String? = null,
        val placeholder: String? = null,
        val keyboardType: KeyboardType = KeyboardType.Text,
        val singleLine: Boolean = true,
    ) : SectionItem() {
        fun onClick() = SectionItemClick.TextEntryItemClicked(key = key)
    }
}

sealed class SectionItemClick {
    data class SubSectionClicked(
        val sectionId: SettingsSectionId,
    ) : SectionItemClick()

    data class SwitchItemClicked(
        val key: SettingKey?,
        val newValue: Boolean,
    ) : SectionItemClick()

    data class ChoiceItemClicked(
        val key: SettingKey?,
    ) : SectionItemClick()

    data class ActionItemClicked(
        val key: SettingKey?,
    ) : SectionItemClick()

    data class TextEntryItemClicked(
        val key: SettingKey?,
    ) : SectionItemClick()
}

@Composable
fun SettingsSectionsPane(
    selectedSectionId: SettingsSectionId? = null,
    onItemClick: (SectionItemClick) -> Unit,
    modifier: Modifier = Modifier,
    currentTheme: String? = null,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = modifier,
    ) {
        RoundedSettingsSection(
            title = stringResource(R.string.theme),
            items = listOf(
                SectionItem.SubSection(
                    icon = Icons.Rounded.Palette,
                    title = stringResource(R.string.theme),
                    sectionId = SettingsSectionId.Theme,
                    value = currentTheme,
                ),
                SectionItem.SubSection(
                    icon = Icons.AutoMirrored.Rounded.List,
                    title = stringResource(R.string.article_list_settings),
                    sectionId = SettingsSectionId.ArticleList,
                ),
                SectionItem.SubSection(
                    icon = Icons.AutoMirrored.Rounded.Article,
                    title = stringResource(R.string.reader_settings),
                    sectionId = SettingsSectionId.Reader,
                ),
                SectionItem.SubSection(
                    icon = Icons.Rounded.TextFormat,
                    title = stringResource(R.string.text_settings),
                    sectionId = SettingsSectionId.TextFont,
                ),
            ),
            selectedSectionId = selectedSectionId,
            onItemClick = onItemClick,
        )

        RoundedSettingsSection(
            title = stringResource(R.string.synchronization),
            items = listOf(
                SectionItem.SubSection(
                    icon = Icons.Rounded.Sync,
                    title = stringResource(R.string.synchronization),
                    sectionId = SettingsSectionId.BackgroundSync,
                ),
                SectionItem.SubSection(
                    icon = Icons.Rounded.Notifications,
                    title = stringResource(R.string.notify_for_new_items),
                    sectionId = SettingsSectionId.Notifications,
                ),
                SectionItem.SubSection(
                    icon = Icons.Rounded.PermMedia,
                    title = stringResource(R.string.image_loading),
                    sectionId = SettingsSectionId.StorageMedia,
                ),
                SectionItem.SubSection(
                    icon = Icons.Rounded.DevicesOther,
                    title = stringResource(R.string.device_sync),
                    sectionId = SettingsSectionId.DeviceSync,
                ),
            ),
            selectedSectionId = selectedSectionId,
            onItemClick = onItemClick,
        )

        RoundedSettingsSection(
            title = stringResource(R.string.block_list),
            items = listOf(
                SectionItem.SubSection(
                    icon = Icons.Rounded.FilterAlt,
                    title = stringResource(R.string.block_list),
                    sectionId = SettingsSectionId.Filters,
                ),
            ),
            selectedSectionId = selectedSectionId,
            onItemClick = onItemClick,
        )

        RoundedSettingsSection(
            title = stringResource(R.string.openai_settings),
            items = listOf(
                SectionItem.SubSection(
                    icon = Icons.Rounded.Api,
                    title = stringResource(R.string.summary_api_settings),
                    sectionId = SettingsSectionId.Summary,
                ),
                SectionItem.SubSection(
                    icon = Icons.Rounded.Translate,
                    title = stringResource(R.string.translation_api_settings),
                    sectionId = SettingsSectionId.Translation,
                ),
            ),
            selectedSectionId = selectedSectionId,
            onItemClick = onItemClick,
        )

//        RoundedSettingsSection(
//            title = "Notifications",
//            items = listOf(
//                SectionItem.SubSection(
//                    icon = Icons.Rounded.Notifications,
//                    title = "Notify for new items",
//                ),
//            ),
//            isSelected = selectedSectionId == SettingsSectionId.Notifications,
//            onSectionClick = { onSectionSelected(SettingsSectionId.Notifications) }
//        )

//        RoundedSettingsSection(
//            title = "Reader & Links",
//            items = listOf(
//                SectionItem.SubSection(
//                    icon = Icons.Rounded.Link,
//                    title = "Open links with",
//                    value = "Custom Tab"
//                ),
//                SectionItem.SubSection(
//                    icon = Icons.AutoMirrored.Rounded.Article,
//                    title = "Reader",
//                ),
//                SectionItem.SubSection(
//                    icon = Icons.Rounded.Speaker,
//                    title = "Audio & Read Aloud",
//                ),
//            ),
//            isSelected = selectedSectionId == SettingsSectionId.ReaderLinks,
//            onSectionClick = { onSectionSelected(SettingsSectionId.ReaderLinks) }
//        )
//
//        RoundedSettingsSection(
//            title = "Article List",
//            items = listOf(
//                SectionItem.SubSection(
//                    icon = Icons.Default.Style,
//                    title = "Layout",
//                ),
//                SectionItem.SubSection(
//                    icon = Icons.AutoMirrored.Rounded.Sort,
//                    title = "Sort",
//                    value = "Newest first"
//                ),
//                SectionItem.SwitchItem(
//                    icon = Icons.Rounded.Swipe,
//                    title = "Swipe to mark as read",
//                    value = true,
//                ),
//                SectionItem.SwitchItem(
//                    icon = Icons.Rounded.SwipeVertical,
//                    title = "Mark as read on scroll",
//                    value = true,
//                ),
//                SectionItem.SwitchItem(
//                    icon = Icons.Rounded.CheckCircle,
//                    title = "Show FAB",
//                    value = true,
//                ),
//                SectionItem.SwitchItem(
//                    icon = Icons.AutoMirrored.Rounded.ListAlt,
//                    title = "Open drawer on FAB",
//                    value = true,
//                ),
//            ),
//            isSelected = selectedSectionId == SettingsSectionId.ArticleList,
//            onSectionClick = { onSectionSelected(SettingsSectionId.ArticleList) }
//        )
    }
}

@Composable
@Preview(showBackground = true, device = NEXUS_5)
private fun DevPreview() {
    WithAllPreviewProviders(currentTheme = ThemeOptions.DAY) {
        Surface {
            SettingsSectionsPane(
                onItemClick = {},
                modifier = Modifier
                    .width(400.dp)
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState())
            )
        }
    }
}
