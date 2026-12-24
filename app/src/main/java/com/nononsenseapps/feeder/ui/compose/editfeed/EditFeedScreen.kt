package com.nononsenseapps.feeder.ui.compose.editfeed

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Devices
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.PermissionStatus
import com.google.accompanist.permissions.shouldShowRationale
import com.nononsenseapps.feeder.R
import com.nononsenseapps.feeder.archmodel.PREF_VAL_OPEN_WITH_BROWSER
import com.nononsenseapps.feeder.archmodel.PREF_VAL_OPEN_WITH_CUSTOM_TAB
import com.nononsenseapps.feeder.archmodel.PREF_VAL_OPEN_WITH_READER
import com.nononsenseapps.feeder.model.ArticleRuleError
import com.nononsenseapps.feeder.ui.compose.components.AutoCompleteResults
import com.nononsenseapps.feeder.ui.compose.components.OkCancelWithContent
import com.nononsenseapps.feeder.ui.compose.feed.ExplainPermissionDialog
import com.nononsenseapps.feeder.ui.compose.modifiers.interceptKey
import com.nononsenseapps.feeder.ui.compose.settings.GroupTitle
import com.nononsenseapps.feeder.ui.compose.settings.RadioButtonSetting
import com.nononsenseapps.feeder.ui.compose.settings.SwitchSetting
import com.nononsenseapps.feeder.ui.compose.theme.LocalDimens
import com.nononsenseapps.feeder.ui.compose.theme.PreviewTheme
import com.nononsenseapps.feeder.ui.compose.theme.SensibleTopAppBar
import com.nononsenseapps.feeder.ui.compose.utils.ImmutableHolder
import com.nononsenseapps.feeder.ui.compose.utils.LocalWindowSizeMetrics
import com.nononsenseapps.feeder.ui.compose.utils.ScreenType
import com.nononsenseapps.feeder.ui.compose.utils.getScreenType
import com.nononsenseapps.feeder.ui.compose.utils.rememberApiPermissionState

@Composable
fun CreateFeedScreen(
    onNavigateUp: () -> Unit,
    createFeedScreenViewModel: CreateFeedScreenViewModel,
    onOpenSettings: () -> Unit,
    onOk: (Long) -> Unit,
) {
    val windowSize = LocalWindowSizeMetrics.current

    val screenType by remember(windowSize) {
        derivedStateOf {
            getScreenType(windowSize)
        }
    }

    @Suppress("ktlint:compose:vm-forwarding-check")
    EditFeedScreen(
        onNavigateUp = onNavigateUp,
        viewState = createFeedScreenViewModel,
        screenType = screenType,
        onOpenSettings = onOpenSettings,
        onOk = {
            createFeedScreenViewModel.saveAndRequestSync { feedId ->
                onOk(feedId)
            }
        },
        onCancel = {
            onNavigateUp()
        },
    )
}

