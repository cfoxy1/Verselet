package io.github.cfoxy1.verselet

import android.content.ContentResolver
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Environment
import android.os.Looper
import android.provider.MediaStore
import android.util.Log
import java.io.FileNotFoundException
import java.io.IOException
import java.io.OutputStream
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.ScheduledExecutorService
import java.util.concurrent.TimeUnit

// Same behavior as the Java app's DebugLog (the log line format, the log file's name, one file for each install, the crash logging).
// One difference in names: the writing methods are called write() here, as they already were in this project.
object DebugLog {
    // Every log file of this app starts like this (see nameOfThisInstallsLogFile for the full name)
    private const val DEBUG_LOG_FILE_NAME_START = "bible_verse_widget_log"
    private const val DEBUG_LOG_FILE_NAME_END = ".txt"
    // Changed from ENVIRONMENT.DIRECTORY_DOWNLOADS to DIRECTORY_DOCUMENTS
    private val DEBUG_LOG_FOLDER_INSIDE_SHARED_STORAGE: String = Environment.DIRECTORY_DOCUMENTS

    // Time of the previous log line in this process, for the "+N ms" gap
    private var systemNanoTimeWhenPreviousLogLineWasStamped = 0L

    // Opening the log file goes through Android's MediaStore, which is slow (tens of ms each time). Doing that on the main thread made taps on the
    // widget feel laggy, so the actual writing happens on this one background thread. Single thread = lines stay in order.
    // Two things keep a line from waiting long in the file's queue (a tap on refresh makes about 20 lines within 50 ms):
    //  - Every line that is waiting is written in ONE write (see writeEveryLineThatIsWaiting), so a burst of 20 lines costs one write, not 20.
    //  - The file stays open for a moment after a write (see openOutputStreamOfTheLogFile), so lines that come soon after one another do not open it
    //    again each time.
    // (a scheduled thread, as it also closes the file after a quiet moment)
    private val BACKGROUND_THREAD_THAT_WRITES_LOG_LINES: ScheduledExecutorService = Executors.newSingleThreadScheduledExecutor()

    // Lines that were stamped and are waiting to be written, oldest first. Lines are put here while the class lock is held, so the order is the order
    // of the stamps.
    private val LOG_LINES_WAITING_TO_BE_WRITTEN = ConcurrentLinkedQueue<LogLineWaitingToBeWritten>()

    private class LogLineWaitingToBeWritten(
        val completeLogLineWithTimestamp: String,
        // Counted down when the line is in the file. Only set for a line that someone waits for (an error), else null.
        val latchThatOpensWhenTheLineIsInTheFileOrNull: CountDownLatch?
    )

    // The most that a line that is waited for (an error, in case the app is about to die) waits, if the writing is stuck
    private const val MOST_MILLISECONDS_AN_ERROR_WAITS_UNTIL_IT_IS_IN_THE_FILE = 5000

    // The log file is kept open for this long after a write, for the next lines. After that it is closed, so that the next line opens it again and
    // finds out if the file was deleted or moved in the meantime (a file that is deleted while it is open keeps taking the lines, and they are lost).
    private const val MILLISECONDS_AFTER_A_WRITE_BEFORE_THE_LOG_FILE_IS_CLOSED = 1000

    // The class and method name that is printed in each log line, e.g. "(WidgetBroadcastReceiver.onEnabled())", is cut short with "..." when the two names together
    // are longer than the first number, but a method name always gets at least the second number of characters (a long class name does not squeeze it out).
    private const val MOST_CHARACTERS_OF_THE_CLASS_AND_METHOD_NAME_PRINTED_IN_A_LOG_LINE = 40
    private const val FEWEST_CHARACTERS_OF_THE_METHOD_NAME_PRINTED_IN_A_LOG_LINE = 15

    // Each log line starts with arrows for how deep in the call stack it was logged; false prints the lines without them
    private const val SHOW_ARROWS_FOR_HOW_DEEP_IN_THE_CALL_STACK_EACH_LOG_LINE_IS = true
    private const val DASHES_IN_THE_ARROW_FOR_EACH_LEVEL_DEEPER_IN_THE_CALL_STACK = 4
    private const val PACKAGE_NAME_OF_THE_APP = "io.github.cfoxy1.verselet"

