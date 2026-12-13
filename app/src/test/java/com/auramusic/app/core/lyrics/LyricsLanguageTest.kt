package com.auramusic.app.core.lyrics

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LyricsLanguageTest {

    @Test
    fun detect_identifiesNonLatinScripts() {
        assertEquals("hi", LyricsLanguage.detect("मैं तुमसे प्यार करता हूँ बहुत"))
        assertEquals("ko", LyricsLanguage.detect("사랑해요 당신을 영원히"))
        assertEquals("ja", LyricsLanguage.detect("愛してるよ君のことが好きだ"))
        assertEquals("zh", LyricsLanguage.detect("我爱你一生一世永远不变"))
        assertEquals("ru", LyricsLanguage.detect("Я люблю тебя всем сердцем"))
    }

    @Test
    fun detect_identifiesEnglishAndSpanish() {
        assertEquals("en", LyricsLanguage.detect("I love you and I want to be with you in the night, the stars are all for me"))
        assertEquals("es", LyricsLanguage.detect("yo te quiero como no he querido a nadie y tu lo sabes pero no te importa"))
    }

    @Test
    fun detect_returnsNullWhenUnsure() {
        assertNull(LyricsLanguage.detect("la la la"))
        assertNull(LyricsLanguage.detect(""))
    }

    @Test
    fun matches_blankPreferenceAlwaysMatches() {
        assertTrue(LyricsLanguage.matches("anything at all", ""))
    }

    @Test
    fun matches_comparesDetectedLanguage() {
        assertTrue(LyricsLanguage.matches("사랑해요 당신을 영원히", "ko"))
        assertFalse(LyricsLanguage.matches("사랑해요 당신을 영원히", "en"))
    }
}
