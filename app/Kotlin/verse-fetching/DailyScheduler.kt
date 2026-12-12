package io.github.cfoxy1.verselet

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequest
import androidx.work.WorkManager
import java.util.Calendar
import java.util.concurrent.TimeUnit

object DailyScheduler {
    // Time of day for the new text (24-hour clock).
    // NOTE: StorageUtils.currentTextDay() has its hour/minute offset commented out,
    // so "today" currently rolls over at midnight, not at HOUR:MINUTE.
    private const val HOUR = 6
    private const val MINUTE = 0
    

    // Schedule a widget automatic verse update
    fun schedule(context: Context) {
        DebugLog.write("inside DailyScheduler.schedule()")

        // 1) Daily job: gets a NEW text at the next HOUR:MINUTE
        val daily = PeriodicWorkRequest.Builder(
            VerseWorker::class.java, 24, TimeUnit.HOURS)
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            // What to do when VerseWorker.doWork() returns "Result.retry()"
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
            // REAL: run at the next HOUR:MINUTE
            .setInitialDelay(millisUntilNext(HOUR, MINUTE), TimeUnit.MILLISECONDS)
            // TEST: to test, comment out the REAL line above and uncomment the line below
            // .setInitialDelay(1, TimeUnit.MINUTES)
            .build()

        WorkManager.getInstance(context).enqueueUniquePeriodicWork("daily_text", ExistingPeriodicWorkPolicy.CANCEL_AND_REENQUEUE, daily)

        DebugLog.write("Exiting DailyScheduler.schedule().")
    }

    // Calculate the amount of ms from now until 6am
    private fun millisUntilNext(hour: Int, minute: Int): Long {
        val now = Calendar.getInstance()
        val next = Calendar.getInstance()
        next.set(Calendar.HOUR_OF_DAY, hour)
        next.set(Calendar.MINUTE, minute)
        next.set(Calendar.SECOND, 0)
        next.set(Calendar.MILLISECOND, 0)
        if (!next.after(now)) {
            next.add(Calendar.DAY_OF_YEAR, 1)
        }
        return next.timeInMillis - now.timeInMillis
    }
}