@Composable
fun EditFeedScreen(
    onNavigateUp: () -> Unit,
    editFeedScreenViewModel: EditFeedScreenViewModel,
    onOpenSettings: () -> Unit,
    onOk: (Long) -> Unit,
) {
    val windowSize = LocalWindowSizeMetrics.current

    val screenType by remember(windowSize) {
        derivedStateOf {
            getScreenType(windowSize)
        }
    }

    @Suppress("ktlint:compose:vm-forwarding-check")
    EditFeedScreen(
        onNavigateUp = onNavigateUp,
        viewState = editFeedScreenViewModel,
        screenType = screenType,
        onOpenSettings = onOpenSettings,
        onOk = {
            editFeedScreenViewModel.saveAndRequestSync { feedId ->
                onOk(feedId)
            }
        },
        onCancel = {
            onNavigateUp()
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalPermissionsApi::class)
@Composable
fun EditFeedScreen(
    onNavigateUp: () -> Unit,
    viewState: EditFeedScreenState,
    screenType: ScreenType,
    onOk: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenSettings: () -> Unit = {},
) {
    val notificationsPermissionState =
        rememberApiPermissionState(
            permission = "android.permission.POST_NOTIFICATIONS",
            minimumApiLevel = 33,
        ) { value ->
            viewState.notify = value
        }

    val shouldShowExplanationForPermission by remember {
        derivedStateOf {
            notificationsPermissionState.status.shouldShowRationale
        }
    }

    var permissionDismissed by rememberSaveable {
        mutableStateOf(true)
    }

    val screenState =
        remember {
            object : EditFeedScreenState by viewState {
                override var notify: Boolean
                    get() = viewState.notify
                    set(value) {
                        if (!value) {
                            viewState.notify = false
                        } else {
                            when (notificationsPermissionState.status) {
                                is PermissionStatus.Denied -> {
                                    if (notificationsPermissionState.status.shouldShowRationale) {
                                        // Dialog is shown inside EditFeedScreen with a button
                                        permissionDismissed = false
                                    } else {
                                        notificationsPermissionState.launchPermissionRequest()
                                    }
                                }

                                PermissionStatus.Granted -> viewState.notify = true
                            }
                        }
                    }
            }
        }

    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()

    Scaffold(
        modifier =
            modifier
                .nestedScroll(scrollBehavior.nestedScrollConnection)
                .windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Horizontal)),
        contentWindowInsets = WindowInsets.statusBars,
        topBar = {
            SensibleTopAppBar(
                scrollBehavior = scrollBehavior,
                title = stringResource(id = R.string.edit_feed),
                navigationIcon = {
                    IconButton(onClick = onNavigateUp) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.go_back),
                        )
                    }
                },
            )
        },
    ) { padding ->
        EditFeedView(
            screenType = screenType,
            viewState = screenState,
            onOk = onOk,
            onCancel = onCancel,
            onOpenSettings = onOpenSettings,
            modifier = Modifier.padding(padding),
        )

        if (shouldShowExplanationForPermission && !permissionDismissed) {
            ExplainPermissionDialog(
                explanation = R.string.explanation_permission_notifications,
                onDismiss = {
                    permissionDismissed = true
                },
            ) {
                notificationsPermissionState.launchPermissionRequest()
            }
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun EditFeedView(
    screenType: ScreenType,
    viewState: EditFeedScreenState,
    onOk: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenSettings: () -> Unit = {},
) {
    val dimens = LocalDimens.current

    val leftFocusRequester = remember { FocusRequester() }
    val rightFocusRequester = remember { FocusRequester() }

    OkCancelWithContent(
        onOk = {
            onOk()
        },
        onCancel = onCancel,
        okEnabled = viewState.isOkToSave,
        modifier =
            modifier
                .padding(horizontal = LocalDimens.current.margin),
    ) {
        if (screenType == ScreenType.DUAL) {
            Row(
                modifier = Modifier.width(dimens.maxContentWidth),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier =
                        Modifier
                            .weight(1f, fill = true)
                            .padding(horizontal = dimens.margin, vertical = 8.dp),
                ) {
                    LeftContent(
                        viewState = viewState,
                        rightFocusRequester = rightFocusRequester,
                    )
                }

                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier =
                        Modifier
                            .weight(1f, fill = true)
                            .padding(horizontal = dimens.margin, vertical = 8.dp),
                ) {
                    RightContent(
                        viewState = viewState,
                        leftFocusRequester = leftFocusRequester,
                        rightFocusRequester = rightFocusRequester,
                        onOpenSettings = onOpenSettings,
                    )
                }
            }
        } else {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.width(dimens.maxContentWidth),
            ) {
                LeftContent(
                    viewState = viewState,
                    rightFocusRequester = rightFocusRequester,
                )

                HorizontalDivider(modifier = Modifier.fillMaxWidth())

                RightContent(
                    viewState = viewState,
                    leftFocusRequester = leftFocusRequester,
                    rightFocusRequester = rightFocusRequester,
                    onOpenSettings = onOpenSettings,
                )
            }
        }
    }
}

