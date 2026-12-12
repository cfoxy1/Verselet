package io.github.cfoxy1.verselet

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp


object SettingsDropdown {
    private const val OPTION_IN_THE_LIST_FONT_SIZE_SP = 20
    private const val LONGEST_SELECTED_OPTION_IN_LINES = 3
    private val BACKGROUND_OF_THE_SELECTED_OPTION_IN_THE_LIST = Color(0x1A000000)

    @Composable
    fun <OptionType> Show(
        allowedOptions: List<OptionType>,
        selectedOption: OptionType,
        labelShownForEachOption: (OptionType) -> String,
        onSelectionChanged: (OptionType) -> Unit,
        fontFamilyOfEachOption: (OptionType) -> FontFamily? = { null }
    ) {
        var isTheMenuOpen by remember { mutableStateOf(false) }

        Box {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.clickable { isTheMenuOpen = true }
            ) {
                Text(
                    text = labelShownForEachOption(selectedOption),
                    fontSize = SettingsRow.TEXT_FONT_SIZE_SP.sp,
                    lineHeight = SettingsRow.TEXT_LINE_HEIGHT_SP.sp,
                    maxLines = LONGEST_SELECTED_OPTION_IN_LINES,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Icon(imageVector = Icons.Filled.ArrowDropDown, contentDescription = "Choose an option")
            }
            DropdownMenu(expanded = isTheMenuOpen, onDismissRequest = { isTheMenuOpen = false }) {
                allowedOptions.forEach { optionOfThisRow ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = labelShownForEachOption(optionOfThisRow),
                                fontSize = OPTION_IN_THE_LIST_FONT_SIZE_SP.sp,
                                fontFamily = fontFamilyOfEachOption(optionOfThisRow)
                            )
                        },
                        onClick = {
                            isTheMenuOpen = false
                            onSelectionChanged(optionOfThisRow)
                        },
                        // make the selected dropdown option highlighted in the dropdown options list
                        modifier = if (optionOfThisRow == selectedOption) Modifier.background(BACKGROUND_OF_THE_SELECTED_OPTION_IN_THE_LIST) else Modifier
                    )
                }
            }
        }
    }
}