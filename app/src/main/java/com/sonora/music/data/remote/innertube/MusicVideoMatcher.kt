package com.sonora.music.data.remote.innertube

import com.sonora.music.domain.model.SearchItem
import com.sonora.music.util.ArtistNameSplitter
import java.text.Normalizer

/**
 * Selects the best Official Music Video candidate from YouTube Music video search results,
 * filtering out fanmade, lyric, audio-only, and `- Topic` uploads.
 */
object MusicVideoMatcher {

    private val BLACKLISTED_TITLE_KEYWORDS = listOf(
        "color coded", "colorcoded", "lyric", "lyrics", "lirik", "terjemahan",
        "han/rom", "rom/han", "eng/rom", "romanized", "karaoke", "instrumental",
        "cover", "fancam", "reaction", "teaser", "dance practice", "choreography",
        "nightcore", "slowed", "sped up", "1 hour", "amv", "gacha", "eng sub",
        "indo sub", "sub indo", "parody", "fanmade", "fan made", "fan-made",
        "fmv", "unofficial", "visualizer", "8d audio",
    )

    private val BLACKLISTED_CHANNEL_KEYWORDS = listOf(
        "lyric", "lyrics", "lirik", "color coded", "colorcoded", "fanmade",
        "fan made", "fmv", "karaoke", "nightcore", "- topic", "sub indo", "eng sub",
    )

    private val OFFICIAL_LABELS = listOf(
        "vevo", "1thek", "smtown", "hybe", "jyp", "yg", "stone music",
        "kq entertainment", "theblacklabel", "starship", "cube", "rbw",
        "pledis", "ador", "source music", "bighit", "genie", "warner",
        "sony", "universal", "columbia", "atlantic", "republic",
        "interscope", "avex", "toho",
    )

    private val DIACRITICS_REGEX = Regex("\\p{InCombiningDiacriticalMarks}+")

    private fun normalizeText(raw: String): String {
        val decomposed = Normalizer.normalize(raw, Normalizer.Form.NFD)
        return DIACRITICS_REGEX.replace(decomposed, "")
            .lowercase()
            .replace(Regex("[^\\p{L}\\p{N}\\s]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    fun pickBestMusicVideo(
        results: List<SearchItem>,
        title: String,
        artist: String,
    ): SearchItem.SongItem? {
        val cleanTitle = title.replace(Regex("\\(.*?\\)|\\[.*?]"), "").trim().ifBlank { title }
        val normalizedTarget = normalizeText(cleanTitle)
        val targetWords = normalizedTarget.split(" ").filter { it.length >= 2 }
        val artistHints = buildList {
            ArtistNameSplitter.splitArtists(artist).forEach { part ->
                val norm = normalizeText(part)
                if (norm.length >= 2) add(norm)
            }
            Regex("\\(([^)]+)\\)|\\[([^]]+)]").findAll(title).forEach { match ->
                val inside = normalizeText(match.groupValues[1].ifBlank { match.groupValues[2] })
                inside.split(" ")
                    .filter {
                        it.length >= 3 &&
                            it !in setOf("solo", "ver", "version", "remix", "live", "feat", "audio", "inst", "instrumental")
                    }
                    .forEach { add(it) }
            }
        }.distinct()

        return results.filterIsInstance<SearchItem.SongItem>()
            .filter { item ->
                if (item.song.videoId.isBlank()) return@filter false
                val rawLower = item.song.title.lowercase()
                val candArtist = normalizeText(item.song.artist)

                if (BLACKLISTED_TITLE_KEYWORDS.any { rawLower.contains(it) }) return@filter false
                if (BLACKLISTED_CHANNEL_KEYWORDS.any { candArtist.contains(it) || item.song.artist.lowercase().contains(it) }) {
                    return@filter false
                }

                val candTitle = normalizeText(item.song.title)
                val titleMatch = if (normalizedTarget.isNotBlank() && candTitle.contains(normalizedTarget)) {
                    true
                } else if (targetWords.isNotEmpty()) {
                    targetWords.count { candTitle.contains(it) } * 2 >= targetWords.size
                } else {
                    false
                }
                if (!titleMatch) return@filter false

                val uploaderMatches = artistHints.any { candArtist.contains(it) } ||
                    OFFICIAL_LABELS.any { candArtist.contains(it) }
                val titleMentionsArtistAndOfficialMv = artistHints.any { candTitle.contains(it) } &&
                    (rawLower.contains("official") &&
                        (rawLower.contains("mv") || rawLower.contains("m/v") || rawLower.contains("music video")))

                uploaderMatches || titleMentionsArtistAndOfficialMv
            }
            .maxByOrNull { item ->
                val rawLower = item.song.title.lowercase()
                val candTitle = normalizeText(item.song.title)
                val candArtist = normalizeText(item.song.artist)
                var score = 0

                val uploaderMatches = artistHints.any { candArtist.contains(it) } ||
                    OFFICIAL_LABELS.any { candArtist.contains(it) }
                if (uploaderMatches) {
                    score += 55
                } else {
                    score -= 20
                }

                if (rawLower.contains("official music video") ||
                    rawLower.contains("official mv") ||
                    rawLower.contains("official m/v") ||
                    rawLower.contains("official video")
                ) {
                    score += 60
                } else if (rawLower.contains("m/v") ||
                    Regex("\\bmv\\b").containsMatchIn(candTitle) ||
                    rawLower.contains("music video")
                ) {
                    score += 40
                }

                if (normalizedTarget.isNotBlank() && candTitle.contains(normalizedTarget)) {
                    score += 20
                }
                if (rawLower.contains("live") ||
                    rawLower.contains("stage") ||
                    rawLower.contains("performance") ||
                    rawLower.contains("audio")
                ) {
                    score -= 45
                }
                score
            }
    }
}
