package com.sonora.music.ui.screens.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sonora.music.domain.model.ArtistDetail
import com.sonora.music.domain.repository.MusicRepository
import com.sonora.music.player.PlayerConnection
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ArtistDetailUiState(
    val isLoading: Boolean = true,
    val detail: ArtistDetail? = null,
    val error: String? = null,
)

@HiltViewModel
class ArtistDetailViewModel @Inject constructor(
    private val repository: MusicRepository,
    private val playerConnection: PlayerConnection,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ArtistDetailUiState())
    val uiState: StateFlow<ArtistDetailUiState> = _uiState.asStateFlow()

    val playbackState = playerConnection.state

    fun load(browseIdOrName: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            try {
                repository.getArtistDetail(browseIdOrName)
                    .onSuccess { detail ->
                        _uiState.update { it.copy(isLoading = false, detail = detail) }
                        playerConnection.prewarmVisibleTracks(detail.topSongs.take(3).map { it.videoId })
                    }
                    .onFailure { err ->
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                error = err.localizedMessage ?: "Gagal memuat detail artis",
                            )
                        }
                    }
            } finally {
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    fun playAll(shuffle: Boolean = false) {
        val detail = _uiState.value.detail ?: return
        if (detail.topSongs.isEmpty()) return
        if (!shuffle || detail.songsBrowseId.isNullOrBlank()) {
            val queue = if (shuffle) {
                detail.topSongs.shuffled(kotlin.random.Random(System.nanoTime()))
            } else {
                detail.topSongs
            }
            playerConnection.playQueue(
                songs = queue,
                startIndex = 0,
                sourceLabel = detail.name,
                isShuffled = shuffle,
                originalOrder = if (shuffle) detail.topSongs else null,
            )
            return
        }

        viewModelScope.launch {
            playerConnection.setPreparingQueue(true, detail.name)
            try {
                var allSongs = detail.topSongs
                val songsDetail = repository.getBrowseDetail(detail.songsBrowseId).getOrNull()
                if (songsDetail != null && songsDetail.songs.isNotEmpty()) {
                    var collected = songsDetail.songs
                    var token = songsDetail.continuationToken
                    var pages = 0
                    while (!token.isNullOrBlank() && pages < 10) {
                        val next = repository.getBrowseContinuation(token).getOrNull() ?: break
                        if (next.first.isEmpty()) break
                        collected = collected + next.first
                        token = next.second
                        pages++
                    }
                    allSongs = collected
                }
                val queue = allSongs.shuffled(kotlin.random.Random(System.nanoTime()))
                playerConnection.playQueue(
                    songs = queue,
                    startIndex = 0,
                    sourceLabel = detail.name,
                    isShuffled = true,
                    originalOrder = allSongs,
                )
            } finally {
                playerConnection.setPreparingQueue(false)
            }
        }
    }

    fun playSong(index: Int) {
        val detail = _uiState.value.detail ?: return
        if (index !in detail.topSongs.indices) return
        playerConnection.playQueue(detail.topSongs, startIndex = index, sourceLabel = detail.name)
    }
}