    // Only used by the background thread. The open log file (null when it is closed), and a number that grows with every write: the closing that was
    // planned after a write only happens if no write came after it.
    private var openOutputStreamOfTheLogFile: OutputStream? = null
    private var numberOfTheLatestWriteToTheLogFile = 0

    // The log file's Uri, remembered after the first lookup so each line doesn't have to search for it again
    private var rememberedDebugLogFileUriFromMediaStore: Uri? = null

    // The name of the log file of this install, e.g. "bible_verse_widget_log_v5_2026-11-29_14-55-02.txt" (v5 is Strings.TEST_BUILD_VERSION_NUMBER, so the
    // name says which build wrote the log, and the time is when this install was made). It ends in .txt, not .log: Android has no file type for ".log",
    // so a ".log" name does not match the "text/plain" the file is made with (Android then adds ".txt" to the name or refuses), and every file
    // manager and viewer opens a ".txt" at once. Each install
    // has its own name because Android does not let a new install of the app see, or delete, a file that an earlier one made (once the
    // app has been uninstalled), and a file name that is already taken is given a number by Android: "bible_verse_widget_log (1).txt", "(2)", ... With a name
    // of its own, a new install never meets the old files' names, so no numbers are added, and the newest file is the one of the newest install.
    // Worked out by the first line written in each process.
    private var nameOfThisInstallsLogFile: String? = null
    private var timeThisInstallHappenedInMilliseconds = 0L

    // Set once the first line of this process has checked whether the app was installed since the last line (see the writing code below)
    private var alreadyCheckedForANewInstallInThisProcess = false
    // The first line each process of the app writes says which test build it is (Strings.TEST_BUILD_VERSION_NUMBER)
    private var theTestBuildVersionWasLoggedInThisProcess = false

    // Remembered once when the app's process starts (see startLoggingCrashesToTheDebugLogFile), so the log calls do not need a context
    private var applicationContextOfTheApp: Context? = null


    // Writes any object (Strings, numbers, or Throwables/Exceptions) to the log file.
    @Synchronized
    fun write(message: Any?) {
        val messageAsText = if (message is Throwable) convertThrowableToStackTraceText(message) else message.toString()
        stampTimeThenQueueLineForBackgroundWriting(messageAsText, message is Throwable)
    }

    // Overload to log a custom message string alongside an Exception/Throwable.
    @Synchronized
    fun write(message: String, throwable: Throwable) {
        val stackTraceText = convertThrowableToStackTraceText(throwable)
        stampTimeThenQueueLineForBackgroundWriting(message + "\n" + stackTraceText, true)
    }

