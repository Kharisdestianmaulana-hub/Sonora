package com.sonora.music.util

import com.sonora.music.ui.screens.analytics.WrappedSeasonHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class GenreClassifierTest {

    @Test
    fun classify_detectsKpopJpopIndoAndHipHop() {
        assertEquals("K-Pop", GenreClassifier.classify("첫 눈", "EXO"))
        assertEquals("K-Pop", GenreClassifier.classify("APT.", "ROSÉ & Bruno Mars"))
        assertEquals("J-Pop", GenreClassifier.classify("夜に駆ける", "YOASOBI"))
        assertEquals("Hip-Hop / R&B", GenreClassifier.classify("I Don't Fuck With You", "Big Sean"))
        assertEquals("Indo Pop", GenreClassifier.classify("Rindu Aku Rindu Kamu", "Doel Sumbang & Nini Carlina"))
    }

    @Test
    fun wrappedSeason_activeInDecemberAndEarlyJanuaryOnly() {
        val decCal = Calendar.getInstance().apply { set(2026, Calendar.DECEMBER, 6, 10, 0) }
        assertTrue(WrappedSeasonHelper.isWrappedSeason(decCal.timeInMillis))
        assertEquals(2026, WrappedSeasonHelper.targetWrappedYear(decCal.timeInMillis))

        val janCal = Calendar.getInstance().apply { set(2027, Calendar.JANUARY, 10, 10, 0) }
        assertTrue(WrappedSeasonHelper.isWrappedSeason(janCal.timeInMillis))
        assertEquals(2026, WrappedSeasonHelper.targetWrappedYear(janCal.timeInMillis))

        val febCal = Calendar.getInstance().apply { set(2027, Calendar.FEBRUARY, 1, 10, 0) }
        assertFalse(WrappedSeasonHelper.isWrappedSeason(febCal.timeInMillis))
        assertEquals(5, WrappedSeasonHelper.WRAPPED_MIN_PLAYS)
        assertEquals(15L, WrappedSeasonHelper.WRAPPED_MIN_MINUTES)
    }
}
