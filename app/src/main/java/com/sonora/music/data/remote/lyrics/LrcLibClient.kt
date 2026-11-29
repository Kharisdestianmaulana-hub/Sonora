package com.sonora.music.data.remote.lyrics

import com.sonora.music.domain.model.LyricLine
import com.sonora.music.domain.model.LyricsResult
import com.sonora.music.util.ArtistNameSplitter
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.timeout
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.statement.bodyAsText
import io.ktor.http.isSuccess
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
internal data class LrcLibResponse(
    @SerialName("artistName") val artistName: String? = null,
    @SerialName("duration") val duration: Double? = null,
    @SerialName("syncedLyrics") val syncedLyrics: String? = null,
    @SerialName("plainLyrics") val plainLyrics: String? = null,
)

@Serializable
internal data class ITunesSearchResponse(
    @SerialName("results") val results: List<ITunesTrack> = emptyList(),
)

@Serializable
internal data class ITunesTrack(
    @SerialName("trackName") val trackName: String? = null,
    @SerialName("artistName") val artistName: String? = null,
    @SerialName("trackTimeMillis") val trackTimeMillis: Long? = null,
)

object LrcParser {
    private val LINE_REGEX = Regex("""\[(\d{2}):(\d{2})\.(\d{2,3})](.*)""")

    fun parse(lrcContent: String): List<LyricLine> {
        if (lrcContent.isBlank()) return emptyList()
        return lrcContent.lineSequence()
            .mapNotNull { raw ->
                val match = LINE_REGEX.find(raw.trim()) ?: return@mapNotNull null
                val minutes = match.groupValues[1].toLongOrNull() ?: return@mapNotNull null
                val seconds = match.groupValues[2].toLongOrNull() ?: return@mapNotNull null
                val fracRaw = match.groupValues[3]
                val millis = if (fracRaw.length == 2) {
                    (fracRaw.toLongOrNull() ?: 0L) * 10L
                } else {
                    fracRaw.toLongOrNull() ?: 0L
                }
                val text = match.groupValues[4].trim()
                if (text.isEmpty()) return@mapNotNull null
                LyricLine(
                    timestampMs = (minutes * 60_000L) + (seconds * 1_000L) + millis,
                    text = text,
                )
            }
            .sortedBy { it.timestampMs }
            .toList()
    }
}