    // Stamps the line with the time right now, then hands the slow part to the background thread.
    // Errors (waitUntilLineIsReallyInTheFile = true) wait until they're in the file, in case the app is about to die.
    // (Thread.id is flagged "deprecated" by new Java versions in favor of threadId(), which this Android version does not have yet)
    @Suppress("DEPRECATION")
    private fun stampTimeThenQueueLineForBackgroundWriting(message: String, waitUntilLineIsReallyInTheFile: Boolean) {
        val applicationContextSafeForBackgroundThread = applicationContextOfTheApp
        if (applicationContextSafeForBackgroundThread == null) {
            Log.w("PsalmLog", "log line dropped, the context is not remembered yet: $message")
            return
        }

        if (!theTestBuildVersionWasLoggedInThisProcess) {
            theTestBuildVersionWasLoggedInThisProcess = true
            stampTimeThenQueueLineForBackgroundWriting("(BUILD) test build v" + Strings.TEST_BUILD_VERSION_NUMBER + ", the app's process has started", false)
        }
        // Both clocks are read right here, one right after the other, before the slow date formatting. The wall clock gives the time written in the
        // brackets and the system nano time gives the "+N ms" gap, so they are of the same moment and the gap always agrees with the times. Read after
        // the formatting, the nano time could be tens of ms later than the wall clock (a pause of the thread in between), which moved time from one
        // line's gap to the next one's.
        val wallClockMillisecondsWhenTheLogCallWasMade = System.currentTimeMillis()
        val systemNanoTimeNow = System.nanoTime()
        // The class and method that called DebugLog: the first line of the call stack that is not inside DebugLog itself (a lambda or an inner class
        // of DebugLog has a name that starts with "DebugLog$", so it is skipped too). Looked up after both clocks were read, so it does not move the times.
        var nameOfTheClassAndMethodThatMadeTheLogCall = "unknown"
        val callStackOfTheLogCall = Throwable().stackTrace
        for (lineOfTheCallStack in callStackOfTheLogCall) {
            val fullClassNameOfThisLine = lineOfTheCallStack.className
            if (fullClassNameOfThisLine != DebugLog::class.java.name && !fullClassNameOfThisLine.startsWith(DebugLog::class.java.name + "$")) {
                // (Kotlin lambdas and coroutines are classes named like "VerseWorker$doWork$2": only the part before the first "$" is the class the person wrote)
                val simpleClassNameOfTheCaller = fullClassNameOfThisLine.substring(fullClassNameOfThisLine.lastIndexOf('.') + 1).substringBefore('$')
                var methodNameOfTheCaller = lineOfTheCallStack.methodName
                val mostCharactersOfTheMethodNameThatAreKept = maxOf(
                    FEWEST_CHARACTERS_OF_THE_METHOD_NAME_PRINTED_IN_A_LOG_LINE,
                    MOST_CHARACTERS_OF_THE_CLASS_AND_METHOD_NAME_PRINTED_IN_A_LOG_LINE - simpleClassNameOfTheCaller.length - 1
                )
                if (methodNameOfTheCaller.length > mostCharactersOfTheMethodNameThatAreKept) {
                    methodNameOfTheCaller = methodNameOfTheCaller.substring(0, mostCharactersOfTheMethodNameThatAreKept) + "..."
                }
                nameOfTheClassAndMethodThatMadeTheLogCall = "$simpleClassNameOfTheCaller.$methodNameOfTheCaller"
                break
            }
        }

        var arrowsShowingHowDeepInTheCallStackTheLogCallWas = ""
        if (SHOW_ARROWS_FOR_HOW_DEEP_IN_THE_CALL_STACK_EACH_LOG_LINE_IS) {
            // The app's own method that Android called is level 0, and each method it calls is one level deeper
            val levelsDeepInTheCallStack = callStackOfTheLogCall.count { lineOfTheCallStack ->
                lineOfTheCallStack.className.startsWith(PACKAGE_NAME_OF_THE_APP) && !lineOfTheCallStack.className.startsWith(DebugLog::class.java.name)
            } - 1
            if (levelsDeepInTheCallStack > 0) {
                arrowsShowingHowDeepInTheCallStackTheLogCallWas = "-".repeat(DASHES_IN_THE_ARROW_FOR_EACH_LEVEL_DEEPER_IN_THE_CALL_STACK * levelsDeepInTheCallStack) + "> "
            }
        }

        val timeOfEvent = SimpleDateFormat("M/d h:mm:ss.SSS", Locale.US).format(Date(wallClockMillisecondsWhenTheLogCallWasMade))
        // (not printed for now, like in the Java app: to print it again, put it back into the line below, after the "())")
        @Suppress("UNUSED_VARIABLE")
        val millisecondsSincePreviousLineText = if (systemNanoTimeWhenPreviousLogLineWasStamped == 0L) ""
            else " (+" + ((systemNanoTimeNow - systemNanoTimeWhenPreviousLogLineWasStamped) / 1_000_000) + "ms)"
        systemNanoTimeWhenPreviousLogLineWasStamped = systemNanoTimeNow
        // Which thread wrote the line ("main" is the screen's thread). Taken here, not on the writing thread.
        val threadTag = if (Looper.getMainLooper().thread === Thread.currentThread()) "main" else "t" + Thread.currentThread().id
        // val completeLogLineWithTimestamp = "[$timeOfEvent] ($nameOfTheClassAndMethodThatMadeTheLogCall()) [$threadTag] $message\n"
        val completeLogLineWithTimestamp = "[$timeOfEvent] $arrowsShowingHowDeepInTheCallStackTheLogCallWas($nameOfTheClassAndMethodThatMadeTheLogCall()) [$threadTag] $message\n"

        val latchThatOpensWhenTheLineIsInTheFileOrNull = if (waitUntilLineIsReallyInTheFile) CountDownLatch(1) else null
        LOG_LINES_WAITING_TO_BE_WRITTEN.add(LogLineWaitingToBeWritten(completeLogLineWithTimestamp, latchThatOpensWhenTheLineIsInTheFileOrNull))
        // (one job for each line: the first job to run writes every line that is waiting, and the jobs of the lines it took find nothing left to write)
        BACKGROUND_THREAD_THAT_WRITES_LOG_LINES.execute { writeEveryLineThatIsWaiting(applicationContextSafeForBackgroundThread) }
        if (latchThatOpensWhenTheLineIsInTheFileOrNull != null) {
            try {
                if (!latchThatOpensWhenTheLineIsInTheFileOrNull.await(MOST_MILLISECONDS_AN_ERROR_WAITS_UNTIL_IT_IS_IN_THE_FILE.toLong(), TimeUnit.MILLISECONDS)) {
                    Log.w("PsalmLog", "the log write that was waited for took longer than $MOST_MILLISECONDS_AN_ERROR_WAITS_UNTIL_IT_IS_IN_THE_FILE ms")
                }
            } catch (e: Exception) {
                // Logging must never crash the app
                Log.e("PsalmLog", "waiting for log write failed", e)
            }
        }
    }