@Suppress("ktlint:compose:modifier-missing-check")
@OptIn(
    ExperimentalComposeUiApi::class,
    ExperimentalFoundationApi::class,
)
@Composable
fun ColumnScope.LeftContent(
    viewState: EditFeedScreenState,
    rightFocusRequester: FocusRequester,
) {
    val filteredTags by remember(viewState.allTags, viewState.feedTag) {
        derivedStateOf {
            ImmutableHolder(
                viewState.allTags.filter { tag ->
                    tag.isNotBlank() && tag.startsWith(viewState.feedTag, ignoreCase = true)
                },
            )
        }
    }

    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    var showTagSuggestions by rememberSaveable { mutableStateOf(false) }

    TextField(
        value = viewState.feedUrl,
        onValueChange = { viewState.feedUrl = it.trim() },
        label = {
            Text(stringResource(id = R.string.url))
        },
        isError = viewState.isNotValidUrl,
        keyboardOptions =
            KeyboardOptions(
                capitalization = KeyboardCapitalization.None,
                autoCorrectEnabled = false,
                keyboardType = KeyboardType.Uri,
                imeAction = ImeAction.Next,
            ),
        keyboardActions =
            KeyboardActions(
                onNext = {
                    focusManager.moveFocus(focusDirection = FocusDirection.Down)
                },
            ),
        singleLine = true,
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = 64.dp)
                .interceptKey(Key.Enter) {
                    focusManager.moveFocus(FocusDirection.Down)
                },
    )
    AnimatedVisibility(visible = viewState.isNotValidUrl) {
        Text(
            textAlign = TextAlign.Center,
            text = stringResource(R.string.invalid_url),
            style = MaterialTheme.typography.labelMedium.copy(color = MaterialTheme.colorScheme.error),
        )
    }
    OutlinedTextField(
        value = viewState.feedTitle,
        onValueChange = { viewState.feedTitle = it },
        placeholder = {
            Text(viewState.defaultTitle)
        },
        label = {
            Text(stringResource(id = R.string.title))
        },
        singleLine = true,
        keyboardOptions =
            KeyboardOptions(
                capitalization = KeyboardCapitalization.Words,
                autoCorrectEnabled = true,
                keyboardType = KeyboardType.Text,
                imeAction = ImeAction.Next,
            ),
        keyboardActions =
            KeyboardActions(
                onNext = {
                    focusManager.moveFocus(focusDirection = FocusDirection.Down)
                },
            ),
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = 64.dp)
                .interceptKey(Key.Enter) {
                    focusManager.moveFocus(FocusDirection.Down)
                },
    )

    AutoCompleteResults(
        modifier =
            Modifier
                .focusGroup()
                .onFocusChanged {
                    // Someone in hierarchy has focus - different from isFocused
                    showTagSuggestions = it.hasFocus
                },
        displaySuggestions = showTagSuggestions,
        suggestions = filteredTags,
        onSuggestionClick = { tag ->
            viewState.feedTag = tag
            rightFocusRequester.requestFocus()
            showTagSuggestions = false
        },
        suggestionContent = {
            Box(
                contentAlignment = Alignment.CenterStart,
                modifier =
                    Modifier
                        .padding(horizontal = 16.dp)
                        .height(48.dp)
                        .fillMaxWidth(),
            ) {
                Text(
                    text = it,
                    style = MaterialTheme.typography.titleMedium,
                )
            }
        },
    ) {
        OutlinedTextField(
            value = viewState.feedTag,
            onValueChange = { viewState.feedTag = it },
            label = {
                Text(stringResource(id = R.string.tag))
            },
            singleLine = true,
            keyboardOptions =
                KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    autoCorrectEnabled = true,
                    keyboardType = KeyboardType.Text,
                    imeAction = ImeAction.Done,
                ),
            keyboardActions =
                KeyboardActions(
                    onDone = {
                        showTagSuggestions = false
                        keyboardController?.hide()
                        rightFocusRequester.requestFocus()
                    },
                ),
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 64.dp)
                    .interceptKey(Key.Enter) {
                        rightFocusRequester.requestFocus()
                    },
        )
    }
}

