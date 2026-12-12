package io.github.cfoxy1.verselet

import android.app.Application

// temporary to test
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers

// put code in this file that should run first, whenever the app or widget (either one) is started.
class BibleVerseWidgetApplication : Application() {

    override fun onCreate() {
        super.onCreate()

        // NO PRINTS CAN OCCUR BEFORE THE BELOW LINE OR THEY WILL FAIL TO PRINT
        DebugLog.startLoggingCrashesToTheDebugLogFile(this)
        
        DebugLog.write("calling .schedule().")
        // Note: this will also cancel/replace a scheduled verse update job, if there is one.
        DailyScheduler.schedule(this)
    }
}