package io.github.cfoxy1.verselet

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

object PreciseFontSizeSlider {
    const val SMALLEST_SIZE_IN_SP = 10
    const val LARGEST_SIZE_IN_SP = 60

    private const val KEY_IN_STORAGE_OF_THE_PRECISE_FONT_SIZE = "precise_widget_text_size_in_sp"

    // Null when nothing is saved yet, otherwise the saved size kept inside the slider's range
    fun getSavedSizeInSp(context: Context): Int? {
        val savedText = StorageUtils.loadTextFromAndroidStorage(context, KEY_IN_STORAGE_OF_THE_PRECISE_FONT_SIZE)
        return savedText?.toIntOrNull()?.coerceIn(SMALLEST_SIZE_IN_SP, LARGEST_SIZE_IN_SP)
    }

    fun saveSizeInSp(context: Context, sizeInSp: Int) {
        StorageUtils.saveTextToAndroidStorage(context, KEY_IN_STORAGE_OF_THE_PRECISE_FONT_SIZE, sizeInSp.toString())
    }

    @Composable
    fun Show(selectedSizeInSp: Int, onSelectionChanged: (Int) -> Unit) {
        val context = LocalContext.current

        SettingsRow.ShowWithLabelOnTop(
            labelOfTheSetting = "Largest text size",
            control = {
                SettingsSlider.Show(
                    smallestValue = SMALLEST_SIZE_IN_SP,
                    largestValue = LARGEST_SIZE_IN_SP,
                    selectedValue = selectedSizeInSp,
                    unitTextShownAfterTheValue = " sp",
                    onSelectionChanged = { newSizeInSp ->
                        saveSizeInSp(context, newSizeInSp)
                        WidgetUtils.refreshWidgets(context)
                        onSelectionChanged(newSizeInSp)
                    }
                )
            }
        )
    }
}