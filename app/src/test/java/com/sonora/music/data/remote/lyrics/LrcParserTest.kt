package com.sonora.music.data.remote.lyrics

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LrcParserTest {

    @Test
    fun parse_parsesSyncedLinesAndSortsByTimestamp() {
        val lrc = """
            [ti:Sample]
            [01:05.50] Second line
            [00:12.34] First line
            [00:20.00]
            [02:00.123] Third line
        """.trimIndent()

        val lines = LrcParser.parse(lrc)

        assertEquals(3, lines.size)
        assertEquals(12_340L, lines[0].timestampMs)
        assertEquals("First line", lines[0].text)
        assertEquals(65_500L, lines[1].timestampMs)
        assertEquals("Second line", lines[1].text)
        assertEquals(120_123L, lines[2].timestampMs)
        assertEquals("Third line", lines[2].text)
    }

    @Test
    fun parse_returnsEmptyListForBlankContent() {
        assertTrue(LrcParser.parse("   \n  ").isEmpty())
    }

    @Test
    fun hasNonLatinLetters_detectsCjkAndIgnoresAccentedLatin() {
        assertTrue(LrcLibClient.hasNonLatinLetters("첫 눈"))
        assertTrue(LrcLibClient.hasNonLatinLetters("夜に駆ける"))
        assertTrue(LrcLibClient.hasNonLatinLetters("太阳雨"))
        assertFalse(LrcLibClient.hasNonLatinLetters("The First Snow"))
        assertFalse(LrcLibClient.hasNonLatinLetters("Café Déjà Vu"))
    }
}
