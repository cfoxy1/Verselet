package io.github.cfoxy1.verselet

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequest
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class VerseWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val context = applicationContext
        DebugLog.write("inside doWork(), attempt $runAttemptCount")
        try {
            if (StorageUtils.isTodaysTextAlreadyInStorage(context)) {
                DebugLog.write("VerseWorker: today's text already saved, doing nothing and exiting")
                return Result.success()
            }

            // The fetch waits for the internet, so it runs on the thread pool made for that (not the one made for calculating)
            val wasSaved = withContext(Dispatchers.IO) { fetchAndSaveARandomVerseThenRedrawWidgets(context) }
            return if (wasSaved) Result.success() else Result.retry()
        } catch (stoppedBySystem: CancellationException) {
            // Must be thrown again, or the job would not really stop
            DebugLog.write("VerseWorker: the system stopped this job")
            throw stoppedBySystem
        } catch (t: Throwable) {
            DebugLog.write("VerseWorker: unexpected error", t)
            return Result.retry()
        }
    }


    companion object {
        // Starts a one-time run now (once there is a network connection).
        // Safe to call more than once: if a run is already waiting, the extra call is ignored.
        fun enqueueNow(context: Context) {
            DebugLog.write("enqueueing one-time VerseWorker")
            val request = OneTimeWorkRequest.Builder(VerseWorker::class.java)
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .build()

            WorkManager.getInstance(context).enqueueUniqueWork("fetch_now", ExistingWorkPolicy.KEEP, request)
        }


        // Returns false when the fetch failed (nothing is saved then)
        fun fetchAndSaveARandomVerseThenRedrawWidgets(context: Context): Boolean {
            DebugLog.write("calling fetchRandomPassage().")
            val text = fetchRandomPassage(context)
            DebugLog.write("VerseWorker: fetch returned " + (if (text == null) "null" else "${text.length} chars"))
            if (text == null) {
                DebugLog.write("VerseWorker: fetch failed")
                return false
            }
            StorageUtils.saveTextToAndroidStorage(context, Strings.KEY_TEXT, StorageUtils.currentTextDay() + text)
            DebugLog.write("VerseWorker: saved text to android storage, calling refreshWidgets()")
            WidgetUtils.refreshWidgets(context)
            DebugLog.write("VerseWorker: done calling refreshWidgets, exiting")
            return true
        }


        // Picks a random spot, fetches it, and adds the heading, e.g. "Psalm 82:8\n\n<text>".
        // Only called from doWork(), so it is always on a background thread.
        // Returns null on any failure so doWork() can retry later.
        private fun fetchRandomPassage(context: Context): String? {
            try {
                // Psalms only for now. Later: choose among the books the user selected.
                val book = BooksChaptersVerses.PSALMS
                val ref = BooksChaptersVerses.pickRandom(book)

                val text = APIs.fetchPassage(ref.book, ref.chapter, ref.verses) ?: return null
                return ref.heading() + "\n\n" + text
            } catch (e: Exception) {
                DebugLog.write("Error occurred in VerseWorker.fetchRandomPassage: ", e)
                return null
            }
        }
    }
}
