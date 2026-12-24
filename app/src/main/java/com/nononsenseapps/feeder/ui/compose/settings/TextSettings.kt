package com.nononsenseapps.feeder.ui.compose.settings

import android.content.res.Configuration.UI_MODE_NIGHT_NO
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.rounded.TextFormat
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonShapes
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import com.nononsenseapps.feeder.ui.compose.components.ChoiceOption
import com.nononsenseapps.feeder.ui.compose.components.RoundedSettingsCard
import com.nononsenseapps.feeder.ui.compose.components.RoundedSettingsSection
import com.nononsenseapps.feeder.ui.compose.components.SectionItem
import com.nononsenseapps.feeder.ui.compose.components.safeSemantics
import com.nononsenseapps.feeder.ui.compose.theme.LocalDimens
import com.nononsenseapps.feeder.ui.compose.theme.LocalTypographySettings
import com.nononsenseapps.feeder.ui.compose.theme.PreviewTheme
import com.nononsenseapps.feeder.ui.compose.theme.SensibleTopAppBar
import com.nononsenseapps.feeder.ui.compose.utils.LocalWindowSizeMetrics
import com.nononsenseapps.feeder.ui.compose.utils.PreviewThemes
import com.nononsenseapps.feeder.ui.compose.utils.ProvideScaledText
import com.nononsenseapps.feeder.ui.compose.utils.ScreenType
import com.nononsenseapps.feeder.ui.compose.utils.getScreenType
import com.nononsenseapps.feeder.util.ToastMaker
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

    val windowSize = LocalWindowSizeMetrics.current
    val screenType by remember(windowSize) {
        derivedStateOf {
            getScreenType(windowSize)
        }
    }

    LaunchedEffect(viewState.errorToDisplay) {
        if (viewState.errorToDisplay != null) {
            val toastMaker: ToastMaker = textSettingsViewModel.di.direct.instance()

            when (viewState.errorToDisplay) {
                is AddFontError -> {
                    toastMaker.makeToast(R.string.could_not_add_font)
                }
                is RemoveFontError -> {
                    toastMaker.makeToast(R.string.could_not_remove_font)
                }
                else -> {
                    toastMaker.makeToast(R.string.something_went_wrong)
                }
            }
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
                title = stringResource(R.string.text_settings),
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
        TextSettingsView(
            viewState = viewState,
            onEvent = textSettingsViewModel::onEvent,
            screenType = screenType,
            modifier =
                Modifier
                    .padding(padding)
                    .navigationBarsPadding(),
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
    Box(
        contentAlignment = Alignment.TopCenter,
        modifier =
            modifier
                .fillMaxWidth(),
    ) {
        if (screenType == ScreenType.DUAL) {
            TextSettingsDualPane(
                viewState = viewState,
                onEvent = onEvent,
            )
        } else {
            TextSettingsSinglePane(
                viewState = viewState,
                onEvent = onEvent,
            )
        }
    }
}

@Composable
fun TextSettingsSinglePane(
    viewState: FontSettingsState,
    onEvent: (FontSettingsEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val dimens = LocalDimens.current
    val scrollState = rememberScrollState()

    Column(
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier =
            Modifier
                .padding(horizontal = dimens.margin, vertical = 8.dp)
                .width(dimens.maxContentWidth)
                .verticalScroll(scrollState)
                .then(modifier),
    ) {
        FontSection(
            viewState = viewState,
            onEvent = onEvent,
        )
        TextScaleSection(
            viewState = viewState,
            onEvent = onEvent,
        )
        RoundedSettingsCard(title = stringResource(R.string.text_preview)) {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(16.dp),
            ) {
                PreviewStyleToggle(
                    viewState = viewState,
                    onEvent = onEvent,
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                )
                PreviewFontContent(viewState)
            }
        }
    }
}

@Composable
fun TextSettingsDualPane(
    viewState: FontSettingsState,
    onEvent: (FontSettingsEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val dimens = LocalDimens.current

    Row(
        modifier =
            Modifier
                .width(dimens.maxContentWidth)
                .then(modifier),
    ) {
        val leftScrollState = rememberScrollState()

        Column(
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier =
                Modifier
                    .weight(1f, fill = true)
                    .padding(horizontal = dimens.margin, vertical = 8.dp)
                    .verticalScroll(leftScrollState),
        ) {
            FontSection(
                viewState = viewState,
                onEvent = onEvent,
            )
            TextScaleSection(
                viewState = viewState,
                onEvent = onEvent,
            )
            RoundedSettingsCard(title = stringResource(R.string.text_preview)) {
                PreviewStyleToggle(
                    viewState = viewState,
                    onEvent = onEvent,
                    modifier =
                        Modifier
                            .padding(16.dp)
                            .align(Alignment.CenterHorizontally),
                )
            }
        }

        val rightScrollState = rememberScrollState()

        Column(
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier =
                Modifier
                    .weight(1f, fill = true)
                    .padding(horizontal = dimens.margin, vertical = 8.dp)
                    .verticalScroll(rightScrollState),
        ) {
            RoundedSettingsCard {
                PreviewFontContent(
                    viewState = viewState,
                    modifier = Modifier.padding(16.dp),
                )
            }
        }
    }
}

@Composable
fun FontSection(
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
                yield(
                    UiFontOption(
                        name = addFontString,
                        realOption = null,
                    ),
                )
                for (font in viewState.fontOptions) {
                    yield(
                        UiFontOption.fromFontSelection(font, systemDefaultString),
                    )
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

    val items = mutableListOf<SectionItem>()

    items +=
        SectionItem.MultipleChoiceItem(
            icon = Icons.Rounded.TextFormat,
            title = stringResource(R.string.font),
            selected = currentUiFontOption,
            options = {
                uiFontOptions.map {
                    ChoiceOption(value = it, label = it.name)
                }
            },
            onSelected = {
                if (it.realOption == null) {
                    try {
                        addFontPicker.launch(
                            arrayOf(
                                "application/x-font-ttf",
                                "font/ttf",
                            ),
                        )
                    } catch (_: Exception) {
                        // ActivityNotFoundException
                        // TODO message
                    }
                } else {
                    onEvent(FontSettingsEvent.SetSansSerifFont(it.realOption))
                }
            },
        )

    val userFont = viewState.sansSerifFont as? FontSelection.UserFont
    if (userFont != null) {
        items +=
            SectionItem.ActionItem(
                icon = Icons.Default.Delete,
                title = stringResource(R.string.remove),
                key = "remove_font",
                trailingIcon = null,
                onClick = {
                    onEvent(FontSettingsEvent.RemoveFont(userFont))
                },
            )
    }

    RoundedSettingsSection(
        items = items,
        modifier = modifier,
    )
}

@Composable
fun TextScaleSection(
    viewState: FontSettingsState,
    onEvent: (FontSettingsEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val textScaleText = stringResource(id = R.string.text_scale)

    RoundedSettingsCard(
        title = textScaleText,
        modifier = modifier,
    ) {
        ScaleSetting(
            currentValue = viewState.fontScale,
            onValueChange = {
                onEvent(FontSettingsEvent.SetFontScale(it))
            },
            valueRange = 1f..2f,
            steps = 9,
            modifier =
                Modifier
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .safeSemantics(mergeDescendants = true) {
                        contentDescription = textScaleText
                    },
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun PreviewStyleToggle(
    viewState: FontSettingsState,
    onEvent: (FontSettingsEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
    ) {
        StyleToggleButton(
            checked = viewState.previewBold,
            onCheckedChange = {
                onEvent(FontSettingsEvent.SetPreviewBold(it))
            },
            label = stringResource(R.string.bold),
            shapes = ButtonGroupDefaults.connectedLeadingButtonShapes(),
        )

        StyleToggleButton(
            checked = viewState.previewItalic,
            onCheckedChange = {
                onEvent(FontSettingsEvent.SetPreviewItalic(it))
            },
            label = stringResource(R.string.italic),
            shapes = ButtonGroupDefaults.connectedTrailingButtonShapes(),
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun StyleToggleButton(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    label: String,
    shapes: ToggleButtonShapes,
    modifier: Modifier = Modifier,
) {
    ToggleButton(
        checked = checked,
        onCheckedChange = onCheckedChange,
        shapes = shapes,
        modifier = modifier,
    ) {
        // Fixed-size slot so the button doesn't change width when toggled
        Box(
            modifier = Modifier.size(18.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (checked) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = null,
                )
            }
        }
        Spacer(Modifier.size(8.dp))
        Text(label)
    }
}

@Composable
fun ColumnScope.TextSettingsContent(
    viewState: FontSettingsState,
    onEvent: (FontSettingsEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    FontSection(
        viewState = viewState,
        onEvent = onEvent,
        modifier = modifier,
    )
    TextScaleSection(
        viewState = viewState,
        onEvent = onEvent,
    )
    RoundedSettingsCard(title = stringResource(R.string.text_preview)) {
        PreviewStyleToggle(
            viewState = viewState,
            onEvent = onEvent,
            modifier =
                Modifier
                    .padding(16.dp)
                    .align(Alignment.CenterHorizontally),
        )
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
    val dimens = LocalDimens.current
    val safeCurrentValue = currentValue.coerceIn(valueRange)
    // People using screen readers probably don't care that much about text size
    // so no point in adding screen reader action?
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier =
            modifier
                .width(dimens.maxContentWidth)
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
                        MaterialTheme.typography.bodyLarge
                            .merge(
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
                        MaterialTheme.typography.bodyLarge
                            .merge(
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
fun PreviewFontContent(
    viewState: FontSettingsState,
    modifier: Modifier = Modifier,
) {
    val textPreviewText = stringResource(id = R.string.text_preview)
    val fontWeight =
        remember(viewState.previewBold) {
            if (viewState.previewBold) {
                FontWeight.Bold
            } else {
                FontWeight.Normal
            }
        }

    val fontStyle =
        remember(viewState.previewItalic) {
            if (viewState.previewItalic) {
                FontStyle.Italic
            } else {
                FontStyle.Normal
            }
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

    val sampleModifier =
        Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .safeSemantics {
                contentDescription = textPreviewText
            }

    ProvideScaledText(style = previewStyle) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = modifier,
        ) {
            Text(
                "The quick brown fox jumps over the lazy dog.",
                textAlign = TextAlign.Left,
                modifier = sampleModifier,
            )
            Text(
                "В чащах юга жил-был цитрус... да, но фальшивый экземпляр!",
                textAlign = TextAlign.Left,
                modifier = sampleModifier,
            )
            Text(
                "Η γρήγορη καφέ αλεπού πηδάει πάνω από τον τεμπέλη σκύλο",
                textAlign = TextAlign.Left,
                modifier = sampleModifier,
            )
            Text(
                "كل إنسان يولد حراً ومتساوياً في الكرامة والحقوق",
                textAlign = TextAlign.Right,
                modifier = sampleModifier,
            )
            Text(
                "כל בני האדם נולדו חופשיים ושווים בכבודם ובזכויותיהם",
                textAlign = TextAlign.Right,
                modifier = sampleModifier,
            )
            Text(
                "सभी मनुष्य स्वतंत्र और समान अधिकारों के साथ जन्म लेते",
                textAlign = TextAlign.Left,
                modifier = sampleModifier,
            )
            Text(
                "人人生而自由",
                textAlign = TextAlign.Left,
                modifier = sampleModifier,
            )
            Text(
                "日本語の漢字ひらがなカタカナ",
                textAlign = TextAlign.Left,
                modifier = sampleModifier,
            )
            Text(
                "모든 인간은 태어날 때부터 자유롭고 평등하다",
                textAlign = TextAlign.Left,
                modifier = sampleModifier,
            )
            Text(
                "มนุษย์ทุกคนเกิดมาอิสระและเท่าเทียมกันในศักดิ์ศรีและสิทธิ",
                textAlign = TextAlign.Left,
                modifier = sampleModifier,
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
    name = "Search with results Foldable",
    device = Devices.PIXEL_FOLD,
    uiMode = UI_MODE_NIGHT_NO,
)
@Preview(
    name = "Search with results Tablet",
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
