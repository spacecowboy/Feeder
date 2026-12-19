package com.nononsenseapps.feeder.ui.compose.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.Surface
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.Preview
import com.nononsenseapps.feeder.ui.compose.theme.PreviewTheme

// Credit to
// https://www.devbitsandbytes.com/jetpack-compose-configuring-slider-with-label/
@Composable
fun SliderWithEndLabels(
    value: Float,
    startLabel: @Composable (RowScope.() -> Unit),
    endLabel: @Composable (RowScope.() -> Unit),
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    steps: Int = 0,
) {
    Column(
        modifier = modifier,
    ) {
        val sliderState = rememberSliderState(value = value, steps = steps, trackRange = valueRange)
        LaunchedEffect(value) {
            if (sliderState.value != value) sliderState.value = value
        }
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom,
            modifier = Modifier.fillMaxWidth(),
        ) {
            startLabel()
            endLabel()
        }

        Slider(
            state = sliderState,
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Preview
@Composable
private fun PreviewSliderWithEndLabels() {
    PreviewTheme {
        Surface {
            var value by remember {
                mutableFloatStateOf(1f)
            }
            SliderWithEndLabels(
                value = value,
                startLabel = {
                    Text(
                        "A",
                        style =
                            MaterialTheme.typography.bodyLarge
                                .merge(
                                    TextStyle(
                                        color = MaterialTheme.colorScheme.onBackground,
                                        fontSize = MaterialTheme.typography.bodyLarge.fontSize,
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
                                        color = MaterialTheme.colorScheme.onBackground,
                                        fontSize = MaterialTheme.typography.bodyLarge.fontSize * 2,
                                    ),
                                ),
                        modifier = Modifier.alignByBaseline(),
                    )
                },
                valueRange = 1f..2f,
                { value = it },
                steps = 9,
            )
        }
    }
}
