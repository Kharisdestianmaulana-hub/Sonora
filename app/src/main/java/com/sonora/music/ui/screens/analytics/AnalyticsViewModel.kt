package com.sonora.music.ui.screens.analytics

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.graphics.Typeface
import android.text.TextPaint
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sonora.music.data.local.GenreLookupCache
import com.sonora.music.data.local.entity.ListeningEventEntity
import com.sonora.music.domain.model.Playlist
import com.sonora.music.domain.model.Song
import com.sonora.music.domain.repository.MusicRepository
import com.sonora.music.player.PlayerConnection
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.Calendar
import javax.inject.Inject

enum class AnalyticsTimeframe(val label: String) {
    WEEK("Minggu Ini"),
    MONTH("Bulan Ini"),
    ALL("Semua Waktu"),
}

data class TopSongStat(
    val song: Song,
    val playCount: Int,
    val totalMinutes: Long,
)

data class TopArtistStat(
    val name: String,
    val playCount: Int,
    val totalMinutes: Long,
    val fraction: Float,
)

data class TimeSlotStat(
    val label: String,
    val minutes: Long,
    val fraction: Float,
    val percent: Int,
)

data class DayActivityStat(
    val shortLabel: String,
    val minutes: Long,
    val fraction: Float,
    val isPeak: Boolean,
)

data class AnalyticsUiState(
    val timeframe: AnalyticsTimeframe = AnalyticsTimeframe.WEEK,
    val totalMinutes: Long = 0L,
    val totalPlays: Int = 0,
    val streakDays: Int = 0,
    val completionRatePercent: Int = 0,
    val personaTitle: String = "Pendengar Baru",
    val personaSubtitle: String = "Putar lebih banyak lagu untuk melihat gaya mendengarkanmu",
    val activeDayLabel: String = "-",
    val topSongs: List<TopSongStat> = emptyList(),
    val topArtists: List<TopArtistStat> = emptyList(),
    val topGenres: List<GenreStat> = emptyList(),
    val timeSlots: List<TimeSlotStat> = emptyList(),
    val dailyActivity: List<DayActivityStat> = emptyList(),
    val wrappedSummary: WrappedSummary? = null,
    val wrappedPlaylistSaved: Boolean = false,
    val wrappedArchivePlaylists: List<Playlist> = emptyList(),
)

