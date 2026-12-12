package io.github.cfoxy1.verselet

import android.appwidget.AppWidgetManager
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.widget.RemoteViews
import android.util.TypedValue

object WidgetUtils {
    // Redraws every widget on the home screen with the saved text and the saved settings.
    fun refreshWidgets(context: Context) {
        val appWidgetManager = AppWidgetManager.getInstance(context)
        val idsOfEveryWidgetOnTheHomeScreen = appWidgetManager.getAppWidgetIds(ComponentName(context, WidgetBroadcastReceiver::class.java))
        DebugLog.write("redrawing ${idsOfEveryWidgetOnTheHomeScreen.size} widget(s)")
        for (idOfOneWidget in idsOfEveryWidgetOnTheHomeScreen) {
            drawTheWidgetAndGiveItToTheHomeScreen(context, appWidgetManager, idOfOneWidget)
        }
    }

    // No network here, only the saved text (even yesterday's), so it is quick enough for the main thread
    fun drawTheWidgetAndGiveItToTheHomeScreen(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int) {
        val savedText = StorageUtils.loadTextFromAndroidStorage(context, Strings.KEY_TEXT)
        val textSizeInSp = WidgetTextSizeSettingsDisplay.getSelectedFontSizeInSp(context)

        val textToShow = if (savedText == null) {
            ""
           // "Failed to load text, please open app once."
        } else {
            // The saved text starts with the year and day it was fetched for ("2026-339"): that is not shown
            Regex("^\\d+-\\d+\\s*").replaceFirst(savedText, "")
        }

        DebugLog.write("drawing widget $appWidgetId: text size $textSizeInSp sp, text: $textToShow")

        val remoteViewsOfTheWidget = RemoteViews(context.packageName, R.layout.widget_layout)
        remoteViewsOfTheWidget.setInt(R.id.widget_root_container, "setBackgroundColor", Color.WHITE)
	    remoteViewsOfTheWidget.setTextViewText(R.id.widget_verse_body_text, textToShow)
	    remoteViewsOfTheWidget.setTextColor(R.id.widget_verse_body_text, Color.BLACK)
	    remoteViewsOfTheWidget.setTextViewTextSize(R.id.widget_verse_body_text, TypedValue.COMPLEX_UNIT_SP, textSizeInSp.toFloat())
        // Tapping anywhere on the widget opens the app
        remoteViewsOfTheWidget.setOnClickPendingIntent(
            R.id.widget_root_container,
            PendingIntent.getActivity(
                context,
                0,
                Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        )
        appWidgetManager.updateAppWidget(appWidgetId, remoteViewsOfTheWidget)
    }
}
