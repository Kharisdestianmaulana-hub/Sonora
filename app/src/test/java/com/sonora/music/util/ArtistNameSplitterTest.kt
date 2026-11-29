package com.sonora.music.util

import org.junit.Assert.assertEquals
import org.junit.Test

class ArtistNameSplitterTest {

    @Test
    fun `preserves Earth Wind and Fire as single artist`() {
        assertEquals(
            listOf("Earth, Wind & Fire"),
            ArtistNameSplitter.splitArtists("Earth, Wind & Fire"),
        )
        assertEquals(
            "Earth, Wind & Fire",
            ArtistNameSplitter.primaryArtist("Earth, Wind & Fire"),
        )
    }

    @Test
    fun `preserves compound band name when collaborating`() {
        assertEquals(
            listOf("Earth, Wind & Fire", "The Emotions"),
            ArtistNameSplitter.splitArtists("Earth, Wind & Fire & The Emotions"),
        )
    }

    @Test
    fun `splits standard collaborations`() {
        assertEquals(
            listOf("Fat Papi", "prodshushy"),
            ArtistNameSplitter.splitArtists("Fat Papi & prodshushy"),
        )
        assertEquals(
            listOf("Tyler, The Creator", "Kali Uchis"),
            ArtistNameSplitter.splitArtists("Tyler, The Creator feat. Kali Uchis"),
        )
    }
}
