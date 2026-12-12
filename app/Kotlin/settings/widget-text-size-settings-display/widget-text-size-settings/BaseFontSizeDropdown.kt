package io.github.cfoxy1.verselet

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext

// keyForStorage is what is saved (same as the Java app): never change one, or a saved choice stops being found
enum class BaseFontSizeOption(val keyForStorage: String, val labelShownInTheDropdown: String, val sizeInSp: Int, val isDefault: Boolean) {
    VERY_SMALL("Very Small", "Very Small", 12, false),
    SMALL("Small", "Small", 16, false),
    MEDIUM("Medium", "Medium", 20, true),
    LARGE("Large", "Large", 24, false),
    VERY_LARGE("Very Large", "Very Large", 28, false)
}

object BaseFontSizeDropdown {
    val DEFAULT_SIZE_IN_SP = BaseFontSizeOption.entries.first { it.isDefault }.sizeInSp
    private const val KEY_IN_STORAGE_OF_THE_BASE_FONT_SIZE = "widget_font_size_sp"

    fun getCurrentlySelectedOption(context: Context): BaseFontSizeOption {
        val savedText = StorageUtils.loadTextFromAndroidStorage(context, KEY_IN_STORAGE_OF_THE_BASE_FONT_SIZE)
        return BaseFontSizeOption.entries.firstOrNull { it.keyForStorage == savedText }
            ?: BaseFontSizeOption.entries.first { it.isDefault }
    }

    @Composable
    fun Show() {
        val context = LocalContext.current
        var selectedOption by remember { mutableStateOf(getCurrentlySelectedOption(context)) }

        SettingsRow.ShowWithLabelOnTheLeft(
            labelOfTheSetting = "Base text size",
            control = {
                SettingsDropdown.Show(
                    allowedOptions = BaseFontSizeOption.entries,
                    selectedOption = selectedOption,
                    labelShownForEachOption = { it.labelShownInTheDropdown },
                    onSelectionChanged = { pickedOption ->
                        selectedOption = pickedOption
                        StorageUtils.saveTextToAndroidStorage(context, KEY_IN_STORAGE_OF_THE_BASE_FONT_SIZE, pickedOption.keyForStorage)
                        WidgetUtils.refreshWidgets(context)
                    }
                )
            }
        )
    }
}