package io.github.cfoxy1.verselet

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

object UsePreciseFontSizeSwitch {
    private const val KEY_IN_STORAGE_OF_USING_THE_PRECISE_FONT_SIZE = "using_the_precise_widget_text_size"

    // Saved as the text "true" or "false" like the Java app, and off when nothing is saved
    fun isFlippedOn(context: Context): Boolean {
        return StorageUtils.loadTextFromAndroidStorage(context, KEY_IN_STORAGE_OF_USING_THE_PRECISE_FONT_SIZE) == "true"
    }

    @Composable
    fun Show(isUsingThePreciseFontSize: Boolean, onSelectionChanged: (Boolean) -> Unit) {
        val context = LocalContext.current

        SettingsRow.ShowWithLabelOnTheLeft(
            labelOfTheSetting = "Precise text size",
            isTheControlCenteredVertically = true,
            control = {
                SettingsSwitch.Show(
                    isOn = isUsingThePreciseFontSize,
                    onSelectionChanged = { newValue ->
                        StorageUtils.saveTextToAndroidStorage(context, KEY_IN_STORAGE_OF_USING_THE_PRECISE_FONT_SIZE, newValue.toString())
                        onSelectionChanged(newValue)
                    }
                )
            }
        )
    }
}