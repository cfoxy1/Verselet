package io.github.cfoxy1.verselet

import androidx.compose.foundation.layout.offset
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

object SettingsSwitch {
    private const val SIZE_AS_A_MULTIPLE_OF_THE_STANDARD_SWITCH = 0.8f
    private const val SHIFT_TO_THE_LEFT_FOR_THE_SMALLER_SWITCH_DP = 5

    @Composable
    fun Show(isOn: Boolean, onSelectionChanged: (Boolean) -> Unit) {
        Switch(
            checked = isOn,
            onCheckedChange = onSelectionChanged,
            colors = SwitchDefaults.colors(checkedThumbColor = Color.White),
            modifier = Modifier
                .offset(x = (-SHIFT_TO_THE_LEFT_FOR_THE_SMALLER_SWITCH_DP).dp)
                .scale(SIZE_AS_A_MULTIPLE_OF_THE_STANDARD_SWITCH)
        )
    }
}