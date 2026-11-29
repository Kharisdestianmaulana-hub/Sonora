package com.sonora.music.data.remote.spotify

import com.sonora.music.data.local.SecureSessionStore
import com.sonora.music.data.local.dao.SonoraDao
import com.sonora.music.data.local.entity.PlaylistEntity
import com.sonora.music.data.local.entity.PlaylistSongCrossRef
import com.sonora.music.data.local.toEntity
import com.sonora.music.data.remote.innertube.InnerTubeClient
import com.sonora.music.domain.model.PlaylistSource
import com.sonora.music.domain.model.SearchFilter
import com.sonora.music.domain.model.SearchItem
import com.sonora.music.util.SonoraLogger
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.statement.bodyAsText
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import javax.inject.Inject
import javax.inject.Singleton

data class SpotifyImportSummary(
    val playlistName: String,
    val totalTracks: Int,
    val matchedTracks: Int,
)

@Singleton
class SpotifyImportClient @Inject constructor(
    private val httpClient: HttpClient,
    private val json: Json,
    private val innerTubeClient: InnerTubeClient,
    private val dao: SonoraDao,
    private val sessionStore: SecureSessionStore,
) {
    suspend fun importPlaylist(playlistUrlOrId: String): Result<SpotifyImportSummary> = runCatching {
        val playlistId = extractPlaylistId(playlistUrlOrId)
            ?: error("Tautan playlist Spotify tidak valid")

        val spDc = sessionStore.getSpotifyCookie()
        val html = httpClient.get("https://open.spotify.com/embed/playlist/$playlistId") {
            header(
                "User-Agent",
                "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 Chrome/131.0.0.0 Safari/537.36",
            )
            if (!spDc.isNullOrBlank()) {
                header("Cookie", "sp_dc=$spDc")
            }
        }.bodyAsText()

        val parsed = parseEmbedHtml(html)
            ?: error("Gagal membaca metadata playlist Spotify")

        val dbPlaylistId = "spotify_$playlistId"
        dao.upsertPlaylist(
            PlaylistEntity(
                playlistId = dbPlaylistId,
                name = parsed.name,
                source = PlaylistSource.SPOTIFY.name,
                externalId = playlistId,
                coverUrl = parsed.coverUrl,
            ),
        )

        var matchedCount = 0
        val refs = mutableListOf<PlaylistSongCrossRef>()
        parsed.tracks.forEachIndexed { index, track ->
            val query = "${track.title} ${track.artist}"
            val candidates = runCatching {
                innerTubeClient.search(query, SearchFilter.SONGS.innerTubeParams)
                    .filterIsInstance<SearchItem.SongItem>()
                    .map { it.song }
            }.getOrDefault(emptyList())

            val matched = SpotifyTrackMatcher.selectBestMatch(track, candidates)
            if (matched != null) {
                matchedCount++
                dao.upsertSong(matched.toEntity())
                refs += PlaylistSongCrossRef(
                    playlistId = dbPlaylistId,
                    videoId = matched.videoId,
                    position = index,
                )
            }
        }

        if (refs.isNotEmpty()) {
            dao.insertPlaylistSongRefs(refs)
        }

        SonoraLogger.log(
            "SpotifyImport",
            "Imported '${parsed.name}': $matchedCount/${parsed.tracks.size} matched",
        )

        SpotifyImportSummary(
            playlistName = parsed.name,
            totalTracks = parsed.tracks.size,
            matchedTracks = matchedCount,
        )
    }

    internal fun extractPlaylistId(input: String): String? {
        val trimmed = input.trim()
        val regex = Regex("""(?:playlist/|playlist:)([A-Za-z0-9]+)""")
        val match = regex.find(trimmed)
        if (match != null) return match.groupValues[1]
        return trimmed.takeIf { it.matches(Regex("[A-Za-z0-9]{10,40}")) }
    }

    internal data class ParsedSpotifyPlaylist(
        val name: String,
        val coverUrl: String?,
        val tracks: List<SpotifyTrackMetadata>,
    )

    internal fun parseEmbedHtml(html: String): ParsedSpotifyPlaylist? {
        val marker = Regex("""<script id="__NEXT_DATA__" type="application/json">(.*?)</script>""")
        val jsonText = marker.find(html)?.groupValues?.getOrNull(1) ?: return null
        val root = json.parseToJsonElement(jsonText).jsonObject
        val entity = root["props"]?.jsonObject
            ?.get("pageProps")?.jsonObject
            ?.get("state")?.jsonObject
            ?.get("data")?.jsonObject
            ?.get("entity")?.jsonObject
            ?: return null

        val name = entity["name"]?.jsonPrimitive?.contentOrNull ?: "Spotify Playlist"
        val coverUrl = (entity["coverArt"] as? JsonObject)
            ?.get("sources")?.let { it as? JsonArray }
            ?.firstOrNull()?.jsonObject
            ?.get("url")?.jsonPrimitive?.contentOrNull

        val trackList = (entity["trackList"] as? JsonArray).orEmpty()
        val tracks = trackList.mapNotNull { el ->
            val obj = el.jsonObject
            val title = obj["title"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
            val artist = obj["subtitle"]?.jsonPrimitive?.contentOrNull ?: ""
            val durationMs = obj["duration"]?.jsonPrimitive?.longOrNull ?: 0L
            SpotifyTrackMetadata(title = title, artist = artist, durationMs = durationMs)
        }

        return ParsedSpotifyPlaylist(name = name, coverUrl = coverUrl, tracks = tracks)
    }
}