    // Runs on the background thread. Takes every line that is waiting and adds them all to the end of the log file in one write.
    private fun writeEveryLineThatIsWaiting(applicationContextSafeForBackgroundThread: Context) {
        val linesTakenToBeWritten = ArrayList<LogLineWaitingToBeWritten>()
        while (true) {
            val lineTaken = LOG_LINES_WAITING_TO_BE_WRITTEN.poll() ?: break
            linesTakenToBeWritten.add(lineTaken)
        }
        if (linesTakenToBeWritten.isEmpty()) {
            // An earlier job already wrote these lines
            return
        }
        val allTheLinesTakenAsOneText = StringBuilder()
        for (lineToJoin in linesTakenToBeWritten) {
            allTheLinesTakenAsOneText.append(lineToJoin.completeLogLineWithTimestamp)
        }
        val completeLogLinesWithTimestamps = allTheLinesTakenAsOneText.toString()

        // Adds the lines to the end of the log file in the Documents folder. There must only ever be ONE log file for each install, but Android's
        // MediaStore (the list of files that apps are allowed to see) makes that easy to get wrong:
        //  - If the file is deleted or moved with a file manager, MediaStore can still list it for a while. Opening it then fails.
        //    That failure (and only that one) means the entry is stale, so the entry is removed here, and a fresh file is made.
        //  - If an app asks MediaStore for a file whose name is taken, and cannot see the file that has that name (for example it was
        //    made by an earlier install of this app), MediaStore does not refuse: it makes "bible_verse_widget_log (1).txt" instead. That is why each
        //    install has a file name of its own (see nameOfThisInstallsLogFile): the name is never taken, so no number is added.
        try {
            val contentResolver = applicationContextSafeForBackgroundThread.contentResolver

            if (nameOfThisInstallsLogFile == null) {
                try {
                    timeThisInstallHappenedInMilliseconds = applicationContextSafeForBackgroundThread.packageManager
                        .getPackageInfo(applicationContextSafeForBackgroundThread.packageName, 0).lastUpdateTime
                } catch (couldNotFindOutWhenThisInstallHappened: Exception) {
                    Log.e("PsalmLog", "could not find out when the app was installed", couldNotFindOutWhenThisInstallHappened)
                }
                nameOfThisInstallsLogFile = DEBUG_LOG_FILE_NAME_START + "_v" + Strings.TEST_BUILD_VERSION_NUMBER + (
                    if (timeThisInstallHappenedInMilliseconds == 0L) ""
                    else "_" + SimpleDateFormat("yyyy-MM-dd_HH-mm-ss", Locale.US).format(Date(timeThisInstallHappenedInMilliseconds))
                    ) + DEBUG_LOG_FILE_NAME_END
            }
            val nameOfThisInstallsLogFileNow = nameOfThisInstallsLogFile!!

            // The first line written after the app was installed (or updated) goes into a new log file (its name has the install's time, see
            // nameOfThisInstallsLogFile) and starts with a line saying so. "Installed" is told from the time Android says the app was last
            // updated, which is saved after each check. Only the first line of each process asks, and a crash that restarts the app does
            // not count as a new install. The log files of earlier installs are kept, so that the logs of several test installs in a row
            // can all be read afterwards. They are deleted by hand.
            var lineThatSaysThisIsANewInstallOrNull: String? = null
            if (!alreadyCheckedForANewInstallInThisProcess) {
                alreadyCheckedForANewInstallInThisProcess = true
                try {
                    val timeThisInstallHappened = timeThisInstallHappenedInMilliseconds
                    val savedLogState = applicationContextSafeForBackgroundThread.getSharedPreferences("debug_log_state", Context.MODE_PRIVATE)
                    val timeOfTheInstallThatWroteTheLastLine = savedLogState.getLong("time_of_the_install_that_wrote_the_last_line", 0L)
                    if (timeThisInstallHappened != timeOfTheInstallThatWroteTheLastLine) {
                        rememberedDebugLogFileUriFromMediaStore = null
                        closeTheOpenLogFileIfThereIsOne()
                        savedLogState.edit().putLong("time_of_the_install_that_wrote_the_last_line", timeThisInstallHappened).apply()
                        lineThatSaysThisIsANewInstallOrNull = "=== New installation (installed " + Date(timeThisInstallHappened) +
                            "). The log files of earlier installations were kept. ===\n"
                    }
                } catch (couldNotCheckForANewInstall: Exception) {
                    Log.e("PsalmLog", "could not check whether the app was installed again", couldNotCheckForANewInstall)
                }
            }

            val textToAppend = if (lineThatSaysThisIsANewInstallOrNull == null) completeLogLinesWithTimestamps
                else lineThatSaysThisIsANewInstallOrNull + completeLogLinesWithTimestamps
            val textToAppendAsBytes = textToAppend.toByteArray(Charsets.UTF_8)

            // 0) The file that is still open from a write a moment ago: nothing to open, so this is the quick way
            val outputStreamThatIsStillOpen = openOutputStreamOfTheLogFile
            if (outputStreamThatIsStillOpen != null) {
                try {
                    outputStreamThatIsStillOpen.write(textToAppendAsBytes)
                    outputStreamThatIsStillOpen.flush()
                    closeTheLogFileAfterAQuietMoment()
                    return
                } catch (couldNotWriteToTheOpenFile: IOException) {
                    // The file may have been taken away: it is opened again below, which finds out
                    Log.w("PsalmLog", "could not write to the log file that was open, opening it again", couldNotWriteToTheOpenFile)
                    closeTheOpenLogFileIfThereIsOne()
                }
            }

            // 1) The file this process used for the last line
            val uriOfTheFileUsedForTheLastLine = rememberedDebugLogFileUriFromMediaStore
            if (uriOfTheFileUsedForTheLastLine != null) {
                if (tryToAppendToFileAndKeepItOpen(contentResolver, uriOfTheFileUsedForTheLastLine, textToAppendAsBytes) == null) {
                    return
                }
                rememberedDebugLogFileUriFromMediaStore = null
            }

            // 2) Log files that MediaStore lists, newest first. The first one that opens is used.
            for (candidateLogFileUri in findDebugLogFileUrisInMediaStoreNewestFirst(contentResolver, nameOfThisInstallsLogFileNow)) {
                val reasonItDidNotOpen = tryToAppendToFileAndKeepItOpen(contentResolver, candidateLogFileUri, textToAppendAsBytes)
                if (reasonItDidNotOpen == null) {
                    rememberedDebugLogFileUriFromMediaStore = candidateLogFileUri
                    return
                }
                if (reasonItDidNotOpen is FileNotFoundException) {
                    // The entry is stale: the file itself is gone. Remove the entry so it cannot make a duplicate later.
                    try {
                        contentResolver.delete(candidateLogFileUri, null, null)
                        Log.w("PsalmLog", "removed a stale entry for a log file that no longer exists: $candidateLogFileUri")
                    } catch (couldNotRemoveStaleEntry: Exception) {
                        Log.w("PsalmLog", "could not remove a stale log file entry", couldNotRemoveStaleEntry)
                    }
                }
            }

            // 3) No log file that can be used: make one
            val newFileDetails = ContentValues()
            newFileDetails.put(MediaStore.MediaColumns.DISPLAY_NAME, nameOfThisInstallsLogFileNow)
            newFileDetails.put(MediaStore.MediaColumns.MIME_TYPE, "text/plain")
            newFileDetails.put(MediaStore.MediaColumns.RELATIVE_PATH, DEBUG_LOG_FOLDER_INSIDE_SHARED_STORAGE)
            // Use MediaStore.Files for the Documents folder
            val newDebugLogFileUri = contentResolver.insert(MediaStore.Files.getContentUri("external"), newFileDetails)
            if (newDebugLogFileUri != null && tryToAppendToFileAndKeepItOpen(contentResolver, newDebugLogFileUri, textToAppendAsBytes) == null) {
                rememberedDebugLogFileUriFromMediaStore = newDebugLogFileUri
            }
        } catch (e: Exception) {
            // Logging must never crash the app.
            rememberedDebugLogFileUriFromMediaStore = null
            closeTheOpenLogFileIfThereIsOne()
            Log.e("PsalmLog", "log write failed", e)
        } finally {
            // Whoever waits for a line (an error) goes on now, whether the line could be written or not
            for (lineThatWasTaken in linesTakenToBeWritten) {
                lineThatWasTaken.latchThatOpensWhenTheLineIsInTheFileOrNull?.countDown()
            }
        }
    }