@Singleton
class LrcLibClient @Inject constructor(
    private val httpClient: HttpClient,
) {
    private val lenientJson = Json { ignoreUnknownKeys = true }

    suspend fun getLyrics(
        trackName: String,
        artistName: String,
        durationMs: Long,
    ): Result<LyricsResult> = runCatching {
        val cleanTitle = cleanQueryText(trackName)
        val strippedTitle = stripAllBrackets(cleanTitle).ifBlank { cleanTitle }
        val cleanArtist = cleanArtistText(artistName)
        val primaryArtist = extractPrimaryArtist(cleanArtist)
        val targetDurationSec = if (durationMs > 0L) (durationMs / 1000.0) else null

        // 1. Exact match via /api/get
        val exactResult = runCatching {
            val getResponse = httpClient.get("https://lrclib.net/api/get") {
                timeout {
                    requestTimeoutMillis = 15_000L
                    socketTimeoutMillis = 15_000L
                }
                parameter("track_name", cleanTitle)
                parameter("artist_name", cleanArtist)
                if (durationMs > 0L) {
                    parameter("duration", (durationMs / 1000L).toInt())
                }
            }
            if (getResponse.status.isSuccess()) {
                getResponse.body<LrcLibResponse>().toLyricsResult().takeIf { !it.isEmpty }
            } else {
                null
            }
        }.getOrNull()
        if (exactResult != null) return@runCatching exactResult

        // 2. Structured search with stripped title + primary artist (handles collabs & tags)
        searchBestLyrics(
            trackName = strippedTitle,
            artistName = primaryArtist,
            primaryArtist = primaryArtist,
            targetDurationSec = targetDurationSec,
        )?.let { return@runCatching it }

        // 3. Free-text search with stripped title + primary artist
        searchBestLyrics(
            query = "$strippedTitle $primaryArtist".trim(),
            primaryArtist = primaryArtist,
            targetDurationSec = targetDurationSec,
        )?.let { return@runCatching it }

        // 4. Bilingual title fallback (e.g. "다시 만난 세계 Into The New World" -> "Into The New World")
        val latinOnlyTitle = extractLatinSubTitle(strippedTitle)
        if (!latinOnlyTitle.isNullOrBlank() && latinOnlyTitle != strippedTitle) {
            searchBestLyrics(
                query = "$latinOnlyTitle $primaryArtist".trim(),
                primaryArtist = primaryArtist,
                targetDurationSec = targetDurationSec,
            )?.let { return@runCatching it }
        }

        // 5. Title-only search filtered by artist/duration match
        searchBestLyrics(
            query = strippedTitle,
            primaryArtist = primaryArtist,
            targetDurationSec = targetDurationSec,
            requireArtistOrDurationMatch = true,
        )?.let { return@runCatching it }

        val hasNonLatin = hasNonLatinLetters(strippedTitle) || hasNonLatinLetters(cleanArtist)

        // 6. Artist + strict duration match in LRCLIB (handles non-Latin titles stored in English)
        if (hasNonLatin && primaryArtist.isNotBlank() && targetDurationSec != null) {
            searchBestLyrics(
                artistName = primaryArtist,
                primaryArtist = primaryArtist,
                targetDurationSec = targetDurationSec,
                requireStrictArtistAndDurationMatch = true,
            )?.let { return@runCatching it }
        }

        // 7. Final fallback: resolve international/English title via iTunes Search API, then search LRCLIB
        if (hasNonLatin) {
            val alternatives = fetchAlternativeTitlesFromItunes(
                title = strippedTitle,
                artist = primaryArtist.ifBlank { cleanArtist },
                targetDurationSec = targetDurationSec,
            )
            for ((altTitle, altArtist) in alternatives) {
                val effectiveAltArtist = altArtist.ifBlank { primaryArtist }
                searchBestLyrics(
                    trackName = altTitle,
                    artistName = effectiveAltArtist,
                    primaryArtist = effectiveAltArtist,
                    targetDurationSec = targetDurationSec,
                )?.let { return@runCatching it }

                searchBestLyrics(
                    query = "$altTitle $effectiveAltArtist".trim(),
                    primaryArtist = effectiveAltArtist,
                    targetDurationSec = targetDurationSec,
                )?.let { return@runCatching it }
            }
        }

        LyricsResult()
    }

    private suspend fun searchBestLyrics(
        query: String? = null,
        trackName: String? = null,
        artistName: String? = null,
        primaryArtist: String,
        targetDurationSec: Double?,
        requireArtistOrDurationMatch: Boolean = false,
        requireStrictArtistAndDurationMatch: Boolean = false,
    ): LyricsResult? {
        val response = runCatching {
            httpClient.get("https://lrclib.net/api/search") {
                timeout {
                    requestTimeoutMillis = 15_000L
                    socketTimeoutMillis = 15_000L
                }
                if (!query.isNullOrBlank()) parameter("q", query)
                if (!trackName.isNullOrBlank()) parameter("track_name", trackName)
                if (!artistName.isNullOrBlank()) parameter("artist_name", artistName)
            }
        }.getOrNull() ?: return null

        if (!response.status.isSuccess()) return null
        val list: List<LrcLibResponse> = runCatching { response.body<List<LrcLibResponse>>() }
            .getOrDefault(emptyList())
        if (list.isEmpty()) return null

        val filtered = when {
            requireStrictArtistAndDurationMatch -> list.filter { item ->
                val artistMatches = primaryArtist.isNotBlank() &&
                    item.artistName.orEmpty().contains(primaryArtist, ignoreCase = true)
                val durationMatches = targetDurationSec != null &&
                    item.duration != null &&
                    kotlin.math.abs(item.duration - targetDurationSec) <= STRICT_DURATION_TOLERANCE_SEC
                artistMatches && durationMatches
            }
            requireArtistOrDurationMatch -> list.filter { item ->
                val artistMatches = primaryArtist.isNotBlank() &&
                    item.artistName.orEmpty().contains(primaryArtist, ignoreCase = true)
                val durationMatches = targetDurationSec != null &&
                    item.duration != null &&
                    kotlin.math.abs(item.duration - targetDurationSec) <= 8.0
                artistMatches || durationMatches
            }
            else -> list
        }
        if (filtered.isEmpty()) return null

        val best = filtered
            .filter { !it.syncedLyrics.isNullOrBlank() || !it.plainLyrics.isNullOrBlank() }
            .maxByOrNull { item ->
                var score = if (!item.syncedLyrics.isNullOrBlank()) 100 else 10
                if (primaryArtist.isNotBlank() &&
                    item.artistName.orEmpty().contains(primaryArtist, ignoreCase = true)
                ) {
                    score += 40
                }
                if (targetDurationSec != null && item.duration != null) {
                    val diff = kotlin.math.abs(item.duration - targetDurationSec)
                    if (diff <= 3.0) score += 30
                    else if (diff <= 8.0) score += 15
                    else if (diff > 20.0) score -= 25
                }
                score
            } ?: return null

        return best.toLyricsResult().takeIf { !it.isEmpty }
    }

    private suspend fun fetchAlternativeTitlesFromItunes(
        title: String,
        artist: String,
        targetDurationSec: Double?,
    ): List<Pair<String, String>> {
        val searchTerm = "$title $artist".trim()
        if (searchTerm.isBlank()) return emptyList()

        val response = runCatching {
            httpClient.get("https://itunes.apple.com/search") {
                timeout {
                    requestTimeoutMillis = 5_000L
                    socketTimeoutMillis = 5_000L
                }
                parameter("term", searchTerm)
                parameter("entity", "song")
                parameter("limit", 5)
                parameter("lang", "en_us")
            }
        }.getOrNull() ?: return emptyList()

        if (!response.status.isSuccess()) return emptyList()
        val bodyText = runCatching { response.bodyAsText() }.getOrNull() ?: return emptyList()
        val parsed = runCatching { lenientJson.decodeFromString<ITunesSearchResponse>(bodyText) }
            .getOrNull() ?: return emptyList()

        return parsed.results
            .asSequence()
            .filter { track ->
                if (targetDurationSec == null || track.trackTimeMillis == null) {
                    true
                } else {
                    val trackSec = track.trackTimeMillis / 1000.0
                    kotlin.math.abs(trackSec - targetDurationSec) <= 8.0
                }
            }
            .sortedBy { track ->
                val trackSec = track.trackTimeMillis?.div(1000.0)
                if (targetDurationSec != null && trackSec != null) {
                    kotlin.math.abs(trackSec - targetDurationSec)
                } else {
                    100.0
                }
            }
            .mapNotNull { track ->
                val rawTrack = track.trackName?.let(::cleanQueryText)?.let(::stripAllBrackets).orEmpty()
                val rawArtist = track.artistName?.let(::cleanArtistText)?.let(::extractPrimaryArtist).orEmpty()
                if (rawTrack.isBlank()) return@mapNotNull null
                if (rawTrack.equals(title, ignoreCase = true) && rawArtist.equals(artist, ignoreCase = true)) {
                    return@mapNotNull null
                }
                rawTrack to rawArtist
            }
            .distinct()
            .take(2)
            .toList()
    }

    private fun LrcLibResponse.toLyricsResult(): LyricsResult = LyricsResult(
        synced = syncedLyrics?.let(LrcParser::parse).orEmpty(),
        plain = plainLyrics?.takeIf { it.isNotBlank() },
    )

    private fun cleanQueryText(raw: String): String {
        return raw
            .replace(Regex("""\(official[^)]*\)|\[official[^]]*]""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\(lyrics?[^)]*\)|\[lyrics?[^]]*]""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\(feat\.?[^)]*\)|\[feat\.?[^]]*]""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\(ft\.?[^)]*\)|\[ft\.?[^]]*]""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\s+"""), " ")
            .trim()
    }

    private fun stripAllBrackets(raw: String): String {
        return raw
            .replace(Regex("""\([^)]*\)|\[[^]]*]|《[^》]*》|【[^】]*】"""), "")
            .replace(Regex("""\s+"""), " ")
            .trim()
    }

    private fun cleanArtistText(raw: String): String {
        return raw
            .replace(Regex("""\s*-\s*Topic$""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\s+"""), " ")
            .trim()
    }

    private fun extractPrimaryArtist(raw: String): String =
        ArtistNameSplitter.primaryArtist(raw)

    private fun extractLatinSubTitle(raw: String): String? {
        val hasNonAscii = raw.any { it.code > 127 }
        if (!hasNonAscii) return null
        val latin = raw.replace(Regex("""[^\x20-\x7E]"""), " ")
            .replace(Regex("""\s+"""), " ")
            .trim()
        return latin.takeIf { it.length >= 4 }
    }

    companion object {
        private const val STRICT_DURATION_TOLERANCE_SEC = 3.0

        internal fun hasNonLatinLetters(raw: String): Boolean =
            raw.any { ch -> Character.isLetter(ch) && ch.code > 0x024F }
    }
}
