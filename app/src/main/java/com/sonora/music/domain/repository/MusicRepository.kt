package com.sonora.music.domain.repository

import com.sonora.music.domain.model.ArtistDetail
import com.sonora.music.domain.model.ArtistRef
import com.sonora.music.domain.model.BrowseDetail
import com.sonora.music.domain.model.HomeSection
import com.sonora.music.domain.model.Playlist
import com.sonora.music.domain.model.SearchFilter
import com.sonora.music.domain.model.SearchItem
import com.sonora.music.domain.model.Song
import com.sonora.music.domain.model.StreamInfo
import kotlinx.coroutines.flow.Flow

interface MusicRepository {
    suspend fun getHomeSections(): Result<List<HomeSection>>
    suspend fun getMusicCharts(countryCode: String): Result<List<Song>>
    suspend fun getReleaseRadar(artistNames: List<String>): Result<List<SearchItem.AlbumItem>>
    suspend fun getBrowseDetail(browseId: String): Result<BrowseDetail>
    suspend fun getBrowseContinuation(continuationToken: String): Result<Pair<List<Song>, String?>>
    suspend fun getArtistDetail(browseIdOrName: String): Result<ArtistDetail>
    suspend fun getSongArtists(videoId: String): Result<List<ArtistRef>>
    suspend fun getPlaylistById(playlistId: String): Playlist?
    suspend fun syncYouTubeMusicLibrary(): Result<Int>
    suspend fun importYouTubePlaylistByUrl(urlOrId: String): Result<Pair<String, Int>>
    suspend fun search(query: String, filter: SearchFilter): Result<List<SearchItem>>
    suspend fun getSearchSuggestions(query: String): Result<List<String>>
    suspend fun resolveAudioStream(videoId: String): Result<StreamInfo>
    suspend fun resolveVideoStreamUrl(videoId: String): Result<String>
    suspend fun resolveMusicVideoStreamUrl(videoId: String, title: String, artist: String): Result<String?>

    fun observeSearchHistory(): Flow<List<String>>
    suspend fun saveSearchQuery(query: String)
    suspend fun deleteSearchQuery(query: String)
    suspend fun clearSearchHistory()

    fun observeLikedSongs(): Flow<List<Song>>
    fun observeDownloadedSongs(): Flow<List<Song>>
    fun observePlaylists(): Flow<List<Playlist>>
    fun observeRecentlyPlayed(limit: Int = 30): Flow<List<Song>>
    suspend fun recordRecentlyPlayed(song: Song)
    suspend fun createLocalPlaylist(name: String, coverUrl: String? = null): String
    suspend fun addSongToPlaylist(playlistId: String, song: Song)
    suspend fun removeSongFromPlaylist(playlistId: String, videoId: String)
    suspend fun deletePlaylist(playlistId: String)
    suspend fun upsertSong(song: Song)
    suspend fun toggleLike(videoId: String, liked: Boolean)

    fun observeListeningEvents(): Flow<List<com.sonora.music.data.local.entity.ListeningEventEntity>>
    suspend fun recordListeningEvent(
        song: Song,
        playedDurationMs: Long,
        songDurationMs: Long,
        completed: Boolean,
        startedAt: Long,
    )
    suspend fun clearListeningEvents()
}
