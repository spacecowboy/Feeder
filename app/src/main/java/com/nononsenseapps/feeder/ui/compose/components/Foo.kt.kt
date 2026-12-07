package com.nononsenseapps.feeder.ui.compose.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Article
import androidx.compose.material.icons.automirrored.rounded.ListAlt
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.automirrored.rounded.TextSnippet
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Style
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.tooling.preview.Devices.NEXUS_5
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.nononsenseapps.feeder.archmodel.ThemeOptions
import com.nononsenseapps.feeder.ui.compose.utils.WithAllPreviewProviders

enum class SettingsSectionId {
    Appearance, SummariesTranslation, ContentFilters, Notifications, SyncData, ReaderLinks, ArticleList
}

@Composable
fun RoundedSettingsSection(
    title: String? = null,
    items: List<SectionItem>,
    description: String? = null,
    isSelected: Boolean = false,
    onSectionClick: (() -> Unit)? = null,
    onItemClick: (SectionItem) -> Unit = {},
    onCheckedChange: (Boolean) -> Unit = {},
) {
    Column(
        modifier = Modifier.then(
            if (onSectionClick != null) Modifier.clickable(onClick = onSectionClick) else Modifier
        )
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
            color = MaterialTheme.colorScheme.surfaceContainerHighest,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column {
                items.forEachIndexed { index, item ->
                    SectionRow(
                        item = item,
                        isSelected = isSelected,
                        onItemClick = onItemClick,
                        onCheckedChange = onCheckedChange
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
    isSelected: Boolean = false,
    onItemClick: (SectionItem) -> Unit = {},
    onCheckedChange: (Boolean) -> Unit = {},
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(onClick = { onItemClick(item) })
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (item.icon != null) {
            item.icon?.let {
                Icon(it, contentDescription = null, modifier = Modifier.size(24.dp))
                Spacer(Modifier.width(16.dp))
            }
        } else {
            Spacer(Modifier.width(40.dp))
        }

        when (item) {
            is SectionItem.MultipleChoiceItem -> MultipleChoice(item)
            is SectionItem.SubSection -> SubSection(item)
            is SectionItem.SwitchItem -> SwitchItem(item, onCheckedChange)
        }
    }
}

@Composable
fun RowScope.SubSection(item: SectionItem.SubSection) {
    Text(item.title, modifier = Modifier.weight(1f))
    item.value?.let {
        Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 8.dp))
        Spacer(Modifier.width(8.dp))
    }
    Icon(Icons.Default.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
fun RowScope.MultipleChoice(item: SectionItem.MultipleChoiceItem) {
    Text(item.title, modifier = Modifier.weight(1f))
    item.value?.let {
        Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 8.dp))
        Spacer(Modifier.width(8.dp))
    }
    Icon(Icons.Default.UnfoldMore, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
fun RowScope.SwitchItem(item: SectionItem.SwitchItem, onCheckedChange: (Boolean) -> Unit) {
    Text(item.title, modifier = Modifier.weight(1f))
    SwitchExpressive(item.value, onCheckedChange)
}

sealed class SectionItem {

    abstract val icon: ImageVector?

    data class SubSection(
        override val icon: ImageVector?,
        val title: String,
        val value: String? = null,
    ) : SectionItem()

    data class SwitchItem(
        override val icon: ImageVector?,
        val title: String,
        val value: Boolean,
    ) : SectionItem()

    data class MultipleChoiceItem(
        override val icon: ImageVector?,
        val title: String,
        val value: String? = null,
    ) : SectionItem()
}

@Composable
fun SettingsSectionsPane(
    selectedSectionId: SettingsSectionId? = null,
    onSectionSelected: (SettingsSectionId) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        RoundedSettingsSection(
            title = "Appearance",
            items = listOf(
                SectionItem.SubSection(
                    icon = Icons.Rounded.LightMode,
                    title = "Theme",
                    value = "Dark"
                ),
                SectionItem.MultipleChoiceItem(
                    icon = Icons.Rounded.DarkMode,
                    title = "Dark theme",
                    value = "Black"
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
            ),
            description = "The app will use a dark theme.",
            isSelected = selectedSectionId == SettingsSectionId.Appearance,
            onSectionClick = { onSectionSelected(SettingsSectionId.Appearance) }
        )

        RoundedSettingsSection(
            title = "Summaries & Translation",
            items = listOf(
                SectionItem.SubSection(
                    icon = Icons.Rounded.Api,
                    title = "Summary API",
                ),
                SectionItem.SubSection(
                    icon = Icons.Rounded.Translate,
                    title = "Translation API",
                ),
            ),
            isSelected = selectedSectionId == SettingsSectionId.SummariesTranslation,
            onSectionClick = { onSectionSelected(SettingsSectionId.SummariesTranslation) }
        )

        RoundedSettingsSection(
            title = "Content Filters",
            items = listOf(
                SectionItem.SubSection(
                    icon = Icons.Rounded.FilterAlt,
                    title = "Filters",
                ),
                SectionItem.SwitchItem(
                    icon = Icons.AutoMirrored.Rounded.TextSnippet,
                    title = "Apply to summaries",
                    value = false,
                ),
                SectionItem.SwitchItem(
                    icon = Icons.Rounded.LinkOff,
                    title = "Apply to links",
                    value = true,
                ),
            ),
            isSelected = selectedSectionId == SettingsSectionId.ContentFilters,
            onSectionClick = { onSectionSelected(SettingsSectionId.ContentFilters) }
        )

        RoundedSettingsSection(
            title = "Notifications",
            items = listOf(
                SectionItem.SubSection(
                    icon = Icons.Rounded.Notifications,
                    title = "Notify for new items",
                ),
            ),
            isSelected = selectedSectionId == SettingsSectionId.Notifications,
            onSectionClick = { onSectionSelected(SettingsSectionId.Notifications) }
        )

        RoundedSettingsSection(
            title = "Sync & Data",
            items = listOf(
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
            ),
            isSelected = selectedSectionId == SettingsSectionId.SyncData,
            onSectionClick = { onSectionSelected(SettingsSectionId.SyncData) }
        )

        RoundedSettingsSection(
            title = "Reader & Links",
            items = listOf(
                SectionItem.SubSection(
                    icon = Icons.Rounded.Link,
                    title = "Open links with",
                    value = "Custom Tab"
                ),
                SectionItem.SubSection(
                    icon = Icons.AutoMirrored.Rounded.Article,
                    title = "Reader",
                ),
                SectionItem.SubSection(
                    icon = Icons.Rounded.Speaker,
                    title = "Audio & Read Aloud",
                ),
            ),
            isSelected = selectedSectionId == SettingsSectionId.ReaderLinks,
            onSectionClick = { onSectionSelected(SettingsSectionId.ReaderLinks) }
        )

        RoundedSettingsSection(
            title = "Article List",
            items = listOf(
                SectionItem.SubSection(
                    icon = Icons.Default.Style,
                    title = "Layout",
                ),
                SectionItem.SubSection(
                    icon = Icons.AutoMirrored.Rounded.Sort,
                    title = "Sort",
                    value = "Newest first"
                ),
                SectionItem.SwitchItem(
                    icon = Icons.Rounded.Swipe,
                    title = "Swipe to mark as read",
                    value = true,
                ),
                SectionItem.SwitchItem(
                    icon = Icons.Rounded.SwipeVertical,
                    title = "Mark as read on scroll",
                    value = true,
                ),
                SectionItem.SwitchItem(
                    icon = Icons.Rounded.CheckCircle,
                    title = "Show FAB",
                    value = true,
                ),
                SectionItem.SwitchItem(
                    icon = Icons.AutoMirrored.Rounded.ListAlt,
                    title = "Open drawer on FAB",
                    value = true,
                ),
            ),
            isSelected = selectedSectionId == SettingsSectionId.ArticleList,
            onSectionClick = { onSectionSelected(SettingsSectionId.ArticleList) }
        )
    }
}

@Composable
@Preview(showBackground = true, device = NEXUS_5)
private fun DevPreview() {
    WithAllPreviewProviders(currentTheme = ThemeOptions.DAY) {
        Surface {
            SettingsSectionsPane(
                modifier = Modifier
                    .width(400.dp)
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState())
            )
        }
    }
}
