package com.sonora.music.ui.screens.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sonora.music.data.local.OfflineDownloadManager
import com.sonora.music.domain.model.BrowseDetail
import com.sonora.music.domain.model.Song
import com.sonora.music.domain.repository.MusicRepository
import com.sonora.music.player.PlayerConnection
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class BrowseDetailUiState(
    val isLoading: Boolean = true,
    val isLoadingMore: Boolean = false,
    val detail: BrowseDetail? = null,
    val error: String? = null,
)

@HiltViewModel
class BrowseDetailViewModel @Inject constructor(
    private val repository: MusicRepository,
    private val playerConnection: PlayerConnection,
    private val downloadManager: OfflineDownloadManager,
) : ViewModel() {

    private val _uiState = MutableStateFlow(BrowseDetailUiState())
    val uiState: StateFlow<BrowseDetailUiState> = _uiState.asStateFlow()

    val playbackState = playerConnection.state
    val downloadingIds = downloadManager.downloadingIds

    private val _batchMessage = MutableStateFlow<String?>(null)
    val batchMessage: StateFlow<String?> = _batchMessage.asStateFlow()

    fun load(browseId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, isLoadingMore = false, error = null) }
            if (browseId.startsWith("local:")) {
                val localId = browseId.removePrefix("local:")
                val playlist = repository.getPlaylistById(localId)
                if (playlist != null) {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            detail = BrowseDetail(
                                browseId = browseId,
                                title = playlist.name,
                                subtitle = "${playlist.songs.size} lagu • ${playlist.source.name}",
                                thumbnailUrl = playlist.coverUrl,
                                songs = playlist.songs,
                            ),
                        )
                    }
                    playerConnection.prewarmVisibleTracks(playlist.songs.take(3).map { it.videoId })
                } else {
                    _uiState.update {
                        it.copy(isLoading = false, error = "Playlist tidak ditemukan")
                    }
                }
                return@launch
            }

            try {
                repository.getBrowseDetail(browseId)
                    .onSuccess { detail ->
                        _uiState.update { it.copy(isLoading = false, detail = detail) }
                        playerConnection.prewarmVisibleTracks(detail.songs.take(3).map { it.videoId })
                    }
                    .onFailure { err ->
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                error = err.localizedMessage ?: "Gagal memuat detail playlist",
                            )
                        }
                    }
            } finally {
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    fun loadMore() {
        val current = _uiState.value
        val detail = current.detail ?: return
        val token = detail.continuationToken ?: return
        if (current.isLoadingMore) return

        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingMore = true) }
            repository.getBrowseContinuation(token)
                .onSuccess { (moreSongs, nextToken) ->
                    _uiState.update { state ->
                        val updated = state.detail?.copy(
                            songs = state.detail.songs + moreSongs,
                            continuationToken = nextToken,
                        )
                        state.copy(isLoadingMore = false, detail = updated)
                    }
                }
                .onFailure {
                    _uiState.update { it.copy(isLoadingMore = false) }
                }
        }
    }

    fun playAll(shuffle: Boolean = false) {
        val detail = _uiState.value.detail ?: return
        if (detail.songs.isEmpty()) return
        if (!shuffle) {
            playerConnection.playQueue(detail.songs, startIndex = 0, sourceLabel = detail.title)
            return
        }

        if (detail.continuationToken == null) {
            val queue = detail.songs.shuffled(kotlin.random.Random(System.nanoTime()))
            playerConnection.playQueue(
                songs = queue,
                startIndex = 0,
                sourceLabel = detail.title,
                isShuffled = true,
                originalOrder = detail.songs,
            )
            return
        }

        viewModelScope.launch {
            var collected = detail.songs
            var token: String? = detail.continuationToken
            var pages = 0
            playerConnection.setPreparingQueue(true, detail.title)
            _uiState.update { it.copy(isLoadingMore = true) }
            try {
                while (!token.isNullOrBlank() && pages < 20) {
                    val result = repository.getBrowseContinuation(token).getOrNull() ?: break
                    val (moreSongs, nextToken) = result
                    if (moreSongs.isEmpty()) break
                    collected = collected + moreSongs
                    token = nextToken
                    pages++
                }
                _uiState.update { state ->
                    val updated = state.detail?.copy(
                        songs = collected,
                        continuationToken = token,
                    )
                    state.copy(isLoadingMore = false, detail = updated)
                }
                val queue = collected.shuffled(kotlin.random.Random(System.nanoTime()))
                playerConnection.playQueue(
                    songs = queue,
                    startIndex = 0,
                    sourceLabel = detail.title,
                    isShuffled = true,
                    originalOrder = collected,
                )
            } finally {
                _uiState.update { it.copy(isLoadingMore = false) }
                playerConnection.setPreparingQueue(false)
            }
        }
    }

    fun playSong(index: Int) {
        val detail = _uiState.value.detail ?: return
        if (index !in detail.songs.indices) return
        playerConnection.playQueue(detail.songs, startIndex = index, sourceLabel = detail.title)
    }

    fun downloadAll() {
        val songs = _uiState.value.detail?.songs.orEmpty()
        if (songs.isEmpty()) return
        val queued = downloadManager.downloadAll(songs)
        _batchMessage.value = if (queued > 0) {
            "Mengantrekan $queued lagu untuk diunduh luring"
        } else {
            "Semua lagu sudah tersimpan atau sedang diunduh"
        }
    }

    fun clearBatchMessage() {
        _batchMessage.value = null
    }
}
