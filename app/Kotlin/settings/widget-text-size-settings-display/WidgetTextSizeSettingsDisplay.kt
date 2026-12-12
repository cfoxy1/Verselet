package io.github.cfoxy1.verselet

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import kotlin.math.min
import kotlin.math.roundToInt

// Only used for the slider's starting size for now, the dropdown's auto-grow of short verses is not ported to Kotlin yet
private const val LARGEST_AUTOMATIC_FONT_SIZE_AS_A_MULTIPLE_OF_THE_BASE_FONT_SIZE = 1.5f

object WidgetTextSizeSettingsDisplay {
    // The one place the widget and the worker ask for the text size: the slider's size when the switch is on, else the dropdown's
    fun getSelectedFontSizeInSp(context: Context): Int {
        return if (UsePreciseFontSizeSwitch.isFlippedOn(context)) {
            PreciseFontSizeSlider.getSavedSizeInSp(context) ?: BaseFontSizeDropdown.DEFAULT_SIZE_IN_SP
        } else {
            BaseFontSizeDropdown.getCurrentlySelectedOption(context).sizeInSp
        }
    }

    @Composable
    fun DisplayFontSizeControls() {
        val context = LocalContext.current
        var isThePreciseFontSizeOn by remember { mutableStateOf(UsePreciseFontSizeSwitch.isFlippedOn(context)) }
        var preciseFontSizeInSp by remember {
            mutableIntStateOf(PreciseFontSizeSlider.getSavedSizeInSp(context) ?: BaseFontSizeDropdown.DEFAULT_SIZE_IN_SP)
        }

        UsePreciseFontSizeSwitch.Show(
            isUsingThePreciseFontSize = isThePreciseFontSizeOn,
            onSelectionChanged = { isNowOn ->
                isThePreciseFontSizeOn = isNowOn
                if (isNowOn) {
                    // The slider starts at the largest size the dropdown's choice could reach, like the Java app
                    val startingSizeInSp = (BaseFontSizeDropdown.getCurrentlySelectedOption(context).sizeInSp * LARGEST_AUTOMATIC_FONT_SIZE_AS_A_MULTIPLE_OF_THE_BASE_FONT_SIZE).roundToInt()
                    preciseFontSizeInSp = min(PreciseFontSizeSlider.LARGEST_SIZE_IN_SP, startingSizeInSp)
                    PreciseFontSizeSlider.saveSizeInSp(context, preciseFontSizeInSp)
                }
                WidgetUtils.refreshWidgets(context)
            }
        )

        if (isThePreciseFontSizeOn) {
            PreciseFontSizeSlider.Show(selectedSizeInSp = preciseFontSizeInSp, onSelectionChanged = { preciseFontSizeInSp = it })
        } else {
            BaseFontSizeDropdown.Show()
        }
    }
}