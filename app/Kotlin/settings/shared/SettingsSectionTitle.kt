package io.github.cfoxy1.verselet

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object SettingsSectionTitle {
    private const val FONT_SIZE_SP = 16
    private const val SCREEN_SIDE_MARGIN_DP = 16
    private const val SPACE_ABOVE_DP = 16
    private const val SPACE_BELOW_DP = 4

    @Composable
    fun Show(titleOfTheSection: String) {
        Text(
            text = titleOfTheSection.uppercase(),
            color = MaterialTheme.colorScheme.primary,
            fontSize = FONT_SIZE_SP.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = SCREEN_SIDE_MARGIN_DP.dp, end = SCREEN_SIDE_MARGIN_DP.dp, top = SPACE_ABOVE_DP.dp, bottom = SPACE_BELOW_DP.dp)
        )
    }
}