    // Plans the closing of the open log file for a moment from now. Every write plans one, and only the plan made by the latest write does
    // anything, so the file stays open while lines keep coming. Runs on the background thread.
    private fun closeTheLogFileAfterAQuietMoment() {
        val numberOfTheWriteThatPlannedThis = ++numberOfTheLatestWriteToTheLogFile
        BACKGROUND_THREAD_THAT_WRITES_LOG_LINES.schedule(Runnable {
            if (numberOfTheWriteThatPlannedThis == numberOfTheLatestWriteToTheLogFile) {
                closeTheOpenLogFileIfThereIsOne()
            }
        }, MILLISECONDS_AFTER_A_WRITE_BEFORE_THE_LOG_FILE_IS_CLOSED.toLong(), TimeUnit.MILLISECONDS)
    }

    // Runs on the background thread
    private fun closeTheOpenLogFileIfThereIsOne() {
        val outputStreamToClose = openOutputStreamOfTheLogFile
        if (outputStreamToClose != null) {
            try {
                outputStreamToClose.close()
            } catch (couldNotCloseTheLogFile: Exception) {
                Log.w("PsalmLog", "could not close the log file", couldNotCloseTheLogFile)
            }
            openOutputStreamOfTheLogFile = null
        }
    }

    private var crashesAreAlreadyBeingLogged = false

