package io.github.cfoxy1.verselet

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle

// Android starts this by itself every time the widget is added to the home screen (it is the widget's "configuration activity",
// named in res/xml/widget_info.xml). It never has a window and finishes at once, but starting an activity makes Android count the
// app as opened. An app that was installed but never opened has its internet held back in the background, so without this the
// first verse could not load until the app was opened.
// Android's rules for a widget with a configuration activity: the activity must answer RESULT_OK with the widget's id, and the first
// drawing of the widget has to be asked for by the app (Android does not do that by itself in that case).
class WidgetSetupWithoutAnyScreenActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        DebugLog.write("inside WidgetSetupWithoutAnyScreenActivity.onCreate()")

        val idOfTheWidgetThatIsBeingAdded = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        setResult(RESULT_OK, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, idOfTheWidgetThatIsBeingAdded))

        DebugLog.write("just set result to OK, checking if today's text is already in storage.")        
        if (!StorageUtils.isTodaysTextAlreadyInStorage(this)) {
            DebugLog.write("today's text is NOT already in storage, will fetch it.")
            
            // The fetch waits for the internet, so it cannot run on the main thread
            Thread {
                DebugLog.write("inside new thread! about to call fetchAndSaveARandomVerseThenRedrawWidgets")
                if (!VerseWorker.fetchAndSaveARandomVerseThenRedrawWidgets(this)) {
                    DebugLog.write("the fetch failed, calling enqueueNow() so it is tried again")
                    VerseWorker.enqueueNow(this)
                } else {
                    DebugLog.write("early call to fetchAndSaveARandomVerseThenRedrawWidgets SUCCEEDED!")
                }
            }.start()

        } else {
            DebugLog.write("not calling enqueueNow(), verse is already in storage.")
        }
        
        finish()
    }
}
