package com.sonora.music.data.remote.spotify

import com.sonora.music.domain.model.Song
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SpotifyTrackMatcherTest {

    @Test
    fun selectBestMatch_prefersOriginalOverSlowedOrCover() {
        val target = SpotifyTrackMetadata(
            title = "Midnight City",
            artist = "M83",
            durationMs = 243_000L,
        )
        val candidates = listOf(
            Song(
                videoId = "cover_1",
                title = "Midnight City (Slowed + Reverb)",
                artist = "Random Channel",
                durationMs = 280_000L,
            ),
            Song(
                videoId = "official_1",
                title = "Midnight City",
                artist = "M83",
                durationMs = 244_000L,
            ),
        )

        val best = SpotifyTrackMatcher.selectBestMatch(target, candidates)
        assertEquals("official_1", best?.videoId)
    }

    @Test
    fun selectBestMatch_returnsNullWhenNoCandidateMeetsThreshold() {
        val target = SpotifyTrackMetadata(
            title = "Completely Different Song",
            artist = "Unknown Artist",
            durationMs = 200_000L,
        )
        val candidates = listOf(
            Song(
                videoId = "wrong_1",
                title = "Jazz Piano",
                artist = "Cafe Quartet",
                durationMs = 120_000L,
            ),
        )

        assertNull(SpotifyTrackMatcher.selectBestMatch(target, candidates))
    }
}
