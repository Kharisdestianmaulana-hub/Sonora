package com.sonora.music.ui.screens.analytics

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sonora.music.data.local.entity.ListeningEventEntity
import com.sonora.music.domain.model.Song
import com.sonora.music.domain.repository.MusicRepository
import com.sonora.music.player.PlayerConnection
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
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
    val timeSlots: List<TimeSlotStat> = emptyList(),
    val dailyActivity: List<DayActivityStat> = emptyList(),
)

@HiltViewModel
class AnalyticsViewModel @Inject constructor(
    repository: MusicRepository,
    private val playerConnection: PlayerConnection,
) : ViewModel() {

    private val _timeframe = MutableStateFlow(AnalyticsTimeframe.WEEK)

    val uiState: StateFlow<AnalyticsUiState> = combine(
        _timeframe,
        repository.observeListeningEvents(),
    ) { timeframe, allEvents ->
        computeSummary(timeframe, allEvents)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AnalyticsUiState())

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
    ): AnalyticsUiState {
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
            timeSlots = timeSlots,
            dailyActivity = dailyActivity,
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
