package com.sonora.music.ui.screens.analytics

import com.sonora.music.data.local.GenreLookupCache
import com.sonora.music.data.local.entity.ListeningEventEntity
import com.sonora.music.domain.model.Song
import com.sonora.music.util.GenreClassifier
import java.util.Calendar

data class GenreStat(
    val genre: String,
    val playCount: Int,
    val totalMinutes: Long,
    val percent: Int,
    val fraction: Float,
)

data class WrappedSummary(
    val year: Int,
    val totalMinutes: Long,
    val totalPlays: Int,
    val streakDays: Int,
    val completionRatePercent: Int,
    val personaTitle: String,
    val personaSubtitle: String,
    val activeDayLabel: String,
    val peakTimeSlot: String,
    val topGenres: List<GenreStat>,
    val topArtists: List<TopArtistStat>,
    val topSongs: List<TopSongStat>,
    val isUnlocked: Boolean = true,
    val isLateJoiner: Boolean = false,
    val remainingPlays: Int = 0,
    val remainingMinutes: Long = 0L,
)

object WrappedSeasonHelper {

    const val WRAPPED_MIN_PLAYS = 5
    const val WRAPPED_MIN_MINUTES = 15L

    /**
     * Sonora Wrapped appears once a year during the year-end season: December 1 – January 15.
     */
    fun isWrappedSeason(nowMs: Long = System.currentTimeMillis()): Boolean {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMs }
        val month = cal.get(Calendar.MONTH)
        val day = cal.get(Calendar.DAY_OF_MONTH)
        return month == Calendar.DECEMBER || (month == Calendar.JANUARY && day <= 15)
    }

    fun targetWrappedYear(nowMs: Long = System.currentTimeMillis()): Int {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMs }
        val year = cal.get(Calendar.YEAR)
        return if (cal.get(Calendar.MONTH) == Calendar.JANUARY) year - 1 else year
    }

    fun computeWrappedSummary(
        allEvents: List<ListeningEventEntity>,
        genreLookupCache: GenreLookupCache,
        nowMs: Long = System.currentTimeMillis(),
    ): WrappedSummary? {
        if (!isWrappedSeason(nowMs)) return null
        val targetYear = targetWrappedYear(nowMs)
        val cal = Calendar.getInstance()
        val yearEvents = allEvents.filter { event ->
            cal.timeInMillis = event.startedAt
            cal.get(Calendar.YEAR) == targetYear
        }
        if (yearEvents.isEmpty()) {
            return WrappedSummary(
                year = targetYear,
                totalMinutes = 0L,
                totalPlays = 0,
                streakDays = 0,
                completionRatePercent = 0,
                personaTitle = "Pendengar Baru",
                personaSubtitle = "Putar lebih banyak lagu untuk membuka Sonora Wrapped $targetYear.",
                activeDayLabel = "-",
                peakTimeSlot = "-",
                topGenres = emptyList(),
                topArtists = emptyList(),
                topSongs = emptyList(),
                isUnlocked = false,
                isLateJoiner = true,
                remainingPlays = WRAPPED_MIN_PLAYS,
                remainingMinutes = WRAPPED_MIN_MINUTES,
            )
        }

        val totalMs = yearEvents.sumOf { it.playedDurationMs }.coerceAtLeast(0L)
        val actualMinutes = totalMs / 60_000L
        val totalMinutes = actualMinutes.coerceAtLeast(1L)
        val totalPlays = yearEvents.size
        val isUnlocked = totalPlays >= WRAPPED_MIN_PLAYS && actualMinutes >= WRAPPED_MIN_MINUTES
        val remainingPlays = (WRAPPED_MIN_PLAYS - totalPlays).coerceAtLeast(0)
        val remainingMinutes = (WRAPPED_MIN_MINUTES - actualMinutes).coerceAtLeast(0L)
        val earliestStart = yearEvents.minOf { it.startedAt }
        cal.timeInMillis = earliestStart
        val earliestMonth = cal.get(Calendar.MONTH)
        val isLateJoiner = earliestMonth == Calendar.NOVEMBER || earliestMonth == Calendar.DECEMBER
        val completedCount = yearEvents.count { it.completed }
        val completionRate = ((completedCount * 100f) / totalPlays).toInt().coerceIn(0, 100)

        val topSongs = yearEvents.groupBy { it.videoId }.values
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
            .take(100)

        val sortedArtistsRaw = yearEvents.groupBy { it.artist }.entries
            .map { (artist, group) ->
                Triple(
                    artist,
                    group.size,
                    (group.sumOf { it.playedDurationMs } / 60_000L).coerceAtLeast(1L),
                )
            }
            .sortedWith(compareByDescending<Triple<String, Int, Long>> { it.second }.thenByDescending { it.third })
            .take(5)

        val maxArtistPlays = sortedArtistsRaw.firstOrNull()?.second?.coerceAtLeast(1) ?: 1
        val topArtists = sortedArtistsRaw.map { (name, count, mins) ->
            TopArtistStat(
                name = name,
                playCount = count,
                totalMinutes = mins,
                fraction = (count.toFloat() / maxArtistPlays.toFloat()).coerceIn(0.12f, 1f),
            )
        }

        val topGenres = computeGenres(yearEvents, genreLookupCache)

        val slotMs = LongArray(4)
        val dayMs = LongArray(8)
        for (event in yearEvents) {
            cal.timeInMillis = event.startedAt
            val hour = cal.get(Calendar.HOUR_OF_DAY)
            val slotIdx = when (hour) {
                in 5..10 -> 0
                in 11..14 -> 1
                in 15..18 -> 2
                else -> 3
            }
            slotMs[slotIdx] += event.playedDurationMs
            val day = cal.get(Calendar.DAY_OF_WEEK)
            if (day in 1..7) dayMs[day] += event.playedDurationMs
        }

        val slotLabels = listOf("Pagi (05–10)", "Siang (11–14)", "Sore (15–18)", "Malam (19–04)")
        val topSlotIdx = slotMs.indices.maxByOrNull { slotMs[it] } ?: 0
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
                "Penjelajah Musik" to "Kamu suka mencoba berbagai genre dan suasana baru sepanjang tahun."
        }

        val distinctDays = yearEvents.map { event ->
            cal.timeInMillis = event.startedAt
            cal.get(Calendar.YEAR) * 1000 + cal.get(Calendar.DAY_OF_YEAR)
        }.toSet().size

        return WrappedSummary(
            year = targetYear,
            totalMinutes = totalMinutes,
            totalPlays = totalPlays,
            streakDays = distinctDays,
            completionRatePercent = completionRate,
            personaTitle = personaTitle,
            personaSubtitle = personaSubtitle,
            activeDayLabel = activeDayLabel,
            peakTimeSlot = slotLabels[topSlotIdx],
            topGenres = topGenres,
            topArtists = topArtists,
            topSongs = topSongs,
            isUnlocked = isUnlocked,
            isLateJoiner = isLateJoiner,
            remainingPlays = remainingPlays,
            remainingMinutes = remainingMinutes,
        )
    }

    fun computeGenres(
        events: List<ListeningEventEntity>,
        genreLookupCache: GenreLookupCache,
    ): List<GenreStat> {
        if (events.isEmpty()) return emptyList()
        val totalPlays = events.size.coerceAtLeast(1)
        val grouped = events.groupBy { event ->
            GenreClassifier.classify(
                title = event.title,
                artist = event.artist,
                cachedRemoteGenre = genreLookupCache.getCachedGenre(event.videoId),
            )
        }
        val raw = grouped.entries.map { (genre, list) ->
            Triple(
                genre,
                list.size,
                (list.sumOf { it.playedDurationMs } / 60_000L).coerceAtLeast(1L),
            )
        }.sortedWith(compareByDescending<Triple<String, Int, Long>> { it.second }.thenByDescending { it.third })
            .take(5)

        val maxCount = raw.firstOrNull()?.second?.coerceAtLeast(1) ?: 1
        return raw.map { (genre, count, mins) ->
            GenreStat(
                genre = genre,
                playCount = count,
                totalMinutes = mins,
                percent = ((count * 100f) / totalPlays.toFloat()).toInt().coerceIn(1, 100),
                fraction = (count.toFloat() / maxCount.toFloat()).coerceIn(0.12f, 1f),
            )
        }
    }
}
