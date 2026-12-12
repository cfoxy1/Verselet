package io.github.cfoxy1.verselet

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object SettingsRow {
    const val TEXT_FONT_SIZE_SP = 22
    const val TEXT_LINE_HEIGHT_SP = 28

    private const val SCREEN_SIDE_MARGIN_DP = 16
    private const val LABEL_ON_THE_LEFT_ROW_SPACE_ABOVE_AND_BELOW_DP = 12
    private const val LABEL_ON_TOP_ROW_SPACE_ABOVE_DP = 16
    private const val LABEL_ON_TOP_ROW_SPACE_BELOW_DP = 12
    private const val LABEL_ON_TOP_ROW_SPACE_UNDER_THE_LABEL_DP = 20

    @Composable
        fun ShowWithLabelOnTheLeft(
        labelOfTheSetting: String,
        control: @Composable () -> Unit,
        isTheControlCenteredVertically: Boolean = false
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = LABEL_ON_THE_LEFT_ROW_SPACE_ABOVE_AND_BELOW_DP.dp),
            verticalAlignment = if (isTheControlCenteredVertically) Alignment.CenterVertically else Alignment.Top
        ) {
            Text(
                text = labelOfTheSetting,
                fontSize = TEXT_FONT_SIZE_SP.sp,
                lineHeight = TEXT_LINE_HEIGHT_SP.sp,
                modifier = Modifier.weight(1f).padding(horizontal = SCREEN_SIDE_MARGIN_DP.dp)
            )
            Box(modifier = Modifier.weight(1f).padding(end = SCREEN_SIDE_MARGIN_DP.dp)) {
                 control()
            }
        }
    }

    @Composable
    fun ShowWithLabelOnTop(labelOfTheSetting: String, control: @Composable () -> Unit) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(
                start = SCREEN_SIDE_MARGIN_DP.dp,
                end = SCREEN_SIDE_MARGIN_DP.dp,
                top = LABEL_ON_TOP_ROW_SPACE_ABOVE_DP.dp,
                bottom = LABEL_ON_TOP_ROW_SPACE_BELOW_DP.dp
            )
        ) {
            Text(
                text = labelOfTheSetting,
                fontSize = TEXT_FONT_SIZE_SP.sp,
                lineHeight = TEXT_LINE_HEIGHT_SP.sp,
                modifier = Modifier.padding(bottom = LABEL_ON_TOP_ROW_SPACE_UNDER_THE_LABEL_DP.dp)
            )
            control()
        }
    }
}