    // Makes an app crash (an exception nobody caught) write itself into the log file before the app dies. BibleVerseWidgetApplication.onCreate()
    // calls it, the first code to run whenever the app's process starts. Lines are written by a background thread, in order, so the crash's own line, which
    // waits until it is in the file, also pushes every line that was still waiting before it into the file (they are all written together). Without this a crash
    // loses whatever lines were still waiting, and the log seems to stop at a random earlier line.
    @Synchronized
    fun startLoggingCrashesToTheDebugLogFile(context: Context) {
        // SET THE CONTEXT VARIABLE HERE, SO WE DON'T HAVE TO PASS IT IN AS AN ARGUMENT EVERY TIME WE WRITE A LINE
        applicationContextOfTheApp = context.applicationContext ?: context
        
        if (crashesAreAlreadyBeingLogged) {
            return
        }
        crashesAreAlreadyBeingLogged = true
        val handlerThatWasThereBefore = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { crashedThread, crashThrowable ->
            try {
                write("CRASH: uncaught exception on thread \"" + crashedThread.name + "\" (the app is about to close):", crashThrowable)
            } catch (throwableWhileLogging: Throwable) {
                Log.e("PsalmLog", "could not log the crash", throwableWhileLogging)
            }
            handlerThatWasThereBefore?.uncaughtException(crashedThread, crashThrowable)
        }
    }

