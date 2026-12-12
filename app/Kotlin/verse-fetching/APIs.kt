package io.github.cfoxy1.verselet

import android.content.Context
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL

object APIs {
    private const val BASE_URL = "https://bible-api.com/"
    private const val TRANSLATION = "web"

    /**
     * Gets one verse, e.g. fetchPassage(context, "psalms", 23, 1).
     * MUST be called from a background thread. Returns null on any failure.
     */
    fun fetchPassage(book: String, chapter: Int, verse: Int): String? {
        return fetch(book, chapter, verse.toString())
    }

    /**
     * Gets several verses from one chapter, e.g. [8, 9] or [1, 2, 5].
     * MUST be called from a background thread. Returns null on any failure.
     */
    fun fetchPassage(book: String, chapter: Int, verses: List<Int>?): String? {
        if (verses == null || verses.isEmpty()) {
            DebugLog.write("APIs.fetchPassage: no verses were given")
            return null
        }
        return fetch(book, chapter, toVerseSpec(verses))
    }

    // [8, 9] -> "8-9", [1, 2, 3, 7] -> "1-3,7", [5] -> "5"
    private fun toVerseSpec(verses: List<Int>): String {
        val sorted = verses.toSortedSet().toList() // sorted, no duplicates
        val spec = StringBuilder()
        var i = 0
        while (i < sorted.size) {
            val start = sorted[i]
            var end = start
            while (i + 1 < sorted.size && sorted[i + 1] == end + 1) {
                i++
                end = sorted[i]
            }
            if (spec.isNotEmpty()) {
                spec.append(",")
            }
            spec.append(if (start == end) start.toString() else "$start-$end")
            i++
        }
        return spec.toString()
    }

    // Builds the URL, makes the request, and pulls the "text" out of the JSON
    private fun fetch(book: String, chapter: Int, verseSpec: String): String? {
        try {
            val urlStr = "$BASE_URL$book+$chapter:$verseSpec?translation=$TRANSLATION"
            val responseJson = httpGet(urlStr) ?: return null

            val text = JSONObject(responseJson).optString("text", "").trim()
            if (text.isEmpty()) {
                return null
            }
            return text
        } catch (e: Exception) {
            DebugLog.write("Error occurred in APIs.fetch: ", e)
            return null
        }
    }

    private fun httpGet(urlString: String): String? {
        var conn: HttpURLConnection? = null
        try {
            val url = URL(urlString)
            conn = url.openConnection() as HttpURLConnection
            conn.requestMethod = "GET"
            conn.connectTimeout = 5000
            conn.readTimeout = 5000

            val code = conn.responseCode
            if (code != 200) {
                DebugLog.write("httpGet: server returned HTTP $code")
                return null
            }

            val builder = StringBuilder()
            BufferedReader(InputStreamReader(conn.inputStream)).use { reader ->
                reader.forEachLine { line ->
                    DebugLog.write("line fetched by API: $line")
                    builder.append(line)
                }
            }
            return builder.toString()
        } catch (e: Exception) {
            DebugLog.write("Exception occurred in httpGet: ", e)
            return null
        } finally {
            conn?.disconnect()
        }
    }
}
