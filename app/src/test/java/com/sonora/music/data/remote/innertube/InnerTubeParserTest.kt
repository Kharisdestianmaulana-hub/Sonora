package com.sonora.music.data.remote.innertube

import com.sonora.music.domain.model.SearchItem
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class InnerTubeParserTest {

    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun parseDurationMs_parsesMinutesAndHours() {
        assertEquals(225_000L, InnerTubeParser.parseDurationMs("3:45"))
        assertEquals(3_723_000L, InnerTubeParser.parseDurationMs("1:02:03"))
        assertEquals(0L, InnerTubeParser.parseDurationMs("invalid"))
    }

    @Test
    fun parseAudioStream_prefersOpusAndHighestBitrate() {
        val payload = """
            {
              "streamingData": {
                "adaptiveFormats": [
                  { "mimeType": "video/mp4; codecs=\"avc1\"", "url": "https://example.com/video", "bitrate": 500000 },
                  { "mimeType": "audio/mp4; codecs=\"mp4a.40.2\"", "url": "https://example.com/aac", "bitrate": 128000 },
                  { "mimeType": "audio/webm; codecs=\"opus\"", "url": "https://example.com/opus160", "bitrate": 160000 },
                  { "mimeType": "audio/webm; codecs=\"opus\"", "url": "https://example.com/opus64", "bitrate": 64000 }
                ]
              }
            }
        """.trimIndent()

        val root = json.parseToJsonElement(payload).jsonObject
        val stream = InnerTubeParser.parseAudioStream("abc123", root)

        assertNotNull(stream)
        assertEquals("https://example.com/opus160", stream?.url)
        assertEquals(160000, stream?.bitrate)
    }

    @Test
    fun parseSearchResults_extractsSongMetadata() {
        val payload = """
            {
              "contents": {
                "tabbedSearchResultsRenderer": {
                  "tabs": [{
                    "tabRenderer": {
                      "content": {
                        "sectionListRenderer": {
                          "contents": [{
                            "musicShelfRenderer": {
                              "contents": [{
                                "musicResponsiveListItemRenderer": {
                                  "playlistItemData": { "videoId": "vid_001" },
                                  "flexColumns": [
                                    { "musicResponsiveListItemFlexColumnRenderer": { "text": { "runs": [{ "text": "Midnight Rain" }] } } },
                                    { "musicResponsiveListItemFlexColumnRenderer": { "text": { "runs": [{ "text": "Song • Sonora Band • Night Album • 3:45" }] } } }
                                  ],
                                  "thumbnail": {
                                    "musicThumbnailRenderer": {
                                      "thumbnail": {
                                        "thumbnails": [
                                          { "url": "https://img.example/60.jpg", "width": 60 },
                                          { "url": "https://img.example/544.jpg", "width": 544 }
                                        ]
                                      }
                                    }
                                  }
                                }
                              }]
                            }
                          }]
                        }
                      }
                    }
                  }]
                }
              }
            }
        """.trimIndent()

        val root = json.parseToJsonElement(payload).jsonObject
        val results = InnerTubeParser.parseSearchResults(root)

        assertEquals(1, results.size)
        val item = results.first()
        assertTrue(item is SearchItem.SongItem)
        val song = (item as SearchItem.SongItem).song
        assertEquals("vid_001", song.videoId)
        assertEquals("Midnight Rain", song.title)
        assertEquals("Sonora Band", song.artist)
        assertEquals("Night Album", song.album)
        assertEquals(225_000L, song.durationMs)
        assertEquals("https://img.example/544.jpg", song.thumbnailUrl)
    }

    @Test
    fun parseSearchSuggestions_extractsSuggestions() {
        val payload = """
            {
              "contents": [{
                "searchSuggestionsSectionRenderer": {
                  "contents": [
                    { "searchSuggestionRenderer": { "suggestion": { "runs": [{ "text": "lofi " }, { "text": "beats" }] } } },
                    { "searchSuggestionRenderer": { "suggestion": { "runs": [{ "text": "city pop" }] } } }
                  ]
                }
              }]
            }
        """.trimIndent()

        val root = json.parseToJsonElement(payload).jsonObject
        val suggestions = InnerTubeParser.parseSearchSuggestions(root)

        assertEquals(listOf("lofi beats", "city pop"), suggestions)
    }
}
