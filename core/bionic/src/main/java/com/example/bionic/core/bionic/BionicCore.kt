package com.example.bionic.core.bionic

import kotlin.math.ceil

data class Segment(
    val text: String,
    val bold: Boolean
)

/**
 * Pure Kotlin bionic text processor.
 * Supports configurable fixation intensity and saccade interval.
 */
object BionicCore {

    private val functionWords = setOf(
        "a", "an", "the", "and", "or", "but", "if", "in", "on", "at",
        "to", "for", "of", "by", "as", "is", "it", "be", "we", "he", "she"
    )

    /**
     * Computes how many leading characters of a word to bold.
     * @param wordLength length of the word
     * @param intensity fixation ratio (0.2f..0.8f)
     */
    fun boldLength(wordLength: Int, intensity: Float): Int {
        if (wordLength <= 1) return wordLength
        if (wordLength <= 3) return 1
        val raw = ceil(wordLength * intensity.coerceIn(0.2f, 0.8f)).toInt()
        return raw.coerceIn(1, wordLength - 1)
    }

    /**
     * Splits text into bold and non-bold segments.
     * @param text input string
     * @param intensity fixation ratio (0.2f..0.8f)
     * @param saccadeInterval 1 = every word, 2 = every 2nd word, etc.
     * @param softenFunctionWords when true, reduces bolding on short common words
     */
    fun segments(
        text: String,
        intensity: Float = 0.45f,
        saccadeInterval: Int = 1,
        softenFunctionWords: Boolean = false
    ): List<Segment> {
        val out = mutableListOf<Segment>()
        val step = saccadeInterval.coerceAtLeast(1)
        var wordIndex = 0
        var i = 0

        while (i < text.length) {
            if (text[i].isLetterOrDigit()) {
                var j = i
                while (j < text.length &&
                    (text[j].isLetterOrDigit() || text[j] == '\'' || text[j] == '’')
                ) {
                    j++
                }
                val word = text.substring(i, j)
                val shouldBionify = (wordIndex % step) == 0
                wordIndex++

                if (shouldBionify) {
                    val effectiveIntensity = if (softenFunctionWords && word.lowercase() in functionWords) {
                        (intensity * 0.6f).coerceAtLeast(0.2f)
                    } else {
                        intensity
                    }
                    val n = boldLength(word.length, effectiveIntensity)
                    out += Segment(word.substring(0, n), true)
                    if (n < word.length) {
                        out += Segment(word.substring(n), false)
                    }
                } else {
                    out += Segment(word, false)
                }
                i = j
            } else {
                val start = i
                while (i < text.length && !text[i].isLetterOrDigit()) {
                    i++
                }
                out += Segment(text.substring(start, i), false)
            }
        }
        return out
    }
}
