package com.sonora.music.ui.screens.library

import android.content.IntentSender
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sonora.music.data.local.LocalAudioScanner
import com.sonora.music.data.local.LocalDeleteResult
import com.sonora.music.data.local.OfflineDownloadManager
import com.sonora.music.data.remote.spotify.SpotifyImportClient
import com.sonora.music.domain.model.Playlist
import com.sonora.music.domain.model.Song
import com.sonora.music.domain.repository.MusicRepository
import com.sonora.music.player.PlayerConnection
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SpotifyImportUiState(
    val isImporting: Boolean = false,
    val message: String? = null,
)

@HiltViewModel
class LibraryViewModel @Inject constructor(
    private val repository: MusicRepository,
    private val playerConnection: PlayerConnection,
    private val spotifyImportClient: SpotifyImportClient,
    private val downloadManager: OfflineDownloadManager,
    private val localAudioScanner: LocalAudioScanner,
) : ViewModel() {

    val likedSongs: StateFlow<List<Song>> = repository.observeLikedSongs()
        .onEach { songs ->
            if (songs.isNotEmpty()) {
                playerConnection.prewarmVisibleTracks(songs.take(3).map { it.videoId })
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val downloadedSongs: StateFlow<List<Song>> = repository.observeDownloadedSongs()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val playlists: StateFlow<List<Playlist>> = repository.observePlaylists()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val playbackState = playerConnection.state

    private val _importState = MutableStateFlow(SpotifyImportUiState())
    val importState: StateFlow<SpotifyImportUiState> = _importState.asStateFlow()

    private val _localSongs = MutableStateFlow<List<Song>>(emptyList())
    val localSongs: StateFlow<List<Song>> = _localSongs.asStateFlow()

    private val _hasAudioPermission = MutableStateFlow(localAudioScanner.hasAudioPermission())
    val hasAudioPermission: StateFlow<Boolean> = _hasAudioPermission.asStateFlow()

    private val _isScanningLocal = MutableStateFlow(false)
    val isScanningLocal: StateFlow<Boolean> = _isScanningLocal.asStateFlow()

    private val _pendingDeleteSender = MutableStateFlow<IntentSender?>(null)
    val pendingDeleteSender: StateFlow<IntentSender?> = _pendingDeleteSender.asStateFlow()

    private var pendingDeleteSong: Song? = null

    init {
        if (localAudioScanner.hasAudioPermission()) {
            scanLocalMusic()
        }
    }

    fun requiredAudioPermission(): String = localAudioScanner.requiredPermission()

    fun refreshLocalPermissionAndScan() {
        val granted = localAudioScanner.hasAudioPermission()
        _hasAudioPermission.value = granted
        if (granted) {
            scanLocalMusic()
        }
    }

    fun scanLocalMusic() {
        _hasAudioPermission.value = localAudioScanner.hasAudioPermission()
        if (!_hasAudioPermission.value) return
        viewModelScope.launch {
            _isScanningLocal.value = true
            try {
                _localSongs.value = localAudioScanner.scanLocalAudio()
            } finally {
                _isScanningLocal.value = false
            }
        }
    }

    fun deleteLocalSong(song: Song) {
        viewModelScope.launch {
            when (val result = localAudioScanner.deleteLocalAudio(song)) {
                is LocalDeleteResult.Deleted -> {
                    _localSongs.update { list -> list.filterNot { it.videoId == song.videoId } }
                    _importState.update { it.copy(message = "File '${song.title}' dihapus dari HP") }
                }
                is LocalDeleteResult.NeedsConfirmation -> {
                    pendingDeleteSong = song
                    _pendingDeleteSender.value = result.intentSender
                }
                is LocalDeleteResult.Failed -> {
                    _importState.update { it.copy(message = result.message) }
                }
            }
        }
    }

    fun onLocalDeleteConfirmed(confirmed: Boolean) {
        _pendingDeleteSender.value = null
        val song = pendingDeleteSong
        pendingDeleteSong = null
        if (!confirmed || song == null) return

        viewModelScope.launch {
            localAudioScanner.removeDeletedLocalSongFromDb(song.videoId)
            _localSongs.update { list -> list.filterNot { it.videoId == song.videoId } }
            _importState.update { it.copy(message = "File '${song.title}' dihapus dari HP") }
        }
    }

    fun downloadAll(songs: List<Song>) {
        if (songs.isEmpty()) return
        val queued = downloadManager.downloadAll(songs)
        _importState.update {
            it.copy(
                message = if (queued > 0) {
                    "Mengantrekan $queued lagu untuk diunduh luring"
                } else {
                    "Semua lagu sudah tersimpan atau sedang diunduh"
                },
            )
        }
    }

    fun playSong(song: Song, queue: List<Song>, sourceLabel: String) {
        val index = queue.indexOfFirst { it.videoId == song.videoId }.coerceAtLeast(0)
        playerConnection.playQueue(queue, startIndex = index, sourceLabel = sourceLabel)
    }

    fun playCollection(songs: List<Song>, shuffle: Boolean, sourceLabel: String) {
        if (songs.isEmpty()) return
        val queue = if (shuffle) songs.shuffled(kotlin.random.Random(System.nanoTime())) else songs
        playerConnection.playQueue(
            songs = queue,
            startIndex = 0,
            sourceLabel = sourceLabel,
            isShuffled = shuffle,
            originalOrder = if (shuffle) songs else null,
        )
    }

    fun playPlaylist(playlist: Playlist) {
        if (playlist.songs.isEmpty()) return
        playerConnection.playQueue(playlist.songs, startIndex = 0, sourceLabel = playlist.name)
    }

    fun importPlaylistFromLink(urlOrId: String) {
        val trimmed = urlOrId.trim()
        if (trimmed.isBlank()) return
        val isYouTube = trimmed.contains("youtube.com", ignoreCase = true) ||
            trimmed.contains("youtu.be", ignoreCase = true) ||
            trimmed.contains("list=", ignoreCase = true) ||
            trimmed.startsWith("VL") ||
            trimmed.startsWith("PL") ||
            trimmed.startsWith("OLAK") ||
            trimmed.startsWith("RDCLAK")
        if (!isYouTube) {
            importSpotifyPlaylist(trimmed)
            return
        }
        viewModelScope.launch {
            _importState.update { it.copy(isImporting = true, message = "Mengimpor playlist YouTube...") }
            repository.importYouTubePlaylistByUrl(trimmed)
                .onSuccess { (title, count) ->
                    _importState.update {
                        it.copy(
                            isImporting = false,
                            message = "Berhasil impor '$title': $count lagu",
                        )
                    }
                }
                .onFailure { err ->
                    _importState.update {
                        it.copy(
                            isImporting = false,
                            message = err.localizedMessage ?: "Gagal mengimpor playlist YouTube",
                        )
                    }
                }
        }
    }

    fun importSpotifyPlaylist(urlOrId: String) {
        if (urlOrId.isBlank()) return
        viewModelScope.launch {
            _importState.update { it.copy(isImporting = true, message = "Mengimpor & mencocokkan lagu...") }
            spotifyImportClient.importPlaylist(urlOrId)
                .onSuccess { summary ->
                    _importState.update {
                        it.copy(
                            isImporting = false,
                            message = "Berhasil impor '${summary.playlistName}': " +
                                "${summary.matchedTracks}/${summary.totalTracks} lagu cocok",
                        )
                    }
                }
                .onFailure { err ->
                    _importState.update {
                        it.copy(
                            isImporting = false,
                            message = err.localizedMessage ?: "Gagal mengimpor playlist Spotify",
                        )
                    }
                }
        }
    }

    fun syncYouTubeMusic() {
        viewModelScope.launch {
            _importState.update { it.copy(isImporting = true, message = "Menyinkronkan playlist YouTube Music...") }
            repository.syncYouTubeMusicLibrary()
                .onSuccess { count ->
                    _importState.update {
                        it.copy(
                            isImporting = false,
                            message = if (count > 0) {
                                "Berhasil sinkronisasi $count playlist YouTube Music"
                            } else {
                                "Tidak ada playlist ditemukan (pastikan sudah login YouTube Music di Settings)"
                            },
                        )
                    }
                }
                .onFailure { err ->
                    _importState.update {
                        it.copy(
                            isImporting = false,
                            message = err.localizedMessage ?: "Gagal sinkronisasi YouTube Music",
                        )
                    }
                }
        }
    }

    fun unlikeSong(song: Song) {
        viewModelScope.launch {
            repository.toggleLike(song.videoId, false)
        }
    }

    fun likeSong(song: Song) {
        viewModelScope.launch {
            repository.upsertSong(song.copy(isLiked = true))
            repository.toggleLike(song.videoId, true)
        }
    }

    fun removeDownload(videoId: String) {
        viewModelScope.launch {
            downloadManager.removeDownload(videoId)
        }
    }

    fun createLocalPlaylist(name: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.createLocalPlaylist(name)
            _importState.update { it.copy(message = "Playlist '${name.trim()}' dibuat") }
        }
    }

    fun deletePlaylist(playlistId: String) {
        viewModelScope.launch {
            repository.deletePlaylist(playlistId)
        }
    }

    fun clearImportMessage() {
        _importState.update { it.copy(message = null) }
    }
}
