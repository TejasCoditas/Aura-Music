package com.auramusic.app.core.lyrics

import com.auramusic.app.domain.model.LyricsData

/**
 * Language preference for lyrics fetching.
 *
 * Providers (SimpMusic, LRCLIB, ...) return one text per record and carry no reliable language tag,
 * so the language of a candidate is inferred from its script (and, for Latin scripts, common
 * function words). This lets the repository pick the matching candidate or move on to the next
 * provider instead of blindly taking the first hit.
 */
object LyricsLanguage {
    data class Option(val code: String, val label: String)

    /** Blank code = "Original": keep whatever the provider returns (previous behaviour). */
    val OPTIONS = listOf(
        Option("", "Original (as published)"),
        Option("en", "English"),
        Option("hi", "Hindi"),
        Option("ja", "Japanese"),
        Option("ko", "Korean"),
        Option("zh", "Chinese"),
        Option("es", "Spanish"),
        Option("fr", "French"),
        Option("de", "German"),
        Option("pt", "Portuguese"),
        Option("it", "Italian"),
        Option("ru", "Russian"),
        Option("ar", "Arabic"),
        Option("th", "Thai"),
        Option("ta", "Tamil"),
        Option("te", "Telugu"),
        Option("bn", "Bengali")
    )

    fun labelFor(code: String): String =
        OPTIONS.firstOrNull { it.code.equals(code, ignoreCase = true) }?.label ?: code

    private val LATIN_STOPWORDS: Map<String, Set<String>> = mapOf(
        "en" to setOf("the", "and", "you", "i", "to", "my", "in", "it", "of", "is", "that", "your", "we", "be", "on", "with", "for", "this", "all", "love", "me", "oh", "baby"),
        "es" to setOf("el", "los", "las", "que", "y", "en", "un", "una", "mi", "tu", "por", "con", "no", "se", "lo", "es", "yo", "como", "para", "pero"),
        "fr" to setOf("le", "les", "des", "et", "je", "tu", "il", "une", "pas", "est", "ne", "pour", "mon", "tout", "dans", "avec", "qui", "sur"),
        "de" to setOf("der", "die", "das", "und", "ich", "du", "nicht", "ist", "ein", "mit", "zu", "den", "mein", "wir", "auf", "sie"),
        "pt" to setOf("não", "eu", "você", "um", "uma", "com", "para", "meu", "os", "é", "mais", "que", "então", "estou"),
        "it" to setOf("il", "che", "di", "non", "per", "con", "mi", "ti", "sono", "è", "ma", "il", "della", "amore")
    )

    /**
     * Returns an ISO-639-1 style code for the dominant language of [text], or null when it
     * cannot be determined (e.g. very short text, or romanized lyrics with no known stopwords).
     */
    fun detect(text: String): String? {
        val counts = HashMap<String, Int>()
        var letters = 0
        text.forEach { ch ->
            if (!Character.isLetter(ch)) return@forEach
            letters++
            val key = when (Character.UnicodeScript.of(ch.code)) {
                Character.UnicodeScript.LATIN -> "latin"
                Character.UnicodeScript.HIRAGANA, Character.UnicodeScript.KATAKANA -> "ja"
                Character.UnicodeScript.HANGUL -> "ko"
                Character.UnicodeScript.HAN -> "han"
                Character.UnicodeScript.DEVANAGARI -> "hi"
                Character.UnicodeScript.ARABIC -> "ar"
                Character.UnicodeScript.CYRILLIC -> "ru"
                Character.UnicodeScript.THAI -> "th"
                Character.UnicodeScript.TAMIL -> "ta"
                Character.UnicodeScript.TELUGU -> "te"
                Character.UnicodeScript.BENGALI -> "bn"
                else -> "other"
            }
            counts[key] = (counts[key] ?: 0) + 1
        }
        if (letters < 8) return null

        val latin = counts["latin"] ?: 0
        val nonLatinTop = counts.filterKeys { it != "latin" && it != "other" }.maxByOrNull { it.value }
        // Any substantial non-Latin share wins (lyrics often mix a few English words in).
        if (nonLatinTop != null && nonLatinTop.value * 10 >= letters * 3) {
            val kana = counts["ja"] ?: 0
            return when (nonLatinTop.key) {
                "han" -> if (kana > 0) "ja" else "zh"
                else -> nonLatinTop.key
            }
        }
        if (latin * 10 < letters * 5) return null
        return detectLatin(text)
    }

    private fun detectLatin(text: String): String? {
        val words = text.lowercase().split(Regex("[^\\p{L}']+")).filter { it.isNotEmpty() }
        if (words.size < 6) return null
        val scored = LATIN_STOPWORDS.map { (code, stop) -> code to words.count { it in stop } }
            .sortedByDescending { it.second }
        val best = scored.first()
        val second = scored[1]
        if (best.second < 3 || best.second == second.second) return null
        return best.first
    }

    /** Whether [lyrics] appears to be in [code]. A blank [code] always matches. */
    fun matches(lyrics: LyricsData, code: String): Boolean {
        if (code.isBlank()) return true
        val text = lyrics.syncedLines.joinToString(" ") { it.text }.ifBlank { lyrics.plainLyrics }
        return matches(text, code)
    }

    fun matches(text: String, code: String): Boolean {
        if (code.isBlank()) return true
        return detect(text)?.equals(code, ignoreCase = true) == true
    }
}