@HiltViewModel
class AnalyticsViewModel @Inject constructor(
    @ApplicationContext private val appContext: Context,
    private val repository: MusicRepository,
    private val playerConnection: PlayerConnection,
    private val genreLookupCache: GenreLookupCache,
) : ViewModel() {

    private val _timeframe = MutableStateFlow(AnalyticsTimeframe.WEEK)
    private val _genreRefreshTick = MutableStateFlow(0)
    private var isSavingWrappedPlaylist = false

    val uiState: StateFlow<AnalyticsUiState> = combine(
        _timeframe,
        repository.observeListeningEvents(),
        _genreRefreshTick,
        repository.observePlaylists(),
    ) { timeframe, allEvents, _, playlists ->
        enrichMissingGenres(allEvents)
        val state = computeSummary(timeframe, allEvents, false)
        val wrappedName = state.wrappedSummary?.let { "Sonora Wrapped ${it.year}" }
        val existsInLibrary = wrappedName != null && playlists.any { it.name.equals(wrappedName, ignoreCase = true) }
        val wrappedArchives = playlists
            .filter { it.name.startsWith("Sonora Wrapped", ignoreCase = true) }
            .sortedByDescending { it.name }
        state.copy(
            wrappedPlaylistSaved = existsInLibrary,
            wrappedArchivePlaylists = wrappedArchives,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AnalyticsUiState())

    private fun enrichMissingGenres(allEvents: List<ListeningEventEntity>) {
        val uncached = allEvents.distinctBy { it.videoId }
            .filter { genreLookupCache.getCachedGenre(it.videoId) == null }
            .take(5)
        if (uncached.isEmpty()) return
        viewModelScope.launch {
            var resolvedAny = false
            for (ev in uncached) {
                val g = genreLookupCache.resolveAndCacheIfMissing(ev.videoId, ev.title, ev.artist)
                if (g != null) resolvedAny = true
            }
            if (resolvedAny) {
                _genreRefreshTick.value += 1
            }
        }
    }

    fun saveWrappedPlaylist() {
        val summary = uiState.value.wrappedSummary ?: return
        if (uiState.value.wrappedPlaylistSaved || isSavingWrappedPlaylist || summary.topSongs.isEmpty()) return
        isSavingWrappedPlaylist = true
        viewModelScope.launch {
            try {
                val coverUri = generateWrappedPlaylistCover(summary.year)
                val playlistId = repository.createLocalPlaylist(
                    name = "Sonora Wrapped ${summary.year}",
                    coverUrl = coverUri,
                )
                summary.topSongs.forEach { stat ->
                    repository.addSongToPlaylist(playlistId, stat.song)
                }
            } finally {
                isSavingWrappedPlaylist = false
            }
        }
    }

    private suspend fun generateWrappedPlaylistCover(year: Int): String? = withContext(Dispatchers.IO) {
        runCatching {
            val palettes = listOf(
                intArrayOf(0xFF4F378B.toInt(), 0xFF6750A4.toInt(), 0xFF7D5260.toInt(), 0xFFFFD8E4.toInt()),
                intArrayOf(0xFF004D40.toInt(), 0xFF00796B.toInt(), 0xFF26A69A.toInt(), 0xFFB2DFDB.toInt()),
                intArrayOf(0xFF880E4F.toInt(), 0xFFC2185B.toInt(), 0xFFE65100.toInt(), 0xFFFFE0B2.toInt()),
                intArrayOf(0xFF0D47A1.toInt(), 0xFF1976D2.toInt(), 0xFF00838F.toInt(), 0xFFB3E5FC.toInt()),
                intArrayOf(0xFF33691E.toInt(), 0xFF558B2F.toInt(), 0xFF827717.toInt(), 0xFFF0F4C3.toInt()),
            )
            val palette = palettes[kotlin.math.abs(year) % palettes.size]
            val accentTint = palette[3]

            val size = 720
            val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)

            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, 0f, size.toFloat(), size.toFloat(),
                    intArrayOf(palette[0], palette[1], palette[2]),
                    null,
                    Shader.TileMode.CLAMP,
                )
            }
            canvas.drawRect(0f, 0f, size.toFloat(), size.toFloat(), bgPaint)

            val circlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = (accentTint and 0x00FFFFFF) or 0x35000000 }
            canvas.drawCircle(size * 0.85f, size * 0.18f, 170f, circlePaint)
            val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = (accentTint and 0x00FFFFFF) or 0x26000000 }
            canvas.drawCircle(size * 0.14f, size * 0.86f, 140f, pillPaint)

            val labelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = accentTint
                textSize = 36f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            val yearPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFFFFFFFF.toInt()
                textSize = 196f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            val subPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = accentTint
                textSize = 32f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }

            canvas.drawText("SONORA WRAPPED", size / 2f, size * 0.34f, labelPaint)
            canvas.drawText(year.toString(), size / 2f, size * 0.62f, yearPaint)
            canvas.drawText("TOP SONGS", size / 2f, size * 0.74f, subPaint)

            val dir = File(appContext.filesDir, "wrapped_covers").apply { mkdirs() }
            val file = File(dir, "wrapped_playlist_$year.png")
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
            }
            "file://${file.absolutePath}"
        }.getOrNull()
    }

    fun hasViewedWrappedYear(year: Int): Boolean = genreLookupCache.hasViewedWrappedYear(year)

    fun markWrappedYearViewed(year: Int) {
        genreLookupCache.markWrappedYearViewed(year)
    }

    fun playWrappedPlaylist(wrapped: WrappedSummary) {
        val queue = wrapped.topSongs.map { it.song }
        if (queue.isEmpty()) return
        playerConnection.playQueue(queue, startIndex = 0, sourceLabel = "Sonora Wrapped ${wrapped.year}")
    }

    fun playArchivePlaylist(playlist: Playlist) {
        if (playlist.songs.isEmpty()) return
        playerConnection.playQueue(playlist.songs, startIndex = 0, sourceLabel = playlist.name)
    }

    fun autoPlayWrappedTopSong(wrapped: WrappedSummary) {
        val topSong = wrapped.topSongs.firstOrNull()?.song ?: return
        val state = playerConnection.state.value
        if (state.currentSong?.videoId == topSong.videoId && state.isPlaying) return
        val queue = wrapped.topSongs.map { it.song }
        playerConnection.playQueue(queue, startIndex = 0, sourceLabel = "Sonora Wrapped ${wrapped.year}")
    }

    fun setTimeframe(timeframe: AnalyticsTimeframe) {
        _timeframe.value = timeframe
    }

    fun playSong(song: Song, queue: List<Song>) {
        val index = queue.indexOfFirst { it.videoId == song.videoId }.coerceAtLeast(0)
        playerConnection.playQueue(queue, startIndex = index, sourceLabel = "Analitik")
    }

    private fun computeSummary(
        timeframe: AnalyticsTimeframe,
        allEvents: List<ListeningEventEntity>,
        wrappedSaved: Boolean,
    ): AnalyticsUiState {
        val wrapped = WrappedSeasonHelper.computeWrappedSummary(allEvents, genreLookupCache)
        val now = System.currentTimeMillis()
        val cutoff = when (timeframe) {
            AnalyticsTimeframe.WEEK -> now - 7L * 24L * 60L * 60L * 1000L
            AnalyticsTimeframe.MONTH -> now - 30L * 24L * 60L * 60L * 1000L
            AnalyticsTimeframe.ALL -> 0L
        }
        val events = allEvents.filter { it.startedAt >= cutoff }
        if (events.isEmpty()) {
            return AnalyticsUiState(
                timeframe = timeframe,
                streakDays = computeStreakDays(allEvents),
                wrappedSummary = wrapped,
                wrappedPlaylistSaved = wrappedSaved,
            )
        }

        val totalMs = events.sumOf { it.playedDurationMs }.coerceAtLeast(1L)
        val totalMinutes = (totalMs / 60_000L).coerceAtLeast(1L)
        val totalPlays = events.size
        val completedCount = events.count { it.completed }
        val completionRate = ((completedCount * 100f) / totalPlays).toInt().coerceIn(0, 100)

        val topSongs = events.groupBy { it.videoId }.values
            .map { group ->
                val latest = group.first()
                TopSongStat(
                    song = Song(
                        videoId = latest.videoId,
                        title = latest.title,
                        artist = latest.artist,
                        durationMs = latest.songDurationMs,
                        thumbnailUrl = latest.thumbnailUrl,
                    ),
                    playCount = group.size,
                    totalMinutes = (group.sumOf { it.playedDurationMs } / 60_000L).coerceAtLeast(1L),
                )
            }
            .sortedWith(compareByDescending<TopSongStat> { it.playCount }.thenByDescending { it.totalMinutes })
            .take(8)

        val sortedArtistsRaw = events.groupBy { it.artist }.entries
            .map { (artist, group) ->
                Triple(
                    artist,
                    group.size,
                    (group.sumOf { it.playedDurationMs } / 60_000L).coerceAtLeast(1L),
                )
            }
            .sortedWith(compareByDescending<Triple<String, Int, Long>> { it.second }.thenByDescending { it.third })
            .take(6)

        val maxArtistPlays = sortedArtistsRaw.firstOrNull()?.second?.coerceAtLeast(1) ?: 1
        val topArtists = sortedArtistsRaw.map { (name, count, mins) ->
            TopArtistStat(
                name = name,
                playCount = count,
                totalMinutes = mins,
                fraction = (count.toFloat() / maxArtistPlays.toFloat()).coerceIn(0.12f, 1f),
            )
        }

        val cal = Calendar.getInstance()
        val slotMs = LongArray(4)
        val dayMs = LongArray(8)
        for (event in events) {
            cal.timeInMillis = event.startedAt
            val hour = cal.get(Calendar.HOUR_OF_DAY)
            val slotIdx = when (hour) {
                in 5..10 -> 0 // Pagi
                in 11..14 -> 1 // Siang
                in 15..18 -> 2 // Sore
                else -> 3 // Malam
            }
            slotMs[slotIdx] += event.playedDurationMs
            val day = cal.get(Calendar.DAY_OF_WEEK)
            if (day in 1..7) dayMs[day] += event.playedDurationMs
        }

        val slotLabels = listOf("Pagi (05–10)", "Siang (11–14)", "Sore (15–18)", "Malam (19–04)")
        val timeSlots = slotLabels.mapIndexed { idx, label ->
            val pct = ((slotMs[idx] * 100f) / totalMs.toFloat()).toInt().coerceIn(0, 100)
            TimeSlotStat(
                label = label,
                minutes = slotMs[idx] / 60_000L,
                fraction = (slotMs[idx].toFloat() / totalMs.toFloat()).coerceIn(0f, 1f),
                percent = pct,
            )
        }

        val orderedDays = listOf(
            Calendar.MONDAY to "Sen",
            Calendar.TUESDAY to "Sel",
            Calendar.WEDNESDAY to "Rab",
            Calendar.THURSDAY to "Kam",
            Calendar.FRIDAY to "Jum",
            Calendar.SATURDAY to "Sab",
            Calendar.SUNDAY to "Min",
        )
        val maxDayMs = orderedDays.maxOfOrNull { (d, _) -> dayMs[d] }?.coerceAtLeast(1L) ?: 1L
        val dailyActivity = orderedDays.map { (dayConst, shortLabel) ->
            val ms = dayMs[dayConst]
            DayActivityStat(
                shortLabel = shortLabel,
                minutes = ms / 60_000L,
                fraction = (ms.toFloat() / maxDayMs.toFloat()).coerceIn(0f, 1f),
                isPeak = ms > 0L && ms == maxDayMs,
            )
        }

        val bestDayIdx = (1..7).maxByOrNull { dayMs[it] } ?: Calendar.MONDAY
        val activeDayLabel = when (bestDayIdx) {
            Calendar.SUNDAY -> "Minggu"
            Calendar.MONDAY -> "Senin"
            Calendar.TUESDAY -> "Selasa"
            Calendar.WEDNESDAY -> "Rabu"
            Calendar.THURSDAY -> "Kamis"
            Calendar.FRIDAY -> "Jumat"
            Calendar.SATURDAY -> "Sabtu"
            else -> "-"
        }

        val topSlotIdx = slotMs.indices.maxByOrNull { slotMs[it] } ?: 0
        val topArtistShare = topArtists.firstOrNull()?.let { it.playCount.toFloat() / totalPlays.toFloat() } ?: 0f
        val (personaTitle, personaSubtitle) = when {
            topArtistShare >= 0.35f && topArtists.isNotEmpty() ->
                "Loyal Fan • ${topArtists.first().name}" to
                    "Kamu sangat menyukai karya ${topArtists.first().name} (${(topArtistShare * 100).toInt()}% putaran)."
            topSlotIdx == 3 ->
                "Night Owl Listener" to "Kamu paling sering menikmati musik di malam hingga dini hari."
            completionRate >= 75 ->
                "Deep Listener" to "$completionRate% lagu kamu dengarkan hampir selalu sampai tuntas."
            else ->
                "Penjelajah Musik" to "Kamu suka mencoba berbagai lagu dan suasana baru setiap harinya."
        }

        val topGenres = WrappedSeasonHelper.computeGenres(events, genreLookupCache)

        return AnalyticsUiState(
            timeframe = timeframe,
            totalMinutes = totalMinutes,
            totalPlays = totalPlays,
            streakDays = computeStreakDays(allEvents),
            completionRatePercent = completionRate,
            personaTitle = personaTitle,
            personaSubtitle = personaSubtitle,
            activeDayLabel = activeDayLabel,
            topSongs = topSongs,
            topArtists = topArtists,
            topGenres = topGenres,
            timeSlots = timeSlots,
            dailyActivity = dailyActivity,
            wrappedSummary = wrapped,
            wrappedPlaylistSaved = wrappedSaved,
        )
    }

    private fun computeStreakDays(events: List<ListeningEventEntity>): Int {
        if (events.isEmpty()) return 0
        val cal = Calendar.getInstance()
        val distinctDays = events.map { event ->
            cal.timeInMillis = event.startedAt
            cal.get(Calendar.YEAR) * 1000 + cal.get(Calendar.DAY_OF_YEAR)
        }.toSet()

        cal.timeInMillis = System.currentTimeMillis()
        var streak = 0
        while (true) {
            val key = cal.get(Calendar.YEAR) * 1000 + cal.get(Calendar.DAY_OF_YEAR)
            if (key in distinctDays) {
                streak++
                cal.add(Calendar.DAY_OF_YEAR, -1)
            } else if (streak == 0) {
                cal.add(Calendar.DAY_OF_YEAR, -1)
                val yesterdayKey = cal.get(Calendar.YEAR) * 1000 + cal.get(Calendar.DAY_OF_YEAR)
                if (yesterdayKey in distinctDays) {
                    streak++
                    cal.add(Calendar.DAY_OF_YEAR, -1)
                } else {
                    break
                }
            } else {
                break
            }
        }
        return streak
    }
}
