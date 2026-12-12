package io.github.cfoxy1.verselet

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp

private const val TOOLBAR_HEIGHT_DP = 56
private const val SCREEN_SIDE_MARGIN_DP = 16

class MainActivity : ComponentActivity() {
    // if the app is still loaded into memory it will not go here when you open the app.
    override fun onCreate(savedInstanceState: Bundle?) {
        DebugLog.write("inside MainActivity.onCreate())")
        super.onCreate(savedInstanceState)

        // Draw behind the system bars; the screen adds its own padding so content stays clear of them
        enableEdgeToEdge()

        AppFontDropdown.loadSelectedOptionFromStorage(this)

        setContent {
            BibleVerseWidgetTheme.Apply {
                MainScreenWithToolbar()
            }
        }
    }
}

@Composable
private fun MainScreenWithToolbar() {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        // safeDrawingPadding keeps everything clear of the status bar, navigation bar and camera cutout
        Column(modifier = Modifier.safeDrawingPadding()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(TOOLBAR_HEIGHT_DP.dp)
                    .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.CenterStart
            ) {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.padding(start = SCREEN_SIDE_MARGIN_DP.dp)
                )
            }

            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                SettingsSectionTitle.Show(titleOfTheSection = "Text and background")
                WidgetTextSizeSettingsDisplay.DisplayFontSizeControls()

                SettingsSectionTitle.Show(titleOfTheSection = "App")
                AppFontDropdown.Show()
            }
        }
    }
}