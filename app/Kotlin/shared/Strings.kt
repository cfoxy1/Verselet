package io.github.cfoxy1.verselet

object Strings {
    const val PREFS = "psalm_prefs"
    const val KEY_TEXT = "todays_text"

    // The number of the build being tested: it goes up by one with every zip that is delivered. It is the first line of the log each time the
    // app's process starts, and it is in the log file's name, so a log says which build it came from.
    const val TEST_BUILD_VERSION_NUMBER = 5
}
