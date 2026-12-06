package com.sonora.music.domain.model

import androidx.compose.runtime.Immutable

@Immutable
data class Song(
    val videoId: String,
    val title: String,
    val artist: String,
    val album: String? = null,
    val durationMs: Long = 0L,
    val thumbnailUrl: String? = null,
    val isLiked: Boolean = false,
    val isDownloaded: Boolean = false,
    val localFilePath: String? = null,
)

enum class PlaylistSource {
    LOCAL,
    YTMUSIC,
    SPOTIFY,
}

@Immutable
data class Playlist(
    val playlistId: String,
    val name: String,
    val source: PlaylistSource,
    val externalId: String? = null,
    val coverUrl: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val songs: List<Song> = emptyList(),
)

enum class SearchFilter(val label: String, val innerTubeParams: String?) {
    ALL("All", null),
    SONGS("Songs", "EgWKAQIIAWoMEAMQBBAJEAoQBRAV"),
    ALBUMS("Albums", "EgWKAQIYAWoMEAMQBBAJEAoQBRAV"),
    ARTISTS("Artists", "EgWKAQIgAWoMEAMQBBAJEAoQBRAV"),
    PLAYLISTS("Playlists", "EgWKAQIoAWoMEAMQBBAJEAoQBRAV"),
}

sealed interface SearchItem {
    data class SongItem(val song: Song) : SearchItem
    data class AlbumItem(
        val browseId: String,
        val title: String,
        val artist: String,
        val year: String? = null,
        val thumbnailUrl: String? = null,
    ) : SearchItem
    data class ArtistItem(
        val browseId: String,
        val name: String,
        val subtitle: String? = null,
        val thumbnailUrl: String? = null,
    ) : SearchItem
    data class PlaylistItem(
        val browseId: String,
        val title: String,
        val author: String? = null,
        val songCount: String? = null,
        val thumbnailUrl: String? = null,
    ) : SearchItem
}

@Immutable
data class HomeSection(
    val title: String,
    val items: List<SearchItem>,
)

@Immutable
data class BrowseDetail(
    val browseId: String,
    val title: String,
    val subtitle: String,
    val thumbnailUrl: String?,
    val songs: List<Song>,
    val continuationToken: String? = null,
)

@Immutable
data class ArtistRef(
    val name: String,
    val browseId: String? = null,
)

@Immutable
data class ArtistDetail(
    val browseId: String,
    val name: String,
    val subtitle: String,
    val thumbnailUrl: String?,
    val topSongs: List<Song>,
    val albums: List<SearchItem.AlbumItem>,
    val songsBrowseId: String? = null,
)

data class StreamInfo(
    val videoId: String,
    val url: String,
    val mimeType: String,
    val bitrate: Int,
    val contentLength: Long? = null,
)
