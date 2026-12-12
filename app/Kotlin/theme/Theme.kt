package io.github.cfoxy1.verselet

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Density

object BibleVerseWidgetTheme {
    // Follows the phone's light/dark setting: gold in light mode, Material's default dark colors in dark mode
    @Composable
    fun Apply(content: @Composable () -> Unit) {
        val colorSchemeMatchingPhoneLightOrDarkSetting = if (isSystemInDarkTheme()) {
            darkColorScheme()
        } else {
            lightColorScheme(
                primary = AppColors.LIGHT_MODE_PRIMARY_COLOR,
                onPrimary = AppColors.LIGHT_MODE_TEXT_ON_PRIMARY_COLOR,
                background = AppColors.LIGHT_MODE_BACKGROUND_COLOR
            )
        }

        val selectedAppFont = AppFontDropdown.currentlySelectedOption
        
        //Code to make diffwrwnt fonts appear the same size relative to each other
        val phonesDensity = LocalDensity.current
        val densityWithTheSelectedFontsSizeMultiple = Density(
            density = phonesDensity.density,
            fontScale = phonesDensity.fontScale * selectedAppFont.sizeMultipleForTheSameLookAsTheDefaultFont
        )

        CompositionLocalProvider(LocalDensity provides densityWithTheSelectedFontsSizeMultiple) {
            MaterialTheme(
                colorScheme = colorSchemeMatchingPhoneLightOrDarkSetting,
                // Set the selected app font globally
                // typography = Typography(fontFamily = selectedAppFont.fontFamily),
                typography = getStandardTypographyInTheFont(selectedAppFont.fontFamily),
                content = content
            )
        }
    }

    // todo delete
    private fun getStandardTypographyInTheFont(fontFamily: FontFamily): Typography {
        val standard = Typography()
        return Typography(
            displayLarge = standard.displayLarge.copy(fontFamily = fontFamily),
            displayMedium = standard.displayMedium.copy(fontFamily = fontFamily),
            displaySmall = standard.displaySmall.copy(fontFamily = fontFamily),
            headlineLarge = standard.headlineLarge.copy(fontFamily = fontFamily),
            headlineMedium = standard.headlineMedium.copy(fontFamily = fontFamily),
            headlineSmall = standard.headlineSmall.copy(fontFamily = fontFamily),
            titleLarge = standard.titleLarge.copy(fontFamily = fontFamily),
            titleMedium = standard.titleMedium.copy(fontFamily = fontFamily),
            titleSmall = standard.titleSmall.copy(fontFamily = fontFamily),
            bodyLarge = standard.bodyLarge.copy(fontFamily = fontFamily),
            bodyMedium = standard.bodyMedium.copy(fontFamily = fontFamily),
            bodySmall = standard.bodySmall.copy(fontFamily = fontFamily),
            labelLarge = standard.labelLarge.copy(fontFamily = fontFamily),
            labelMedium = standard.labelMedium.copy(fontFamily = fontFamily),
            labelSmall = standard.labelSmall.copy(fontFamily = fontFamily)
        )
    }
}
