package io.github.cfoxy1.verselet

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily

// keyForStorage is what is saved: never change one, or a saved choice stops being found
enum class AppFontOption(
    val keyForStorage: String,
    val labelShownInTheDropdown: String,
    val fontFamily: FontFamily,
    val sizeMultipleForTheSameLookAsTheDefaultFont: Float,
    val isDefault: Boolean
) {
    PHONES_OWN_FONT("default", "Default", FontFamily.Default, 1f, false),
    DM_SANS("dm_sans", "DM Sans", FontFamily(Font(R.font.dm_sans)), 1.02f, true),
    INTER("inter", "Inter", FontFamily(Font(R.font.inter)), 0.97f, false),
    LATO("lato", "Lato", FontFamily(Font(R.font.lato)), 1.02f, false),
    NEWSREADER("newsreader", "Newsreader", FontFamily(Font(R.font.newsreader)), 1.14f, false),
    SOURCE_SERIF_4("source_serif_4", "Source Serif 4", FontFamily(Font(R.font.source_serif_4)), 1.05f, false)
}

object AppFontDropdown {
    private const val KEY_IN_STORAGE_OF_THE_APP_FONT = "app_font"

    var currentlySelectedOption by mutableStateOf(AppFontOption.entries.first { it.isDefault })
        private set

    // Called once when the app starts, before the screen is drawn
    fun loadSelectedOptionFromStorage(context: Context) {
        val savedKey = StorageUtils.loadTextFromAndroidStorage(context, KEY_IN_STORAGE_OF_THE_APP_FONT)
        val savedOption = AppFontOption.entries.firstOrNull { it.keyForStorage == savedKey }
        if (savedOption != null) {
            currentlySelectedOption = savedOption
        }
    }

    @Composable
    fun Show() {
        val context = LocalContext.current

        SettingsRow.ShowWithLabelOnTheLeft(
            labelOfTheSetting = "Font",
            control = {
                SettingsDropdown.Show(
                    allowedOptions = AppFontOption.entries,
                    selectedOption = currentlySelectedOption,
                    labelShownForEachOption = { it.labelShownInTheDropdown },
                    fontFamilyOfEachOption = { it.fontFamily },
                    onSelectionChanged = { pickedOption ->
                        StorageUtils.saveTextToAndroidStorage(context, KEY_IN_STORAGE_OF_THE_APP_FONT, pickedOption.keyForStorage)
                        currentlySelectedOption = pickedOption
                    }
                )
            }
        )
    }
}