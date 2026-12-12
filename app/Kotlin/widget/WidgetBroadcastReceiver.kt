package io.github.cfoxy1.verselet

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.os.Bundle

// Android's entry point for the widget; the drawing is in WidgetUtils.
class WidgetBroadcastReceiver : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        DebugLog.write("inside onUpdate, calling drawTheWidgetAndGiveItToTheHomeScreen().")
        // Draws whatever is saved (no network here: this runs on the main thread)
        for (idOfOneWidget in appWidgetIds) {
            WidgetUtils.drawTheWidgetAndGiveItToTheHomeScreen(context, appWidgetManager, idOfOneWidget)
        }
    }

    // The home screen says the widget was resized (or the phone was turned)
    override fun onAppWidgetOptionsChanged(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int, newOptions: Bundle) {
        DebugLog.write("widget $appWidgetId was resized or the phone was turned, drawing it again")
        WidgetUtils.drawTheWidgetAndGiveItToTheHomeScreen(context, appWidgetManager, appWidgetId)
    }

    // when the first Bible Verse Widget is added to the screen (but after WidgetSetupWithoutAnyScreenActivity)
    override fun onEnabled(context: Context) {
        DebugLog.write("also doing nothing")
        super.onEnabled(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        DebugLog.write("onReceive action=" + intent.action + " ids=" + intent.getIntArrayExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS).contentToString())
        super.onReceive(context, intent)
    }
}
