package com.sonora.music.ui.screens.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sonora.music.data.local.GenreLookupCache
import com.sonora.music.data.local.SecureSessionStore
import com.sonora.music.data.remote.innertube.InnerTubeClient
import com.sonora.music.domain.model.HomeSection
import com.sonora.music.domain.model.Playlist
import com.sonora.music.domain.model.SearchItem
import com.sonora.music.domain.model.Song
import com.sonora.music.domain.repository.MusicRepository
import com.sonora.music.player.PlayerConnection
import com.sonora.music.ui.screens.analytics.WrappedSeasonHelper
import com.sonora.music.ui.screens.analytics.WrappedSummary
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Calendar
import javax.inject.Inject

data class HomeFavoriteArtist(
    val name: String,
    val thumbnailUrl: String?,
    val playCount: Int,
)

enum class MusicChartRegion(val code: String, val label: String) {
    INDONESIA("ID", "Indonesia"),
    GLOBAL("GLOBAL", "Global"),
}

data class HomeUiState(
    val isLoading: Boolean = true,
    val sections: List<HomeSection> = emptyList(),
    val releaseRadar: List<SearchItem.AlbumItem> = emptyList(),
    val isLoadingReleaseRadar: Boolean = false,
    val chartRegion: MusicChartRegion = MusicChartRegion.INDONESIA,
    val chartSongs: List<Song> = emptyList(),
    val isLoadingCharts: Boolean = false,
    val errorMessage: String? = null,
    val isYouTubeConnected: Boolean = false,
    val accountName: String? = null,
    val greeting: String = "Selamat mendengarkan",
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val repository: MusicRepository,
    private val playerConnection: PlayerConnection,
    private val sessionStore: SecureSessionStore,
    private val innerTubeClient: InnerTubeClient,
    private val genreLookupCache: GenreLookupCache,
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        HomeUiState(
            isYouTubeConnected = sessionStore.getGoogleCookie() != null,
            accountName = sessionStore.getGoogleAccountName(),
            greeting = computeGreeting(),
        ),
    )
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    val userPlaylists: StateFlow<List<Playlist>> = repository.observePlaylists()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val recentlyPlayed: StateFlow<List<Song>> = repository.observeRecentlyPlayed(limit = 20)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val likedSongs: StateFlow<List<Song>> = repository.observeLikedSongs()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val wrappedSummary: StateFlow<WrappedSummary?> = repository.observeListeningEvents()
        .map { events -> WrappedSeasonHelper.computeWrappedSummary(events, genreLookupCache) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val heavyRotationSongs: StateFlow<List<Song>> = repository.observeListeningEvents()
        .map { events ->
            val thirtyDaysAgo = System.currentTimeMillis() - 30L * 24 * 60 * 60 * 1000
            val recent = events.filter { it.startedAt >= thirtyDaysAgo }.ifEmpty { events }
            recent.groupBy { it.videoId }.values
                .sortedByDescending { it.size }
                .take(10)
                .map { group ->
                    val latest = group.first()
                    Song(
                        videoId = latest.videoId,
                        title = latest.title,
                        artist = latest.artist,
                        durationMs = latest.songDurationMs,
                        thumbnailUrl = latest.thumbnailUrl,
                    )
                }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val favoriteArtists: StateFlow<List<HomeFavoriteArtist>> = repository.observeListeningEvents()
        .map { events ->
            events.groupBy { it.artist }.entries
                .map { (artist, list) ->
                    HomeFavoriteArtist(
                        name = artist,
                        thumbnailUrl = list.firstOrNull { !it.thumbnailUrl.isNullOrBlank() }?.thumbnailUrl,
                        playCount = list.size,
                    )
                }
                .sortedByDescending { it.playCount }
                .take(10)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val playbackState = playerConnection.state

    val currentVideoId: StateFlow<String?> = playerConnection.state
        .map { it.currentSong?.videoId }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    init {
        loadHome()
    }

    fun shuffleFavorites() {
        val pool = likedSongs.value.ifEmpty { recentlyPlayed.value }
        if (pool.isEmpty()) return
        playerConnection.playQueue(
            songs = pool.shuffled(kotlin.random.Random(System.nanoTime())),
            startIndex = 0,
            sourceLabel = "Acak Favorit",
            isShuffled = true,
            originalOrder = pool,
        )
    }

    fun refreshAuthStatus() {
        val connected = sessionStore.getGoogleCookie() != null
        val cachedName = sessionStore.getGoogleAccountName()
        _uiState.update {
            it.copy(
                isYouTubeConnected = connected,
                accountName = cachedName,
                greeting = computeGreeting(),
            )
        }
        if (connected && cachedName == null) {
            viewModelScope.launch {
                val fetched = innerTubeClient.getAccountName()
                if (!fetched.isNullOrBlank()) {
                    sessionStore.saveGoogleAccountName(fetched)
                    _uiState.update { it.copy(accountName = fetched) }
                }
            }
        }
    }

    fun onYouTubeLoginSuccess(cookie: String) {
        sessionStore.saveGoogleCookie(cookie)
        refreshAuthStatus()
        viewModelScope.launch {
            repository.syncYouTubeMusicLibrary()
            refreshAuthStatus()
            loadHome()
        }
    }

    fun loadHome() {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = true,
                    errorMessage = null,
                    isYouTubeConnected = sessionStore.getGoogleCookie() != null,
                    accountName = sessionStore.getGoogleAccountName(),
                    greeting = computeGreeting(),
                )
            }
            try {
                if (sessionStore.getGoogleCookie() != null && sessionStore.getGoogleAccountName() == null) {
                    innerTubeClient.getAccountName()?.let { name ->
                        sessionStore.saveGoogleAccountName(name)
                        _uiState.update { it.copy(accountName = name) }
                    }
                }
                repository.getHomeSections()
                    .onSuccess { sections ->
                        _uiState.update { it.copy(isLoading = false, sections = sections) }
                        val topIds = sections
                            .flatMap { it.items }
                            .filterIsInstance<SearchItem.SongItem>()
                            .map { it.song.videoId }
                            .ifEmpty { recentlyPlayed.value.map { it.videoId } }
                            .take(3)
                        launch {
                            delay(800L)
                            playerConnection.prewarmVisibleTracks(topIds)
                        }
                    }
                    .onFailure { error ->
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                errorMessage = error.localizedMessage ?: "Gagal memuat beranda",
                            )
                        }
                    }
            } finally {
                _uiState.update { it.copy(isLoading = false) }
            }
            // Staggered loading: charts & release radar menyusul setelah Beranda utama tampil
            if (_uiState.value.chartSongs.isEmpty()) {
                delay(200L)
                loadCharts(_uiState.value.chartRegion)
            }
            if (_uiState.value.releaseRadar.isEmpty()) {
                delay(250L)
                loadReleaseRadar()
            }
        }
    }

    fun selectChartRegion(region: MusicChartRegion) {
        if (_uiState.value.chartRegion == region && _uiState.value.chartSongs.isNotEmpty()) return
        loadCharts(region)
    }

    private fun loadCharts(region: MusicChartRegion) {
        viewModelScope.launch {
            _uiState.update { it.copy(chartRegion = region, isLoadingCharts = true) }
            repository.getMusicCharts(region.code)
                .onSuccess { songs ->
                    _uiState.update { it.copy(chartSongs = songs, isLoadingCharts = false) }
                    if (_uiState.value.sections.isEmpty() && songs.isNotEmpty()) {
                        playerConnection.prewarmVisibleTracks(songs.take(3).map { it.videoId })
                    }
                }
                .onFailure {
                    _uiState.update { it.copy(isLoadingCharts = false) }
                }
        }
    }

    private fun loadReleaseRadar() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingReleaseRadar = true) }
            val topArtists = runCatching {
                repository.observeListeningEvents().first()
                    .groupBy { it.artist.trim() }
                    .filterKeys { it.isNotBlank() }
                    .entries
                    .sortedByDescending { it.value.size }
                    .take(3)
                    .map { it.key }
            }.getOrDefault(emptyList())

            if (topArtists.isEmpty()) {
                _uiState.update { it.copy(isLoadingReleaseRadar = false) }
                return@launch
            }

            repository.getReleaseRadar(topArtists)
                .onSuccess { albums ->
                    _uiState.update { it.copy(releaseRadar = albums, isLoadingReleaseRadar = false) }
                }
                .onFailure {
                    _uiState.update { it.copy(isLoadingReleaseRadar = false) }
                }
        }
    }

    fun playSong(song: Song, queue: List<Song> = listOf(song), sectionTitle: String = "Home") {
        viewModelScope.launch {
            repository.upsertSong(song)
        }
        val startIndex = queue.indexOfFirst { it.videoId == song.videoId }.coerceAtLeast(0)
        playerConnection.playQueue(queue, startIndex = startIndex, sourceLabel = sectionTitle)
    }

    private fun computeGreeting(): String {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        return when (hour) {
            in 4..10 -> "Selamat pagi"
            in 11..14 -> "Selamat siang"
            in 15..17 -> "Selamat sore"
            else -> "Selamat malam"
        }
    }
}
