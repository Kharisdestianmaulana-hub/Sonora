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
        val queue = if (shuffle) detail.topSongs.shuffled() else detail.topSongs
        playerConnection.playQueue(queue, startIndex = 0, sourceLabel = detail.name)
    }

    fun playSong(index: Int) {
        val detail = _uiState.value.detail ?: return
        if (index !in detail.topSongs.indices) return
        playerConnection.playQueue(detail.topSongs, startIndex = index, sourceLabel = detail.name)
    }
}