    // Opens the file for adding to its end, adds the bytes, and keeps the file open (openOutputStreamOfTheLogFile), so the next lines can be added without
    // opening it again. Returns null when that worked, or else the exception that says why it did not (a FileNotFoundException means the file is gone).
    private fun tryToAppendToFileAndKeepItOpen(contentResolver: ContentResolver, fileUri: Uri, bytesToAppend: ByteArray): Exception? {
        var appendingOutputStream: OutputStream? = null
        try {
            appendingOutputStream = contentResolver.openOutputStream(fileUri, "wa")
            if (appendingOutputStream == null) {
                return FileNotFoundException("openOutputStream returned null for $fileUri")
            }
            appendingOutputStream.write(bytesToAppend)
            appendingOutputStream.flush()
            closeTheOpenLogFileIfThereIsOne()
            openOutputStreamOfTheLogFile = appendingOutputStream
            closeTheLogFileAfterAQuietMoment()
            return null
        } catch (e: Exception) {
            try {
                appendingOutputStream?.close()
            } catch (couldNotCloseTheFileThatFailed: Exception) {
                // nothing more to do with it
            }
            Log.w("PsalmLog", "could not append to $fileUri", e)
            return e
        }
    }

    private fun convertThrowableToStackTraceText(throwable: Throwable): String {
        val stackTraceTextCollector = StringWriter()
        val stackTracePrinter = PrintWriter(stackTraceTextCollector)
        throwable.printStackTrace(stackTracePrinter)
        return stackTraceTextCollector.toString()
    }

    // The log files this app can see in the Documents folder, newest first (most recently changed). With a name: only the file that has
    // exactly that name. With null: every log file of this app, including the ones of earlier installs that this install is allowed to see
    // and the "(1)" copies that older versions of the app made.
    private fun findDebugLogFileUrisInMediaStoreNewestFirst(contentResolver: ContentResolver, exactFileNameOrNullForAllLogFiles: String?): List<Uri> {
        val debugLogFileUris = ArrayList<Uri>()
        val columnsToReturn = arrayOf(MediaStore.MediaColumns._ID)
        val whichFilesToMatch: String
        val valuesToMatch: Array<String>
        if (exactFileNameOrNullForAllLogFiles != null) {
            whichFilesToMatch = MediaStore.MediaColumns.DISPLAY_NAME + "=? AND " + MediaStore.MediaColumns.RELATIVE_PATH + "=?"
            valuesToMatch = arrayOf(exactFileNameOrNullForAllLogFiles, "$DEBUG_LOG_FOLDER_INSIDE_SHARED_STORAGE/")
        } else {
            whichFilesToMatch = MediaStore.MediaColumns.DISPLAY_NAME + " LIKE ? AND " + MediaStore.MediaColumns.RELATIVE_PATH + "=?"
            valuesToMatch = arrayOf("$DEBUG_LOG_FILE_NAME_START%$DEBUG_LOG_FILE_NAME_END", "$DEBUG_LOG_FOLDER_INSIDE_SHARED_STORAGE/")
        }
        try {
            contentResolver.query(
                MediaStore.Files.getContentUri("external"), columnsToReturn,
                whichFilesToMatch, valuesToMatch, MediaStore.MediaColumns.DATE_MODIFIED + " DESC"
            )?.use { matchingFiles ->
                while (matchingFiles.moveToNext()) {
                    debugLogFileUris.add(ContentUris.withAppendedId(MediaStore.Files.getContentUri("external"), matchingFiles.getLong(0)))
                }
            }
        } catch (e: Exception) {
            Log.e("PsalmLog", "findDebugLogFileUrisInMediaStoreNewestFirst failed", e)
        }
        return debugLogFileUris
    }
}
