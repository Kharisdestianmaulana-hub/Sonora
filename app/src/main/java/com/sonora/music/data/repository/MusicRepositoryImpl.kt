package com.sonora.music.data.repository

import com.sonora.music.data.local.dao.SonoraDao
import com.sonora.music.data.local.entity.PlaylistEntity
import com.sonora.music.data.local.entity.PlaylistSongCrossRef
import com.sonora.music.data.local.entity.SearchHistoryEntity
import com.sonora.music.data.local.toDomain
import com.sonora.music.data.local.toEntity
import com.sonora.music.data.remote.innertube.InnerTubeClient
import com.sonora.music.domain.model.ArtistDetail
import com.sonora.music.domain.model.ArtistRef
import com.sonora.music.domain.model.BrowseDetail
import com.sonora.music.domain.model.HomeSection
import com.sonora.music.domain.model.Playlist
import com.sonora.music.domain.model.PlaylistSource
import com.sonora.music.domain.model.SearchFilter
import com.sonora.music.domain.model.SearchItem
import com.sonora.music.domain.model.Song
import com.sonora.music.domain.model.StreamInfo
import com.sonora.music.domain.repository.MusicRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.supervisorScope
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MusicRepositoryImpl @Inject constructor(
    private val innerTubeClient: InnerTubeClient,
    private val dao: SonoraDao,
    private val sessionStore: com.sonora.music.data.local.SecureSessionStore,
) : MusicRepository {

    private data class CachedReleaseRadar(
        val key: String,
        val albums: List<SearchItem.AlbumItem>,
        val expiresAtMs: Long,
    )

    @Volatile
    private var releaseRadarCache: CachedReleaseRadar? = null

    override suspend fun getHomeSections(): Result<List<HomeSection>> = runCatching {
        innerTubeClient.getHomeSections()
    }

    override suspend fun getMusicCharts(countryCode: String): Result<List<Song>> = runCatching {
        innerTubeClient.getMusicCharts(countryCode)
    }

    override suspend fun getReleaseRadar(artistNames: List<String>): Result<List<SearchItem.AlbumItem>> = runCatching {
        val targets = artistNames
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinct()
            .take(3)
        if (targets.isEmpty()) return@runCatching emptyList()

        val cacheKey = targets.joinToString("|")
        val now = System.currentTimeMillis()
        releaseRadarCache?.let { cached ->
            if (cached.key == cacheKey && cached.expiresAtMs > now && cached.albums.isNotEmpty()) {
                return@runCatching cached.albums
            }
        }

        supervisorScope {
            val perArtistAlbums = targets.map { artistName ->
                async {
                    withTimeoutOrNull(4_500L) {
                        getArtistDetail(artistName).getOrNull()?.albums
                            ?.sortedByDescending { it.year?.toIntOrNull() ?: 0 }
                            ?.take(3)
                            .orEmpty()
                    }.orEmpty()
                }
            }.awaitAll()

            val result = perArtistAlbums
                .flatten()
                .distinctBy { it.browseId }
                .sortedByDescending { it.year?.toIntOrNull() ?: 0 }
                .take(9)

            if (result.isNotEmpty()) {
                releaseRadarCache = CachedReleaseRadar(
                    key = cacheKey,
                    albums = result,
                    expiresAtMs = now + 30L * 60L * 1000L,
                )
            }
            result
        }
    }

    override suspend fun getBrowseDetail(browseId: String): Result<BrowseDetail> = runCatching {
        val detail = innerTubeClient.getBrowseDetail(browseId)
        val dbId = "ytm_$browseId"
        val existing = dao.getPlaylistWithSongs(dbId)?.playlist
        if (existing != null && detail.songs.isNotEmpty()) {
            dao.upsertPlaylist(
                existing.copy(
                    name = detail.title.ifBlank { existing.name },
                    coverUrl = detail.thumbnailUrl ?: existing.coverUrl,
                ),
            )
            dao.replacePlaylistSongs(dbId, detail.songs.map { it.toEntity() })
        }
        detail
    }

    override suspend fun getBrowseContinuation(continuationToken: String): Result<Pair<List<Song>, String?>> =
        runCatching {
            innerTubeClient.getBrowseContinuation(continuationToken)
        }

    override suspend fun getPlaylistById(playlistId: String): Playlist? {
        val withSongs = dao.getPlaylistWithSongs(playlistId) ?: return null
        val orderedSongs = dao.getPlaylistSongsOrdered(playlistId).map { it.toDomain() }
        return withSongs.toDomain().copy(songs = orderedSongs)
    }

    override suspend fun getArtistDetail(browseIdOrName: String): Result<ArtistDetail> = runCatching {
        val trimmed = browseIdOrName.trim()
        val resolvedBrowseId = if (trimmed.startsWith("UC")) {
            trimmed
        } else {
            val results = innerTubeClient.search(trimmed, SearchFilter.ARTISTS.innerTubeParams)
            results.filterIsInstance<SearchItem.ArtistItem>().firstOrNull()?.browseId
                ?: error("Artis '$trimmed' tidak ditemukan")
        }
        innerTubeClient.getArtistDetail(resolvedBrowseId)
    }

    override suspend fun getSongArtists(videoId: String): Result<List<ArtistRef>> = runCatching {
        innerTubeClient.getSongArtists(videoId)
    }

    override suspend fun syncYouTubeMusicLibrary(): Result<Int> = runCatching {
        innerTubeClient.getAccountName()?.let { sessionStore.saveGoogleAccountName(it) }
        val playlists = innerTubeClient.getLibraryPlaylists()
        var syncedCount = 0
        for (item in playlists) {
            val dbId = "ytm_${item.browseId}"
            val detail = runCatching { innerTubeClient.getBrowseDetail(item.browseId) }.getOrNull()
            dao.upsertPlaylist(
                PlaylistEntity(
                    playlistId = dbId,
                    name = detail?.title ?: item.title,
                    source = PlaylistSource.YTMUSIC.name,
                    externalId = item.browseId,
                    coverUrl = detail?.thumbnailUrl ?: item.thumbnailUrl,
                ),
            )
            if (detail != null && detail.songs.isNotEmpty()) {
                dao.replacePlaylistSongs(dbId, detail.songs.map { it.toEntity() })
            }
            syncedCount++
        }
        syncedCount
    }

    override suspend fun importYouTubePlaylistByUrl(urlOrId: String): Result<Pair<String, Int>> = runCatching {
        val browseId = extractYouTubePlaylistBrowseId(urlOrId)
            ?: throw IllegalArgumentException("Link atau ID playlist YouTube tidak valid")
        val detail = innerTubeClient.getBrowseDetail(browseId)
        if (detail.songs.isEmpty()) {
            throw IllegalStateException("Playlist kosong atau tidak dapat diakses")
        }
        val dbId = "ytm_$browseId"
        dao.upsertPlaylist(
            PlaylistEntity(
                playlistId = dbId,
                name = detail.title.ifBlank { "Playlist YouTube" },
                source = PlaylistSource.YTMUSIC.name,
                externalId = browseId,
                coverUrl = detail.thumbnailUrl,
            ),
        )
        dao.replacePlaylistSongs(dbId, detail.songs.map { it.toEntity() })
        detail.title.ifBlank { "Playlist YouTube" } to detail.songs.size
    }

    private fun extractYouTubePlaylistBrowseId(input: String): String? {
        val trimmed = input.trim()
        if (trimmed.isBlank()) return null
        val listParam = Regex("[?&]list=([A-Za-z0-9_-]+)").find(trimmed)?.groupValues?.getOrNull(1)
        val rawId = listParam ?: trimmed.takeIf {
            Regex("^(VL|PL|OLAK|RDCLAK|UU|LL|FL)[A-Za-z0-9_-]+$").matches(it)
        } ?: return null
        return if (rawId.startsWith("VL")) rawId else "VL$rawId"
    }

    override suspend fun search(query: String, filter: SearchFilter): Result<List<SearchItem>> =
        runCatching {
            val trimmed = query.trim()
            if (trimmed.isNotEmpty()) {
                dao.upsertSearchHistory(SearchHistoryEntity(query = trimmed))
            }
            innerTubeClient.search(trimmed, filter.innerTubeParams)
        }

    override suspend fun getSearchSuggestions(query: String): Result<List<String>> = runCatching {
        if (query.isBlank()) emptyList() else innerTubeClient.getSearchSuggestions(query.trim())
    }

    override suspend fun resolveAudioStream(videoId: String): Result<StreamInfo> = runCatching {
        innerTubeClient.resolveAudioStream(videoId)
    }

    override suspend fun resolveVideoStreamUrl(videoId: String): Result<String> = runCatching {
        innerTubeClient.resolveVideoStreamUrl(videoId)
    }

    override suspend fun resolveMusicVideoStreamUrl(
        videoId: String,
        title: String,
        artist: String,
    ): Result<String?> = runCatching {
        innerTubeClient.resolveMusicVideoStreamUrl(videoId, title, artist)
    }

    override fun observeSearchHistory(): Flow<List<String>> = dao.observeSearchHistory()

    override suspend fun saveSearchQuery(query: String) {
        val trimmed = query.trim()
        if (trimmed.isNotEmpty()) {
            dao.upsertSearchHistory(SearchHistoryEntity(query = trimmed))
        }
    }

    override suspend fun deleteSearchQuery(query: String) {
        dao.deleteSearchHistory(query)
    }

    override suspend fun clearSearchHistory() {
        dao.clearSearchHistory()
    }

    override fun observeLikedSongs(): Flow<List<Song>> =
        dao.observeLikedSongs().map { list -> list.map { it.toDomain() } }

    override fun observeDownloadedSongs(): Flow<List<Song>> =
        dao.observeDownloadedSongs().map { list -> list.map { it.toDomain() } }

    override fun observePlaylists(): Flow<List<Playlist>> =
        dao.observePlaylistsWithSongs().map { list ->
            list.map { item ->
                val ordered = dao.getPlaylistSongsOrdered(item.playlist.playlistId).map { it.toDomain() }
                item.toDomain().copy(songs = ordered)
            }
        }

    override fun observeRecentlyPlayed(limit: Int): Flow<List<Song>> =
        dao.observeRecentlyPlayed(limit).map { list -> list.map { it.toDomain() } }

    override suspend fun recordRecentlyPlayed(song: Song) {
        dao.insertSongsIfAbsent(listOf(song.toEntity()))
        dao.updateLastPlayedAt(song.videoId, System.currentTimeMillis())
    }

    override suspend fun createLocalPlaylist(name: String, coverUrl: String?): String {
        val cleanName = name.trim().ifBlank { "Playlist Baru" }
        val playlistId = "local_${System.currentTimeMillis()}"
        dao.upsertPlaylist(
            PlaylistEntity(
                playlistId = playlistId,
                name = cleanName,
                source = PlaylistSource.LOCAL.name,
                coverUrl = coverUrl,
            ),
        )
        return playlistId
    }

    override suspend fun addSongToPlaylist(playlistId: String, song: Song) {
        dao.insertSongsIfAbsent(listOf(song.toEntity()))
        val nextPos = dao.getMaxPlaylistPosition(playlistId) + 1
        dao.insertPlaylistSongRefs(
            listOf(PlaylistSongCrossRef(playlistId = playlistId, videoId = song.videoId, position = nextPos)),
        )
        val existing = dao.getPlaylistWithSongs(playlistId)?.playlist
        if (existing != null && existing.coverUrl.isNullOrBlank() && !song.thumbnailUrl.isNullOrBlank()) {
            dao.upsertPlaylist(existing.copy(coverUrl = song.thumbnailUrl))
        }
    }

    override suspend fun removeSongFromPlaylist(playlistId: String, videoId: String) {
        dao.removeSongFromPlaylist(playlistId, videoId)
    }

    override suspend fun deletePlaylist(playlistId: String) {
        dao.deletePlaylist(playlistId)
    }

    override suspend fun upsertSong(song: Song) {
        dao.insertSongsIfAbsent(listOf(song.toEntity()))
    }

    override suspend fun toggleLike(videoId: String, liked: Boolean) {
        dao.updateLikeStatus(videoId, liked)
    }

    override fun observeListeningEvents() = dao.observeListeningEvents()

    override suspend fun recordListeningEvent(
        song: Song,
        playedDurationMs: Long,
        songDurationMs: Long,
        completed: Boolean,
        startedAt: Long,
    ) {
        dao.insertListeningEvent(
            com.sonora.music.data.local.entity.ListeningEventEntity(
                videoId = song.videoId,
                title = song.title,
                artist = song.artist,
                thumbnailUrl = song.thumbnailUrl,
                playedDurationMs = playedDurationMs,
                songDurationMs = songDurationMs,
                completed = completed,
                startedAt = startedAt,
            ),
        )
    }

    override suspend fun clearListeningEvents() {
        dao.clearListeningEvents()
    }
}
