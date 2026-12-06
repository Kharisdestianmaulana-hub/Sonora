package com.sonora.music.ui.screens.vibes

import android.net.Uri
import androidx.annotation.OptIn
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import com.sonora.music.data.local.GenreLookupCache
import com.sonora.music.data.remote.innertube.InnerTubeClient
import com.sonora.music.domain.model.SearchFilter
import com.sonora.music.domain.model.SearchItem
import com.sonora.music.domain.model.Song
import com.sonora.music.domain.repository.MusicRepository
import com.sonora.music.player.PlayerConnection
import com.sonora.music.util.GenreClassifier
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject

data class VibesItem(
    val song: Song,
    val reason: String,
)

data class ResolvedVibesMedia(
    val videoUrl: String?,
    val audioUrl: String,
)

data class VibesUiState(
    val isLoading: Boolean = true,
    val isLoadingMore: Boolean = false,
    val items: List<VibesItem> = emptyList(),
    val errorMessage: String? = null,
)

@OptIn(UnstableApi::class)
@HiltViewModel
class VibesViewModel @Inject constructor(
    private val repository: MusicRepository,
    private val innerTubeClient: InnerTubeClient,
    private val playerConnection: PlayerConnection,
    private val genreLookupCache: GenreLookupCache,
    val dataSourceFactory: DataSource.Factory,
) : ViewModel() {

    private val _uiState = MutableStateFlow(VibesUiState())
    val uiState: StateFlow<VibesUiState> = _uiState.asStateFlow()

    private val _currentPage = MutableStateFlow(0)
    val currentPage: StateFlow<Int> = _currentPage.asStateFlow()

    val likedIds: StateFlow<Set<String>> = repository.observeLikedSongs()
        .map { list -> list.map { it.videoId }.toSet() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    private val mediaCache = ConcurrentHashMap<String, ResolvedVibesMedia>()
    private val prefetchedByteKeys = ConcurrentHashMap.newKeySet<String>()
    private val seenVideoIds = ConcurrentHashMap.newKeySet<String>()
    private var explorationCursor = 0

    init {
        loadFeed()
    }

    fun setCurrentPage(page: Int) {
        if (page >= 0) {
            _currentPage.value = page
        }
    }

    fun loadFeed() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            seenVideoIds.clear()
            explorationCursor = 0
            try {
                val built = withContext(Dispatchers.IO) {
                    val liked = runCatching { repository.observeLikedSongs().first() }.getOrDefault(emptyList())
                    val recent = runCatching { repository.observeRecentlyPlayed(limit = 20).first() }.getOrDefault(emptyList())
                    val events = runCatching { repository.observeListeningEvents().first() }.getOrDefault(emptyList())

                    // 1. User's top artists & top genres from Analytics + Library
                    val topArtists = (events.map { it.artist } + (liked + recent).map { it.artist })
                        .map { it.trim() }
                        .filter { it.isNotBlank() }
                        .groupingBy { it }
                        .eachCount()
                        .entries
                        .sortedByDescending { it.value }
                        .map { it.key }
                        .take(5)

                    val topGenres = events
                        .map { ev ->
                            GenreClassifier.classify(ev.title, ev.artist, genreLookupCache.getCachedGenre(ev.videoId))
                        }
                        .ifEmpty {
                            (liked + recent).map { s ->
                                GenreClassifier.classify(s.title, s.artist, genreLookupCache.getCachedGenre(s.videoId))
                            }
                        }
                        .groupingBy { it }
                        .eachCount()
                        .entries
                        .sortedByDescending { it.value }
                        .map { it.key }
                        .take(2)

                    val personalizedBuckets = mutableListOf<List<VibesItem>>()
                    val discoveryItems = mutableListOf<VibesItem>()

                    coroutineScope {
                        val homeJob = async {
                            runCatching { repository.getHomeSections().getOrDefault(emptyList()) }.getOrDefault(emptyList())
                        }
                        val artistJobs = topArtists.map { artist ->
                            artist to async {
                                runCatching {
                                    innerTubeClient.search(artist, SearchFilter.SONGS.innerTubeParams)
                                        .filterIsInstance<SearchItem.SongItem>()
                                        .map { it.song }
                                }.getOrDefault(emptyList())
                            }
                        }
                        val genreJobs = topGenres.map { genre ->
                            genre to async {
                                runCatching {
                                    innerTubeClient.search("$genre top songs", SearchFilter.SONGS.innerTubeParams)
                                        .filterIsInstance<SearchItem.SongItem>()
                                        .map { it.song }
                                }.getOrDefault(emptyList())
                            }
                        }

                        for ((artist, job) in artistJobs) {
                            val list = job.await()
                                .filter(::isCleanMusicTrack)
                                .shuffled()
                                .take(5)
                                .mapNotNull { song ->
                                    if (seenVideoIds.add(song.videoId)) {
                                        VibesItem(song = song, reason = "Favoritmu · $artist")
                                    } else {
                                        null
                                    }
                                }
                            if (list.isNotEmpty()) personalizedBuckets += list
                        }

                        for ((genre, job) in genreJobs) {
                            val list = job.await()
                                .filter(::isCleanMusicTrack)
                                .shuffled()
                                .take(6)
                                .mapNotNull { song ->
                                    if (seenVideoIds.add(song.videoId)) {
                                        VibesItem(song = song, reason = "Genre Kesukaan · $genre")
                                    } else {
                                        null
                                    }
                                }
                            if (list.isNotEmpty()) personalizedBuckets += list
                        }

                        val allowedHomeSections = listOf("quick", "pilihan", "trending", "listen", "dengarkan", "charts")
                        homeJob.await()
                            .filter { sec ->
                                allowedHomeSections.any { key -> sec.title.contains(key, ignoreCase = true) }
                            }
                            .forEach { section ->
                                section.items.filterIsInstance<SearchItem.SongItem>()
                                    .map { it.song }
                                    .filter(::isCleanMusicTrack)
                                    .forEach { song ->
                                        if (seenVideoIds.add(song.videoId)) {
                                            discoveryItems += VibesItem(song = song, reason = section.title)
                                        }
                                    }
                            }
                    }

                    // Interleave personalized buckets first so top artists/genres don't clump,
                    // followed by curated trending/random discovery tracks after!
                    val orderedPersonalized = mutableListOf<VibesItem>()
                    val maxBucketSize = personalizedBuckets.maxOfOrNull { it.size } ?: 0
                    for (i in 0 until maxBucketSize) {
                        for (bucket in personalizedBuckets) {
                            if (i < bucket.size) orderedPersonalized += bucket[i]
                        }
                    }

                    val finalFeed = orderedPersonalized + discoveryItems.shuffled()
                    if (finalFeed.isEmpty()) {
                        (recent + liked)
                            .distinctBy { it.videoId }
                            .filter(::isCleanMusicTrack)
                            .onEach { seenVideoIds.add(it.videoId) }
                            .map { VibesItem(song = it, reason = "Favorit & Baru Diputar") }
                    } else {
                        finalFeed
                    }
                }

                _currentPage.value = 0
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        items = built,
                        errorMessage = if (built.isEmpty()) "Belum ada rekomendasi lagu tersedia" else null,
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = e.localizedMessage ?: "Gagal memuat Sonora Vibes",
                    )
                }
            }
        }
    }

    fun loadMoreIfNeeded(currentIndex: Int) {
        val state = _uiState.value
        if (state.isLoading || state.isLoadingMore || state.items.isEmpty()) return
        if (currentIndex < state.items.size - 5) return

        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingMore = true) }
            try {
                val appended = withContext(Dispatchers.IO) {
                    val queries = EXPLORATION_QUERIES
                    val batch = mutableListOf<VibesItem>()
                    // Try 2 rotating exploration queries + a random artist seed from current feed
                    val q1 = queries[explorationCursor % queries.size]
                    val q2 = queries[(explorationCursor + 1) % queries.size]
                    explorationCursor += 2

                    val seedArtist = state.items.randomOrNull()?.song?.artist?.takeIf { it.isNotBlank() }

                    coroutineScope {
                        val j1 = async {
                            runCatching {
                                innerTubeClient.search(q1.first, SearchFilter.SONGS.innerTubeParams)
                                    .filterIsInstance<SearchItem.SongItem>()
                                    .map { it.song }
                            }.getOrDefault(emptyList())
                        }
                        val j2 = async {
                            runCatching {
                                innerTubeClient.search(q2.first, SearchFilter.SONGS.innerTubeParams)
                                    .filterIsInstance<SearchItem.SongItem>()
                                    .map { it.song }
                            }.getOrDefault(emptyList())
                        }
                        val j3 = seedArtist?.let { artist ->
                            async {
                                runCatching {
                                    innerTubeClient.search("$artist hits", SearchFilter.SONGS.innerTubeParams)
                                        .filterIsInstance<SearchItem.SongItem>()
                                        .map { it.song }
                                }.getOrDefault(emptyList())
                            }
                        }

                        listOf(
                            q1.second to j1.await(),
                            q2.second to j2.await(),
                            ("Eksplorasi · ${seedArtist ?: "Musik"}") to (j3?.await() ?: emptyList()),
                        ).forEach { (label, songs) ->
                            songs.filter(::isCleanMusicTrack)
                                .shuffled()
                                .take(8)
                                .forEach { song ->
                                    if (seenVideoIds.add(song.videoId)) {
                                        batch += VibesItem(song = song, reason = label)
                                    }
                                }
                        }
                    }
                    batch.shuffled()
                }

                if (appended.isNotEmpty()) {
                    _uiState.update { it.copy(items = it.items + appended, isLoadingMore = false) }
                } else {
                    _uiState.update { it.copy(isLoadingMore = false) }
                }
            } catch (_: Exception) {
                _uiState.update { it.copy(isLoadingMore = false) }
            }
        }
    }

    private fun isCleanMusicTrack(song: Song): Boolean {
        val lowerTitle = song.title.lowercase()
        if (BLOCKED_KEYWORDS.any { lowerTitle.contains(it) }) return false
        if (song.durationMs > 0L && song.durationMs !in 90_000L..420_000L) return false
        return song.artist.isNotBlank()
    }

    suspend fun resolveMedia(song: Song): ResolvedVibesMedia? {
        mediaCache[song.videoId]?.let { return it }
        return withContext(Dispatchers.IO) {
            coroutineScope {
                val mvJob = async {
                    runCatching {
                        innerTubeClient.resolveMusicVideoStreamUrl(song.videoId, song.title, song.artist)
                    }.getOrNull()
                }
                val audioJob = async {
                    runCatching { repository.resolveAudioStream(song.videoId).getOrNull()?.url }.getOrNull()
                }
                val mvUrl = mvJob.await()
                val audioUrl = audioJob.await() ?: return@coroutineScope null
                val resolved = ResolvedVibesMedia(
                    videoUrl = mvUrl?.takeIf { it.isNotBlank() },
                    audioUrl = audioUrl,
                )
                mediaCache[song.videoId] = resolved
                resolved
            }
        }
    }

    fun preloadNeighbors(items: List<VibesItem>, currentIndex: Int) {
        val neighbors = listOfNotNull(
            items.getOrNull(currentIndex + 1)?.song,
            items.getOrNull(currentIndex - 1)?.song,
        )
        neighbors.forEach { song ->
            viewModelScope.launch(Dispatchers.IO) {
                val media = resolveMedia(song) ?: return@launch
                if (prefetchedByteKeys.add(song.videoId)) {
                    prefetchBytes(media.audioUrl, maxBytes = 256 * 1024L)
                    media.videoUrl?.let { prefetchBytes(it, maxBytes = 512 * 1024L) }
                }
            }
        }
    }

    private fun prefetchBytes(url: String, maxBytes: Long) {
        runCatching {
            val ds = dataSourceFactory.createDataSource()
            try {
                ds.open(DataSpec(Uri.parse(url), 0, maxBytes))
                val buf = ByteArray(16 * 1024)
                var total = 0L
                while (total < maxBytes) {
                    val read = ds.read(buf, 0, buf.size)
                    if (read <= 0) break
                    total += read
                }
            } finally {
                runCatching { ds.close() }
            }
        }
    }

    fun pauseMainPlayerIfPlaying() {
        if (playerConnection.state.value.isPlaying) {
            playerConnection.togglePlayPause()
        }
    }

    fun toggleLike(song: Song) {
        viewModelScope.launch {
            repository.upsertSong(song)
            val currentlyLiked = song.videoId in likedIds.value
            repository.toggleLike(song.videoId, !currentlyLiked)
        }
    }

    fun playFullSong(song: Song) {
        val queue = _uiState.value.items.map { it.song }.ifEmpty { listOf(song) }
        val index = queue.indexOfFirst { it.videoId == song.videoId }.coerceAtLeast(0)
        playerConnection.playQueue(queue, startIndex = index, sourceLabel = "Sonora Vibes")
    }

    companion object {
        private val EXPLORATION_QUERIES = listOf(
            "global top hits" to "Eksplorasi · Global Hits",
            "pop hits 2026" to "Eksplorasi · Pop",
            "kpop hits" to "Eksplorasi · K-Pop",
            "indonesian pop hits" to "Eksplorasi · Indo Pop",
            "r&b hip hop hits" to "Eksplorasi · R&B / Hip-Hop",
            "jpop top songs" to "Eksplorasi · J-Pop",
            "indie pop chill" to "Eksplorasi · Indie",
            "electronic dance hits" to "Eksplorasi · Electronic",
            "viral music hits" to "Eksplorasi · Viral",
            "top rock alternative" to "Eksplorasi · Rock & Alt",
        )

        private val BLOCKED_KEYWORDS = listOf(
            "karaoke",
            "instrumental",
            "lyric",
            "lirik",
            "sped up",
            "slowed",
            "nightcore",
            "8d audio",
            "parody",
            "reaction",
            "podcast",
            "teaser",
            "trailer",
            "1 hour",
            "1 jam",
            "loop",
            "backing track",
            "minus one",
            "ringtone",
        )
    }
}
