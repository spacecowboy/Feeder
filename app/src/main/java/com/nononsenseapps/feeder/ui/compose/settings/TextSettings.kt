package com.nononsenseapps.feeder.ui.compose.settings

import android.content.res.Configuration.UI_MODE_NIGHT_NO
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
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
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MultiChoiceSegmentedButtonRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Devices
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nononsenseapps.feeder.R
import com.nononsenseapps.feeder.archmodel.AddFontError
import com.nononsenseapps.feeder.archmodel.RemoveFontError
import com.nononsenseapps.feeder.ui.compose.components.safeSemantics
import com.nononsenseapps.feeder.ui.compose.theme.LocalTypographySettings
import com.nononsenseapps.feeder.ui.compose.theme.PreviewTheme
import com.nononsenseapps.feeder.ui.compose.theme.SensibleTopAppBar
import com.nononsenseapps.feeder.ui.compose.utils.ImmutableHolder
import com.nononsenseapps.feeder.ui.compose.utils.LocalWindowSizeMetrics
import com.nononsenseapps.feeder.ui.compose.utils.PreviewThemes
import com.nononsenseapps.feeder.ui.compose.utils.ProvideScaledText
import com.nononsenseapps.feeder.ui.compose.utils.ScreenType
import com.nononsenseapps.feeder.ui.compose.utils.getScreenType
import com.nononsenseapps.feeder.util.ActivityLauncher
import com.nononsenseapps.feeder.util.ToastMaker
import com.nononsenseapps.feeder.util.openGithubIssues
import org.kodein.di.compose.LocalDI
import org.kodein.di.direct
import org.kodein.di.instance

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TextSettingsScreen(
    onNavigateUp: () -> Unit,
    textSettingsViewModel: TextSettingsViewModel,
    modifier: Modifier = Modifier,
) {
    val viewState by textSettingsViewModel.viewState.collectAsStateWithLifecycle()
    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()
    val activityLauncher: ActivityLauncher by LocalDI.current.instance()

    val windowSize = LocalWindowSizeMetrics.current
    val screenType by remember(windowSize) {
        derivedStateOf { getScreenType(windowSize) }
    }

    LaunchedEffect(viewState.errorToDisplay) {
        if (viewState.errorToDisplay != null) {
            val toastMaker: ToastMaker = textSettingsViewModel.di.direct.instance()
            when (viewState.errorToDisplay) {
                is AddFontError -> toastMaker.makeToast(R.string.could_not_add_font)
                is RemoveFontError -> toastMaker.makeToast(R.string.could_not_remove_font)
                else -> toastMaker.makeToast(R.string.something_went_wrong)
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
                title = stringResource(R.string.text_settings),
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
        TextSettingsView(
            viewState = viewState,
            onEvent = textSettingsViewModel::onEvent,
            screenType = screenType,
            modifier =
                Modifier
                    .padding(padding)
                    .padding(horizontal = 16.dp)
                    .fillMaxWidth(),
        )
    }
}

@Composable
fun TextSettingsView(
    viewState: FontSettingsState,
    onEvent: (FontSettingsEvent) -> Unit,
    screenType: ScreenType,
    modifier: Modifier = Modifier,
) {
    if (screenType == ScreenType.DUAL) {
        TextSettingsDualPane(
            viewState = viewState,
            onEvent = onEvent,
            modifier = modifier,
        )
    } else {
        TextSettingsSinglePane(
            viewState = viewState,
            onEvent = onEvent,
            modifier = modifier,
        )
    }
}

@Composable
fun TextSettingsSinglePane(
    viewState: FontSettingsState,
    onEvent: (FontSettingsEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scrollState = rememberScrollState()

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier =
            Modifier
                .verticalScroll(scrollState)
                .then(modifier),
    ) {
        TextSettingsCardGroup(
            title = stringResource(R.string.font),
            {
                TextSettingsContent(viewState = viewState, onEvent = onEvent)
            },
        )

        TextSettingsCardGroup(
            title = stringResource(R.string.text_scale),
            {
                ScaleSetting(
                    currentValue = viewState.fontScale,
                    onValueChange = { onEvent(FontSettingsEvent.SetFontScale(it)) },
                    valueRange = 1f..2f,
                    steps = 9,
                )
            },
        )

        TextSettingsCardGroup(
            title = stringResource(R.string.text_preview),
            {
                PreviewFontContent(viewState)
            },
        )

        Spacer(modifier = Modifier.navigationBarsPadding())
    }
}

@Composable
fun TextSettingsDualPane(
    viewState: FontSettingsState,
    onEvent: (FontSettingsEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier =
                Modifier
                    .weight(1f, fill = true)
                    .padding(horizontal = 8.dp),
        ) {
            TextSettingsCardGroup(
                title = stringResource(R.string.font),
                {
                    TextSettingsContent(viewState = viewState, onEvent = onEvent)
                },
            )

            TextSettingsCardGroup(
                title = stringResource(R.string.text_scale),
                {
                    ScaleSetting(
                        currentValue = viewState.fontScale,
                        onValueChange = { onEvent(FontSettingsEvent.SetFontScale(it)) },
                        valueRange = 1f..2f,
                        steps = 9,
                    )
                },
            )
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier =
                Modifier
                    .weight(1f, fill = true)
                    .padding(horizontal = 8.dp),
        ) {
            TextSettingsCardGroup(
                title = stringResource(R.string.text_preview),
                {
                    PreviewFontContent(viewState)
                },
            )
        }
    }
}

// ─── Card group wrapper ──────────────────────────────────────────────────────

@Composable
private fun TextSettingsCardGroup(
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

// ─── Content composables ─────────────────────────────────────────────────────

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ColumnScope.TextSettingsContent(
    viewState: FontSettingsState,
    onEvent: (FontSettingsEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val systemDefaultString = stringResource(R.string.system_default)
    val addFontString = stringResource(R.string.add_font)

    val currentUiFontOption =
        remember(viewState.sansSerifFont, systemDefaultString) {
            UiFontOption.fromFontSelection(viewState.sansSerifFont, systemDefaultString)
        }

    val uiFontOptions: List<UiFontOption> =
        remember(viewState.fontOptions, systemDefaultString, addFontString) {
            sequence {
                yield(UiFontOption(name = addFontString, realOption = null))
                for (font in viewState.fontOptions) {
                    yield(UiFontOption.fromFontSelection(font, systemDefaultString))
                }
            }.sortedBy { value ->
                when (value.realOption) {
                    FontSelection.RobotoFlex -> "10"
                    FontSelection.SystemDefault -> "30"
                    is FontSelection.UserFont -> "40 ${value.name}"
                    null -> "50"
                }
            }.toList()
        }

    val addFontPicker =
        rememberLauncherForActivityResult(
            ActivityResultContracts.OpenDocument(),
        ) { uri ->
            if (uri != null) {
                onEvent(FontSettingsEvent.AddFont(uri))
            }
        }

    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            MenuSetting(
                title = stringResource(R.string.font),
                currentValue = currentUiFontOption,
                values = ImmutableHolder(uiFontOptions),
                onSelection = {
                    if (it.realOption == null) {
                        try {
                            addFontPicker.launch(
                                arrayOf("application/x-font-ttf", "font/ttf"),
                            )
                        } catch (_: Exception) {
                        }
                    } else {
                        onEvent(FontSettingsEvent.SetSansSerifFont(it.realOption))
                    }
                },
                icon = null,
                modifier = Modifier.weight(1f, fill = true),
            )

            if (viewState.sansSerifFont is FontSelection.UserFont) {
                IconButton(
                    onClick = {
                        onEvent(FontSettingsEvent.RemoveFont(viewState.sansSerifFont))
                    },
                ) {
                    Icon(
                        Icons.Default.Delete,
                        contentDescription = stringResource(R.string.remove),
                    )
                }
            }
        }

        MultiChoiceSegmentedButtonRow {
            SegmentedButton(
                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                checked = viewState.previewBold,
                onCheckedChange = {
                    onEvent(FontSettingsEvent.SetPreviewBold(!viewState.previewBold))
                },
            ) {
                Text(stringResource(R.string.bold))
            }

            SegmentedButton(
                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                checked = viewState.previewItalic,
                onCheckedChange = {
                    onEvent(FontSettingsEvent.SetPreviewItalic(!viewState.previewItalic))
                },
            ) {
                Text(stringResource(R.string.italic))
            }
        }
    }
}

@Composable
fun ScaleSetting(
    currentValue: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    steps: Int,
    modifier: Modifier = Modifier,
) {
    val safeCurrentValue = currentValue.coerceIn(valueRange)
    val textScaleText = stringResource(id = R.string.text_scale)

    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier =
            modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .heightIn(min = 64.dp)
                .safeSemantics(mergeDescendants = true) {
                    stateDescription = "%.1fx".format(safeCurrentValue)
                },
    ) {
        SliderWithEndLabels(
            value = safeCurrentValue,
            startLabel = {
                Text(
                    "A",
                    style =
                        MaterialTheme.typography.bodyLarge.merge(
                            TextStyle(
                                fontSize = MaterialTheme.typography.bodyLarge.fontSize * valueRange.start,
                            ),
                        ),
                    modifier = Modifier.alignByBaseline(),
                )
            },
            endLabel = {
                Text(
                    "A",
                    style =
                        MaterialTheme.typography.bodyLarge.merge(
                            TextStyle(
                                fontSize = MaterialTheme.typography.bodyLarge.fontSize * valueRange.endInclusive,
                            ),
                        ),
                    modifier = Modifier.alignByBaseline(),
                )
            },
            valueRange = valueRange,
            onValueChange = onValueChange,
            steps = steps,
        )
    }
}

