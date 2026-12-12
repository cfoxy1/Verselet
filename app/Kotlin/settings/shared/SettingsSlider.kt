package io.github.cfoxy1.verselet

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

object SettingsSlider {
    private const val PLUS_OR_MINUS_BUTTON_SIZE_DP = 40
    private const val PLUS_OR_MINUS_BUTTON_SYMBOL_FONT_SIZE_SP = 28
    private const val VALUE_TEXT_FONT_SIZE_SP = 16

    @Composable
    fun Show(
        smallestValue: Int,
        largestValue: Int,
        selectedValue: Int,
        unitTextShownAfterTheValue: String,
        onSelectionChanged: (Int) -> Unit
    ) {
        // Follows the finger while dragging, and starts over whenever the saved value is changed from outside
        var valueWhileDragging by remember(selectedValue) { mutableFloatStateOf(selectedValue.toFloat()) }

        // e.g. .3 means 30% from the left
        val sliderPositionAsDecimalFromZeroToOne = (valueWhileDragging - smallestValue) / (largestValue - smallestValue)

        Column(modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ShowPlusOrMinusButton(
                    symbolShownOnTheButton = "−",
                    onClick = { onSelectionChanged((selectedValue - 1).coerceAtLeast(smallestValue)) }
                )
                Slider(
                    value = valueWhileDragging,
                    onValueChange = { valueWhileDragging = it },
                    onValueChangeFinished = { onSelectionChanged(valueWhileDragging.roundToInt()) },
                    valueRange = smallestValue.toFloat()..largestValue.toFloat(),
                    steps = largestValue - smallestValue - 1,
                    modifier = Modifier.weight(1f)
                )
                ShowPlusOrMinusButton(
                    symbolShownOnTheButton = "+",
                    onClick = { onSelectionChanged((selectedValue + 1).coerceAtMost(largestValue)) }
                )
            }

            // The selected font size number value (displayed below the slider knob)
            Box(modifier = Modifier.fillMaxWidth().padding(horizontal = PLUS_OR_MINUS_BUTTON_SIZE_DP.dp)) {
                Text(
                    text = "${valueWhileDragging.roundToInt()}$unitTextShownAfterTheValue",
                    fontSize = VALUE_TEXT_FONT_SIZE_SP.sp,
                    // make the text below the slider knob follow the knob's position
                    modifier = Modifier.align(BiasAlignment(horizontalBias = sliderPositionAsDecimalFromZeroToOne * 2 - 1, verticalBias = -1f))
                )
            }
        }    
    }

    @Composable
    private fun ShowPlusOrMinusButton(symbolShownOnTheButton: String, onClick: () -> Unit) {
        IconButton(onClick = onClick, modifier = Modifier.size(PLUS_OR_MINUS_BUTTON_SIZE_DP.dp)) {
            Text(
                text = symbolShownOnTheButton,
                fontSize = PLUS_OR_MINUS_BUTTON_SYMBOL_FONT_SIZE_SP.sp,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}