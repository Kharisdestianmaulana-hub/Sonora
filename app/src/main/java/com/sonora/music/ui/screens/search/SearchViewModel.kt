package com.sonora.music.ui.screens.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sonora.music.domain.model.SearchFilter
import com.sonora.music.domain.model.SearchItem
import com.sonora.music.domain.model.Song
import com.sonora.music.domain.repository.MusicRepository
import com.sonora.music.player.PlayerConnection
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SearchUiState(
    val query: String = "",
    val activeFilter: SearchFilter = SearchFilter.ALL,
    val suggestions: List<String> = emptyList(),
    val results: List<SearchItem> = emptyList(),
    val isSearching: Boolean = false,
    val hasSearched: Boolean = false,
    val errorMessage: String? = null,
)

@HiltViewModel
class SearchViewModel @Inject constructor(
    private val repository: MusicRepository,
    private val playerConnection: PlayerConnection,
) : ViewModel() {

    private val _uiState = MutableStateFlow(SearchUiState())
    val uiState: StateFlow<SearchUiState> = _uiState.asStateFlow()

    val searchHistory: StateFlow<List<String>> = repository.observeSearchHistory()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val playbackState = playerConnection.state

    private var suggestionJob: Job? = null
    private var searchJob: Job? = null

    fun onQueryChange(newQuery: String) {
        _uiState.update { it.copy(query = newQuery) }
        suggestionJob?.cancel()
        if (newQuery.isBlank()) {
            searchJob?.cancel()
            _uiState.update {
                it.copy(
                    suggestions = emptyList(),
                    hasSearched = false,
                    isSearching = false,
                    results = emptyList(),
                )
            }
            return
        }
        suggestionJob = viewModelScope.launch {
            delay(400L)
            repository.getSearchSuggestions(newQuery)
                .onSuccess { list ->
                    _uiState.update { it.copy(suggestions = list) }
                }
        }
    }

    fun submitSearch(queryOverride: String? = null) {
        val q = (queryOverride ?: _uiState.value.query).trim()
        if (q.isEmpty()) return
        suggestionJob?.cancel()
        searchJob?.cancel()
        _uiState.update {
            it.copy(
                query = q,
                suggestions = emptyList(),
                isSearching = true,
                hasSearched = true,
                errorMessage = null,
            )
        }
        searchJob = viewModelScope.launch {
            try {
                repository.search(q, _uiState.value.activeFilter)
                    .onSuccess { items ->
                        _uiState.update { it.copy(isSearching = false, results = items) }
                        val topIds = items
                            .filterIsInstance<SearchItem.SongItem>()
                            .take(3)
                            .map { it.song.videoId }
                        playerConnection.prewarmVisibleTracks(topIds)
                    }
                    .onFailure { error ->
                        _uiState.update {
                            it.copy(
                                isSearching = false,
                                errorMessage = error.localizedMessage ?: "Pencarian gagal",
                            )
                        }
                    }
            } finally {
                _uiState.update { it.copy(isSearching = false) }
            }
        }
    }

    fun selectFilter(filter: SearchFilter) {
        if (_uiState.value.activeFilter == filter) return
        _uiState.update { it.copy(activeFilter = filter) }
        if (_uiState.value.query.isNotBlank()) {
            submitSearch()
        }
    }

    fun deleteHistoryItem(query: String) {
        viewModelScope.launch {
            repository.deleteSearchQuery(query)
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            repository.clearSearchHistory()
        }
    }

    fun playSong(song: Song) {
        viewModelScope.launch {
            repository.upsertSong(song)
        }
        val allSongs = _uiState.value.results.filterIsInstance<SearchItem.SongItem>().map { it.song }
        val queue = allSongs.ifEmpty { listOf(song) }
        val idx = queue.indexOfFirst { it.videoId == song.videoId }.coerceAtLeast(0)
        playerConnection.playQueue(queue, startIndex = idx, sourceLabel = "Search")
    }
}
