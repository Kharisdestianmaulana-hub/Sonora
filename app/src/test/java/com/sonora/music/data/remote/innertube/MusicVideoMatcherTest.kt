package com.sonora.music.data.remote.innertube

import com.sonora.music.domain.model.SearchItem
import com.sonora.music.domain.model.Song
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MusicVideoMatcherTest {

    private fun videoItem(videoId: String, title: String, channel: String) = SearchItem.SongItem(
        song = Song(
            videoId = videoId,
            title = title,
            artist = channel,
            album = null,
            durationMs = 200_000L,
            thumbnailUrl = null,
        ),
    )

    @Test
    fun pickBestMusicVideo_rejectsFanmadeAndLyricChannelsAndPicksOfficialMv() {
        val results = listOf(
            videoItem("fan1", "ATEEZ - Drip (Color Coded Lyrics)", "KPop Lyrics Hub"),
            videoItem("fan2", "ATEEZ - Drip (Fanmade MV)", "Atiny Edits"),
            videoItem("audio1", "ATEEZ - Drip (Official Audio)", "ATEEZ - Topic"),
            videoItem("mv1", "ATEEZ(에이티즈) - 'DRIP' Official MV", "KQ ENTERTAINMENT"),
        )

        val picked = MusicVideoMatcher.pickBestMusicVideo(results, title = "Drip", artist = "ATEEZ")

        assertEquals("mv1", picked?.song?.videoId)
    }

    @Test
    fun pickBestMusicVideo_returnsNullWhenOnlyFanmadeLyricVideosExist() {
        val results = listOf(
            videoItem("fan1", "ATEEZ - Drip (Han/Rom/Eng Lyrics)", "Random Kpop"),
            videoItem("fan2", "ATEEZ - Drip FMV", "Fan Edits"),
        )

        val picked = MusicVideoMatcher.pickBestMusicVideo(results, title = "Drip", artist = "ATEEZ")

        assertNull(picked)
    }

    @Test
    fun pickBestMusicVideo_handlesAccentedCollabArtistsLikeRoseAndBrunoMars() {
        val results = listOf(
            videoItem("fan1", "ROSE & Bruno Mars - APT. (Lyrics)", "Pop Lyrics"),
            videoItem("mv_apt", "ROSÉ & Bruno Mars - APT. (Official Music Video)", "ROSE"),
        )

        val picked = MusicVideoMatcher.pickBestMusicVideo(
            results,
            title = "APT.",
            artist = "ROSÉ & Bruno Mars",
        )

        assertEquals("mv_apt", picked?.song?.videoId)
    }
}
