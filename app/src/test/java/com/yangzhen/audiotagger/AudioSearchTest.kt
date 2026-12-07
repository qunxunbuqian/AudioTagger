package com.yangzhen.audiotagger

import com.yangzhen.audiotagger.util.AudioSearch
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AudioSearchTest {
    @Test
    fun blankQueryMatchesEverything() {
        assertTrue(AudioSearch.matches("", "林俊杰", "黑夜问白天"))
        assertTrue(AudioSearch.matches("   ", "林俊杰", "黑夜问白天"))
    }

    @Test
    fun matchesChineseTitleAndFileName() {
        assertTrue(AudioSearch.matches("黑夜", "林俊杰", "黑夜问白天", "林俊杰 - 黑夜问白天.mp3"))
        assertTrue(AudioSearch.matches("blood", "塔克Tako", "Bloodshot", "塔克Tako - Bloodshot.mp3"))
    }

    @Test
    fun matchesAllTermsAcrossArtistAndTitle() {
        assertTrue(AudioSearch.matches("林俊杰 白天", "林俊杰", "黑夜问白天"))
        assertFalse(AudioSearch.matches("林俊杰 晴天", "林俊杰", "黑夜问白天"))
    }
}
