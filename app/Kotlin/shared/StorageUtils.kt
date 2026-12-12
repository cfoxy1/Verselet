package io.github.cfoxy1.verselet

import android.content.Context
import java.util.Calendar

object StorageUtils {

    fun saveTextToAndroidStorage(context: Context, key: String?, value: String?) {
        if (key == null || value == null) {
            return
        }
        val prefs = context.getSharedPreferences(Strings.PREFS, Context.MODE_PRIVATE)
        prefs.edit().putString(key, value).apply()
    }

    fun loadTextFromAndroidStorage(context: Context, key: String): String? {
        val prefs = context.getSharedPreferences(Strings.PREFS, Context.MODE_PRIVATE)
        return prefs.getString(key, null)
    }

    fun currentTextDay(): String {
        val c = Calendar.getInstance()
        // c.add(Calendar.HOUR_OF_DAY, -hour)
        // c.add(Calendar.MINUTE, -minute)
        return "${c.get(Calendar.YEAR)}-${c.get(Calendar.DAY_OF_YEAR)}"
    }

    fun isTodaysTextAlreadyInStorage(context: Context): Boolean {
        val prefs = context.getSharedPreferences(Strings.PREFS, Context.MODE_PRIVATE)
        val currentValue = prefs.getString(Strings.KEY_TEXT, null)
        DebugLog.write("currentValue: " + currentValue + ", currentTextDay: " + currentTextDay())
        if (currentValue == null) {
            DebugLog.write("currentValue is null, returning false.")
            return false
        }
        if (currentValue.startsWith(currentTextDay())) {
            DebugLog.write("returning true!")
            return true
        }
        DebugLog.write("returning false.")
        return false
    }
}
