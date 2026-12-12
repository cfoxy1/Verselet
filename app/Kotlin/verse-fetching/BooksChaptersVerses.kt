package io.github.cfoxy1.verselet

import java.util.Random

/**
 * How many verses are in each chapter of the books we pick from.
 * Book names are lowercase because that is how they go into the bible-api.com URL.
 */
object BooksChaptersVerses {
    const val PSALMS = "psalms"
    const val PROVERBS = "proverbs"

    // Number of verses in each chapter, in chapter order (first number = chapter 1).
    // Each row is 10 chapters and the comment above it says which ones.
    // Example: Psalm 1 has 6 verses, Psalm 2 has 12, ... Psalm 119 has 176.
    private val PSALMS_VERSES = intArrayOf(
        // Psalms 1-10
        6, 12, 8, 8, 12, 10, 17, 9, 20, 18,
        // Psalms 11-20
        7, 8, 6, 7, 5, 11, 15, 50, 14, 9,
        // Psalms 21-30
        13, 31, 6, 10, 22, 12, 14, 9, 11, 12,
        // Psalms 31-40
        24, 11, 22, 22, 28, 12, 40, 22, 13, 17,
        // Psalms 41-50
        13, 11, 5, 26, 17, 11, 9, 14, 20, 23,
        // Psalms 51-60
        19, 9, 6, 7, 23, 13, 11, 11, 17, 12,
        // Psalms 61-70
        8, 12, 11, 10, 13, 20, 7, 35, 36, 5,
        // Psalms 71-80
        24, 20, 28, 23, 10, 12, 20, 72, 13, 19,
        // Psalms 81-90
        16, 8, 18, 12, 13, 17, 7, 18, 52, 17,
        // Psalms 91-100
        16, 15, 5, 23, 11, 13, 12, 9, 9, 5,
        // Psalms 101-110
        8, 28, 22, 35, 45, 48, 43, 13, 31, 7,
        // Psalms 111-120
        10, 10, 9, 8, 18, 19, 2, 29, 176, 7,
        // Psalms 121-130
        8, 9, 4, 8, 5, 6, 5, 6, 8, 8,
        // Psalms 131-140
        3, 18, 3, 3, 21, 26, 9, 8, 24, 13,
        // Psalms 141-150
        10, 7, 12, 15, 21, 10, 20, 14, 9, 6
    )

    private val PROVERBS_VERSES = intArrayOf(
        // Proverbs 1-10
        33, 22, 35, 27, 23, 35, 27, 36, 18, 32,
        // Proverbs 11-20
        31, 28, 25, 35, 33, 33, 28, 24, 29, 30,
        // Proverbs 21-30
        31, 29, 35, 34, 28, 28, 27, 28, 27, 33,
        // Proverbs 31
        31
    )

    private fun versesFor(book: String): IntArray {
        if (PSALMS == book) return PSALMS_VERSES
        if (PROVERBS == book) return PROVERBS_VERSES
        throw IllegalArgumentException("Unknown book: $book")
    }

    // How many chapters the book has (Psalms = 150)
    fun getChapterCount(book: String): Int {
        return versesFor(book).size
    }

    // How many verses are in the given chapter (chapter numbers start at 1)
    fun getVerseCount(book: String, chapter: Int): Int {
        val verses = versesFor(book)
        if (chapter < 1 || chapter > verses.size) {
            throw IllegalArgumentException("$book has no chapter $chapter")
        }
        return verses[chapter - 1]
    }

    // Name used in headings. Psalms are shown singular: "Psalm 23"
    fun getDisplayName(book: String): String {
        if (PSALMS == book) return "Psalm"
        if (PROVERBS == book) return "Proverbs"
        throw IllegalArgumentException("Unknown book: $book")
    }

    // One randomly chosen spot in a book: a single verse, or that verse plus the next one
    class Reference internal constructor(
        val book: String,
        val chapter: Int,
        val verses: List<Int>
    ) {
        // "Psalm 82:8" or "Psalm 82:8-9"
        fun heading(): String {
            var range = verses[0].toString()
            if (verses.size > 1) {
                range += "-" + verses[verses.size - 1]
            }
            return getDisplayName(book) + " " + chapter + ":" + range
        }
    }

    // Picks a random chapter, then a random verse (and the next verse, if there is one)
    fun pickRandom(book: String): Reference {
        val random = Random()
        val chapter = random.nextInt(getChapterCount(book)) + 1
        val maxVerse = getVerseCount(book, chapter)
        val verse = random.nextInt(maxVerse) + 1
        val verses = if (verse < maxVerse) listOf(verse, verse + 1) else listOf(verse)
        return Reference(book, chapter, verses)
    }
}
