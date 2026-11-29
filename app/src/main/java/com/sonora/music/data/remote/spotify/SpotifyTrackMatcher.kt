package com.sonora.music.data.remote.spotify

import com.sonora.music.domain.model.Song
import kotlin.math.abs

data class SpotifyTrackMetadata(
    val title: String,
    val artist: String,
    val durationMs: Long,
)

/**
 * Matches Spotify track metadata to YouTube Music Song candidates
 * using title, artist, and duration tolerance (PRD Risk Mitigation).
 */
object SpotifyTrackMatcher {

    fun selectBestMatch(
        target: SpotifyTrackMetadata,
        candidates: List<Song>,
    ): Song? {
        if (candidates.isEmpty()) return null
        val targetTitle = normalize(target.title)
        val targetArtist = normalize(target.artist)

        return candidates
            .map { candidate -> candidate to scoreCandidate(targetTitle, targetArtist, target.durationMs, candidate) }
            .filter { (_, score) -> score >= 40 }
            .maxByOrNull { (_, score) -> score }
            ?.first
    }

    internal fun scoreCandidate(
        targetTitle: String,
        targetArtist: String,
        targetDurationMs: Long,
        candidate: Song,
    ): Int {
        var score = 0
        val candTitle = normalize(candidate.title)
        val candArtist = normalize(candidate.artist)

        // Title match
        when {
            candTitle == targetTitle -> score += 45
            candTitle.contains(targetTitle) || targetTitle.contains(candTitle) -> score += 28
            else -> {
                val targetWords = targetTitle.split(" ").filter { it.length > 2 }.toSet()
                val candWords = candTitle.split(" ").filter { it.length > 2 }.toSet()
                if (targetWords.isNotEmpty() && candWords.isNotEmpty()) {
                    val overlap = targetWords.intersect(candWords).size.toFloat() / targetWords.size
                    score += (overlap * 25).toInt()
                }
            }
        }

        // Artist match
        when {
            candArtist == targetArtist -> score += 35
            candArtist.contains(targetArtist) || targetArtist.contains(candArtist) -> score += 25
            candTitle.contains(targetArtist) -> score += 15
        }

        // Duration tolerance (±5s)
        if (targetDurationMs > 0L && candidate.durationMs > 0L) {
            val diffMs = abs(targetDurationMs - candidate.durationMs)
            score += when {
                diffMs <= 3_000L -> 20
                diffMs <= 5_000L -> 12
                diffMs <= 10_000L -> 5
                else -> -20
            }
        }

        // Penalize unwanted variants unless requested
        val unwantedTokens = listOf("cover", "karaoke", "instrumental", "slowed", "reverb", "nightcore")
        for (token in unwantedTokens) {
            if (candTitle.contains(token) && !targetTitle.contains(token)) {
                score -= 25
            }
        }

        return score
    }

    internal fun normalize(input: String): String {
        return input
            .lowercase()
            .replace(Regex("""\(feat\.?[^)]*\)|\[feat\.?[^]]*]"""), "")
            .replace(Regex("""\(official[^)]*\)|\[official[^]]*]"""), "")
            .replace(Regex("""[^\p{L}\p{N}\s]"""), " ")
            .replace(Regex("""\s+"""), " ")
            .trim()
    }
}
