package com.sonora.music.data.remote.share

import android.net.Uri
import com.sonora.music.data.remote.innertube.InnerTubeClient
import com.sonora.music.data.remote.spotify.SpotifyImportClient
import com.sonora.music.domain.model.SearchFilter
import com.sonora.music.domain.model.SearchItem
import com.sonora.music.domain.model.Song
import io.ktor.client.HttpClient
import io.ktor.client.plugins.timeout
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import io.ktor.http.isSuccess
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.net.URLEncoder
import javax.inject.Inject
import javax.inject.Singleton

sealed interface SharedLinkAction {
    data class PlaySong(val song: Song) : SharedLinkAction
    data class OpenBrowse(val browseId: String) : SharedLinkAction
    data class ImportedPlaylist(val title: String, val songCount: Int) : SharedLinkAction
    data class Error(val message: String) : SharedLinkAction
}

@Singleton
class ShareLinkResolver @Inject constructor(
    private val httpClient: HttpClient,
    private val innerTubeClient: InnerTubeClient,
    private val spotifyImportClient: SpotifyImportClient,
) {
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun resolve(sharedText: String): SharedLinkAction = withContext(Dispatchers.IO) {
        val url = extractFirstUrl(sharedText)
            ?: return@withContext SharedLinkAction.Error("Tautan musik tidak ditemukan")

        val uri = runCatching { Uri.parse(url) }.getOrNull()
            ?: return@withContext SharedLinkAction.Error("Format tautan tidak valid")
        val host = uri.host?.lowercase().orEmpty()

        when {
            host.contains("spotify.com") || host.contains("spotify.link") -> resolveSpotify(url, uri)
            host.contains("youtube.com") || host.contains("youtu.be") -> resolveYouTube(uri)
            else -> SharedLinkAction.Error("Tautan belum didukung ($host)")
        }
    }

    private suspend fun resolveYouTube(uri: Uri): SharedLinkAction {
        val videoId = extractYouTubeVideoId(uri)
        val listId = uri.getQueryParameter("list")?.takeIf { it.isNotBlank() }

        if (!videoId.isNullOrBlank()) {
            val found = runCatching {
                innerTubeClient.search(videoId, SearchFilter.SONGS.innerTubeParams)
                    .filterIsInstance<SearchItem.SongItem>()
                    .firstOrNull { it.song.videoId == videoId }
                    ?.song
            }.getOrNull()
            val song = found ?: Song(
                videoId = videoId,
                title = "Lagu YouTube",
                artist = "YouTube Music",
                thumbnailUrl = "https://i.ytimg.com/vi/$videoId/hqdefault.jpg",
            )
            return SharedLinkAction.PlaySong(song)
        }

        if (!listId.isNullOrBlank()) {
            val browseId = if (listId.startsWith("VL")) listId else "VL$listId"
            return SharedLinkAction.OpenBrowse(browseId)
        }

        return SharedLinkAction.Error("Link YouTube tidak mengandung lagu atau playlist")
    }

    private suspend fun resolveSpotify(url: String, uri: Uri): SharedLinkAction {
        val path = uri.path.orEmpty()
        if (path.contains("/playlist/") || path.contains("/album/")) {
            return spotifyImportClient.importPlaylist(url).fold(
                onSuccess = { summary ->
                    SharedLinkAction.ImportedPlaylist(summary.playlistName, summary.matchedTracks)
                },
                onFailure = { err ->
                    SharedLinkAction.Error(err.localizedMessage ?: "Gagal mengimpor playlist Spotify")
                },
            )
        }

        val query = fetchSpotifyTrackQuery(url)
            ?: return SharedLinkAction.Error("Gagal membaca judul lagu Spotify")
        val match = runCatching {
            innerTubeClient.search(query, SearchFilter.SONGS.innerTubeParams)
                .filterIsInstance<SearchItem.SongItem>()
                .firstOrNull()
                ?.song
        }.getOrNull()

        return if (match != null) {
            SharedLinkAction.PlaySong(match)
        } else {
            SharedLinkAction.Error("Lagu '$query' tidak ditemukan di katalog")
        }
    }

    private suspend fun fetchSpotifyTrackQuery(trackUrl: String): String? = runCatching {
        val encoded = URLEncoder.encode(trackUrl, "UTF-8")
        val oembedResp = httpClient.get("https://open.spotify.com/oembed?url=$encoded") {
            timeout { requestTimeoutMillis = 10_000L }
        }
        if (!oembedResp.status.isSuccess()) return@runCatching null
        val obj = json.parseToJsonElement(oembedResp.bodyAsText()).jsonObject
        val title = obj["title"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
        val author = obj["author_name"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
        listOf(title, author).filter { it.isNotBlank() }.joinToString(" ").ifBlank { null }
    }.getOrNull()

    private fun extractYouTubeVideoId(uri: Uri): String? {
        val host = uri.host?.lowercase().orEmpty()
        if (host.contains("youtu.be")) {
            return uri.pathSegments.firstOrNull()?.takeIf { it.isNotBlank() }
        }
        uri.getQueryParameter("v")?.takeIf { it.isNotBlank() }?.let { return it }
        val segments = uri.pathSegments
        val idx = segments.indexOfFirst { it == "shorts" || it == "embed" }
        if (idx >= 0 && idx + 1 < segments.size) {
            return segments[idx + 1]
        }
        return null
    }

    private fun extractFirstUrl(text: String): String? =
        Regex("""https?://\S+""", RegexOption.IGNORE_CASE).find(text)?.value
}
