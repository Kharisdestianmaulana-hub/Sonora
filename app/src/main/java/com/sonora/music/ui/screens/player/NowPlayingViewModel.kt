package com.sonora.music.ui.screens.player

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sonora.music.data.local.OfflineDownloadManager
import com.sonora.music.data.local.SettingsDataStore
import com.sonora.music.data.local.UserSettings
import com.sonora.music.data.remote.innertube.AudioFormatOption
import com.sonora.music.data.remote.lyrics.LrcLibClient
import com.sonora.music.domain.model.ArtistRef
import com.sonora.music.domain.model.LyricsResult
import com.sonora.music.domain.model.Song
import com.sonora.music.domain.repository.MusicRepository
import com.sonora.music.player.PlayerConnection
import com.sonora.music.ui.components.DownloadFormatUiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class LyricsUiState(
    val isLoading: Boolean = false,
    val result: LyricsResult = LyricsResult(),
    val error: String? = null,
)

@HiltViewModel
class NowPlayingViewModel @Inject constructor(
    private val playerConnection: PlayerConnection,
    private val lrcLibClient: LrcLibClient,
    private val repository: MusicRepository,
    private val downloadManager: OfflineDownloadManager,
    settingsDataStore: SettingsDataStore,
) : ViewModel() {

    val playbackState = playerConnection.state
    val positionMs = playerConnection.positionMs

    val userSettings: StateFlow<UserSettings> = settingsDataStore.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UserSettings())

    val likedVideoIds: StateFlow<Set<String>> = repository.observeLikedSongs()
        .map { list -> list.map { it.videoId }.toSet() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    private val downloadedSongsById: StateFlow<Map<String, Song>> = repository.observeDownloadedSongs()
        .map { list -> list.associateBy { it.videoId } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    val downloadedVideoIds: StateFlow<Set<String>> = downloadedSongsById
        .map { it.keys }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    val downloadingIds: StateFlow<Set<String>> = downloadManager.downloadingIds
    val downloadProgress: StateFlow<Map<String, Float>> = downloadManager.downloadProgress
    val downloadErrors = downloadManager.downloadErrors

    private val _downloadFormatState = MutableStateFlow(DownloadFormatUiState())
    val downloadFormatState: StateFlow<DownloadFormatUiState> = _downloadFormatState.asStateFlow()

    private val _lyricsState = MutableStateFlow(LyricsUiState())
    val lyricsState: StateFlow<LyricsUiState> = _lyricsState.asStateFlow()

    private val _resolvedArtists = MutableStateFlow<List<ArtistRef>>(emptyList())
    val resolvedArtists: StateFlow<List<ArtistRef>> = _resolvedArtists.asStateFlow()

    private val _isVideoMode = MutableStateFlow(false)
    val isVideoMode: StateFlow<Boolean> = _isVideoMode.asStateFlow()

    private val _videoStreamUrl = MutableStateFlow<String?>(null)
    val videoStreamUrl: StateFlow<String?> = _videoStreamUrl.asStateFlow()

    init {
        viewModelScope.launch {
            playerConnection.state
                .map { it.currentSong }
                .distinctUntilChanged { old, new -> old?.videoId == new?.videoId }
                .collect { song ->
                    _resolvedArtists.value = emptyList()
                    _videoStreamUrl.value = null
                    if (song != null) {
                        launch { fetchSongArtists(song.videoId) }
                        launch { loadVideoForSong(song) }
                        fetchLyrics(song)
                    } else {
                        _lyricsState.value = LyricsUiState()
                    }
                }
        }
    }

    fun setVideoMode(enabled: Boolean) {
        _isVideoMode.value = enabled
        if (enabled) {
            val st = playerConnection.state.value
            st.currentSong?.let { loadVideoForSong(it) }
            st.queue.getOrNull(st.currentIndex + 1)?.let { next ->
                viewModelScope.launch {
                    repository.resolveMusicVideoStreamUrl(next.videoId, next.title, next.artist)
                }
            }
        }
    }

    fun loadVideoForSong(song: Song) {
        viewModelScope.launch {
            repository.resolveMusicVideoStreamUrl(song.videoId, song.title, song.artist)
                .onSuccess { url ->
                    if (playerConnection.state.value.currentSong?.videoId == song.videoId) {
                        _videoStreamUrl.value = url
                    }
                }
            val st = playerConnection.state.value
            st.queue.getOrNull(st.currentIndex + 1)?.let { next ->
                repository.resolveMusicVideoStreamUrl(next.videoId, next.title, next.artist)
            }
        }
    }

    private suspend fun fetchSongArtists(videoId: String) {
        repository.getSongArtists(videoId)
            .onSuccess { artists ->
                if (playerConnection.state.value.currentSong?.videoId == videoId) {
                    _resolvedArtists.value = artists
                }
            }
    }

    private suspend fun fetchLyrics(song: Song) {
        _lyricsState.update { it.copy(isLoading = true, error = null) }
        val effectiveDuration = song.durationMs.takeIf { it > 0L }
            ?: playerConnection.state.value.durationMs
        lrcLibClient.getLyrics(song.title, song.artist, effectiveDuration)
            .onSuccess { lyrics ->
                _lyricsState.update { it.copy(isLoading = false, result = lyrics) }
            }
            .onFailure { err ->
                _lyricsState.update {
                    it.copy(
                        isLoading = false,
                        result = LyricsResult(),
                        error = err.localizedMessage,
                    )
                }
            }
    }

    fun toggleLike(song: Song, currentlyLiked: Boolean) {
        viewModelScope.launch {
            repository.upsertSong(song.copy(isLiked = !currentlyLiked))
            repository.toggleLike(song.videoId, !currentlyLiked)
        }
    }

    fun toggleDownload(song: Song, currentlyDownloaded: Boolean) {
        openDownloadFormatPicker(song)
    }

    fun removeDownload(song: Song) {
        _downloadFormatState.value = DownloadFormatUiState()
        viewModelScope.launch {
            downloadManager.removeDownload(song.videoId)
        }
    }

    fun openDownloadFormatPicker(song: Song) {
        val localPath = downloadedSongsById.value[song.videoId]?.localFilePath.orEmpty()
        val downloadedExt = when {
            localPath.contains(".m4a", ignoreCase = true) -> "m4a"
            localPath.contains(".opus", ignoreCase = true) -> "opus"
            localPath.contains(".webm", ignoreCase = true) -> "webm"
            else -> null
        }
        _downloadFormatState.value = DownloadFormatUiState(
            song = song,
            isLoading = true,
            downloadedExtension = downloadedExt,
        )
        viewModelScope.launch {
            downloadManager.getAvailableFormats(song.videoId)
                .onSuccess { formats ->
                    _downloadFormatState.update {
                        if (it.song?.videoId == song.videoId) {
                            it.copy(isLoading = false, formats = formats, error = null)
                        } else {
                            it
                        }
                    }
                }
                .onFailure { err ->
                    _downloadFormatState.update {
                        if (it.song?.videoId == song.videoId) {
                            it.copy(
                                isLoading = false,
                                error = err.localizedMessage ?: "Gagal memuat format audio",
                            )
                        } else {
                            it
                        }
                    }
                }
        }
    }

    fun dismissDownloadFormatPicker() {
        _downloadFormatState.value = DownloadFormatUiState()
    }

    fun downloadWithFormat(song: Song, format: AudioFormatOption) {
        _downloadFormatState.value = DownloadFormatUiState()
        viewModelScope.launch {
            downloadManager.downloadSong(song, format)
        }
    }

    fun togglePlayPause() = playerConnection.togglePlayPause()
    fun seekTo(ms: Long) = playerConnection.seekTo(ms)
    fun seekBy(deltaMs: Long) {
        val dur = playerConnection.state.value.durationMs
        val current = playerConnection.positionMs.value
        val target = if (dur > 0L) (current + deltaMs).coerceIn(0L, dur) else (current + deltaMs).coerceAtLeast(0L)
        playerConnection.seekTo(target)
    }
    fun skipNext() = playerConnection.skipNext()
    fun skipPrevious() = playerConnection.skipPrevious()
    fun toggleShuffle() = playerConnection.toggleShuffle()
    fun cycleRepeatMode() = playerConnection.cycleRepeatMode()
    fun setSkipSilence(enabled: Boolean) = playerConnection.setSkipSilence(enabled)
    fun setAutoRadio(enabled: Boolean) = playerConnection.setAutoRadio(enabled)
    fun startSleepTimer(minutes: Int) = playerConnection.startSleepTimer(minutes)
    fun setSleepAfterCurrentTrack() = playerConnection.setSleepAfterCurrentTrack()
    fun cancelSleepTimer() = playerConnection.cancelSleepTimer()
    fun moveQueueItem(from: Int, to: Int) = playerConnection.moveQueueItem(from, to)
    fun removeQueueItem(index: Int) = playerConnection.removeQueueItem(index)
    fun jumpToQueueIndex(index: Int) = playerConnection.jumpToQueueIndex(index)
}