@Composable
fun ColumnScope.PreviewFontContent(
    viewState: FontSettingsState,
    modifier: Modifier = Modifier,
) {
    val textPreviewText = stringResource(id = R.string.text_preview)
    val fontWeight =
        remember(viewState.previewBold) {
            if (viewState.previewBold) FontWeight.Bold else FontWeight.Normal
        }
    val fontStyle =
        remember(viewState.previewItalic) {
            if (viewState.previewItalic) FontStyle.Italic else FontStyle.Normal
        }

    val previewStyle =
        MaterialTheme.typography.bodyMedium.copy(
            fontWeight = fontWeight,
            fontStyle = fontStyle,
            fontFamily =
                when (viewState.previewMonospace) {
                    true -> LocalTypographySettings.current.monoFontFamily
                    false -> LocalTypographySettings.current.sansFontFamily
                },
        )

    ProvideScaledText(style = previewStyle) {
        Column(
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.padding(horizontal = 20.dp),
        ) {
            Text(
                "The quick brown fox jumps over the lazy dog.",
                textAlign = TextAlign.Left,
                modifier = Modifier.safeSemantics { contentDescription = textPreviewText },
            )
            Text(
                "В чащах юга жил-был цитрус... да, но фальшивый экземпляр!",
                textAlign = TextAlign.Left,
                modifier = Modifier.safeSemantics { contentDescription = textPreviewText },
            )
            Text(
                "Η γρήγορη καφέ αλεπού πηδάει πάνω από τον τεμπέλη σκύλο",
                textAlign = TextAlign.Left,
                modifier = Modifier.safeSemantics { contentDescription = textPreviewText },
            )
            Text(
                "كل إنسان يولد حراً ومتساوياً في الكرامة والحقوق",
                textAlign = TextAlign.Right,
                modifier = Modifier.safeSemantics { contentDescription = textPreviewText },
            )
            Text(
                "כל בני האדם נולדו חופשיים ושווים בכבודם ובזכויותיהם",
                textAlign = TextAlign.Right,
                modifier = Modifier.safeSemantics { contentDescription = textPreviewText },
            )
            Text(
                "सभी मनुष्य स्वतंत्र और समान अधिकारों के साथ जन्म लेते",
                textAlign = TextAlign.Left,
                modifier = Modifier.safeSemantics { contentDescription = textPreviewText },
            )
            Text(
                "人人生而自由",
                textAlign = TextAlign.Left,
                modifier = Modifier.safeSemantics { contentDescription = textPreviewText },
            )
            Text(
                "日本語の漢字ひらがなカタカナ",
                textAlign = TextAlign.Left,
                modifier = Modifier.safeSemantics { contentDescription = textPreviewText },
            )
            Text(
                "모든 인간은 태어날 때부터 자유롭고 평등하다",
                textAlign = TextAlign.Left,
                modifier = Modifier.safeSemantics { contentDescription = textPreviewText },
            )
            Text(
                "มนุษย์ทุกคนเกิดมาอิสระและเท่าเทียมกันในศักดิ์ศรีและสิทธิ",
                textAlign = TextAlign.Left,
                modifier = Modifier.safeSemantics { contentDescription = textPreviewText },
            )
        }
    }
}

