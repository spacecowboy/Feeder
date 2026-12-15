@file:Suppress("ktlint:compose:modifier-missing-check")

package com.nononsenseapps.feeder.ui.compose.components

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Article
import androidx.compose.material.icons.automirrored.rounded.List
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.UnfoldMore
import androidx.compose.material.icons.rounded.Api
import androidx.compose.material.icons.rounded.DevicesOther
import androidx.compose.material.icons.rounded.FilterAlt
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PermMedia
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Devices.NEXUS_5
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.nononsenseapps.feeder.R
import com.nononsenseapps.feeder.archmodel.ThemeOptions
import com.nononsenseapps.feeder.ui.compose.utils.WithAllPreviewProviders

enum class SettingsSectionId {
    Theme,
    ArticleList,
    Reader,
    TextFont,
    Summary,
    Translation,
    Filters,
    BackgroundSync,
    Notifications,
    ImageLoading,
}

data class ChoiceOption<T : Any>(
    val value: T,
    val label: String,
)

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
    items: List<SectionItem>,
    modifier: Modifier = Modifier,
    title: String? = null,
    description: String? = null,
    descriptionAnnotated: AnnotatedString? = null,
    selectedSectionId: SettingsSectionId? = null,
    onSubSectionClick: (SettingsSectionId) -> Unit = {},
) {
    Column(
        modifier = Modifier.then(modifier),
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
                Column {
                    items.forEachIndexed { index, item ->
                        SectionRow(
                            item = item,
                            onSubSectionClick = onSubSectionClick,
                            selectedSectionId = selectedSectionId,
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
        } else if (descriptionAnnotated?.isNotBlank() == true) {
            Text(
                text = descriptionAnnotated,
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
    onSubSectionClick: (SettingsSectionId) -> Unit,
) {
    val isSelected =
        when (item) {
            is SectionItem.SubSection -> item.sectionId == selectedSectionId
            else -> false
        }
    val enabled = item.enabled

    var expanded by rememberSaveable(item.key, item::class.simpleName) { mutableStateOf(false) }

    // Disabled rows still look tappable unless their content is visibly de-emphasized.
    val contentColor =
        if (enabled) {
            LocalContentColor.current
        } else {
            LocalContentColor.current.copy(alpha = 0.38f)
        }

    Box(modifier = Modifier.fillMaxWidth()) {
        CompositionLocalProvider(LocalContentColor provides contentColor) {
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clickable(
                            enabled = enabled,
                            onClick = {
                                when (item) {
                                    is SectionItem.SubSection -> onSubSectionClick(item.sectionId)
                                    is SectionItem.SwitchItem -> item.onCheckedChange(!item.value)
                                    is SectionItem.MultipleChoiceItem<*> -> expanded = true
                                    is SectionItem.ActionItem -> item.onClick()
                                    is SectionItem.TextEntryItem -> expanded = true
                                }
                            },
                        ).padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val icon = item.icon
                if (icon != null) {
                    Icon(icon, contentDescription = null, modifier = Modifier.size(24.dp))
                    Spacer(Modifier.width(8.dp))
                } else {
                    Spacer(Modifier.width(32.dp))
                }

                when (item) {
                    is SectionItem.MultipleChoiceItem<*> -> MultipleChoice(item)
                    is SectionItem.SubSection -> SubSection(item, isSelected)
                    is SectionItem.SwitchItem -> SwitchItem(item)
                    is SectionItem.ActionItem -> ActionItemRow(item)
                    is SectionItem.TextEntryItem -> TextEntryRow(item)
                }
            }
        }

        if (item is SectionItem.MultipleChoiceItem<*>) {
            ChoiceDropdownMenu(
                expanded = expanded,
                item = item,
                onDismissRequest = { expanded = false },
            )
        }

        if (item is SectionItem.TextEntryItem) {
            TextEntryDialog(
                expanded = expanded,
                item = item,
                onDismissRequest = { expanded = false },
            )
        }
    }
}

@Composable
private fun mutedSettingColor(enabled: Boolean): Color =
    if (enabled) {
        MaterialTheme.colorScheme.onSurfaceVariant
    } else {
        LocalContentColor.current
    }

@Composable
fun RowScope.SubSection(
    item: SectionItem.SubSection,
    isSelected: Boolean,
) {
    val color =
        if (!item.enabled) {
            LocalContentColor.current
        } else if (isSelected) {
            MaterialTheme.colorScheme.primary
        } else {
            LocalContentColor.current
        }
    Text(item.title, modifier = Modifier.weight(1f), color = color)
    item.value?.let {
        Text(it, color = mutedSettingColor(item.enabled), modifier = Modifier.padding(start = 8.dp))
        Spacer(Modifier.width(8.dp))
    }
    Icon(Icons.Default.ChevronRight, contentDescription = null, tint = mutedSettingColor(item.enabled))
}

@Composable
fun <T : Any> RowScope.MultipleChoice(item: SectionItem.MultipleChoiceItem<T>) {
    Column(modifier = Modifier.weight(1f).padding(vertical = 4.dp)) {
        Text(item.title)
        if (item.description != null) {
            Text(item.description, style = MaterialTheme.typography.bodySmall, color = mutedSettingColor(item.enabled))
        }
    }
    val display = item.displayValue ?: item.selectedLabel()
    if (display != null) {
        Text(display, color = mutedSettingColor(item.enabled), modifier = Modifier.padding(start = 8.dp))
        Spacer(Modifier.width(8.dp))
    }
    Icon(Icons.Default.UnfoldMore, contentDescription = null, tint = mutedSettingColor(item.enabled))
}

@Composable
fun RowScope.SwitchItem(item: SectionItem.SwitchItem) {
    Column(modifier = Modifier.weight(1f).padding(vertical = 4.dp)) {
        Text(item.title)
        if (item.description != null) {
            Text(item.description, style = MaterialTheme.typography.bodySmall, color = mutedSettingColor(item.enabled))
        }
    }
    SwitchExpressive(item.value, item.onCheckedChange, enabled = item.enabled)
}

@Composable
fun RowScope.ActionItemRow(item: SectionItem.ActionItem) {
    Column(modifier = Modifier.weight(1f).padding(vertical = 4.dp)) {
        Text(item.title)
        if (item.description != null) {
            Text(item.description, style = MaterialTheme.typography.bodySmall, color = mutedSettingColor(item.enabled))
        }
    }
    item.value?.let {
        Text(it, color = mutedSettingColor(item.enabled), modifier = Modifier.padding(start = 8.dp))
        Spacer(Modifier.width(8.dp))
    }
    item.trailingIcon?.let {
        Icon(it, contentDescription = null, tint = mutedSettingColor(item.enabled))
    }
}

@Composable
fun RowScope.TextEntryRow(item: SectionItem.TextEntryItem) {
    Column(modifier = Modifier.weight(1f).padding(vertical = 4.dp)) {
        Text(item.title)
        if (item.description != null) {
            Text(item.description, style = MaterialTheme.typography.bodySmall, color = mutedSettingColor(item.enabled))
        }
    }
    item.displayValue()?.let {
        Text(it, color = mutedSettingColor(item.enabled), modifier = Modifier.padding(start = 8.dp))
        Spacer(Modifier.width(8.dp))
    }
}

@Composable
private fun TextEntryDialog(
    expanded: Boolean,
    item: SectionItem.TextEntryItem,
    onDismissRequest: () -> Unit,
) {
    if (!expanded) return

    var text by remember(item.key, item.value) { mutableStateOf(item.value) }
    val validationError = item.validate(text)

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
                onClick = {
                    item.onConfirm(text)
                    onDismissRequest()
                },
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

@Composable
private fun <T : Any> ChoiceDropdownMenu(
    expanded: Boolean,
    item: SectionItem.MultipleChoiceItem<T>,
    onDismissRequest: () -> Unit,
) {
    val options = item.options()
    DropdownMenu(expanded = expanded, onDismissRequest = onDismissRequest) {
        options.forEach { option ->
            val selected = option.value == item.selected
            DropdownMenuItem(
                text = {
                    Text(
                        text = option.label,
                        fontWeight = if (selected) FontWeight.SemiBold else null,
                    )
                },
                onClick = {
                    item.onSelected(option.value)
                    onDismissRequest()
                },
            )
        }
    }
}

sealed class SectionItem {
    abstract val icon: ImageVector?
    abstract val enabled: Boolean
    abstract val key: String

    data class SubSection(
        override val icon: ImageVector? = null,
        val title: String,
        val sectionId: SettingsSectionId,
        val value: String? = null,
        override val enabled: Boolean = true,
    ) : SectionItem() {
        override val key: String = "sub:${sectionId.name}"
    }

    data class SwitchItem(
        override val icon: ImageVector? = null,
        val title: String,
        val value: Boolean,
        val onCheckedChange: (Boolean) -> Unit,
        override val enabled: Boolean = true,
        val description: String? = null,
        override val key: String = "switch:$title",
    ) : SectionItem()

    data class MultipleChoiceItem<T : Any>(
        override val icon: ImageVector? = null,
        val title: String,
        val selected: T?,
        val options: @Composable () -> List<ChoiceOption<T>>,
        val onSelected: (T) -> Unit,
        val displayValue: String? = null,
        override val enabled: Boolean = true,
        val description: String? = null,
        override val key: String = "choice:$title",
    ) : SectionItem() {
        @Composable
        fun selectedLabel(): String? = options().firstOrNull { it.value == selected }?.label
    }

    data class ActionItem(
        override val icon: ImageVector? = null,
        val title: String,
        val onClick: () -> Unit,
        val value: String? = null,
        override val enabled: Boolean = true,
        val description: String? = null,
        override val key: String = "action:$title",
        val trailingIcon: ImageVector? = Icons.Default.ChevronRight,
    ) : SectionItem()

    data class TextEntryItem(
        override val icon: ImageVector? = null,
        val title: String,
        val value: String,
        val onConfirm: (String) -> Unit,
        val displayValue: () -> String? = { value.ifBlank { null } },
        override val enabled: Boolean = true,
        val description: String? = null,
        val placeholder: String? = null,
        val keyboardType: KeyboardType = KeyboardType.Text,
        val singleLine: Boolean = true,
        val validate: (String) -> String? = { null },
        override val key: String = "text:$title",
    ) : SectionItem()
}

@Composable
fun SettingsSectionsPane(
    onSubSectionClick: (SettingsSectionId) -> Unit,
    modifier: Modifier = Modifier,
    selectedSectionId: SettingsSectionId? = null,
    currentTheme: String? = null,
    onSendFeedback: () -> Unit = {},
    onOpenDeviceSync: () -> Unit = {},
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = modifier,
    ) {
        RoundedSettingsSection(
            title = stringResource(R.string.appearance),
            items =
                listOf(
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
            onSubSectionClick = onSubSectionClick,
        )

        RoundedSettingsSection(
            title = stringResource(R.string.synchronization),
            items =
                listOf(
                    SectionItem.SubSection(
                        icon = Icons.Rounded.Sync,
                        title = stringResource(R.string.synchronization),
                        sectionId = SettingsSectionId.BackgroundSync,
                    ),
                    SectionItem.SubSection(
                        icon = Icons.Rounded.Notifications,
                        title = stringResource(R.string.notifications),
                        sectionId = SettingsSectionId.Notifications,
                    ),
                    SectionItem.SubSection(
                        icon = Icons.Rounded.PermMedia,
                        title = stringResource(R.string.image_loading),
                        sectionId = SettingsSectionId.ImageLoading,
                    ),
                    SectionItem.ActionItem(
                        icon = Icons.Rounded.DevicesOther,
                        title = stringResource(R.string.device_sync),
                        key = "open_device_sync",
                        onClick = onOpenDeviceSync,
                    ),
                ),
            selectedSectionId = selectedSectionId,
            onSubSectionClick = onSubSectionClick,
        )

        RoundedSettingsSection(
            title = stringResource(R.string.block_list),
            items =
                listOf(
                    SectionItem.SubSection(
                        icon = Icons.Rounded.FilterAlt,
                        title = stringResource(R.string.block_list),
                        sectionId = SettingsSectionId.Filters,
                    ),
                ),
            selectedSectionId = selectedSectionId,
            onSubSectionClick = onSubSectionClick,
        )

        RoundedSettingsSection(
            title = stringResource(R.string.openai_settings),
            items =
                listOf(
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
            onSubSectionClick = onSubSectionClick,
        )

        RoundedSettingsSection(
            items =
                listOf(
                    SectionItem.ActionItem(
                        icon = Icons.Default.BugReport,
                        title = stringResource(R.string.send_bug_report),
                        key = "send_bug_report",
                        onClick = onSendFeedback,
                    ),
                ),
        )
    }
}

@Composable
@Preview(showBackground = true, device = NEXUS_5)
private fun DevPreview() {
    WithAllPreviewProviders(currentTheme = ThemeOptions.DAY) {
        Surface {
            SettingsSectionsPane(
                onSubSectionClick = {},
                modifier =
                    Modifier
                        .width(400.dp)
                        .padding(16.dp)
                        .verticalScroll(rememberScrollState()),
            )
        }
    }
}