@Suppress("ktlint:compose:modifier-missing-check", "UnusedReceiverParameter")
@Composable
fun ColumnScope.RightContent(
    viewState: EditFeedScreenState,
    leftFocusRequester: FocusRequester,
    rightFocusRequester: FocusRequester,
    onOpenSettings: () -> Unit = {},
) {
    SwitchSetting(
        title = stringResource(id = R.string.fetch_full_articles_by_default),
        checked = viewState.fullTextByDefault,
        { viewState.fullTextByDefault = it },
        modifier =
            Modifier
                .focusRequester(rightFocusRequester)
                .focusProperties {
                    previous = leftFocusRequester
                },
        icon = null,
    )
    SwitchSetting(
        title = stringResource(id = R.string.summarize_on_open),
        checked = viewState.summarizeOnOpen,
        { viewState.summarizeOnOpen = it },
        icon = null,
    )
    SwitchSetting(
        title = stringResource(id = R.string.fetch_og_images),
        checked = viewState.fetchOgImages,
        { viewState.fetchOgImages = it },
        description = stringResource(id = R.string.fetch_og_images_desc),
        icon = null,
    )
    SwitchSetting(
        title = stringResource(id = R.string.notify_for_new_items),
        checked = viewState.notify,
        { viewState.notify = it },
        icon = null,
    )
    SwitchSetting(
        title = stringResource(id = R.string.skip_duplicate_articles),
        checked = viewState.skipDuplicates,
        { viewState.skipDuplicates = it },
        description = stringResource(id = R.string.skip_duplicate_articles_desc),
        icon = null,
    )
    if (viewState.skipDuplicatesInAllFeeds) {
        // The switch stays usable: its value applies again once the global setting is off
        SkipDuplicatesOverriddenInfo(onOpenSettings = onOpenSettings)
    }
    SwitchSetting(
        title = stringResource(id = R.string.generate_extra_unique_ids),
        checked = viewState.alternateId,
        { viewState.alternateId = it },
        description = stringResource(id = R.string.only_enable_for_bad_id_feeds),
        icon = null,
    )
    SwitchSetting(
        title = stringResource(id = R.string.trust_all_certificates),
        checked = viewState.trustAllCertificates,
        { viewState.trustAllCertificates = it },
        description = stringResource(id = R.string.trust_all_certificates_desc),
        icon = null,
    )
    HorizontalDivider(modifier = Modifier.fillMaxWidth())
    GroupTitle(
        startingSpace = false,
        height = 48.dp,
    ) {
        Text(stringResource(id = R.string.open_item_by_default_with))
    }
    RadioButtonSetting(
        title = stringResource(id = R.string.use_app_default),
        selected = viewState.isOpenItemWithAppDefault,
        onClick = {
            viewState.articleOpener = ""
        },
        icon = null,
        minHeight = 48.dp,
    )
    RadioButtonSetting(
        title = stringResource(id = R.string.open_in_reader),
        selected = viewState.isOpenItemWithReader,
        onClick = {
            viewState.articleOpener = PREF_VAL_OPEN_WITH_READER
        },
        icon = null,
        minHeight = 48.dp,
    )
    RadioButtonSetting(
        title = stringResource(id = R.string.open_in_custom_tab),
        selected = viewState.isOpenItemWithCustomTab,
        onClick = {
            viewState.articleOpener = PREF_VAL_OPEN_WITH_CUSTOM_TAB
        },
        icon = null,
        minHeight = 48.dp,
    )
    RadioButtonSetting(
        title = stringResource(id = R.string.open_in_default_browser),
        selected = viewState.isOpenItemWithBrowser,
        onClick = {
            viewState.articleOpener = PREF_VAL_OPEN_WITH_BROWSER
        },
        icon = null,
        minHeight = 48.dp,
    )
    HorizontalDivider(modifier = Modifier.fillMaxWidth())
    GroupTitle(
        startingSpace = false,
        height = 48.dp,
    ) {
        Text(stringResource(id = R.string.article_filter_rules))
    }
    Text(
        text = stringResource(id = R.string.article_filter_rules_desc),
        style = MaterialTheme.typography.bodySmall,
        modifier = Modifier.width(LocalDimens.current.maxContentWidth),
    )
    RulesField(
        label = stringResource(id = R.string.block_rules),
        supportingText = stringResource(id = R.string.block_rules_desc),
        value = viewState.blockRules,
        onValueChange = { viewState.blockRules = it },
        error = viewState.blockRulesError,
    )
    RulesField(
        label = stringResource(id = R.string.allow_rules),
        supportingText = stringResource(id = R.string.allow_rules_desc),
        value = viewState.allowRules,
        onValueChange = { viewState.allowRules = it },
        error = viewState.allowRulesError,
    )
}

/**
 * A multi-line field for one `FieldName=regex` rule per line.
 *
 * Deliberately does NOT use ImeAction.Next/Done or intercept the Enter key like the
 * other fields on this screen do - the return key must insert a newline, since that
 * is the rule separator.
 */
@Composable
private fun RulesField(
    label: String,
    supportingText: String,
    value: String,
    onValueChange: (String) -> Unit,
    error: ArticleRuleError?,
    modifier: Modifier = Modifier,
) {
    val errorText = ruleErrorText(error)

    Column(modifier = modifier.width(LocalDimens.current.maxContentWidth)) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            label = {
                Text(label)
            },
            placeholder = {
                Text(stringResource(id = R.string.article_rules_placeholder))
            },
            isError = error != null,
            singleLine = false,
            minLines = 3,
            maxLines = 8,
            textStyle = LocalTextStyle.current.copy(fontFamily = FontFamily.Monospace),
            keyboardOptions =
                KeyboardOptions(
                    capitalization = KeyboardCapitalization.None,
                    autoCorrectEnabled = false,
                    keyboardType = KeyboardType.Text,
                    imeAction = ImeAction.Default,
                ),
            modifier = Modifier.fillMaxWidth(),
        )
        AnimatedVisibility(visible = errorText != null) {
            Text(
                text = errorText ?: "",
                style = MaterialTheme.typography.labelMedium.copy(color = MaterialTheme.colorScheme.error),
            )
        }
        Text(
            text = supportingText,
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

@Composable
private fun ruleErrorText(error: ArticleRuleError?): String? =
    when (error) {
        null -> null
        is ArticleRuleError.MissingSeparator ->
            stringResource(id = R.string.rule_error_missing_separator, error.lineNumber)

        is ArticleRuleError.UnknownField ->
            stringResource(id = R.string.rule_error_unknown_field, error.lineNumber, error.fieldName)

        is ArticleRuleError.EmptyPattern ->
            stringResource(id = R.string.rule_error_empty_pattern, error.lineNumber)

        is ArticleRuleError.InvalidRegex ->
            stringResource(id = R.string.rule_error_invalid_regex, error.lineNumber)

        is ArticleRuleError.TooManyRules ->
            stringResource(id = R.string.rule_error_too_many_rules, error.lineNumber, error.maxRules)
    }

@Composable
private fun SkipDuplicatesOverriddenInfo(
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        Icon(
            Icons.Outlined.Info,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
        )
        Column {
            Text(
                text = stringResource(id = R.string.skip_duplicates_overridden_by_global),
                style = MaterialTheme.typography.bodyMedium,
            )
            TextButton(onClick = onOpenSettings) {
                // Name the exact place of the global setting: Settings > Article list
                Text(
                    stringResource(
                        id = R.string.change_in_settings,
                        stringResource(id = R.string.title_activity_settings),
                        stringResource(id = R.string.article_list_settings),
                    ),
                )
            }
        }
    }
}