@Immutable
data class UiFontOption(
    val name: String,
    val realOption: FontSelection?,
) {
    override fun toString(): String = name

    companion object {
        fun fromFontSelection(
            fontSelection: FontSelection,
            systemDefaultString: String,
        ): UiFontOption =
            UiFontOption(
                name =
                    when (fontSelection) {
                        is FontSelection.RobotoFlex -> "Roboto"
                        is FontSelection.SystemDefault -> systemDefaultString
                        is FontSelection.UserFont -> fontSelection.path.substringAfter("/")
                    },
                realOption = fontSelection,
            )
    }
}

@Composable
@PreviewThemes
private fun PreviewSingle() {
    PreviewTheme {
        Surface(
            color = MaterialTheme.colorScheme.background,
            modifier = Modifier,
        ) {
            Box(modifier = Modifier.padding(8.dp)) {
                TextSettingsSinglePane(
                    viewState = FontSettingsState(),
                    onEvent = {},
                )
            }
        }
    }
}

@Preview(
    name = "Dual Pane Foldable",
    device = Devices.PIXEL_FOLD,
    uiMode = UI_MODE_NIGHT_NO,
)
@Preview(
    name = "Dual Pane Tablet",
    device = Devices.PIXEL_C,
    uiMode = UI_MODE_NIGHT_NO,
)
@Composable
private fun PreviewDual() {
    PreviewTheme {
        Surface(
            color = MaterialTheme.colorScheme.background,
            modifier = Modifier,
        ) {
            Box(modifier = Modifier.padding(8.dp)) {
                TextSettingsDualPane(
                    viewState = FontSettingsState(),
                    onEvent = {},
                )
            }
        }
    }
}