@Stable
interface EditFeedScreenState {
    var feedUrl: String
    var feedTitle: String
    var feedTag: String
    var fullTextByDefault: Boolean
    var notify: Boolean
    var skipDuplicates: Boolean
    val skipDuplicatesInAllFeeds: Boolean
    var articleOpener: String
    var alternateId: Boolean
    var summarizeOnOpen: Boolean
    var fetchOgImages: Boolean
    var trustAllCertificates: Boolean
    var blockRules: String
    var allowRules: String
    val blockRulesError: ArticleRuleError?
    val allowRulesError: ArticleRuleError?
    val isOkToSave: Boolean
    val isNotValidUrl: Boolean
    val isOpenItemWithBrowser: Boolean
    val isOpenItemWithCustomTab: Boolean
    val isOpenItemWithReader: Boolean
    val isOpenItemWithAppDefault: Boolean
    val allTags: List<String>
    val defaultTitle: String
    val feedImage: String
}

fun EditFeedScreenState(): EditFeedScreenState = ScreenState()

private class ScreenState(
    override val isOkToSave: Boolean = false,
    override val isNotValidUrl: Boolean = false,
    override val isOpenItemWithBrowser: Boolean = false,
    override val isOpenItemWithCustomTab: Boolean = false,
    override val isOpenItemWithReader: Boolean = false,
    override val isOpenItemWithAppDefault: Boolean = false,
    override val allTags: List<String> = emptyList(),
    override val defaultTitle: String = "",
    override val feedImage: String = "",
    override val skipDuplicatesInAllFeeds: Boolean = false,
    override val blockRulesError: ArticleRuleError? = null,
    override val allowRulesError: ArticleRuleError? = null,
) : EditFeedScreenState {
    override var feedUrl: String by mutableStateOf("")
    override var feedTitle: String by mutableStateOf("")
    override var feedTag: String by mutableStateOf("")
    override var fullTextByDefault: Boolean by mutableStateOf(false)
    override var notify: Boolean by mutableStateOf(false)
    override var skipDuplicates: Boolean by mutableStateOf(false)
    override var articleOpener: String by mutableStateOf("")
    override var alternateId: Boolean by mutableStateOf(false)
    override var summarizeOnOpen: Boolean by mutableStateOf(false)
    override var fetchOgImages: Boolean by mutableStateOf(false)
    override var trustAllCertificates: Boolean by mutableStateOf(false)
    override var blockRules: String by mutableStateOf("")
    override var allowRules: String by mutableStateOf("")
}

@Preview("Edit Feed Phone")
@Composable
private fun PreviewEditFeedScreenPhone() {
    PreviewTheme {
        EditFeedScreen(
            screenType = ScreenType.SINGLE,
            onNavigateUp = {},
            onOk = {},
            onCancel = {},
            viewState = EditFeedScreenState(),
        )
    }
}

@Preview("Edit Feed Foldable", device = Devices.FOLDABLE)
@Preview("Edit Feed Tablet", device = Devices.PIXEL_C)
@Composable
private fun PreviewEditFeedScreenLarge() {
    PreviewTheme {
        EditFeedScreen(
            screenType = ScreenType.DUAL,
            onNavigateUp = {},
            onOk = {},
            onCancel = {},
            viewState = EditFeedScreenState(),
        )
    }
}
